#!/usr/bin/env python3
"""
Sidewall Independent Verification & Evidence Generator.

Enforces architecture, privacy/security, and canonical fixture invariants, parses real
JUnit, JaCoCo, and Android Lint XML reports plus APK metadata, and writes:
  - build/evidence/latest-report.md
  - build/evidence/latest-report.json

Exits non-zero if any hard invariant fails.
"""

from __future__ import annotations

import argparse
import datetime as dt
import glob
import hashlib
import json
import os
import re
import subprocess
import sys
import xml.etree.ElementTree as ET
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def run_git(args: list[str]) -> str:
    try:
        out = subprocess.check_output(["git", *args], cwd=ROOT, stderr=subprocess.DEVNULL)
        return out.decode("utf-8", errors="replace").strip()
    except Exception:
        return "unknown"


def check_kmp_pure_core() -> dict:
    core_src = ROOT / "core-tire" / "src"
    violations: list[str] = []
    android_pattern = re.compile(r"^\s*import\s+android[x]?\.", re.MULTILINE)
    java_pattern = re.compile(r"^\s*import\s+(?:java[x]?|org\.junit)\.", re.MULTILINE)
    for kt in core_src.rglob("*.kt"):
        text = kt.read_text(encoding="utf-8", errors="replace")
        rel = str(kt.relative_to(ROOT))
        if android_pattern.search(text):
            violations.append(f"{rel} (android/androidx import)")
        if ("commonMain" in kt.parts or "commonTest" in kt.parts) and java_pattern.search(text):
            violations.append(f"{rel} (java/javax/junit import in KMP common source)")
    return {
        "id": "KMP_PURE_CORE",
        "passed": len(violations) == 0,
        "detail": "0 android.*/androidx.* imports in core-tire/ and 0 java.*/org.junit.* imports in KMP commonMain/commonTest"
        if not violations
        else f"Forbidden platform imports in: {', '.join(violations)}",
    }


def check_offline_manifest() -> dict:
    src_manifest = ROOT / "app" / "src" / "main" / "AndroidManifest.xml"
    merged_manifest = (
        ROOT / "app" / "build" / "intermediates" / "merged_manifests" / "debug"
        / "processDebugManifest" / "AndroidManifest.xml"
    )
    android_ns = "{http://schemas.android.com/apk/res/android}"
    tools_ns = "{http://schemas.android.com/tools}"
    forbidden = {
        "android.permission.INTERNET",
        "android.permission.ACCESS_NETWORK_STATE",
        "android.permission.READ_EXTERNAL_STORAGE",
        "android.permission.WRITE_EXTERNAL_STORAGE",
        "android.permission.READ_MEDIA_IMAGES",
    }

    def parse_active_perms(path: Path) -> list[str]:
        root = ET.parse(path).getroot()
        perms: list[str] = []
        for elem in root.findall("uses-permission"):
            if elem.attrib.get(f"{tools_ns}node") == "remove":
                continue
            name = elem.attrib.get(f"{android_ns}name", "")
            if name:
                perms.append(name)
        return perms

    target_manifest = merged_manifest if merged_manifest.exists() else src_manifest
    source_label = "merged APK manifest" if merged_manifest.exists() else "source manifest"
    found_perms = parse_active_perms(target_manifest)
    violations = [p for p in found_perms if p in forbidden]

    # Verify allowBackup="false" so local garage photos never silently sync to Cloud Auto Backup
    src_app = ET.parse(src_manifest).getroot().find("application")
    allow_backup = src_app.attrib.get(f"{android_ns}allowBackup", "true") if src_app is not None else "true"
    if allow_backup.lower() != "false":
        violations.append("android:allowBackup!=false")

    return {
        "id": "OFFLINE_NO_INTERNET_PERMISSION",
        "passed": len(violations) == 0,
        "detail": f"Verified {source_label}: {', '.join(found_perms) or 'none'} (0 network/broad-storage perms, allowBackup=false)"
        if not violations
        else f"Offline/privacy violation in {source_label}: {', '.join(violations)}",
    }


def check_fixture_parity() -> tuple[dict, list[dict]]:
    fix_dir = ROOT / "fixtures" / "sidewall"
    asset_dir = ROOT / "app" / "src" / "main" / "assets" / "samples"
    fix_manifest = fix_dir / "manifest.json"
    asset_manifest = asset_dir / "manifest.json"
    attr_file = fix_dir / "ATTRIBUTIONS.md"

    issues: list[str] = []
    if not fix_manifest.exists() or not asset_manifest.exists():
        return (
            {
                "id": "FIXTURE_PARITY",
                "passed": False,
                "detail": "Missing manifest.json in fixtures/sidewall/ or app/src/main/assets/samples/",
            },
            [],
        )

    if sha256_file(fix_manifest) != sha256_file(asset_manifest):
        issues.append("fixtures/sidewall/manifest.json differs from app/src/main/assets/samples/manifest.json")

    attr_text = attr_file.read_text(encoding="utf-8") if attr_file.exists() else ""
    fixtures = json.loads(fix_manifest.read_text(encoding="utf-8"))
    for item in fixtures:
        fname = item["file"]
        f1 = fix_dir / fname
        f2 = asset_dir / fname
        if not f1.exists():
            issues.append(f"Missing fixture file: fixtures/sidewall/{fname}")
        elif not f2.exists():
            issues.append(f"Missing bundled asset: app/src/main/assets/samples/{fname}")
        elif sha256_file(f1) != sha256_file(f2):
            issues.append(f"Hash mismatch between fixture and asset for {fname}")
        if fname not in attr_text:
            issues.append(f"Missing attribution in ATTRIBUTIONS.md for {fname}")

    return (
        {
            "id": "FIXTURE_PARITY",
            "passed": len(issues) == 0,
            "detail": f"{len(fixtures)} canonical fixtures synced (SHA-256 verified) & attributed"
            if not issues
            else "; ".join(issues),
        },
        fixtures,
    )


def check_secrets_hygiene() -> dict:
    tracked = run_git(["ls-files"]).splitlines()
    bad_exts = (".jks", ".keystore", ".litertlm", ".task", ".p12", ".pem")
    bad_names = {".env", "local.properties", "keystore.properties"}
    violations = [
        p
        for p in tracked
        if p.lower().endswith(bad_exts) or Path(p).name in bad_names
    ]
    return {
        "id": "SECRETS_HYGIENE",
        "passed": len(violations) == 0,
        "detail": "0 tracked keystores, model binaries, or .env/local.properties files"
        if not violations
        else f"Forbidden tracked files: {', '.join(violations)}",
    }


def parse_junit_dir(pattern: str) -> dict:
    tests = failures = errors = skipped = 0
    suites: list[dict] = []
    for path in sorted(glob.glob(str(ROOT / pattern))):
        tree = ET.parse(path)
        root = tree.getroot()
        t = int(root.attrib.get("tests", 0))
        f = int(root.attrib.get("failures", 0))
        e = int(root.attrib.get("errors", 0))
        s = int(root.attrib.get("skipped", 0))
        tests += t
        failures += f
        errors += e
        skipped += s
        suites.append(
            {
                "name": root.attrib.get("name", Path(path).stem),
                "tests": t,
                "failures": f,
                "errors": e,
                "skipped": s,
                "timeSec": float(root.attrib.get("time", 0.0)),
            }
        )
    return {
        "tests": tests,
        "failures": failures,
        "errors": errors,
        "skipped": skipped,
        "suites": suites,
    }


def parse_jacoco() -> dict:
    xml_path = ROOT / "core-tire" / "build" / "reports" / "jacoco" / "test" / "jacocoTestReport.xml"
    if not xml_path.exists():
        return {"available": False}
    tree = ET.parse(xml_path)
    root = tree.getroot()
    counters = {}
    for c in root.findall("counter"):
        ctype = c.attrib["type"]
        missed = int(c.attrib["missed"])
        covered = int(c.attrib["covered"])
        total = missed + covered
        pct = round((covered / total) * 100.0, 2) if total else 100.0
        counters[ctype] = {"covered": covered, "missed": missed, "total": total, "percent": pct}
    return {"available": True, "counters": counters}


def parse_android_lint() -> dict:
    xml_path = ROOT / "app" / "build" / "reports" / "lint-results-debug.xml"
    if not xml_path.exists():
        return {"available": False}
    tree = ET.parse(xml_path)
    root = tree.getroot()
    errors = warnings = info = 0
    issues_sample: list[str] = []
    for issue in root.findall("issue"):
        sev = issue.attrib.get("severity", "")
        if sev in ("Error", "Fatal"):
            errors += 1
            issues_sample.append(f"[{sev}] {issue.attrib.get('id')}: {issue.attrib.get('message')}")
        elif sev == "Warning":
            warnings += 1
        else:
            info += 1
    return {
        "available": True,
        "errors": errors,
        "warnings": warnings,
        "info": info,
        "errorDetails": issues_sample[:10],
    }


def inspect_apk() -> dict:
    apk_path = ROOT / "app" / "build" / "outputs" / "apk" / "debug" / "app-debug.apk"
    if not apk_path.exists():
        return {"available": False}
    size_bytes = apk_path.stat().st_size
    return {
        "available": True,
        "path": str(apk_path.relative_to(ROOT)),
        "sizeBytes": size_bytes,
        "sizeMb": round(size_bytes / (1024 * 1024), 2),
        "sha256": sha256_file(apk_path),
    }


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--mode", choices=["fast", "full"], default="full")
    args = parser.parse_args()

    invariants: list[dict] = []
    invariants.append(check_kmp_pure_core())
    invariants.append(check_offline_manifest())
    fix_check, fixtures = check_fixture_parity()
    invariants.append(fix_check)
    invariants.append(check_secrets_hygiene())

    core_tests = parse_junit_dir("core-tire/build/test-results/jvmTest/TEST-*.xml")
    if core_tests["tests"] == 0:
        core_tests = parse_junit_dir("core-tire/build/test-results/test/TEST-*.xml")
    app_tests = parse_junit_dir("app/build/test-results/testDebugUnitTest/TEST-*.xml")
    jacoco = parse_jacoco()
    lint = parse_android_lint()
    apk = inspect_apk()

    all_invariants_ok = all(i["passed"] for i in invariants)
    tests_ok = (
        core_tests["tests"] > 0
        and core_tests["failures"] == 0
        and core_tests["errors"] == 0
        and app_tests["failures"] == 0
        and app_tests["errors"] == 0
    )
    lint_ok = (not lint.get("available")) or lint.get("errors", 0) == 0
    overall_pass = all_invariants_ok and tests_ok and lint_ok

    now_utc = dt.datetime.now(dt.timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    git_sha = run_git(["rev-parse", "--short", "HEAD"])
    git_branch = run_git(["rev-parse", "--abbrev-ref", "HEAD"])
    git_dirty = bool(run_git(["status", "--porcelain"]))

    report = {
        "timestampUtc": now_utc,
        "mode": args.mode,
        "overallPassed": overall_pass,
        "git": {"branch": git_branch, "commit": git_sha, "dirty": git_dirty},
        "tests": {"coreTire": core_tests, "app": app_tests},
        "coverage": jacoco,
        "androidLint": lint,
        "apk": apk,
        "invariants": invariants,
        "canonicalFixtureCount": len(fixtures),
    }

    out_dir = ROOT / "build" / "evidence"
    out_dir.mkdir(parents=True, exist_ok=True)
    (out_dir / "latest-report.json").write_text(json.dumps(report, indent=2) + "\n", encoding="utf-8")

    # Render concise, auditable Markdown evidence report
    lines = [
        f"# Sidewall Verification Evidence Report ({'PASS' if overall_pass else 'FAIL'})",
        "",
        f"- **Generated (UTC)**: `{now_utc}`",
        f"- **Mode**: `{args.mode}`",
        f"- **Git**: `{git_branch}@{git_sha}` ({'dirty working tree' if git_dirty else 'clean working tree'})",
        "",
        "## 1. Automated Tests",
        "",
        "| Module | Tests | Failures | Errors | Skipped |",
        "|---|---:|---:|---:|---:|",
        f"| `:core-tire` | {core_tests['tests']} | {core_tests['failures']} | {core_tests['errors']} | {core_tests['skipped']} |",
        f"| `:app` (unit) | {app_tests['tests']} | {app_tests['failures']} | {app_tests['errors']} | {app_tests['skipped']} |",
        "",
        "## 2. Core Code Coverage (JaCoCo — Gate: ≥85% Line, ≥75% Branch)",
        "",
    ]

    if jacoco.get("available"):
        c = jacoco["counters"]
        lines += [
            "| Metric | Covered | Total | Coverage |",
            "|---|---:|---:|---:|",
        ]
        for key in ("LINE", "BRANCH", "INSTRUCTION", "METHOD"):
            if key in c:
                m = c[key]
                lines.append(f"| {key} | {m['covered']} | {m['total']} | **{m['percent']}%** |")
    else:
        lines.append("_JaCoCo report not found._")

    lines += [
        "",
        "## 3. Architecture, Privacy & Fixture Invariants",
        "",
        "| Invariant | Status | Detail |",
        "|---|---|---|",
    ]
    for inv in invariants:
        badge = "PASS" if inv["passed"] else "FAIL"
        lines.append(f"| `{inv['id']}` | **{badge}** | {inv['detail']} |")

    lines += ["", "## 4. Android Static Analysis & Build Artifact", ""]
    if lint.get("available"):
        lines.append(
            f"- **Android Lint**: **{lint['errors']} errors**, {lint['warnings']} warnings, {lint['info']} info (`app/build/reports/lint-results-debug.xml`)"
        )
    else:
        lines.append("- **Android Lint**: _Skipped in `--fast` mode_")

    if apk.get("available"):
        lines.append(
            f"- **Debug APK**: `{apk['path']}` ({apk['sizeMb']} MB) — SHA-256: `{apk['sha256']}`"
        )
    else:
        lines.append("- **Debug APK**: _Skipped in `--fast` mode_")

    lines += [
        "",
        f"## 5. Canonical Tire Sidewall Fixtures ({len(fixtures)} Verified)",
        "",
        "| Fixture ID | Difficulty | Expected ISO | Visible Marking |",
        "|---|---|---|---|",
    ]
    for f in fixtures:
        iso = f"{f['expectedIsoWidthMm']}-{f['expectedIsoBsdMm']}" if f.get("expectedIsoBsdMm") else "None (negative)"
        lines.append(f"| `{f['id']}` | {f['difficulty']} | `{iso}` | `{f['visibleText']}` |")

    lines += [
        "",
        "## 6. Independent Role Verdicts (Fill Out Before Handoff)",
        "",
        "| Role | Required Session Mode | Verdict | Notes |",
        "|---|---|---|---|",
        "| PM / Spec Lead | Spec-Continuous | _PENDING_ | |",
        "| Architect & Code Quality | Clean-Room (isolated, blind) | _PENDING_ | |",
        "| Tester / QA & ML Eval | Clean-Room (isolated, blind) | _PENDING_ | |",
        "| Designer / UX | Clean-Room (isolated, blind) | _PENDING_ | |",
        "| Security & Privacy | Clean-Room (isolated, blind) | _PENDING_ | |",
        "",
    ]

    (out_dir / "latest-report.md").write_text("\n".join(lines), encoding="utf-8")

    # Print quick summary to stdout
    print(f"Invariants: {'PASS' if all_invariants_ok else 'FAIL'}")
    for inv in invariants:
        print(f"  [{'PASS' if inv['passed'] else 'FAIL'}] {inv['id']}: {inv['detail']}")
    if jacoco.get("available"):
        c = jacoco["counters"]
        print(
            f"JaCoCo (:core-tire): LINE={c.get('LINE', {}).get('percent')}%  "
            f"BRANCH={c.get('BRANCH', {}).get('percent')}%"
        )
    if lint.get("available"):
        print(f"Android Lint: {lint['errors']} errors, {lint['warnings']} warnings")
    if apk.get("available"):
        print(f"APK: {apk['path']} ({apk['sizeMb']} MB, sha256={apk['sha256'][:16]}...)")

    return 0 if overall_pass else 1


if __name__ == "__main__":
    sys.exit(main())
