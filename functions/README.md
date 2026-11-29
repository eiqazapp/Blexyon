# Blexyon Cloud Functions (`/functions`)

Server-side backend for **Blexyon** running on Firebase Functions v2 (Node.js 20 + TypeScript).
All AI and web-monitoring secrets (`EXA_API_KEY`, `GEMINI_API_KEY`, optional `EXA_WEBHOOK_SECRET`) are stored exclusively in **Firebase Secret Manager** and are never embedded in the Android client.

## Functions Included

- **`parseRadarIntent`** (`HTTPS` + Firebase Auth ID Token): Parses a natural-language goal or shared URL via Gemini (`gemini-2.5-flash`), enforces user `subscriptionTier` / `radarLimit` quotas, registers an Exa Monitor when available, and writes the radar to Firestore.
- **`onExaWebhook`** (`HTTPS` Webhook): Receives Exa Monitor events, verifies signature/secret, evaluates matches via Gemini JSON Schema (`responseSchema`), clusters duplicate events (`eventClusterId`), translates summaries into the user's target language, saves `/users/{userId}/alerts/{alertId}`, and sends FCM instant alerts.
- **`runScheduledScan`** (`Cloud Scheduler`, hourly): Scans active radars whose `cadenceHours` (`24`, `3`, `1`) match the current hour via Exa AI `/search`, filters noise via Gemini JSON Schema, clusters events, writes alerts, and dispatches FCM notifications.
- **`buildDailyDigest`** (`Cloud Scheduler`, hourly): Compiles 24-hour intelligence briefings for users whose `digestHourUtc` matches the current UTC hour, writes `/users/{userId}/digests/{dateKey}`, and sends daily digest push notifications.
- **`verifyPlayPurchase`** (`HTTPS` + Firebase Auth ID Token): Verifies Google Play subscription purchase tokens server-side using the Google Play Android Publisher API and updates `subscriptionTier` and `radarLimit` via Admin SDK.

## Deployment

```bash
cd functions
npm install
npm run build

# Configure secrets in Firebase Secret Manager (never commit keys)
firebase functions:secrets:set EXA_API_KEY --project blexyon
firebase functions:secrets:set GEMINI_API_KEY --project blexyon
firebase functions:secrets:set EXA_WEBHOOK_SECRET --project blexyon

# Deploy functions to project blexyon
firebase deploy --only functions --project blexyon
```
