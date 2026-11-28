# Testing Report — Spreadsheet & Excel Question Bank Sync System

## Summary

| Verification Suite | Command / Method | Result |
|---|---|---|
| Excel Workbook Generation & v1 Export | `python3 tools/excel_sync/create_sample_workbook.py && python3 tools/excel_sync/publish_questions.py --version 1` | **PASS** (2,399 ACTIVE questions exported: 2,360 from `Jharkhand_GK_Offline.csv` + 18 History PYQ + 10 Daily Question + 11 Exam Type; DRAFT & INACTIVE rows filtered out) |
| Python Validation & Conversion Tests | `python3 -m unittest discover -s tools/excel_sync -p "test_*.py" -v` | **PASS** (2/2 tests passed) |
| Android Debug Build | `compile_applet` (`assembleDebug`) | **PASS** (clean build, 0 errors; KSP2 `AWT-EventQueue-0` NPE resolved) |
| Android JVM & Robolectric Test Suite | `gradle :app:testDebugUnitTest` | **PASS** (100% pass across `SpreadsheetCsvParserTest`, `QuestionSyncRobolectricTest`, `ExampleRobolectricTest`, `JharkhandGkEngineTest`, and `ExampleUnitTest`) |

---

## Detailed Test Coverage

### 1. User CSV Spreadsheet Integration & Parser (`SpreadsheetCsvParserTest.kt`)
- **Bundled `Jharkhand_GK_Offline.csv` Verification**:
  - Parsed all **2,360 ACTIVE bilingual questions** (`JGK-001`–`JGK-2360`) with 100% unique `Question_ID`s, 4 Hindi and 4 English options, valid answer indices (`0..3`), and non-blank explanations.
  - Verified subject normalization and automatic subject inference for `JGK-001` (`geography`), `JGK-002` (`history`), `JGK-003` (`culture`), and `JGK-2360` (`polity`), plus clean formatting for `JGK-1845`, `JGK-2094`, and `JGK-2271`.
- **Moshi Reflection Adapter Verification (Post-KSP Fix)**:
  - Verified `Moshi` with `KotlinJsonAdapterFactory` deserializes `version.json` (`total_active_questions = 2399`) and all four JSON sheets (`2360 / 18 / 10 / 11`) cleanly without KSP codegen.
- **Row Filtering & URL Validation**:
  - Confirmed `INACTIVE` and `DRAFT` rows are filtered out and duplicate `Question_ID`s are deduplicated.
  - Confirmed `UrlSecurityValidator` detects Google Sheets CSV / `.csv` URLs and blocks insecure `http://`, localhost, and private-network addresses.

### 2. Excel Workbook Schema & Pipeline Validation (`tools/excel_sync/test_excel_pipeline.py`)
- **Workbook Creation & Export**:
  - Verified all 4 worksheets (`Jharkhand GK`, `History PYQ`, `Daily Question`, `Exam Type`) conform to exact column layouts.
  - Verified exported active counts:
    - `Jharkhand GK`: **2,360** ACTIVE questions (synced from `Jharkhand_GK_Offline.csv`)
    - `History PYQ`: **18** ACTIVE questions (with `Exam_Name` and `Exam_Year`)
    - `Daily Question`: **10** ACTIVE questions (with `YYYY-MM-DD` dates)
    - `Exam Type`: **11** ACTIVE questions (covering all 11 supported competitive exam types)
    - **Total ACTIVE**: **2,399** questions
  - Verified `DRAFT` and `INACTIVE` rows are excluded from exported JSON files.
- **Data Integrity Guardrails**:
  - Confirmed duplicate `Question_ID`s, missing Hindi/English options, and invalid `Correct_Answer` values outside `A`–`D` are rejected before export.

### 3. Android Offline Loading, Live Sync & Security Tests (`QuestionSyncRobolectricTest.kt`)
- **Bundled Spreadsheet + 4-Sheet Bank Loading**:
  - Verified `LocalJsonQuestionRepository` loads all **2,399 ACTIVE questions** (`2,360` CSV + `18` History PYQ + `10` Daily + `11` Exam Type) with zero `DRAFT`/`INACTIVE` leakage and all 11 competitive exam types populated.
- **Live Google Sheets CSV URL Sync**:
  - Simulated syncing a live Google Sheets CSV export URL (`https://docs.google.com/spreadsheets/d/.../export?format=csv`), verifying `INACTIVE` filtering, atomic offline caching, and instant reload via `LocalJsonQuestionRepository`.
- **Versioned Remote JSON Sync (v1 → v2) & Offline Persistence**:
  - Verified remote `version.json` v2 updates add new questions, update existing IDs, deduplicate duplicates, drop `INACTIVE` questions, skip re-downloading when already up to date, and persist offline.
- **Sync Input & Endpoint Validation**:
  - Verified `UrlSecurityValidator` enforces public `https://` endpoints and safe `.json` filenames.

### 4. Core App Regression Tests (`ExampleRobolectricTest.kt` & `JharkhandGkEngineTest.kt`)
- Verified quiz scoring, negative marking, 100-question mock test generation, study notes loading, ad frequency/cooldown guards, and local SharedPreferences persistence (bookmarks, streak, language, dark theme) continue passing without regression.
