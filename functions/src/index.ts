import * as crypto from "node:crypto";
import * as admin from "firebase-admin";
import { FieldValue, getFirestore, Timestamp } from "firebase-admin/firestore";
import { defineSecret } from "firebase-functions/params";
import { onRequest } from "firebase-functions/v2/https";
import { onSchedule } from "firebase-functions/v2/scheduler";
import { GoogleAuth } from "google-auth-library";
import { createExaMonitor, fetchExaUrlContent, searchExa } from "./exa";
import {
  evaluateCandidateSignal,
  parseIntentWithGemini,
  synthesizeDailyDigest,
} from "./gemini";
import { ExaResultItem, RadarDoc, SubscriptionTier, UserProfileDoc } from "./types";

admin.initializeApp();

const DATABASE_ID = "ai-studio-android-blexyon-f10f0894-5a8f-449c-807a-e2ddf3f627ff";
const EXPECTED_ANDROID_PACKAGE = "com.eiqazapp.blexyon";
const db = getFirestore(DATABASE_ID);

const EXA_API_KEY = defineSecret("EXA_API_KEY");
const GEMINI_API_KEY = defineSecret("GEMINI_API_KEY");
const EXA_WEBHOOK_SECRET = defineSecret("EXA_WEBHOOK_SECRET");

const PLAY_SKU_TO_TIER: Record<string, SubscriptionTier> = {
  blexyon_pro_monthly: "pro",
  blexyon_pro_yearly: "pro",
  blexyon_max_monthly: "max",
  blexyon_max_yearly: "max",
};

function tierLimitFor(tier: SubscriptionTier): number {
  switch (tier) {
    case "max":
      return 50;
    case "pro":
      return 15;
    default:
      return 2;
  }
}

function scanResultBudgetFor(tier: SubscriptionTier): number {
  switch (tier) {
    case "max":
      return 10;
    case "pro":
      return 7;
    default:
      return 5;
  }
}

function sha256Hex(value: string): string {
  return crypto.createHash("sha256").update(value, "utf8").digest("hex");
}

function normalizeUrl(rawUrl: string): string {
  try {
    const parsed = new URL(rawUrl.trim());
    parsed.hash = "";
    const dropParams = ["utm_source", "utm_medium", "utm_campaign", "utm_term", "utm_content", "fbclid", "gclid"];
    for (const p of dropParams) parsed.searchParams.delete(p);
    let out = parsed.toString();
    if (out.endsWith("/") && parsed.pathname !== "/") {
      out = out.slice(0, -1);
    }
    return out;
  } catch {
    return rawUrl.trim();
  }
}

function stableUidHour(uid: string): number {
  let acc = 0;
  for (let i = 0; i < uid.length; i += 1) {
    acc = (acc * 31 + uid.charCodeAt(i)) % 24;
  }
  return acc;
}

async function mapConcurrent<T, R>(
  items: T[],
  concurrency: number,
  fn: (item: T) => Promise<R>
): Promise<R[]> {
  const results: R[] = new Array(items.length);
  let cursor = 0;
  const workers = Array.from({ length: Math.min(concurrency, items.length) }, async () => {
    while (cursor < items.length) {
      const idx = cursor;
      cursor += 1;
      results[idx] = await fn(items[idx]);
    }
  });
  await Promise.all(workers);
  return results;
}

async function verifyBearerToken(authHeader?: string): Promise<admin.auth.DecodedIdToken> {
  if (!authHeader || !authHeader.startsWith("Bearer ")) {
    throw new Error("UNAUTHENTICATED");
  }
  const token = authHeader.slice("Bearer ".length).trim();
  if (!token) {
    throw new Error("UNAUTHENTICATED");
  }
  return admin.auth().verifyIdToken(token);
}

async function verifyAppCheckRequired(appCheckHeader?: string | string[]): Promise<void> {
  const token = Array.isArray(appCheckHeader) ? appCheckHeader[0] : appCheckHeader;
  const isEmulator = process.env.FUNCTIONS_EMULATOR === "true";
  if (!token) {
    if (isEmulator) return;
    throw new Error("APP_CHECK_MISSING");
  }
  try {
    await admin.appCheck().verifyToken(token);
  } catch {
    throw new Error("APP_CHECK_INVALID");
  }
}

function verifyExaHmacSignature(
  rawBody: Buffer | string,
  signatureHeader: string | undefined,
  candidateSecrets: string[]
): boolean {
  if (!signatureHeader || candidateSecrets.length === 0) return false;
  const rawString = Buffer.isBuffer(rawBody) ? rawBody.toString("utf8") : rawBody;

  // Official Exa-Signature format: "t=<unix_ts>,v1=<hmac_sha256_hex>"
  const parts = Object.fromEntries(
    signatureHeader
      .split(",")
      .map((kv) => kv.trim().split("="))
      .filter(([k, v]) => Boolean(k && v))
  );
  const timestamp = parts.t;
  const v1 = parts.v1;
  if (!timestamp || !v1) return false;

  const tsNum = Number(timestamp);
  if (!Number.isFinite(tsNum)) return false;
  const nowSec = Math.floor(Date.now() / 1000);
  if (Math.abs(nowSec - tsNum) > 300) return false;

  const signedPayload = `${timestamp}.${rawString}`;
  const incomingBuf = Buffer.from(v1, "hex");
  if (incomingBuf.length === 0) return false;

  for (const secret of candidateSecrets) {
    if (!secret) continue;
    const expectedHex = crypto.createHmac("sha256", secret).update(signedPayload, "utf8").digest("hex");
    const expectedBuf = Buffer.from(expectedHex, "hex");
    if (
      expectedBuf.length === incomingBuf.length &&
      crypto.timingSafeEqual(expectedBuf, incomingBuf)
    ) {
      return true;
    }
  }
  return false;
}

async function processRadarCandidates(
  geminiApiKey: string,
  userId: string,
  radarId: string,
  radar: RadarDoc,
  userProfile: UserProfileDoc | null,
  candidates: ExaResultItem[]
): Promise<number> {
  if (candidates.length === 0) return 0;

  const radarRef = db.collection("users").doc(userId).collection("radars").doc(radarId);
  const seenUrlsCol = radarRef.collection("seenUrls");
  const alertsCol = db.collection("users").doc(userId).collection("alerts");

  // 1. Canonical URL deduplication BEFORE calling Gemini
  const dedupedByUrl = new Map<string, ExaResultItem>();
  for (const c of candidates) {
    const norm = normalizeUrl(c.url);
    if (norm && !dedupedByUrl.has(norm)) {
      dedupedByUrl.set(norm, { ...c, url: norm });
    }
  }
  const uniqueCandidates = Array.from(dedupedByUrl.values());
  if (uniqueCandidates.length === 0) return 0;

  const seenRefs = uniqueCandidates.map((c) => seenUrlsCol.doc(sha256Hex(c.url)));
  const seenSnaps = await db.getAll(...seenRefs);
  const unseenCandidates = uniqueCandidates.filter((_, i) => !seenSnaps[i].exists);
  if (unseenCandidates.length === 0) return 0;

  // 2. Load recent clusters for semantic event deduplication
  const recentSnapshot = await alertsCol
    .where("radarId", "==", radarId)
    .orderBy("createdAt", "desc")
    .limit(40)
    .get();

  const existingUrls = new Set<string>();
  const clusterToDoc = new Map<string, { docId: string; keyValue: string }>();
  const existingClusterIds: string[] = [];

  for (const doc of recentSnapshot.docs) {
    const data = doc.data();
    if (typeof data.primaryUrl === "string") existingUrls.add(normalizeUrl(data.primaryUrl));
    if (typeof data.eventClusterId === "string") {
      if (!clusterToDoc.has(data.eventClusterId)) {
        existingClusterIds.push(data.eventClusterId);
        clusterToDoc.set(data.eventClusterId, {
          docId: doc.id,
          keyValue: typeof data.extractedKeyValue === "string" ? data.extractedKeyValue : "",
        });
      }
    }
  }

  const toEvaluate = unseenCandidates.filter((c) => !existingUrls.has(c.url));
  if (toEvaluate.length === 0) return 0;

  // 3. Evaluate concurrently (concurrency = 3)
  const evaluations = await mapConcurrent(toEvaluate, 3, async (candidate) => {
    try {
      const evaluated = await evaluateCandidateSignal(
        geminiApiKey,
        radar,
        candidate,
        existingClusterIds
      );
      return { candidate, evaluated };
    } catch (err) {
      console.warn(`Candidate eval failed (${candidate.url}):`, err);
      return { candidate, evaluated: null };
    }
  });

  // Mark all checked URLs as seen so we never re-pay Gemini for noise URLs
  const seenBatch = db.batch();
  const now = FieldValue.serverTimestamp();
  for (const c of toEvaluate) {
    seenBatch.set(
      seenUrlsCol.doc(sha256Hex(c.url)),
      { url: c.url, checkedAt: now },
      { merge: true }
    );
  }
  await seenBatch.commit();

  let newAlertsCount = 0;

  for (const { candidate, evaluated } of evaluations) {
    if (!evaluated || !evaluated.matchesIntent || evaluated.matchScore < 65) continue;

    const existingCluster = clusterToDoc.get(evaluated.eventClusterId);
    if (existingCluster) {
      const valueChanged =
        Boolean(evaluated.extractedKeyValue) &&
        evaluated.extractedKeyValue !== existingCluster.keyValue;
      await alertsCol.doc(existingCluster.docId).update({
        sourcesCount: FieldValue.increment(1),
        summaryTranslated: evaluated.summaryTranslated,
        matchScore: evaluated.matchScore,
        ...(valueChanged
          ? {
              extractedKeyValue: evaluated.extractedKeyValue,
              titleTranslated: evaluated.titleTranslated,
              read: false,
            }
          : {}),
        updatedAt: now,
      });
      continue;
    }

    const alertRef = alertsCol.doc();
    await alertRef.set({
      userId,
      radarId,
      radarTitle: radar.title,
      eventClusterId: evaluated.eventClusterId,
      titleTranslated: evaluated.titleTranslated,
      summaryTranslated: evaluated.summaryTranslated,
      whyItMatched: evaluated.whyItMatched,
      extractedKeyValue: evaluated.extractedKeyValue,
      matchScore: evaluated.matchScore,
      earlySignal: evaluated.earlySignal,
      sourcesCount: 1,
      primaryUrl: candidate.url,
      read: false,
      saved: false,
      createdAt: now,
      updatedAt: now,
    });

    await radarRef.update({
      matchCount: FieldValue.increment(1),
      updatedAt: now,
    });

    existingClusterIds.push(evaluated.eventClusterId);
    clusterToDoc.set(evaluated.eventClusterId, {
      docId: alertRef.id,
      keyValue: evaluated.extractedKeyValue,
    });
    newAlertsCount += 1;

    if (
      userProfile?.instantPushEnabled &&
      radar.priorityMode === "instant" &&
      userProfile.fcmToken
    ) {
      try {
        // Data-only high-priority push ensures onMessageReceived always runs for notifications + Home Widget sync
        await admin.messaging().send({
          token: userProfile.fcmToken,
          android: { priority: "high" },
          data: {
            type: "instant_alert",
            alertId: alertRef.id,
            radarId,
            radarTitle: radar.title,
            titleTranslated: evaluated.titleTranslated,
            summaryTranslated: evaluated.summaryTranslated,
            extractedKeyValue: evaluated.extractedKeyValue,
            earlySignal: String(evaluated.earlySignal),
          },
        });
      } catch (fcmErr) {
        console.warn("FCM instant push failed:", fcmErr);
      }
    }
  }

  return newAlertsCount;
}

export const parseRadarIntent = onRequest(
  { secrets: [EXA_API_KEY, GEMINI_API_KEY], region: "us-central1" },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    try {
      await verifyAppCheckRequired(req.headers["x-firebase-appcheck"]);
      const decoded = await verifyBearerToken(req.headers.authorization);
      const uid = decoded.uid;
      const body = req.body as {
        radarId?: string;
        rawPrompt?: string;
        title?: string;
        includeCriteria?: string;
        excludeCriteria?: string;
        category?: RadarDoc["category"];
        targetLanguage?: RadarDoc["targetLanguage"];
        cadenceHours?: 24 | 3 | 1;
        priorityMode?: "instant" | "digest";
        sourceUrl?: string;
        active?: boolean;
      };

      const rawPrompt = (body.rawPrompt || "").trim();
      if (!rawPrompt || rawPrompt.length > 2000) {
        res.status(400).json({ error: "rawPrompt must be 1..2000 characters" });
        return;
      }

      const userSnap = await db.collection("users").doc(uid).get();
      const userProfile = userSnap.exists ? (userSnap.data() as UserProfileDoc) : null;
      const tier: SubscriptionTier = userProfile?.subscriptionTier || "free";
      const radarLimit = userProfile?.radarLimit || tierLimitFor(tier);

      const radarsCol = db.collection("users").doc(uid).collection("radars");
      const isEdit = Boolean(body.radarId && body.radarId.trim().length > 0);

      if (!isEdit) {
        const activeCountSnap = await radarsCol.where("active", "==", true).count().get();
        if (activeCountSnap.data().count >= radarLimit) {
          res.status(403).json({
            error: "RADAR_LIMIT_REACHED",
            limit: radarLimit,
            tier,
          });
          return;
        }
      }

      let cadenceHours: 24 | 3 | 1 = body.cadenceHours || 24;
      if (tier === "free") cadenceHours = 24;
      if (tier === "pro" && cadenceHours === 1) cadenceHours = 3;

      let priorityMode: "instant" | "digest" = body.priorityMode || "digest";
      if (tier === "free") priorityMode = "digest";

      const finalTargetLang = body.targetLanguage || userProfile?.preferredLanguage || "ar";
      const parsed = await parseIntentWithGemini(
        GEMINI_API_KEY.value(),
        rawPrompt,
        body.sourceUrl,
        finalTargetLang
      );

      const finalTitle = (body.title || parsed.title).trim().slice(0, 120);
      const finalInclude = (body.includeCriteria || parsed.includeCriteria).trim().slice(0, 1000);
      const finalExclude = (body.excludeCriteria || parsed.excludeCriteria).trim().slice(0, 1000);
      const finalCategory = body.category || parsed.category;

      const projectId = process.env.GCLOUD_PROJECT || "blexyon";
      const webhookUrl = `https://us-central1-${projectId}.cloudfunctions.net/onExaWebhook`;

      // Register Exa Monitor for broad web radars on 1h or 24h cadence without direct sourceUrl diffing
      const monitorCreated = !body.sourceUrl
        ? await createExaMonitor(EXA_API_KEY.value(), {
            name: finalTitle,
            query: parsed.compiledQuery,
            webhookUrl,
            cadenceHours,
            includeDomains: parsed.includeDomains,
            excludeDomains: parsed.excludeDomains,
            sourceUrl: body.sourceUrl,
          })
        : undefined;

      const now = FieldValue.serverTimestamp();
      const radarRef = isEdit ? radarsCol.doc(body.radarId!.trim()) : radarsCol.doc();

      const sharedFields = {
        title: finalTitle,
        rawPrompt,
        compiledQuery: parsed.compiledQuery,
        compiledQueries: parsed.compiledQueries,
        includeCriteria: finalInclude,
        excludeCriteria: finalExclude,
        category: finalCategory,
        targetLanguage: finalTargetLang,
        cadenceHours,
        priorityMode,
        active: body.active ?? true,
        searchType: parsed.searchType,
        includeDomains: parsed.includeDomains,
        excludeDomains: parsed.excludeDomains,
        ...(parsed.userLocation ? { userLocation: parsed.userLocation } : {}),
        ...(body.sourceUrl ? { sourceUrl: body.sourceUrl } : {}),
        ...(monitorCreated ? { exaMonitorId: monitorCreated.monitorId } : {}),
        ...(monitorCreated?.webhookSecret
          ? { exaWebhookSecret: monitorCreated.webhookSecret }
          : {}),
        updatedAt: now,
      };

      if (isEdit) {
        await radarRef.update(sharedFields);
      } else {
        await radarRef.set({
          userId: uid,
          ...sharedFields,
          matchCount: 0,
          createdAt: now,
        });
      }

      res.status(200).json({
        radarId: radarRef.id,
        title: finalTitle,
        compiledQuery: parsed.compiledQuery,
        includeCriteria: finalInclude,
        excludeCriteria: finalExclude,
        category: finalCategory,
        cadenceHours,
        priorityMode,
        exaMonitorId: monitorCreated?.monitorId || null,
      });
    } catch (err) {
      if (err instanceof Error && err.message === "UNAUTHENTICATED") {
        res.status(401).json({ error: "Unauthorized" });
        return;
      }
      if (
        err instanceof Error &&
        (err.message === "APP_CHECK_INVALID" || err.message === "APP_CHECK_MISSING")
      ) {
        res.status(401).json({ error: err.message });
        return;
      }
      console.error("parseRadarIntent error:", err);
      res.status(500).json({ error: "Internal server error" });
    }
  }
);

export const onExaWebhook = onRequest(
  { secrets: [GEMINI_API_KEY, EXA_WEBHOOK_SECRET], region: "us-central1" },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    try {
      const payload = req.body as {
        monitorId?: string;
        data?: {
          monitorId?: string;
          results?: ExaResultItem[];
        };
        results?: ExaResultItem[];
      };

      const monitorId = payload.monitorId || payload.data?.monitorId;
      const candidates = payload.results || payload.data?.results || [];
      if (!monitorId) {
        res.status(400).json({ error: "Missing monitorId" });
        return;
      }

      const groupSnap = await db
        .collectionGroup("radars")
        .where("exaMonitorId", "==", monitorId)
        .where("active", "==", true)
        .get();

      const radarSecrets = groupSnap.docs
        .map((doc) => (doc.data() as RadarDoc).exaWebhookSecret)
        .filter((s): s is string => Boolean(s));
      const fallbackSecret = EXA_WEBHOOK_SECRET.value();
      const candidateSecrets = fallbackSecret ? [...radarSecrets, fallbackSecret] : radarSecrets;

      const sigHeader = req.headers["exa-signature"] || req.headers["x-exa-signature"];
      const headerStr = Array.isArray(sigHeader) ? sigHeader[0] : sigHeader;
      const rawBody = req.rawBody ?? JSON.stringify(req.body || {});

      if (!verifyExaHmacSignature(rawBody, headerStr, candidateSecrets)) {
        res.status(403).json({ error: "Invalid Exa-Signature" });
        return;
      }

      if (candidates.length === 0) {
        res.status(200).json({ processed: 0 });
        return;
      }

      let createdTotal = 0;
      for (const doc of groupSnap.docs) {
        const userId = doc.ref.parent.parent!.id;
        const userSnap = await db.collection("users").doc(userId).get();
        const userProfile = userSnap.exists ? (userSnap.data() as UserProfileDoc) : null;
        createdTotal += await processRadarCandidates(
          GEMINI_API_KEY.value(),
          userId,
          doc.id,
          doc.data() as RadarDoc,
          userProfile,
          candidates
        );
      }

      res.status(200).json({ processed: createdTotal });
    } catch (err) {
      console.error("onExaWebhook error:", err);
      res.status(500).json({ error: "Webhook processing failed" });
    }
  }
);

export const runScheduledScan = onSchedule(
  {
    schedule: "every 60 minutes",
    secrets: [EXA_API_KEY, GEMINI_API_KEY],
    region: "us-central1",
    timeoutSeconds: 300,
    memory: "512MiB",
  },
  async () => {
    const currentUtcHour = new Date().getUTCHours();
    const activeRadarsSnap = await db
      .collectionGroup("radars")
      .where("active", "==", true)
      .get();

    const userCache = new Map<string, UserProfileDoc | null>();
    const dueRadars: Array<{ userId: string; radarId: string; radar: RadarDoc }> = [];

    for (const radarDoc of activeRadarsSnap.docs) {
      const radar = radarDoc.data() as RadarDoc;
      const userId = radarDoc.ref.parent.parent!.id;
      if (!userCache.has(userId)) {
        const userSnap = await db.collection("users").doc(userId).get();
        userCache.set(userId, userSnap.exists ? (userSnap.data() as UserProfileDoc) : null);
      }
      const userProfile = userCache.get(userId);
      const cadence = radar.cadenceHours || 24;
      const dailyHour = userProfile?.digestHourUtc ?? stableUidHour(userId);

      const shouldRun =
        cadence === 1 ||
        (cadence === 3 && currentUtcHour % 3 === 0) ||
        (cadence === 24 && currentUtcHour === dailyHour);

      if (shouldRun) {
        dueRadars.push({ userId, radarId: radarDoc.id, radar });
      }
    }

    await mapConcurrent(dueRadars, 5, async ({ userId, radarId, radar }) => {
      const userProfile = userCache.get(userId) || null;
      const tier: SubscriptionTier = userProfile?.subscriptionTier || "free";
      const numResults = scanResultBudgetFor(tier);
      const cadence = radar.cadenceHours || 24;

      try {
        let candidates: ExaResultItem[] = [];

        // Direct URL monitoring via /contents(maxAgeHours: 0) with content-hash diff gate
        if (radar.sourceUrl) {
          const directItems = await fetchExaUrlContent(EXA_API_KEY.value(), radar.sourceUrl);
          if (directItems.length > 0) {
            const combinedHash = sha256Hex(
              directItems.map((i) => `${i.url}:${i.text}`).join("|")
            );
            if (radar.lastContentHash === combinedHash) {
              return; // Page unchanged -> $0 Gemini spend
            }
            await db
              .collection("users")
              .doc(userId)
              .collection("radars")
              .doc(radarId)
              .update({ lastContentHash: combinedHash });
            candidates = directItems;
          }
        }

        // Primary Exa search track
        if (candidates.length === 0) {
          candidates = await searchExa({
            exaApiKey: EXA_API_KEY.value(),
            query: radar.compiledQuery || radar.rawPrompt,
            lookbackHours: cadence,
            numResults,
            sourceUrl: radar.sourceUrl,
            includeDomains: radar.includeDomains,
            excludeDomains: radar.excludeDomains,
            category: radar.category,
            userLocation: radar.userLocation,
            searchType: radar.searchType || "auto",
          });

          // Secondary cross-lingual / alternative track for Pro & Max tiers
          if (
            tier !== "free" &&
            radar.compiledQueries &&
            radar.compiledQueries.length > 0
          ) {
            const extra = await searchExa({
              exaApiKey: EXA_API_KEY.value(),
              query: radar.compiledQueries[0],
              lookbackHours: cadence,
              numResults: 4,
              includeDomains: radar.includeDomains,
              excludeDomains: radar.excludeDomains,
              category: radar.category,
              userLocation: radar.userLocation,
              searchType: "auto",
            });
            candidates = [...candidates, ...extra];
          }
        }

        await processRadarCandidates(
          GEMINI_API_KEY.value(),
          userId,
          radarId,
          radar,
          userProfile,
          candidates
        );
      } catch (err) {
        console.error(`Scheduled scan failed for user=${userId} radar=${radarId}:`, err);
      }
    });
  }
);

export const buildDailyDigest = onSchedule(
  {
    schedule: "every 60 minutes",
    secrets: [GEMINI_API_KEY],
    region: "us-central1",
    timeoutSeconds: 300,
  },
  async () => {
    const now = new Date();
    const currentUtcHour = now.getUTCHours();
    const dateKey = now.toISOString().slice(0, 10);
    const yesterday = Timestamp.fromDate(new Date(Date.now() - 24 * 3600 * 1000));

    const usersSnap = await db
      .collection("users")
      .where("digestHourUtc", "==", currentUtcHour)
      .get();

    await mapConcurrent(usersSnap.docs, 5, async (userDoc) => {
      const user = userDoc.data() as UserProfileDoc;
      const alertsSnap = await userDoc.ref
        .collection("alerts")
        .where("createdAt", ">=", yesterday)
        .orderBy("createdAt", "desc")
        .limit(25)
        .get();

      if (alertsSnap.empty) return;

      const lines = alertsSnap.docs.map((doc) => {
        const a = doc.data();
        return `- [${a.radarTitle}] ${a.titleTranslated}: ${a.summaryTranslated} (${a.extractedKeyValue})`;
      });

      try {
        const digest = await synthesizeDailyDigest(
          GEMINI_API_KEY.value(),
          user.preferredLanguage || "en",
          lines.join("\n")
        );

        await userDoc.ref.collection("digests").doc(dateKey).set({
          userId: userDoc.id,
          dateKey,
          headline: digest.headline,
          summaryBody: digest.summaryBody,
          highlightsCount: alertsSnap.size,
          createdAt: FieldValue.serverTimestamp(),
        });

        if (user.fcmToken) {
          await admin.messaging().send({
            token: user.fcmToken,
            android: { priority: "high" },
            data: {
              type: "daily_digest",
              dateKey,
              digestHeadline: digest.headline,
              digestBody: digest.summaryBody.slice(0, 180),
              highlightsCount: String(alertsSnap.size),
            },
          });
        }
      } catch (err) {
        console.error(`Daily digest failed for user=${userDoc.id}:`, err);
      }
    });
  }
);

async function fetchPlaySubscriptionV2(
  packageName: string,
  purchaseToken: string
): Promise<{
  subscriptionState?: string;
  externalAccountIdentifiers?: { obfuscatedExternalAccountId?: string };
  lineItems?: Array<{ productId?: string; expiryTime?: string }>;
}> {
  const auth = new GoogleAuth({
    scopes: ["https://www.googleapis.com/auth/androidpublisher"],
  });
  const client = await auth.getClient();
  const accessTokenRes = await client.getAccessToken();
  const accessToken = accessTokenRes.token;
  if (!accessToken) {
    throw new Error("PLAY_AUTH_UNAVAILABLE");
  }

  const verifyUrl = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodeURIComponent(
    packageName
  )}/purchases/subscriptionsv2/tokens/${encodeURIComponent(purchaseToken)}`;

  const playRes = await fetch(verifyUrl, {
    headers: { Authorization: `Bearer ${accessToken}` },
  });
  if (!playRes.ok) {
    const text = await playRes.text();
    throw new Error(`PLAY_API_${playRes.status}:${text}`);
  }
  return (await playRes.json()) as {
    subscriptionState?: string;
    externalAccountIdentifiers?: { obfuscatedExternalAccountId?: string };
    lineItems?: Array<{ productId?: string; expiryTime?: string }>;
  };
}

export const verifyPlayPurchase = onRequest(
  { region: "us-central1" },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    try {
      await verifyAppCheckRequired(req.headers["x-firebase-appcheck"]);
      const decoded = await verifyBearerToken(req.headers.authorization);
      const uid = decoded.uid;
      const { purchaseToken, productId, packageName } = req.body as {
        purchaseToken?: string;
        productId?: string;
        packageName?: string;
      };

      if (!purchaseToken || !productId || !packageName) {
        res.status(400).json({ error: "Missing purchaseToken, productId, or packageName" });
        return;
      }
      if (packageName !== EXPECTED_ANDROID_PACKAGE) {
        res.status(403).json({ error: "Invalid packageName" });
        return;
      }

      const mappedTier = PLAY_SKU_TO_TIER[productId];
      if (!mappedTier) {
        res.status(400).json({ error: "Unknown subscription SKU" });
        return;
      }

      const subData = await fetchPlaySubscriptionV2(packageName, purchaseToken);
      const obfuscatedAccountId = subData.externalAccountIdentifiers?.obfuscatedExternalAccountId;
      if (obfuscatedAccountId && obfuscatedAccountId !== uid) {
        res.status(403).json({ error: "Purchase account mismatch" });
        return;
      }

      const isActive =
        subData.subscriptionState === "SUBSCRIPTION_STATE_ACTIVE" ||
        subData.subscriptionState === "SUBSCRIPTION_STATE_IN_GRACE_PERIOD";

      if (!isActive) {
        res.status(402).json({
          error: "Subscription is not active",
          state: subData.subscriptionState,
        });
        return;
      }

      const tokenHash = sha256Hex(purchaseToken);
      const newLimit = tierLimitFor(mappedTier);
      const now = FieldValue.serverTimestamp();

      await db.collection("users").doc(uid).update({
        subscriptionTier: mappedTier,
        radarLimit: newLimit,
        playProductId: productId,
        playPurchaseTokenHash: tokenHash,
        updatedAt: now,
      });

      await db.collection("playPurchases").doc(tokenHash).set({
        userId: uid,
        productId,
        subscriptionTier: mappedTier,
        subscriptionState: subData.subscriptionState,
        updatedAt: now,
      });

      res.status(200).json({
        subscriptionTier: mappedTier,
        radarLimit: newLimit,
      });
    } catch (err) {
      if (err instanceof Error && err.message === "UNAUTHENTICATED") {
        res.status(401).json({ error: "Unauthorized" });
        return;
      }
      if (
        err instanceof Error &&
        (err.message === "APP_CHECK_INVALID" || err.message === "APP_CHECK_MISSING")
      ) {
        res.status(401).json({ error: err.message });
        return;
      }
      if (err instanceof Error && err.message.startsWith("PLAY_API_")) {
        res.status(402).json({ error: "Play purchase verification failed" });
        return;
      }
      console.error("verifyPlayPurchase error:", err);
      res.status(500).json({ error: "Internal server error" });
    }
  }
);

export const onPlayRtdnWebhook = onRequest(
  { region: "us-central1" },
  async (req, res) => {
    if (req.method !== "POST") {
      res.status(405).json({ error: "Method not allowed" });
      return;
    }

    try {
      const pubSubData = (req.body as { message?: { data?: string } })?.message?.data;
      if (!pubSubData) {
        res.status(400).json({ error: "Invalid Pub/Sub payload" });
        return;
      }
      const decodedJson = JSON.parse(
        Buffer.from(pubSubData, "base64").toString("utf8")
      ) as {
        packageName?: string;
        subscriptionNotification?: {
          purchaseToken?: string;
          subscriptionId?: string;
        };
      };

      const notif = decodedJson.subscriptionNotification;
      if (decodedJson.packageName !== EXPECTED_ANDROID_PACKAGE || !notif?.purchaseToken) {
        res.status(200).json({ ignored: true });
        return;
      }

      const tokenHash = sha256Hex(notif.purchaseToken);
      const purchaseDoc = await db.collection("playPurchases").doc(tokenHash).get();
      if (!purchaseDoc.exists) {
        res.status(200).json({ ignored: "unknown_token" });
        return;
      }

      const { userId, productId } = purchaseDoc.data() as {
        userId: string;
        productId: string;
      };
      const subData = await fetchPlaySubscriptionV2(
        EXPECTED_ANDROID_PACKAGE,
        notif.purchaseToken
      );

      const isActive =
        subData.subscriptionState === "SUBSCRIPTION_STATE_ACTIVE" ||
        subData.subscriptionState === "SUBSCRIPTION_STATE_IN_GRACE_PERIOD";

      const targetTier: SubscriptionTier = isActive
        ? PLAY_SKU_TO_TIER[productId] || "pro"
        : "free";
      const targetLimit = tierLimitFor(targetTier);
      const now = FieldValue.serverTimestamp();

      await db.collection("users").doc(userId).update({
        subscriptionTier: targetTier,
        radarLimit: targetLimit,
        updatedAt: now,
      });

      await purchaseDoc.ref.update({
        subscriptionState: subData.subscriptionState || "UNKNOWN",
        subscriptionTier: targetTier,
        updatedAt: now,
      });

      res.status(200).json({ userId, targetTier });
    } catch (err) {
      console.error("onPlayRtdnWebhook error:", err);
      res.status(500).json({ error: "RTDN processing failed" });
    }
  }
);
