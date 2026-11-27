# Excel Question Bank Admin Guide — Jharkhand GK Android App

Manage all questions for **Jharkhand GK – झारखंड सामान्य ज्ञान** from a single Excel workbook (`Jharkhand_GK_Question_Bank.xlsx`) with zero backend server costs and automatic offline-first synchronization to the Android app.

---

## 1. Workbook Structure (`Jharkhand_GK_Question_Bank.xlsx`)

The master workbook sits in the project root and contains **four worksheets**:

| Sheet Name | Exported JSON | Purpose |
|---|---|---|
| `Jharkhand GK` | `jharkhand_gk.json` | General Jharkhand GK (History, Geography, Polity, Economy, Culture, Districts, Current Affairs, PYQ) |
| `History PYQ` | `history_pyq.json` | Previous-Year History & competitive exam questions with `Exam_Name` & `Exam_Year` |
| `Daily Question` | `daily_question.json` | Date-wise daily practice questions (`Question_Date` in `YYYY-MM-DD`) |
| `Exam Type` | `exam_type.json` | Exam-categorized MCQs across 11 supported competitive exams |

### Supported `Exam_Type` Values (Sheet 4)
`JPSC`, `JSSC CGL`, `JSSC Inter Level`, `JTET`, `JHTET`, `Jharkhand Police`, `Excise Constable`, `Panchayat Secretary`, `Railway`, `SSC`, `Other Competitive Exams`

### Supported `Status` Values (All Sheets)
- **`ACTIVE`** — Exported and displayed in the Android app.
- **`DRAFT`** — Validated, kept in Excel for work-in-progress, excluded from app JSON.
- **`INACTIVE`** — Soft-deleted; excluded from app JSON so removed questions disappear on the next sync while preserving audit history in Excel.

---

## 2. Managing Questions in Excel

1. **Add New Questions**: Append rows to the appropriate worksheet using a **unique `Question_ID`** (e.g., `jh_gk_201`, `hpyq_025`, `dq_2026_12_01_01`, `exam_jpsc_015`). Fill in both Hindi (UTF-8 Devanagari) and English text, all 4 options (`Option_A`–`Option_D`), `Correct_Answer` (`A`, `B`, `C`, or `D`), explanations, and set `Status = ACTIVE`.
2. **Edit Existing Questions**: Update the question text, options, answer, or explanation **while keeping the same `Question_ID`** so user bookmarks and mastery progress remain intact.
3. **Delete Questions Safely**: Change `Status` from `ACTIVE` to `INACTIVE` (do not reuse the `Question_ID`).
4. **Bulk Import**: Paste unlimited rows into any worksheet — the validation pipeline checks every row automatically before publishing.

---

## 3. Validating & Publishing Updates (1 Command)

No third-party Python packages are required — the converter runs on standard Python 3.

### Step A: Validate & Export JSONs (Local + Firebase Hosting Folder)
```bash
python3 tools/excel_sync/publish_questions.py
```
This automatically:
- Validates all 4 worksheets (unique `Question_ID` across all sheets, all 4 Hindi & English options present, valid `Correct_Answer` `A/B/C/D`, valid `Status`, valid `YYYY-MM-DD` dates, valid `Exam_Type`).
- Exports clean UTF-8 JSON files (`jharkhand_gk.json`, `history_pyq.json`, `daily_question.json`, `exam_type.json`) and increments `version.json` with SHA-256 checksums and active question counts.
- Updates both:
  - `firebase_hosting/public/question_bank/` (for remote over-the-air sync)
  - `app/src/main/assets/question_bank/` (bundled offline fallback for new app builds)

To set an explicit version number:
```bash
python3 tools/excel_sync/publish_questions.py --version 2
```

### Step B: Deploy to Firebase Hosting (Free Static JSON CDN)
1. One-time setup in `firebase_hosting/.firebaserc`: replace `"YOUR_FIREBASE_PROJECT_ID"` with your Firebase project ID.
2. Log in once with Firebase CLI:
   ```bash
   firebase login
   ```
3. Publish & deploy in a single command:
   ```bash
   python3 tools/excel_sync/publish_questions.py --deploy
   ```
   (Or run `firebase deploy --only hosting` inside `firebase_hosting/`.)

Your live sync URL will be:
```text
https://<your-firebase-project-id>.web.app/question_bank
```
`firebase_hosting/firebase.json` is preconfigured with `Cache-Control: no-cache` on `version.json` and UTF-8 headers on all `.json` files.

---

## 4. Connecting the Android App to Your Live Spreadsheet or Hosting URL

The Android app now fetches questions directly from your **CSV spreadsheet** (`Jharkhand_GK_Offline.csv`, 333 active questions bundled offline) and also supports two live update methods in **Settings → Excel Question Bank Sync**:

### Option A: Sync Directly from a Google Sheets / HTTPS CSV URL (Fastest — Zero Build Needed)
1. In Google Sheets, click **File → Share → Publish to web** → choose your worksheet and select **Comma-separated values (.csv)** (or use `https://docs.google.com/spreadsheets/d/<SHEET_ID>/export?format=csv`).
2. Open **Jharkhand GK** → **Settings** → **Excel Question Bank Sync**.
3. Paste the `https://` CSV URL, tap **Save URL**, and tap **Sync Now**.
4. The app validates all rows (unique ID, 4 Hindi & English options, valid `A`–`D` answer, `Status = ACTIVE`), saves them atomically offline, and updates all quiz/practice screens immediately.

### Option B: Import a Local `.csv` Spreadsheet on Device
1. Transfer or download your updated `.csv` spreadsheet on your Android device.
2. Open **Settings** → **Excel Question Bank Sync** → tap **Import Local Spreadsheet (.csv)**.
3. Pick your `.csv` file via Android's document picker — questions load instantly and stay cached offline.

### Option C: Sync 4-Sheet JSON Bundle via Firebase Hosting
1. Paste your Firebase Hosting Base URL (`https://your-project.web.app/question_bank`).
2. Tap **Save URL**, then **Sync Now**.
3. Going forward, the app automatically checks `version.json` on launch whenever internet is available, downloads updated JSONs only when `version` increases, deduplicates strictly by `Question_ID`, and works 100% offline.

*(Optional: To hardcode your production Google Sheets CSV or Firebase Hosting URL into future APK releases, set `DEFAULT_HOSTING_URL` in `QuestionSyncManager.kt`.)*
