#!/usr/bin/env python3
"""
Automated unit tests for the Jharkhand GK Excel-to-JSON validation & publishing pipeline.
Tests valid conversion, Hindi Unicode preservation, ACTIVE/INACTIVE/DRAFT status filtering,
duplicate Question_ID rejection, missing options detection, invalid Correct_Answer detection,
and version.json generation.
"""

from __future__ import annotations

import json
import tempfile
import unittest
from pathlib import Path

from create_sample_workbook import (
    DAILY_QUESTION_HEADERS,
    EXAM_TYPE_HEADERS,
    HISTORY_PYQ_HEADERS,
    JHARKHAND_GK_HEADERS,
    build_workbook,
)
from excel_to_json import validate_and_convert_workbook, write_json_outputs
from xlsx_utils import write_xlsx_workbook


class ExcelPipelineTests(unittest.TestCase):
    def test_sample_workbook_validates_and_exports_active_only(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            tmp_dir = Path(tmp)
            xlsx_path = build_workbook(tmp_dir / "Jharkhand_GK_Question_Bank.xlsx")
            res = validate_and_convert_workbook(xlsx_path)

            self.assertEqual([], res.errors, f"Unexpected errors: {[e.format() for e in res.errors]}")
            self.assertEqual(1, res.draft_count)
            self.assertEqual(1, res.inactive_count)
            self.assertEqual(9472, res.active_count)

            out_dir = tmp_dir / "out"
            manifest = write_json_outputs(res, out_dir, bump_version=True)
            self.assertEqual(1, manifest["version"])
            self.assertEqual(9472, manifest["total_active_questions"])

            # Verify Hindi Devanagari Unicode preserved cleanly & DRAFT/INACTIVE excluded
            jgk = json.loads((out_dir / "jharkhand_gk.json").read_text(encoding="utf-8"))
            self.assertEqual(9433, len(jgk))
            ids = {q["id"] for q in jgk}
            self.assertIn("JGK-001", ids)
            self.assertIn("JGK-2360", ids)
            self.assertIn("JGK-7013", ids)
            self.assertIn("JGK-9433", ids)
            self.assertNotIn("jgk_demo_draft_001", ids)
            self.assertNotIn("jgk_demo_inactive_001", ids)
            first = next(q for q in jgk if q["id"] == "JGK-001")
            self.assertIn("हुंडरू", first["questionHi"])

            # Verify all 11 supported exam categories exist in exam_type.json
            exam_qs = json.loads((out_dir / "exam_type.json").read_text(encoding="utf-8"))
            exam_types = {q["examType"] for q in exam_qs}
            self.assertEqual(11, len(exam_types))

            # Verify version bump increments cleanly
            manifest2 = write_json_outputs(res, out_dir, bump_version=True)
            self.assertEqual(2, manifest2["version"])

    def test_validation_rejects_duplicates_missing_options_and_bad_answers(self) -> None:
        with tempfile.TemporaryDirectory() as tmp:
            xlsx_path = Path(tmp) / "invalid.xlsx"
            write_xlsx_workbook(
                xlsx_path,
                [
                    (
                        "Jharkhand GK",
                        JHARKHAND_GK_HEADERS,
                        [
                            # Valid row
                            [
                                "dup_1", "प्रश्न 1", "Q1", "अ", "ब", "स", "द", "A", "B", "C", "D",
                                "A", "व्याख्या", "Exp", "history", "EASY", "ACTIVE",
                            ],
                            # Duplicate ID + invalid Correct_Answer 'E' + missing Option D
                            [
                                "dup_1", "प्रश्न 2", "Q2", "अ", "ब", "स", "", "A", "B", "C", "",
                                "E", "व्याख्या", "Exp", "history", "EASY", "ACTIVE",
                            ],
                        ],
                    ),
                    ("History PYQ", HISTORY_PYQ_HEADERS, []),
                    ("Daily Question", DAILY_QUESTION_HEADERS, []),
                    ("Exam Type", EXAM_TYPE_HEADERS, []),
                ],
            )

            res = validate_and_convert_workbook(xlsx_path)
            messages = [e.format() for e in res.errors]
            self.assertTrue(any("Duplicate Question_ID 'dup_1'" in m for m in messages), messages)
            self.assertTrue(any("Option D is missing" in m for m in messages), messages)
            self.assertTrue(any("Invalid Correct_Answer 'E'" in m for m in messages), messages)


if __name__ == "__main__":
    unittest.main(verbosity=2)
