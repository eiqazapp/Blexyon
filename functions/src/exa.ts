import { ExaResultItem, ExaSearchType, RadarCategory } from "./types";

export interface ExaSearchOptions {
  exaApiKey: string;
  query: string;
  additionalQueries?: string[];
  lookbackHours: number;
  numResults?: number;
  sourceUrl?: string;
  includeDomains?: string[];
  excludeDomains?: string[];
  category?: RadarCategory;
  userLocation?: string;
  searchType?: ExaSearchType;
  maxAgeHours?: number;
}

export interface ExaMonitorCreateResult {
  monitorId: string;
  webhookSecret?: string;
}

function isBlockedHost(hostname: string): boolean {
  const host = hostname.toLowerCase().trim();
  if (!host) return true;
  if (
    host === "localhost" ||
    host.endsWith(".local") ||
    host.endsWith(".internal") ||
    host === "0.0.0.0" ||
    host === "::1"
  ) {
    return true;
  }
  if (/^127\./.test(host) || /^10\./.test(host) || /^169\.254\./.test(host)) {
    return true;
  }
  if (/^192\.168\./.test(host)) {
    return true;
  }
  const m172 = /^172\.(\d{1,3})\./.exec(host);
  if (m172) {
    const second = Number(m172[1]);
    if (second >= 16 && second <= 31) return true;
  }
  return false;
}

export function safePublicHttpUrl(rawUrl?: string): string | undefined {
  if (!rawUrl) return undefined;
  try {
    const parsed = new URL(rawUrl.trim());
    if (parsed.protocol !== "https:" && parsed.protocol !== "http:") return undefined;
    if (isBlockedHost(parsed.hostname)) return undefined;
    return parsed.toString();
  } catch {
    return undefined;
  }
}

export function safePublicDomain(rawUrlOrDomain: string): string | undefined {
  const trimmed = rawUrlOrDomain.trim().toLowerCase();
  if (!trimmed) return undefined;
  try {
    const candidate = trimmed.includes("://") ? new URL(trimmed).hostname : trimmed.split("/")[0];
    const clean = candidate.replace(/^www\./, "");
    if (!clean || isBlockedHost(clean) || !clean.includes(".")) return undefined;
    return clean;
  } catch {
    return undefined;
  }
}

function mapExaCategory(category?: RadarCategory): string | undefined {
  switch (category) {
    case "finance":
      return "financial report";
    case "sports":
      return "news";
    default:
      return undefined;
  }
}

export async function searchExa(opts: ExaSearchOptions): Promise<ExaResultItem[]> {
  const startPublishedDate = new Date(
    Date.now() - Math.max(1, opts.lookbackHours) * 3600 * 1000
  ).toISOString();

  const includeDomains = new Set<string>();
  const sourceDomain = opts.sourceUrl ? safePublicDomain(opts.sourceUrl) : undefined;
  if (sourceDomain) includeDomains.add(sourceDomain);
  for (const d of opts.includeDomains || []) {
    const clean = safePublicDomain(d);
    if (clean) includeDomains.add(clean);
  }

  const excludeDomains: string[] = [];
  for (const d of opts.excludeDomains || []) {
    const clean = safePublicDomain(d);
    if (clean && !includeDomains.has(clean)) excludeDomains.push(clean);
  }

  const searchType: ExaSearchType = opts.searchType || "auto";
  const mappedCategory = mapExaCategory(opts.category);
  const maxAgeHours =
    opts.maxAgeHours ?? (opts.lookbackHours <= 1 ? 1 : opts.lookbackHours <= 3 ? 3 : 12);

  const body: Record<string, unknown> = {
    query: opts.query.slice(0, 1500),
    type: searchType,
    numResults: Math.max(1, Math.min(10, opts.numResults ?? 8)),
    startPublishedDate,
    moderation: true,
    contents: {
      maxAgeHours,
      highlights: {
        maxCharacters: 1800,
        query: opts.query.slice(0, 300),
      },
    },
  };

  if (includeDomains.size > 0) {
    body.includeDomains = Array.from(includeDomains).slice(0, 10);
  }
  if (excludeDomains.length > 0) {
    body.excludeDomains = excludeDomains.slice(0, 10);
  }
  if (mappedCategory) {
    body.category = mappedCategory;
  }
  if (opts.userLocation && /^[A-Z]{2}$/.test(opts.userLocation)) {
    body.userLocation = opts.userLocation;
  }
  if (searchType === "deep-lite" && opts.additionalQueries && opts.additionalQueries.length > 0) {
    body.additionalQueries = opts.additionalQueries.slice(0, 5);
  }

  const response = await fetch("https://api.exa.ai/search", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "x-api-key": opts.exaApiKey,
    },
    body: JSON.stringify(body),
  });

  if (!response.ok) {
    const errText = await response.text();
    throw new Error(`Exa search failed (${response.status}): ${errText}`);
  }

  const json = (await response.json()) as {
    results?: Array<{
      url?: string;
      title?: string;
      text?: string;
      highlights?: string[];
      publishedDate?: string;
    }>;
  };

  return (json.results || [])
    .filter((r) => Boolean(r.url))
    .map((r) => {
      const snippet =
        Array.isArray(r.highlights) && r.highlights.length > 0
          ? r.highlights.join("\n...\n")
          : r.text || "";
      return {
        url: r.url || "",
        title: r.title || r.url || "Signal",
        text: snippet.slice(0, 3500),
        publishedDate: r.publishedDate,
      };
    });
}

export async function fetchExaUrlContent(
  exaApiKey: string,
  rawUrl: string
): Promise<ExaResultItem[]> {
  const safeUrl = safePublicHttpUrl(rawUrl);
  if (!safeUrl) return [];

  const response = await fetch("https://api.exa.ai/contents", {
    method: "POST",
    headers: {
      "Content-Type": "application/json",
      "x-api-key": exaApiKey,
    },
    body: JSON.stringify({
      ids: [safeUrl],
      maxAgeHours: 0,
      text: { maxCharacters: 6000 },
      subpages: 1,
      subpageTarget: ["pricing", "plans", "changelog", "offers"],
    }),
  });

  if (!response.ok) {
    const errText = await response.text();
    throw new Error(`Exa contents failed (${response.status}): ${errText}`);
  }

  const json = (await response.json()) as {
    results?: Array<{
      url?: string;
      title?: string;
      text?: string;
      publishedDate?: string;
      subpages?: Array<{
        url?: string;
        title?: string;
        text?: string;
        publishedDate?: string;
      }>;
    }>;
  };

  const items: ExaResultItem[] = [];
  for (const r of json.results || []) {
    if (r.url) {
      items.push({
        url: r.url,
        title: r.title || r.url,
        text: (r.text || "").slice(0, 6000),
        publishedDate: r.publishedDate,
      });
    }
    for (const sub of r.subpages || []) {
      if (sub.url) {
        items.push({
          url: sub.url,
          title: sub.title || sub.url,
          text: (sub.text || "").slice(0, 4000),
          publishedDate: sub.publishedDate,
        });
      }
    }
  }
  return items;
}

export async function createExaMonitor(
  exaApiKey: string,
  opts: {
    name: string;
    query: string;
    webhookUrl: string;
    cadenceHours: number;
    includeDomains?: string[];
    excludeDomains?: string[];
    sourceUrl?: string;
  }
): Promise<ExaMonitorCreateResult | undefined> {
  // Exa Monitors supports 1h, 6h, 1d, 7d intervals; 3h cadence runs via Cloud Scheduler.
  if (opts.cadenceHours === 3) {
    return undefined;
  }

  const includeDomains = new Set<string>();
  const sourceDomain = opts.sourceUrl ? safePublicDomain(opts.sourceUrl) : undefined;
  if (sourceDomain) includeDomains.add(sourceDomain);
  for (const d of opts.includeDomains || []) {
    const clean = safePublicDomain(d);
    if (clean) includeDomains.add(clean);
  }
  const excludeDomains = (opts.excludeDomains || [])
    .map((d) => safePublicDomain(d))
    .filter((d): d is string => typeof d === "string" && !includeDomains.has(d));

  const searchConfig: Record<string, unknown> = {
    query: opts.query.slice(0, 1500),
    numResults: 8,
  };
  if (includeDomains.size > 0) searchConfig.includeDomains = Array.from(includeDomains).slice(0, 10);
  if (excludeDomains.length > 0) searchConfig.excludeDomains = excludeDomains.slice(0, 10);

  try {
    const response = await fetch("https://api.exa.ai/monitors", {
      method: "POST",
      headers: {
        "Content-Type": "application/json",
        "x-api-key": exaApiKey,
      },
      body: JSON.stringify({
        name: opts.name.slice(0, 80),
        search: searchConfig,
        trigger: {
          type: "interval",
          period: opts.cadenceHours <= 1 ? "1h" : "1d",
        },
        webhook: {
          url: opts.webhookUrl,
          events: ["monitor.run.completed"],
        },
      }),
    });

    if (!response.ok) {
      const errText = await response.text().catch(() => "");
      console.warn(`Exa createMonitor returned ${response.status}: ${errText}`);
      return undefined;
    }

    const json = (await response.json()) as {
      id?: string;
      monitorId?: string;
      webhookSecret?: string;
      webhook_secret?: string;
    };
    const monitorId = json.id || json.monitorId;
    if (!monitorId) return undefined;
    return {
      monitorId,
      webhookSecret: json.webhookSecret || json.webhook_secret,
    };
  } catch (err) {
    console.warn("Exa createMonitor failed:", err);
    return undefined;
  }
}
