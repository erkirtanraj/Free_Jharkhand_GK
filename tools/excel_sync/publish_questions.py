#!/usr/bin/env python3
"""
One-command Admin Publishing Workflow for Jharkhand GK Excel Question Bank:
  1. Validates Jharkhand_GK_Question_Bank.xlsx
  2. Converts all 4 worksheets to UTF-8 JSON + bumps version.json
  3. Syncs JSON files to firebase_hosting/public/question_bank/
  4. Optionally updates bundled offline fallback in app/src/main/assets/question_bank/
  5. Deploys to Firebase Hosting via Firebase CLI (unless --local-only is passed)
"""

from __future__ import annotations

import argparse
import shutil
import subprocess
import sys
from pathlib import Path
from typing import Optional, Sequence

from excel_to_json import validate_and_convert_workbook, write_json_outputs

REPO_ROOT = Path(__file__).resolve().parents[2]
DEFAULT_EXCEL = REPO_ROOT / "Jharkhand_GK_Question_Bank.xlsx"
HOSTING_PUBLIC_DIR = REPO_ROOT / "firebase_hosting" / "public" / "question_bank"
ANDROID_ASSETS_DIR = REPO_ROOT / "app" / "src" / "main" / "assets" / "question_bank"
FIREBASE_HOSTING_ROOT = REPO_ROOT / "firebase_hosting"


def publish(
    excel_path: Path,
    bump_version: bool,
    explicit_version: Optional[int],
    sync_android_assets: bool,
    deploy_firebase: bool,
    firebase_project: Optional[str],
) -> int:
    print(f"[1/4] Validating Excel workbook: {excel_path}")
    result = validate_and_convert_workbook(excel_path)
    if result.errors:
        print(f"Found {len(result.errors)} validation error(s):", file=sys.stderr)
        for err in result.errors:
            print(f"  - {err.format()}", file=sys.stderr)
        return 1

    print("[2/4] Writing JSON files & version.json to Firebase Hosting directory...")
    manifest = write_json_outputs(
        result=result,
        output_dir=HOSTING_PUBLIC_DIR,
        bump_version=bump_version,
        explicit_version=explicit_version,
    )
    print(
        f"      Published v{manifest['version']} ({manifest['total_active_questions']} ACTIVE questions: "
        f"GK={manifest['counts']['jharkhand_gk']}, "
        f"HistoryPYQ={manifest['counts']['history_pyq']}, "
        f"Daily={manifest['counts']['daily_question']}, "
        f"ExamType={manifest['counts']['exam_type']})"
    )

    if sync_android_assets:
        print(f"[3/4] Updating Android offline fallback assets: {ANDROID_ASSETS_DIR}")
        ANDROID_ASSETS_DIR.mkdir(parents=True, exist_ok=True)
        for fname in (
            "version.json",
            "jharkhand_gk.json",
            "history_pyq.json",
            "daily_question.json",
            "exam_type.json",
        ):
            shutil.copy2(HOSTING_PUBLIC_DIR / fname, ANDROID_ASSETS_DIR / fname)
    else:
        print("[3/4] Skipped updating bundled Android assets (--no-android-assets).")

    if deploy_firebase:
        print("[4/4] Deploying question bank to Firebase Hosting...")
        firebase_bin = shutil.which("firebase")
        if not firebase_bin:
            print(
                "Firebase CLI ('firebase') not found on PATH. Install with: npm install -g firebase-tools\n"
                "Then run: firebase login && firebase deploy --only hosting",
                file=sys.stderr,
            )
            return 2

        cmd = [firebase_bin, "deploy", "--only", "hosting"]
        if firebase_project:
            cmd.extend(["--project", firebase_project])

        proc = subprocess.run(cmd, cwd=str(FIREBASE_HOSTING_ROOT), check=False)
        if proc.returncode != 0:
            print("Firebase Hosting deploy failed. Check firebase login and .firebaserc project ID.", file=sys.stderr)
            return proc.returncode
        print("Firebase Hosting deployment completed! Android apps will detect the new version automatically.")
    else:
        print("[4/4] Local publish complete (pass --deploy to upload to Firebase Hosting).")

    return 0


def main(argv: Optional[Sequence[str]] = None) -> int:
    parser = argparse.ArgumentParser(description="Validate, export, and publish Jharkhand GK Excel Question Bank.")
    parser.add_argument("--excel", type=Path, default=DEFAULT_EXCEL, help="Path to Jharkhand_GK_Question_Bank.xlsx")
    parser.add_argument("--bump-version", action="store_true", help="Bump version.json version number")
    parser.add_argument("--version", type=int, default=None, help="Explicit version number")
    parser.add_argument("--no-android-assets", action="store_true", help="Do not copy JSONs to Android assets/")
    parser.add_argument("--deploy", action="store_true", help="Run 'firebase deploy --only hosting'")
    parser.add_argument("--project", type=str, default=None, help="Optional Firebase project ID override")
    args = parser.parse_args(argv)

    return publish(
        excel_path=args.excel,
        bump_version=args.bump_version,
        explicit_version=args.version,
        sync_android_assets=not args.no_android_assets,
        deploy_firebase=args.deploy,
        firebase_project=args.project,
    )


if __name__ == "__main__":
    raise SystemExit(main())
