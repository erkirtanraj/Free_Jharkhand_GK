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
   - All 5 formats integrated via `com.google.android.gms:play-services-ads` + `user-messaging-platform` (UMP):
     - Adaptive Banner Ads (`AdaptiveBannerAdSlot`)
     - Interstitial Ads (transition after quiz submission only, frequency-capped)
     - Rewarded Ads (optional user-initiated blueprint unlock outside tests)
     - Native Ads (`NativeAdCardSlot`, clearly labeled `Sponsored • Ad`)
     - App Open Ads (cooldown protected, never on active test)
   - **Strict Test Guard**: `AdFrequencyManager.isActiveTestRunning` ensures zero ads ever appear during active quizzes or mock tests.
   - **Offline Safe**: All SDK calls gracefully collapse/skip without crashing when offline.

---

## Switching from Test Ads to Production Ads (Play Store Release)

1. Open `app/src/main/res/values/strings.xml` and replace `admob_app_id` with your live AdMob App ID (`ca-app-pub-XXXXXXXXXXXXXXXX~YYYYYYYYYY`).
2. Open `app/src/main/java/com/example/ads/AdConfig.kt` and replace the 5 `PROD_*_ID` constants with your AdMob Console Ad Unit IDs (`BuildConfig.DEBUG` automatically continues using Google's official test IDs in debug builds).
3. Configure UMP GDPR / privacy messaging in your AdMob Console under **Privacy & messaging**.
4. Build a signed release APK/AAB:
   ```bash
   gradle :app:bundleRelease
   gradle :app:assembleRelease
   ```
5. Run local JVM & Robolectric test suite:
   ```bash
   gradle :app:testDebugUnitTest
   ```
