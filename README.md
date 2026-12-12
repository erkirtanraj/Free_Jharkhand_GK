# Jharkhand GK – झारखंड सामान्य ज्ञान (Offline AdMob Android App)

A completely offline, bilingual (Hindi Devanagari + English) Jharkhand General Knowledge preparation app engineered for **JPSC Prelims**, **JSSC CGL**, **JTET**, **Jharkhand Police**, and State competitive exams.

Built natively in **Kotlin + Jetpack Compose + Material Design 3** with local JSON content, SharedPreferences progress persistence, built-in offline PDF generation/viewing, and policy-compliant **Google Mobile Ads (AdMob) + UMP Consent SDK** integration.

---

## Core Features

1. **Offline-first Question Bank (2,399 Active Bilingual MCQs)**
   - Primary bank: `app/src/main/assets/question_bank/`
   - 2,360 Jharkhand GK questions from `Jharkhand_GK_Offline.csv`, plus 18 History PYQs, 10 Daily Questions, and 11 Exam Type questions from the four JSON sheets.
   - Legacy subject-wise JSON files remain under `app/src/main/assets/questions/` as a fallback.
   - Every question contains Hindi & English text, 4 bilingual options, detailed explanations in both languages, subject, topic, difficulty, and exam category.

2. **Timed Quiz & Mock Test Engine**
   - 10-question Daily GK Quiz (deterministic daily seed)
   - 20-question Practice Speed Test
   - 50-question JSSC CGL Mock Test (45 min)
   - 100-question JPSC Full Mock Test (90 min, 100 unique questions)
   - Live countdown timer, configurable negative marking (`+2` / `-0.5`), Question Palette bottom sheet, Mark for Review, Score Gauge report, and filterable Answer Review.

3. **Offline Study Notes & Built-in Local PDF Reader**
   - Topic-wise bilingual study notes (`app/src/main/assets/study_notes.json`) covering State Glance, Tribal Revolts, Rivers & Waterfalls, CNT/SPT Acts, Minerals & Industries, Art & Culture, and Districts & Welfare Schemes.
   - Native Android `PdfDocument` + `PdfRenderer` engine generates and renders crisp A4 offline PDF study guides directly inside the app with zoom controls.

4. **Local Progress Without Login**
   - Bookmarks, Practice correct/wrong tracking, Quiz History (tap any past attempt to inspect full Answer Review), Daily Study Streak, Language selector (`Bilingual / हिन्दी / English`), and Light/Dark/System theme persisted via `SharedPreferences`.

5. **Google Mobile Ads (AdMob) Integration & Policy Compliance**
   - All 6 formats integrated via `com.google.android.gms:play-services-ads` + `user-messaging-platform` (UMP):
     - Adaptive Banner Ads (`AdaptiveBannerAdSlot`)
     - Interstitial Ads (natural transition after quiz completion, frequency-capped)
     - Rewarded Ads (optional, user-initiated revision blueprint unlock)
     - Rewarded Interstitial Ads (optional reward flow, never forced on navigation)
     - Native Advanced Ads (`NativeAdCardSlot`, clearly labeled `Sponsored • Ad`)
     - App Open Ads (foreground return only, cooldown protected)
   - **Consent Guard**: Ad requests and cached ad display remain disabled unless UMP permits requests; privacy choices are re-read after the privacy form.
   - **Strict Test Guard**: Ads are suppressed during active quizzes and mock tests; exam starts and navigation are never blocked by forced ads.
   - **Offline Safe**: Ad loading failures and offline operation never block access to study content.

---

## AdMob configuration

The Jharkhand GK production AdMob App ID is already configured in both the Android manifest resource and `AdConfig`:

`ca-app-pub-1497999769346566~3795284391`

Production ad units (used only by release builds):

| Format | Production ad unit ID | Placement |
|---|---|---|
| App open | `ca-app-pub-1497999769346566/3766977192` | When returning to the foreground, never on cold launch; four-hour cooldown and freshness checks |
| Adaptive banner | `ca-app-pub-1497999769346566/3500605072` | Reserved banner slot in content screens, separated from navigation and quiz controls |
| Interstitial | `ca-app-pub-1497999769346566/3309033383` | Natural transition after quiz completion only; frequency capped |
| Native advanced | `ca-app-pub-1497999769346566/4866812586` | Clearly labeled Sponsored card, separate from question content |
| Rewarded | `ca-app-pub-1497999769346566/3251971878` | Optional user-initiated revision blueprint unlock |
| Rewarded interstitial | `ca-app-pub-1497999769346566/1310710956` | Used only in the explicit optional reward flow; user can continue without an ad |

### SDK and consent

- Google Mobile Ads Android SDK (legacy) `25.5.0` is declared in `gradle/libs.versions.toml`.
- Google UMP SDK `4.0.0` is used for consent collection and the privacy-options form.
- The app fails closed: ad requests stay disabled until UMP confirms that requests are permitted.
- When a user changes privacy choices in Settings, the app re-reads UMP consent before showing cached ads.
- Debug builds use Google's official test ad unit IDs; production IDs are selected only for release builds.
- Ads are suppressed during active quizzes and mock tests. Navigation and exam starts are never blocked or interrupted by forced ads.
- Banner slots reserve layout space while loading to prevent content shifts; banner/native refresh and retry intervals are at least 60 seconds.
- Ad loading failures and offline operation do not block access to study content.

### Build and validation

Run from the repository root:

```bash
./gradlew :app:testDebugUnitTest
./gradlew :app:assembleDebug
./gradlew :app:bundleRelease
```

Before publishing, verify the live app in AdMob test mode / Ad Inspector, complete the UMP Privacy & messaging configuration for the regions where consent is required, confirm app-ads.txt and Play Console declarations where applicable, and review the current [AdMob policies](https://support.google.com/admob/answer/6128543). Do not click live ads during testing.
