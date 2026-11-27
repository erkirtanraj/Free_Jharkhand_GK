#!/usr/bin/env python3
"""
Validates Jharkhand_GK_Question_Bank.xlsx and converts all four worksheets into
UTF-8 JSON files + version.json ready for Firebase Hosting / Storage and Android offline sync.

Usage:
    python3 tools/excel_sync/excel_to_json.py \
        --excel Jharkhand_GK_Question_Bank.xlsx \
        --out firebase_hosting/public/question_bank \
        --bump-version
"""

from __future__ import annotations

import argparse
import datetime as dt
import hashlib
import json
import re
import sys
from dataclasses import dataclass, field
from pathlib import Path
from typing import Dict, List, Optional, Sequence, Set, Tuple

from xlsx_utils import read_xlsx_sheets

VALID_STATUSES = {"ACTIVE", "INACTIVE", "DRAFT"}
VALID_ANSWERS = {"A": 0, "B": 1, "C": 2, "D": 3}
VALID_DIFFICULTIES = {"EASY", "MEDIUM", "HARD"}
DATE_RE = re.compile(r"^\d{4}-\d{2}-\d{2}$")

SUPPORTED_EXAM_TYPES = {
    "JPSC",
    "JSSC CGL",
    "JSSC Inter Level",
    "JTET",
    "JHTET",
    "Jharkhand Police",
    "Excise Constable",
    "Panchayat Secretary",
    "Railway",
    "SSC",
    "Other Competitive Exams",
}

SUBJECT_NORMALIZATION = {
    "history": "history",
    "jharkhand history": "history",
    "geography": "geography",
    "jharkhand geography": "geography",
    "polity": "polity",
    "jharkhand polity": "polity",
    "economy": "economy",
    "jharkhand economy": "economy",
    "culture": "culture",
    "jharkhand culture": "culture",
    "districts": "districts",
    "district gk": "districts",
    "jharkhand district gk": "districts",
    "current_affairs": "current_affairs",
    "current affairs": "current_affairs",
    "pyq": "pyq",
    "previous year questions": "pyq",
}

REQUIRED_COLUMNS: Dict[str, List[str]] = {
    "Jharkhand GK": [
        "Question_ID",
        "Question_Hindi",
        "Question_English",
        "Option_A_Hindi",
        "Option_B_Hindi",
        "Option_C_Hindi",
        "Option_D_Hindi",
        "Option_A_English",
        "Option_B_English",
        "Option_C_English",
        "Option_D_English",
        "Correct_Answer",
        "Explanation_Hindi",
        "Explanation_English",
        "Subject",
        "Difficulty",
        "Status",
    ],
    "History PYQ": [
        "Question_ID",
        "Question_Hindi",
        "Question_English",
        "Option_A_Hindi",
        "Option_B_Hindi",
        "Option_C_Hindi",
        "Option_D_Hindi",
        "Option_A_English",
        "Option_B_English",
        "Option_C_English",
        "Option_D_English",
        "Correct_Answer",
        "Explanation_Hindi",
        "Explanation_English",
        "Exam_Name",
        "Exam_Year",
        "Subject",
        "Status",
    ],
    "Daily Question": [
        "Question_ID",
        "Question_Date",
        "Question_Hindi",
        "Question_English",
        "Option_A_Hindi",
        "Option_B_Hindi",
        "Option_C_Hindi",
        "Option_D_Hindi",
        "Option_A_English",
        "Option_B_English",
        "Option_C_English",
        "Option_D_English",
        "Correct_Answer",
        "Explanation_Hindi",
        "Explanation_English",
        "Subject",
        "Status",
    ],
    "Exam Type": [
        "Question_ID",
        "Exam_Type",
        "Exam_Name",
        "Exam_Year",
        "Subject",
        "Question_Hindi",
        "Question_English",
        "Option_A_Hindi",
        "Option_B_Hindi",
        "Option_C_Hindi",
        "Option_D_Hindi",
        "Option_A_English",
        "Option_B_English",
        "Option_C_English",
        "Option_D_English",
        "Correct_Answer",
        "Explanation_Hindi",
        "Explanation_English",
        "Difficulty",
        "Status",
    ],
}

SHEET_TO_SECTION_AND_FILE: Dict[str, Tuple[str, str]] = {
    "Jharkhand GK": ("jharkhand_gk", "jharkhand_gk.json"),
    "History PYQ": ("history_pyq", "history_pyq.json"),
    "Daily Question": ("daily_question", "daily_question.json"),
    "Exam Type": ("exam_type", "exam_type.json"),
}


@dataclass
class ValidationErrorItem:
    sheet: str
    row: int
    column: str
    message: str

    def format(self) -> str:
        return f"[{self.sheet} | Row {self.row} | {self.column}] {self.message}"


@dataclass
class ConversionResult:
    exported_by_file: Dict[str, List[Dict]] = field(default_factory=dict)
    errors: List[ValidationErrorItem] = field(default_factory=list)
    total_rows_scanned: int = 0
    active_count: int = 0
    inactive_count: int = 0
    draft_count: int = 0


def normalize_subject(raw: str, default_subject: str = "history") -> str:
    cleaned = raw.strip().lower()
    return SUBJECT_NORMALIZATION.get(cleaned, default_subject)


def validate_and_convert_workbook(xlsx_path: Path) -> ConversionResult:
    sheets = read_xlsx_sheets(xlsx_path)
    result = ConversionResult()
    seen_ids: Dict[str, Tuple[str, int]] = {}

    for sheet_name, required_cols in REQUIRED_COLUMNS.items():
        section_key, out_filename = SHEET_TO_SECTION_AND_FILE[sheet_name]
        result.exported_by_file[out_filename] = []

        if sheet_name not in sheets:
            result.errors.append(
                ValidationErrorItem(
                    sheet=sheet_name,
                    row=1,
                    column="Worksheet",
                    message=f"Missing required worksheet '{sheet_name}'.",
                )
            )
            continue

        rows = sheets[sheet_name]
        if not rows:
            result.errors.append(
                ValidationErrorItem(
                    sheet=sheet_name,
                    row=1,
                    column="Header",
                    message="Worksheet is empty; header row is required.",
                )
            )
            continue

        header_row_num, raw_headers = rows[0]
        header_index = {h.strip(): idx for idx, h in enumerate(raw_headers) if h.strip()}
        missing_cols = [c for c in required_cols if c not in header_index]
        if missing_cols:
            result.errors.append(
                ValidationErrorItem(
                    sheet=sheet_name,
                    row=header_row_num,
                    column="Header",
                    message=f"Missing required column(s): {', '.join(missing_cols)}",
                )
            )
            continue

        def cell(row_values: Sequence[str], col_name: str) -> str:
            idx = header_index[col_name]
            return row_values[idx].strip() if idx < len(row_values) else ""

        for row_num, row_values in rows[1:]:
            if all(v.strip() == "" for v in row_values):
                continue
            result.total_rows_scanned += 1
            row_errors: List[ValidationErrorItem] = []

            qid = cell(row_values, "Question_ID")
            if not qid:
                row_errors.append(
                    ValidationErrorItem(sheet_name, row_num, "Question_ID", "Question_ID cannot be empty.")
                )
            elif qid in seen_ids:
                prev_sheet, prev_row = seen_ids[qid]
                row_errors.append(
                    ValidationErrorItem(
                        sheet_name,
                        row_num,
                        "Question_ID",
                        f"Duplicate Question_ID '{qid}' (already used in '{prev_sheet}' row {prev_row}).",
                    )
                )
            else:
                seen_ids[qid] = (sheet_name, row_num)

            status = cell(row_values, "Status").upper()
            if status not in VALID_STATUSES:
                row_errors.append(
                    ValidationErrorItem(
                        sheet_name,
                        row_num,
                        "Status",
                        f"Invalid Status '{status}'. Must be ACTIVE, INACTIVE, or DRAFT.",
                    )
                )

            q_hi = cell(row_values, "Question_Hindi")
            q_en = cell(row_values, "Question_English")
            if not q_hi and not q_en:
                row_errors.append(
                    ValidationErrorItem(
                        sheet_name,
                        row_num,
                        "Question_Hindi/English",
                        "At least Question_Hindi or Question_English must be provided.",
                    )
                )
            if not q_hi:
                q_hi = q_en
            if not q_en:
                q_en = q_hi

            options_hi = [
                cell(row_values, "Option_A_Hindi"),
                cell(row_values, "Option_B_Hindi"),
                cell(row_values, "Option_C_Hindi"),
                cell(row_values, "Option_D_Hindi"),
            ]
            options_en = [
                cell(row_values, "Option_A_English"),
                cell(row_values, "Option_B_English"),
                cell(row_values, "Option_C_English"),
                cell(row_values, "Option_D_English"),
            ]
            for opt_label, hi_val, en_val in zip(("A", "B", "C", "D"), options_hi, options_en):
                if not hi_val and not en_val:
                    row_errors.append(
                        ValidationErrorItem(
                            sheet_name,
                            row_num,
                            f"Option_{opt_label}",
                            f"Option {opt_label} is missing in both Hindi and English.",
                        )
                    )
            # Fill single-language option fallback only if the other language is present
            options_hi = [hi or en for hi, en in zip(options_hi, options_en)]
            options_en = [en or hi for hi, en in zip(options_hi, options_en)]

            ans_letter = cell(row_values, "Correct_Answer").upper()
            if ans_letter not in VALID_ANSWERS:
                row_errors.append(
                    ValidationErrorItem(
                        sheet_name,
                        row_num,
                        "Correct_Answer",
                        f"Invalid Correct_Answer '{ans_letter}'. Must be A, B, C, or D.",
                    )
                )

            exp_hi = cell(row_values, "Explanation_Hindi")
            exp_en = cell(row_values, "Explanation_English")
            if not exp_hi and not exp_en:
                exp_hi = "सही उत्तर विकल्प " + ans_letter + " है।"
                exp_en = f"The correct answer is Option {ans_letter}."
            elif not exp_hi:
                exp_hi = exp_en
            elif not exp_en:
                exp_en = exp_hi

            raw_subject = cell(row_values, "Subject")
            subject = normalize_subject(raw_subject, default_subject="history" if section_key == "history_pyq" else "history")

            difficulty = "MEDIUM"
            if "Difficulty" in header_index:
                raw_diff = cell(row_values, "Difficulty").upper() or "MEDIUM"
                if raw_diff not in VALID_DIFFICULTIES:
                    row_errors.append(
                        ValidationErrorItem(
                            sheet_name,
                            row_num,
                            "Difficulty",
                            f"Invalid Difficulty '{raw_diff}'. Must be EASY, MEDIUM, or HARD.",
                        )
                    )
                else:
                    difficulty = raw_diff

            question_date: Optional[str] = None
            if sheet_name == "Daily Question":
                question_date = cell(row_values, "Question_Date")
                if not DATE_RE.match(question_date):
                    row_errors.append(
                        ValidationErrorItem(
                            sheet_name,
                            row_num,
                            "Question_Date",
                            f"Invalid Question_Date '{question_date}'. Expected YYYY-MM-DD.",
                        )
                    )

            exam_type: Optional[str] = None
            exam_name: Optional[str] = None
            exam_year: Optional[str] = None

            if sheet_name in ("History PYQ", "Exam Type"):
                exam_name = cell(row_values, "Exam_Name") or None
                exam_year = cell(row_values, "Exam_Year") or None

            if sheet_name == "Exam Type":
                exam_type = cell(row_values, "Exam_Type")
                if exam_type not in SUPPORTED_EXAM_TYPES:
                    row_errors.append(
                        ValidationErrorItem(
                            sheet_name,
                            row_num,
                            "Exam_Type",
                            f"Unsupported Exam_Type '{exam_type}'. Supported: {', '.join(sorted(SUPPORTED_EXAM_TYPES))}",
                        )
                    )

            if row_errors:
                result.errors.extend(row_errors)
                continue

            if status == "INACTIVE":
                result.inactive_count += 1
                continue
            if status == "DRAFT":
                result.draft_count += 1
                continue

            result.active_count += 1
            topic = (
                f"{exam_name} ({exam_year})"
                if exam_name and exam_year
                else (exam_name or raw_subject.title() or "Jharkhand GK")
            )
            exam_category = exam_type or exam_name or "JPSC / JSSC"

            record = {
                "id": qid,
                "questionHi": q_hi,
                "questionEn": q_en,
                "optionsHi": options_hi,
                "optionsEn": options_en,
                "correctIndex": VALID_ANSWERS[ans_letter],
                "explanationHi": exp_hi,
                "explanationEn": exp_en,
                "subject": subject,
                "topic": topic,
                "difficulty": difficulty,
                "examCategory": exam_category,
                "section": section_key,
                "examType": exam_type,
                "examName": exam_name,
                "examYear": exam_year,
                "questionDate": question_date,
                "status": "ACTIVE",
            }
            result.exported_by_file[out_filename].append(record)

    return result


def write_json_outputs(
    result: ConversionResult,
    output_dir: Path,
    bump_version: bool = False,
    explicit_version: Optional[int] = None,
) -> Dict:
    output_dir = output_dir.resolve()
    output_dir.mkdir(parents=True, exist_ok=True)

    version_file = output_dir / "version.json"
    current_version = 0
    if version_file.exists():
        try:
            existing = json.loads(version_file.read_text(encoding="utf-8"))
            current_version = int(existing.get("version", 0))
        except Exception:
            current_version = 0

    if explicit_version is not None:
        next_version = explicit_version
    elif bump_version or current_version == 0:
        next_version = current_version + 1
    else:
        next_version = current_version

    checksums: Dict[str, str] = {}
    counts: Dict[str, int] = {}

    for filename, items in result.exported_by_file.items():
        # Confine filename strictly inside output_dir
        target = (output_dir / filename).resolve()
        if target.parent != output_dir:
            raise ValueError(f"Unsafe output filename: {filename}")
        payload = json.dumps(items, ensure_ascii=False, indent=2) + "\n"
        target.write_text(payload, encoding="utf-8")
        checksums[filename] = hashlib.sha256(payload.encode("utf-8")).hexdigest()[:16]
        counts[filename] = len(items)

    manifest = {
        "version": next_version,
        "last_updated": dt.date.today().isoformat(),
        "total_active_questions": result.active_count,
        "files": {
            "jharkhand_gk": "jharkhand_gk.json",
            "history_pyq": "history_pyq.json",
            "daily_question": "daily_question.json",
            "exam_type": "exam_type.json",
        },
        "counts": {
            "jharkhand_gk": counts.get("jharkhand_gk.json", 0),
            "history_pyq": counts.get("history_pyq.json", 0),
            "daily_question": counts.get("daily_question.json", 0),
            "exam_type": counts.get("exam_type.json", 0),
        },
        "checksums": checksums,
    }

    version_file.write_text(
        json.dumps(manifest, ensure_ascii=False, indent=2) + "\n",
        encoding="utf-8",
    )
    return manifest


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(
        description="Validate and convert Jharkhand_GK_Question_Bank.xlsx into Android JSON files."
    )
    parser.add_argument(
        "--excel",
        type=Path,
        default=Path("Jharkhand_GK_Question_Bank.xlsx"),
        help="Path to Jharkhand_GK_Question_Bank.xlsx",
    )
    parser.add_argument(
        "--out",
        type=Path,
        default=Path("firebase_hosting/public/question_bank"),
        help="Output directory for JSON files and version.json",
    )
    parser.add_argument(
        "--bump-version",
        action="store_true",
        help="Increment version.json version number by 1",
    )
    parser.add_argument(
        "--version",
        type=int,
        default=None,
        help="Set an explicit integer version number in version.json",
    )
    parser.add_argument(
        "--allow-partial",
        action="store_true",
        help="Export valid rows even if some rows have validation errors (default: fail on errors).",
    )
    args = parser.parse_args(argv)

    result = validate_and_convert_workbook(args.excel)

    if result.errors:
        print(f"VALIDATION ERRORS ({len(result.errors)}):", file=sys.stderr)
        for err in result.errors:
            print(f"  - {err.format()}", file=sys.stderr)
        if not args.allow_partial:
            print("Conversion aborted due to validation errors. Fix the Excel rows above and retry.", file=sys.stderr)
            return 1

    manifest = write_json_outputs(
        result=result,
        output_dir=args.out,
        bump_version=args.bump_version,
        explicit_version=args.version,
    )

    print("Excel validation & JSON conversion succeeded!")
    print(f"  Scanned rows : {result.total_rows_scanned}")
    print(f"  ACTIVE       : {result.active_count} (exported)")
    print(f"  INACTIVE     : {result.inactive_count} (excluded)")
    print(f"  DRAFT        : {result.draft_count} (excluded)")
    print(f"  Version      : v{manifest['version']} ({manifest['last_updated']})")
    print(f"  Output dir   : {args.out.resolve()}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
