# Phase 2: Future Backend Migration Guide

This project is strictly offline in **Phase 1** (zero Firebase, zero REST APIs, zero authentication). Every data dependency is isolated behind Kotlin interfaces in `com.example.data.repository` so **Phase 2** backend integration requires **zero UI rewrites**.

---

## Modular Repository Contracts

Located in `app/src/main/java/com/example/data/repository/Repositories.kt`:

| Interface | Phase 1 (Current Offline) | Phase 2 (Cloud / Hybrid) |
|---|---|---|
| `QuestionRepository` | `LocalJsonQuestionRepository` (`assets/questions/*.json`) | `SyncedQuestionRepository` (Local JSON/Room cache + REST/Firestore delta sync) |
| `StudyRepository` | `LocalJsonStudyRepository` (`assets/study_notes.json`) | `RemoteStudyRepository` (CMS/CDN study notes & downloadable PDF packs) |
| `UserProgressRepository` | `SharedPrefsUserProgressRepository` (`SharedPreferences`) | `HybridUserProgressRepository` (Local-first + optional account cloud backup & leaderboards) |

---

## Step-by-Step Phase 2 Migration Plan

1. **Add Remote Data Sources**
   - Re-enable Retrofit/OkHttp or Firebase SDKs in `app/build.gradle.kts` (pre-commented entries are already prepared in the file).
   - Keep the exact Moshi models (`Question`, `StudyNote`, `QuizAttempt`) so backend JSON payloads deserialize seamlessly without changing domain models.

2. **Implement Versioned Content Sync**
   - Expose an endpoint such as `GET /api/v1/manifest.json` returning `contentVersion` and updated subject JSON URLs.
   - Cache downloaded JSON files into `context.filesDir/synced_questions/` and fall back to bundled `assets/questions/` whenever offline.

3. **Swap Bindings in `AppContainer`**
   - Open `app/src/main/java/com/example/JharkhandGkApplication.kt`.
   - Replace the 3 repository instantiations inside `AppContainer` with your Phase 2 hybrid implementations.
   - `AppViewModel`, `QuizEngine`, and all 14 Compose screens continue working untouched.

4. **Optional User Accounts & Leaderboards**
   - Keep guest offline mode functional as the default; offer optional Sign-In in Settings to sync `UserProgressSnapshot` (bookmarks, quiz history, streaks) across devices.
