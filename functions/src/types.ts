export type SupportedLanguage = "ar" | "en" | "fr" | "es" | "pt" | "de" | "it";
export type SubscriptionTier = "free" | "pro" | "max";
export type RadarCategory = "deals" | "jobs" | "tech" | "finance" | "sports" | "competitors" | "custom";
export type ExaSearchType = "auto" | "keyword" | "deep-lite";

export interface UserProfileDoc {
  userId: string;
  displayName: string;
  preferredLanguage: SupportedLanguage;
  themeMode: "dark" | "light" | "system";
  digestHourUtc: number;
  instantPushEnabled: boolean;
  fcmToken?: string;
  subscriptionTier: SubscriptionTier;
  radarLimit: number;
  playProductId?: string;
  playPurchaseTokenHash?: string;
}

export interface RadarDoc {
  userId: string;
  title: string;
  rawPrompt: string;
  compiledQuery: string;
  compiledQueries?: string[];
  includeCriteria: string;
  excludeCriteria: string;
  category: RadarCategory;
  targetLanguage: SupportedLanguage;
  cadenceHours: 24 | 3 | 1;
  priorityMode: "instant" | "digest";
  active: boolean;
  sourceUrl?: string;
  includeDomains?: string[];
  excludeDomains?: string[];
  searchType?: ExaSearchType;
  userLocation?: string;
  exaMonitorId?: string;
  exaWebhookSecret?: string;
  lastContentHash?: string;
  matchCount: number;
}

export interface ParsedRadarIntent {
  title: string;
  compiledQuery: string;
  compiledQueries: string[];
  includeCriteria: string;
  excludeCriteria: string;
  category: RadarCategory;
  searchType: ExaSearchType;
  includeDomains: string[];
  excludeDomains: string[];
  userLocation?: string;
}

export interface ExaResultItem {
  url: string;
  title: string;
  text: string;
  publishedDate?: string;
}

export interface EvaluatedSignal {
  matchesIntent: boolean;
  matchScore: number;
  earlySignal: boolean;
  eventClusterId: string;
  titleTranslated: string;
  summaryTranslated: string;
  whyItMatched: string;
  extractedKeyValue: string;
}
