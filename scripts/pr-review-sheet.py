#!/usr/bin/env python3
"""
PR review report — build the review workbook and its artifact page for every PR (AGENTS.md Step 7.2).

Outputs go to build/pr-reviews/<branch-slug>/ (gitignored): <branch-slug>.xlsx and index.html, a
page that shows the same review and carries the workbook for its Download button. The agent
publishes index.html as a private Claude artifact; only the notes file below is committed.

One artifact, three tabs (and matching workbook sheets), in review order:
  1. Code changes    — security highlights first, then open concerns for the fix, what the agent
                       resolved itself, and a bare list of every changed file.
  2. Changed screens — every screenshot-test baseline the PR adds, updates or removes, grouped by
                       screen, with a short description and before → after images.
  3. Test cases      — a requirement → scenarios → tests coverage matrix (each requirement the PR
                       touches, its scenarios, their tests, covered / partial / uncovered / failing),
                       then one row per user-story scenario (or REQ- case): what the tests prove,
                       which tests, and the outcome. The workbook carries the matrix as its own
                       "Requirements" sheet.

The file list comes from git, never from memory: every file changed between the PR base and HEAD
(added, modified, deleted, renamed) must be matched by a notes key. The notes file is
docs/pr-reviews/<branch-slug>.json:

    {
      "title": "Open the Notifications screen from the Home bell",
      "summary": "One paragraph on what the PR does and why.",
      "impact": ["Optional: how the PR affects the rest of the project."],
      "security": {
        "pin-lock": {"status": "ok", "note": "Overlay is hidden while PIN-locked."},
        "network":  {"status": "untouched"},
        ... every key of SECURITY_CHECKS ...
      },
      "tests": {
        "requirements": [
          {"id": "US-NOTIF-1", "title": "Open notifications from the Home bell", "change": "added",
           "source": "docs/user_stories/notifications/US-NOTIF-1.md"}
        ],
        "scenarios": [
          {"id": "US-NOTIF-1 / Scenario 2", "scenario": "Bell opens the list",
           "summary": "Tapping the bell shows the overlay above Home.",
           "verifies": "Bell tap opens the overlay; back returns to Home.",
           "tests": ["ExpenseAppTest.bellOpensNotifications"], "status": "pass"}
        ]
      },
      "files": {
        "app/src/main/.../ExpenseApp.kt": {
          "security": [{"severity": "high", "point": "Reports overlay still draws above the PIN lock."}],
          "concerns": ["No test for the overlay wiring itself."],
          "resolved": ["Bell stayed tappable while locked → gated on isLocked."],
          "critical": true,
          "review": "Check the lock condition and that back returns to Home."
        },
        "app/src/test/screenshots/*.png": {}
      },
      "screens": {
        "*HomeScreenshotTest*": {"description": "Home shows the Notifications bell with an unread dot."}
      }
    }

Keys are paths or glob patterns (fnmatch; an exact path wins over a pattern). An entry may be empty
({}) when the file raises nothing. "tests.requirements" (optional) declares the requirements the PR's
scenarios prove — id, title, optional source; a scenario belongs to the requirement named by its
optional "requirement" field, else by the id before " / ". "tests" holds either a non-empty "scenarios" list or a "none"
reason (docs/config-only PRs). "screens" holds one entry (path or glob) per changed screenshot
baseline: a one-line "description" and an optional "screen" name (default: the test class without
"ScreenshotTest"). The build fails when the notes do not cover the diff exactly or break
a rule in validate_notes — fix the notes, never the outputs.

Usage:
    python3 scripts/pr-review-sheet.py [--base refactor/v2-migration] [--head HEAD]
                                       [--notes PATH] [--out-dir DIR] [--pr URL]
    python3 scripts/pr-review-sheet.py --template   # print a notes skeleton for the current diff
"""

import argparse
import base64
import fnmatch
import json
import re
import shutil
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

DEFAULT_BASE = "refactor/v2-migration"
ROOT = Path(__file__).resolve().parent.parent
NOTES_DIR = ROOT / "docs" / "pr-reviews"
BUILD_DIR = ROOT / "build" / "pr-reviews"
STATUS_NAMES = {"A": "Added", "M": "Modified", "D": "Deleted", "R": "Renamed", "C": "Copied", "T": "Type changed"}

# The PR-wide security checklist: every PR answers every item (AGENTS.md Step 7.2).
SECURITY_CHECKS = {
    "pin-lock": "PIN / app lock",
    "data-export": "Data export & import",
    "storage": "Local storage, schema & migrations",
    "network": "Network calls (sync, notifications)",
    "permissions": "Android permissions & manifest",
    "secrets-config": "Secrets & config files",
    "personal-data-logs": "Personal data in logs or analytics",
    "dependencies": "Dependencies & build plugins",
}
CHECK_STATUSES = {"untouched": "— Not touched", "ok": "✅ Touched, safe", "risk": "⚠️ Risk"}
SEVERITIES = {"high": "High", "medium": "Medium", "low": "Low"}
CHECKLIST_RISK_SEVERITY = "medium"

SCENARIO_STATUSES = {"fail": "❌ Fail", "gap": "⚠️ No test", "not-run": "⏸ Not run", "pass": "✅ Pass"}
SCENARIO_COUNT_ORDER = ("pass", "fail", "gap", "not-run")
TEST_HEADERS = ["#", "Requirement", "Scenario", "Tests", "Outcome"]
REQUIREMENT_HEADERS = ["#", "Requirement", "Title", "Change", "Scenario", "Related test cases", "Coverage"]
REQUIREMENT_CHANGES = {"added": "Added", "updated": "Updated"}
VERIFIES_MAX = 200
COVERAGE = {"failing": "❌ Failing", "uncovered": "⚠️ Uncovered", "partial": "⏸ Partial", "covered": "✅ Covered"}
FILE_HEADERS = ["#", "Path", "Change", "Module", "+", "−", "Raised"]
FILE_FIELDS = {"security", "concerns", "blocker", "resolved", "critical", "review", "impact"}
SCREENSHOT_RE = re.compile(r"(^|/)src/test/screenshots/.+\.png$")
SCREEN_CHANGE = {"Added": "Created", "Modified": "Updated", "Renamed": "Updated", "Copied": "Created", "Deleted": "Removed", "Type changed": "Updated"}
SCREEN_DESCRIPTION_MAX = 140
SCREEN_HEADERS = ["#", "Screen", "State", "Change", "What changed", "Baseline"]

RED_FILL = "FDE2E1"
AMBER_FILL = "FFF1D6"
GREEN_FILL = "E8F5E9"
RED_FONT = "9B1C1C"
HEADER_FILL = "01579B"
ALT_FILL = "F5F7FA"


def die(message):
    print(f"pr-review-sheet: {message}", file=sys.stderr)
    sys.exit(1)


def git(*args):
    result = subprocess.run(["git", *args], cwd=ROOT, capture_output=True, text=True)
    if result.returncode != 0:
        die(f"git {' '.join(args)} failed: {result.stderr.strip()}")
    return result.stdout


def branch_slug(branch):
    return re.sub(r"[^A-Za-z0-9._-]+", "-", branch).strip("-")


def resolve_base(base):
    for candidate in (f"origin/{base}", base):
        if subprocess.run(["git", "rev-parse", "--verify", "-q", candidate], cwd=ROOT, capture_output=True).returncode == 0:
            return candidate
    die(f"base '{base}' not found locally; run: git fetch origin {base}")


def numstat_path(path):
    """New path from git's numstat rename forms: "dir/{old => new}/file" or "old => new"."""
    if "=>" in path:
        path = re.sub(r"\{[^{}]*? => ([^{}]*?)\}", r"\1", path)
        path = path.split(" => ")[-1].replace("//", "/")
    return path


def artifact_title(branch, pr_url=None):
    """One artifact per PR: "#<n> <branch>" once the PR exists, "(no PR yet)" before."""
    match = re.search(r"/pull/(\d+)", pr_url or "")
    if match:
        return f"#{match.group(1)} PR Report: {branch}"
    return f"PR Report: {branch} (no PR yet)"


def is_text(value):
    return isinstance(value, str) and bool(value.strip())


def is_point_list(value):
    return isinstance(value, list) and bool(value) and all(is_text(v) for v in value)


# ---------------------------------------------------------------- validation


def validate_security(security):
    problems = []
    missing = [k for k in SECURITY_CHECKS if k not in security]
    if missing:
        problems.append(f"security checklist is missing: {', '.join(missing)}")
    for key, item in security.items():
        if key not in SECURITY_CHECKS:
            problems.append(f"unknown security check: {key} (known: {', '.join(SECURITY_CHECKS)})")
            continue
        if not isinstance(item, dict) or item.get("status") not in CHECK_STATUSES:
            problems.append(f"security check {key}: 'status' must be one of {', '.join(CHECK_STATUSES)}")
            continue
        if item["status"] != "untouched" and not is_text(item.get("note")):
            problems.append(f"security check {key}: a '{item['status']}' answer needs a 'note'")
        if item.get("severity") is not None and item["severity"] not in SEVERITIES:
            problems.append(f"security check {key}: 'severity' must be one of {', '.join(SEVERITIES)}")
    return problems


def requirement_of(scenario):
    """The requirement a scenario proves: its 'requirement' field, else the id before ' / '."""
    explicit = scenario.get("requirement")
    return explicit.strip() if is_text(explicit) else scenario["id"].split(" / ")[0].strip()


def validate_requirements(requirements, scenarios):
    if requirements is None:
        return []
    if not isinstance(requirements, list) or not requirements:
        return ["'tests.requirements' must be a non-empty list (or left out)"]
    problems, declared = [], set()
    for i, r in enumerate(requirements, start=1):
        if not isinstance(r, dict):
            problems.append(f"requirement {i} must be an object")
            continue
        for field in ("id", "title"):
            if not is_text(r.get(field)):
                problems.append(f"requirement {i} needs a non-empty '{field}'")
        if r.get("change") is not None and r["change"] not in REQUIREMENT_CHANGES:
            problems.append(f"requirement {i}: 'change' must be one of {', '.join(REQUIREMENT_CHANGES)}")
        if r.get("source") is not None and not is_text(r["source"]):
            problems.append(f"requirement {i}: 'source' must be text (a story or PRD path) or left out")
        if is_text(r.get("id")):
            rid = r["id"].strip()
            if rid in declared:
                problems.append(f"requirement '{rid}' is declared twice")
            declared.add(rid)
    for s in scenarios:
        if isinstance(s, dict) and is_text(s.get("id")) and requirement_of(s) not in declared:
            problems.append(f"scenario '{s['id']}' belongs to requirement '{requirement_of(s)}', which 'tests.requirements' does not declare")
    return problems


def validate_tests(tests):
    if not isinstance(tests, dict):
        return ["'tests' must be an object with 'scenarios' or a 'none' reason"]
    scenarios, none = tests.get("scenarios"), tests.get("none")
    if scenarios and none:
        return ["'tests' takes either 'scenarios' or a 'none' reason, not both"]
    if not scenarios:
        if tests.get("requirements"):
            return ["'tests.requirements' needs a non-empty 'scenarios' list"]
        return [] if is_text(none) else ["'tests' needs a non-empty 'scenarios' list or a 'none' reason"]
    if not isinstance(scenarios, list):
        return ["'tests.scenarios' must be a list"]
    problems = validate_requirements(tests.get("requirements"), scenarios)
    for i, s in enumerate(scenarios, start=1):
        if not isinstance(s, dict):
            problems.append(f"scenario {i} must be an object")
            continue
        for field in ("id", "scenario"):
            if not is_text(s.get(field)):
                problems.append(f"scenario {i} needs a non-empty '{field}'")
        if s.get("status") not in SCENARIO_STATUSES:
            problems.append(f"scenario {i}: 'status' must be one of {', '.join(SCENARIO_STATUSES)}")
        verifies = s.get("verifies")
        if verifies is not None and (not is_text(verifies) or "\n" in verifies or len(verifies.strip()) > VERIFIES_MAX):
            problems.append(f"scenario {i}: 'verifies' must be one line of at most {VERIFIES_MAX} characters (or left out)")
        if s.get("status") != "gap" and not is_point_list(s.get("tests")):
            problems.append(f"scenario {i} needs a non-empty 'tests' list (or status 'gap')")
        elif s.get("tests") is not None and s.get("tests") != [] and not is_point_list(s.get("tests")):
            problems.append(f"scenario {i}: 'tests' must hold non-empty test names")
    return problems


def validate_entry(path, entry):
    if not isinstance(entry, dict):
        return [f"notes entry for {path} must be an object ({{}} when there is nothing to raise)"]
    problems = []
    unknown = sorted(set(entry) - FILE_FIELDS)
    if unknown:
        problems.append(f"{path}: unknown field(s) {', '.join(unknown)} — allowed: {', '.join(sorted(FILE_FIELDS))}")
    for field in ("concerns", "resolved", "impact"):
        if entry.get(field) is not None and not is_point_list(entry[field]):
            problems.append(f"'{field}' for {path} must be a list of non-empty points (or left out)")
    points = entry.get("security")
    if points is not None:
        valid = isinstance(points, list) and bool(points) and all(
            isinstance(p, dict) and p.get("severity") in SEVERITIES and is_text(p.get("point")) for p in points
        )
        if not valid:
            problems.append(
                f"'security' for {path} must be a list of {{severity: {'|'.join(SEVERITIES)}, point: text}}"
            )
    if entry.get("blocker") and not is_point_list(entry.get("concerns")):
        problems.append(f"blocker on {path} needs the 'concerns' that block it")
    if entry.get("critical") and not is_text(entry.get("review")):
        problems.append(f"critical file without a review focus: {path}")
    return problems


OVERVIEW_FIELDS = {"not_included", "key_points", "risks", "checked"}


def validate_overview(overview):
    """The optional plain-language 'overview' block that opens the report."""
    if overview is None:
        return []
    if not isinstance(overview, dict):
        return ["'overview' must be an object (or left out)"]
    problems = []
    unknown = sorted(set(overview) - OVERVIEW_FIELDS)
    if unknown:
        problems.append(f"overview: unknown field(s) {', '.join(unknown)} — allowed: {', '.join(sorted(OVERVIEW_FIELDS))}")
    for field in ("key_points", "risks"):
        if overview.get(field) is not None and not is_point_list(overview[field]):
            problems.append(f"overview '{field}' must be a list of non-empty points (or left out)")
    for field in ("not_included", "checked"):
        if overview.get(field) is not None and not is_text(overview[field]):
            problems.append(f"overview '{field}' must be non-empty text (or left out)")
    return problems


def validate_notes(notes, files):
    """Return (mapping, problems): mapping is path -> notes entry; problems is a sorted list of messages."""
    problems = []
    if not isinstance(notes, dict):
        return {}, ["notes file must hold a JSON object"]
    for key in ("title", "summary"):
        if not is_text(notes.get(key)):
            problems.append(f"notes file needs a non-empty '{key}'")
    for key in ("files", "security", "tests"):
        if not isinstance(notes.get(key), dict) or (key != "tests" and not notes.get(key)):
            problems.append(f"notes file needs a non-empty '{key}' object")
    if problems:
        return {}, sorted(problems)
    problems += validate_security(notes["security"])
    problems += validate_tests(notes["tests"])
    if notes.get("impact") is not None and not is_point_list(notes["impact"]):
        problems.append("top-level 'impact' must be a list of non-empty points (or left out)")
    mapping, missing, unused = match_notes(files, notes["files"])
    if missing:
        problems.append("changed files with no notes entry:\n    " + "\n    ".join(missing))
    if unused:
        problems.append("notes keys that match no changed file (stale?):\n    " + "\n    ".join(unused))
    for key, entry in notes["files"].items():
        problems += validate_entry(key, entry)
    problems += validate_screens(notes.get("screens"), files)
    problems += validate_overview(notes.get("overview"))
    return mapping, sorted(set(problems))


def is_screenshot(path):
    return bool(SCREENSHOT_RE.search(path))


def screen_parts(path):
    """(screen, state) from a Roborazzi baseline name: <package>.<Class>ScreenshotTest.<method>.png."""
    stem = path.rsplit("/", 1)[-1][: -len(".png")]
    parts = stem.split(".")
    if len(parts) < 2:
        return stem, stem
    screen = re.sub(r"(Screenshot)?Tests?$", "", parts[-2]) or parts[-2]
    return screen, parts[-1]


def screen_files(files):
    return [f for f in files if is_screenshot(f[1])]


def validate_screens(screens, files):
    shots = screen_files(files)
    if screens is None:
        if shots:
            return ["notes need a 'screens' object: " + f"{len(shots)} screenshot baseline(s) changed"]
        return []
    if not isinstance(screens, dict):
        return ["'screens' must be an object of path/glob → {description, screen?}"]
    problems = []
    mapping, missing, unused = match_notes(shots, screens)
    if missing:
        problems.append("changed screenshots with no 'screens' entry:\n    " + "\n    ".join(missing))
    if unused:
        problems.append("'screens' keys that match no changed screenshot (stale?):\n    " + "\n    ".join(unused))
    for key, entry in screens.items():
        text = entry.get("description") if isinstance(entry, dict) else None
        if not is_text(text) or "\n" in text or len(text) > SCREEN_DESCRIPTION_MAX:
            problems.append(f"screens {key}: 'description' must be one short line (≤ {SCREEN_DESCRIPTION_MAX} chars)")
        if isinstance(entry, dict) and entry.get("screen") is not None and not is_text(entry["screen"]):
            problems.append(f"screens {key}: 'screen' must be a non-empty name (or left out)")
    return problems


def screen_rows(files, screens):
    """Changed screenshot baselines grouped by screen, then state."""
    shots = screen_files(files)
    mapping, _, _ = match_notes(shots, screens or {})
    rows = []
    for status, path, old, _, _ in shots:
        entry = mapping.get(path, {})
        screen, state = screen_parts(path)
        rows.append(
            {
                "path": path,
                "old": old,
                "status": status,
                "change": SCREEN_CHANGE.get(status, status),
                "screen": (entry.get("screen") or screen).strip(),
                "state": state,
                "description": (entry.get("description") or "").strip(),
            }
        )
    return sorted(rows, key=lambda r: (r["screen"].lower(), r["state"]))


def screen_counts(rows):
    if not rows:
        return "none"
    counts = {}
    for r in rows:
        counts[r["change"]] = counts.get(r["change"], 0) + 1
    parts = [f"{counts[c]} {c.lower()}" for c in ("Created", "Updated", "Removed") if counts.get(c)]
    return f"{len(rows)} — " + ", ".join(parts)


def write_screen_images(base_ref, head, rows, out_dir):
    """Copy each baseline's before (base) and after (head) image beside the page; return served paths."""
    served = []
    # "Before" is the merge base, like the base...head diff the PR shows — not the base branch tip.
    before_ref = git("merge-base", base_ref, head).strip() if rows else base_ref
    for r in rows:
        module, _, name = r["path"].rpartition("/src/test/screenshots/")
        name = f"{module.replace('/', '-')}-{name}" if module else name  # app and shared may share names
        for side, ref, path in (("before", before_ref, r["old"] or r["path"]), ("after", head, r["path"])):
            if (side == "before" and r["change"] == "Created") or (side == "after" and r["change"] == "Removed"):
                r[side] = None
                continue
            shown = subprocess.run(["git", "show", f"{ref}:{path}"], cwd=ROOT, capture_output=True)
            if shown.returncode != 0:
                die(f"cannot read {path} at {ref}: {shown.stderr.decode().strip()}")
            data = shown.stdout
            rel = f"screens/{side}/{name}"
            (out_dir / rel).parent.mkdir(parents=True, exist_ok=True)
            (out_dir / rel).write_bytes(data)
            r[side] = rel
            served.append(rel)
    return served


def changed_files(base_ref, head, exclude):
    """[(status, path, old_path, added, deleted)] for base...head (merge-base diff, like a PR)."""
    rows = {}
    for line in git("diff", "--name-status", "-M", f"{base_ref}...{head}").splitlines():
        parts = line.split("\t")
        code = parts[0][0]
        if code in ("R", "C"):
            old, path = parts[1], parts[2]
        else:
            old, path = None, parts[1]
        rows[path] = [STATUS_NAMES.get(code, code), path, old, "", ""]
    for line in git("diff", "--numstat", "-M", f"{base_ref}...{head}").splitlines():
        added, deleted, path = line.split("\t", 2)
        path = numstat_path(path)
        if path in rows:
            rows[path][3] = "binary" if added == "-" else int(added)
            rows[path][4] = "binary" if deleted == "-" else int(deleted)
    return [tuple(r) for p, r in sorted(rows.items()) if p not in exclude]


def module_of(path):
    parts = path.split("/")
    if parts[0] in ("feature", "core") and len(parts) > 1:
        return f"{parts[0]}:{parts[1]}"
    if parts[0] in ("app", "shared"):
        return parts[0]
    return parts[0] if len(parts) > 1 else "(root)"


def match_notes(files, notes_files):
    """Map each changed path to its notes entry; return (mapping, missing paths, unused keys)."""
    mapping, used = {}, set()
    for _, path, _, _, _ in files:
        if path in notes_files:
            mapping[path] = notes_files[path]
            used.add(path)
            continue
        for key, entry in notes_files.items():
            if any(ch in key for ch in "*?[") and fnmatch.fnmatch(path, key):
                mapping[path] = entry
                used.add(key)
                break
    missing = [p for _, p, _, _, _ in files if p not in mapping]
    unused = [k for k in notes_files if k not in used]
    return mapping, missing, unused


def template_notes(files, title):
    return {
        "title": title,
        "summary": "",
        "security": {key: {"status": "untouched"} for key in SECURITY_CHECKS},
        "tests": {"scenarios": [{"id": "", "scenario": "", "summary": "", "tests": [""], "status": "pass"}]},
        "files": {path: {} for _, path, _, _, _ in files},
    }


# ---------------------------------------------------------------- report model


def has_high_security(entry):
    return any(p.get("severity") == "high" for p in entry.get("security") or [])


def is_raised(entry):
    return bool(entry.get("concerns") or entry.get("security"))


def review_rows(files, mapping):
    """Rows in review order: blockers, high-severity security, critical, other raised files, the rest."""
    rows = [
        {
            "status": status,
            "path": path,
            "old": old,
            "added": added,
            "deleted": deleted,
            "module": module_of(path),
            "entry": mapping[path],
            "critical": bool(mapping[path].get("critical")),
        }
        for status, path, old, added, deleted in files
    ]
    rows.sort(
        key=lambda r: (
            not r["entry"].get("blocker"),
            not has_high_security(r["entry"]),
            not r["critical"],
            not is_raised(r["entry"]),
            r["path"],
        )
    )
    return rows


def security_highlights(security, mapping):
    """Checklist risks and per-file security points, most severe first."""
    items = [
        {
            "severity": item.get("severity", CHECKLIST_RISK_SEVERITY),
            "where": SECURITY_CHECKS[key],
            "point": item["note"].strip(),
        }
        for key, item in security.items()
        if item.get("status") == "risk"
    ]
    for path in sorted(mapping):
        for p in mapping[path].get("security") or []:
            items.append({"severity": p["severity"], "where": path, "point": p["point"].strip()})
    rank = list(SEVERITIES)
    return sorted(items, key=lambda h: rank.index(h["severity"]))


def unique_entries(mapping):
    """Each notes entry once (a glob entry maps to many paths), keyed by its first path."""
    seen, out = set(), []
    for path in sorted(mapping):
        if id(mapping[path]) not in seen:
            seen.add(id(mapping[path]))
            out.append((path, mapping[path]))
    return out


def concern_rows(mapping, rows):
    """Files with open concerns, blockers first, in review order."""
    seen, out = set(), []
    for r in rows:
        e = r["entry"]
        if e.get("concerns") and id(e) not in seen:
            seen.add(id(e))
            out.append(r)
    return out


def open_concern_count(mapping):
    return sum(len(e.get("concerns") or []) for _, e in unique_entries(mapping))


def resolved_count(mapping):
    return sum(len(e.get("resolved") or []) for _, e in unique_entries(mapping))


def scenario_rows(scenarios):
    """Scenarios that need attention first: fail, gap, not run, then pass (notes order within)."""
    rank = list(SCENARIO_STATUSES)
    return sorted(scenarios, key=lambda s: rank.index(s["status"]))


def requirement_rows(tests):
    """One row per requirement: its scenarios, their tests and a coverage verdict (attention first).

    Requirements come from 'tests.requirements' (with titles; one that has no scenario is
    uncovered) plus any id derived from the scenarios when that list is left out.
    """
    scenarios = tests.get("scenarios") or []
    declared = {r["id"].strip(): r for r in tests.get("requirements") or []}
    order = list(declared)
    for s in scenarios:
        rid = requirement_of(s)
        if rid not in declared:
            declared[rid] = {"id": rid}
            order.append(rid)
    rows = []
    for rid in order:
        own = [s for s in scenarios if requirement_of(s) == rid]
        counts = {k: sum(1 for s in own if s["status"] == k) for k in SCENARIO_STATUSES}
        names = []
        for s in own:
            for t in s.get("tests") or []:
                if t.strip() not in names:
                    names.append(t.strip())
        if counts["fail"]:
            coverage = "failing"
        elif not own or counts["gap"] == len(own):
            coverage = "uncovered"
        elif counts["gap"] or counts["not-run"]:
            coverage = "partial"
        else:
            coverage = "covered"
        rows.append(
            {
                "id": rid,
                "title": (declared[rid].get("title") or "").strip(),
                "source": (declared[rid].get("source") or "").strip(),
                "change": REQUIREMENT_CHANGES.get(declared[rid].get("change"), "Updated"),
                "scenarios": own,
                "counts": counts,
                "tests": names,
                "coverage": coverage,
            }
        )
    rank = list(COVERAGE)
    return sorted(rows, key=lambda r: rank.index(r["coverage"]))


def related_tests(scenario):
    """What the Requirements view shows for a scenario: its one-line 'verifies' summary, else the test names."""
    verifies = (scenario.get("verifies") or "").strip()
    return [verifies] if verifies else [t.strip() for t in scenario.get("tests") or []]


def requirement_label(row):
    return f"{row['id']} — {row['title']}" if row["title"] else row["id"]


def requirement_summary(tests):
    rows = requirement_rows(tests)
    if not rows:
        return ""
    parts = [f"{sum(1 for r in rows if r['coverage'] == k)} {k}" for k in COVERAGE if any(r["coverage"] == k for r in rows)]
    return f"{len(rows)} — " + ", ".join(parts)


def mapping_rows(reqs):
    """Flat requirement -> scenario -> tests rows; a requirement without scenarios gets one empty row."""
    out = []
    for i, r in enumerate(reqs, start=1):
        own = r["scenarios"] or [None]
        for j, sc in enumerate(own):
            out.append((i, r, sc, j == 0, len(own)))
    return out


def attention_count(row):
    return sum(n for k, n in row["counts"].items() if k != "pass")


def scenario_counts(tests):
    scenarios = tests.get("scenarios") or []
    if not scenarios:
        return f"none — {tests['none'].strip()}"
    counts = {s: 0 for s in SCENARIO_COUNT_ORDER}
    for s in scenarios:
        counts[s["status"]] += 1
    parts = [f"{n} {s.replace('-', ' ')}" for s, n in counts.items() if n]
    return f"{len(scenarios)} — " + ", ".join(parts)


def file_counts(files):
    counts = {}
    for status, *_ in files:
        counts[status] = counts.get(status, 0) + 1
    return f"{len(files)} — " + ", ".join(f"{n} {s.lower()}" for s, n in sorted(counts.items()))


def facts(meta, notes, files, mapping):
    critical = sum(1 for _, e in unique_entries(mapping) if e.get("critical"))
    return [
        ("Branch", meta["branch"]),
        ("Base", meta["base"]),
        ("Head", meta["head"]),
        ("Pull request", meta.get("pr") or "(not opened yet)"),
        ("Generated", meta["generated"]),
        ("Files changed", file_counts(files)),
        ("Changed screens", screen_counts(meta.get("screen_rows") or screen_rows(files, notes.get("screens")))),
        ("Test scenarios", scenario_counts(notes["tests"])),
        *([("Requirements", requirement_summary(notes["tests"]))] if notes["tests"].get("scenarios") else []),
        ("Security highlights", str(len(security_highlights(notes["security"], mapping)))),
        ("Critical files", str(critical)),
        ("Open concerns", str(open_concern_count(mapping))),
        ("Resolved by agent", str(resolved_count(mapping))),
        ("Summary", meta["summary"]),
    ]


def bullets(points):
    return "\n".join(f"• {p.strip()}" for p in points)


def raised_cell(entry):
    parts = []
    if entry.get("security"):
        parts.append("Security:\n" + bullets(f"[{SEVERITIES[p['severity']]}] {p['point']}" for p in entry["security"]))
    if entry.get("concerns"):
        label = "Blocker:" if entry.get("blocker") else "Concerns:"
        parts.append(label + "\n" + bullets(entry["concerns"]))
    if entry.get("review"):
        parts.append("Review focus: " + entry["review"].strip())
    if entry.get("impact"):
        parts.append("Project impact:\n" + bullets(entry["impact"]))
    if entry.get("resolved"):
        parts.append("Resolved by agent:\n" + bullets(entry["resolved"]))
    return "\n".join(parts)


# ---------------------------------------------------------------- workbook


def build_workbook(meta, notes, files, mapping, out_path):
    try:
        from openpyxl import Workbook
        from openpyxl.styles import Alignment, Border, Font, PatternFill, Side
        from openpyxl.utils import get_column_letter
    except ImportError:
        die("openpyxl is required: python3 -m pip install openpyxl")

    wrap = Alignment(wrap_text=True, vertical="top")
    thin = Side(style="thin", color="D0D7DE")
    border = Border(left=thin, right=thin, top=thin, bottom=thin)
    header_font = Font(bold=True, color="FFFFFF")
    header_fill = PatternFill("solid", fgColor=HEADER_FILL)
    red_fill = PatternFill("solid", fgColor=RED_FILL)
    amber_fill = PatternFill("solid", fgColor=AMBER_FILL)
    green_fill = PatternFill("solid", fgColor=GREEN_FILL)
    alt_fill = PatternFill("solid", fgColor=ALT_FILL)
    rows = review_rows(files, mapping)

    def header_row(sheet, row, headers, widths):
        for col, (name, width) in enumerate(zip(headers, widths), start=1):
            cell = sheet.cell(row=row, column=col, value=name)
            cell.font = header_font
            cell.fill = header_fill
            cell.alignment = Alignment(vertical="center", wrap_text=True)
            cell.border = border
            sheet.column_dimensions[get_column_letter(col)].width = width

    wb = Workbook()

    # Sheet 1 — Summary
    ws = wb.active
    ws.title = "Summary"
    ws.column_dimensions["A"].width = 22
    ws.column_dimensions["B"].width = 110
    ws["A1"] = meta["title"]
    ws["A1"].font = Font(bold=True, size=16, color=HEADER_FILL)
    ws.merge_cells("A1:B1")
    row = 3
    for label, value in facts(meta, notes, files, mapping):
        ws.cell(row=row, column=1, value=label).font = Font(bold=True)
        ws.cell(row=row, column=1).alignment = Alignment(vertical="top")
        ws.cell(row=row, column=2, value=value).alignment = wrap
        row += 1
    if meta.get("impact"):
        row += 1
        ws.cell(row=row, column=1, value="Project impact").font = Font(bold=True, size=13, color=HEADER_FILL)
        row += 1
        for point in meta["impact"]:
            ws.cell(row=row, column=2, value=f"• {point}").alignment = wrap
            row += 1
    ws.cell(row=row + 1, column=1, value="Sheets").font = Font(bold=True)
    ws.cell(row=row + 1, column=2, value="Code changes — security, concerns, files. Changed screens — baselines added, updated or removed. Test cases — one row per scenario. Requirements — each requirement with its scenarios, tests and coverage.")

    # Sheet 2 — Test cases
    ts = wb.create_sheet("Test cases")
    header_row(ts, 1, TEST_HEADERS, [5, 30, 60, 60, 14])
    scenarios = scenario_rows(notes["tests"].get("scenarios") or [])
    if not scenarios:
        ts.cell(row=2, column=2, value=f"No test scenarios: {notes['tests']['none'].strip()}")
    labels = {r["id"]: requirement_label(r) for r in requirement_rows(notes["tests"])}
    for i, s in enumerate(scenarios, start=1):
        values = [i, labels[requirement_of(s)], s["id"] + " — " + s["scenario"], "\n".join(s.get("tests") or []), SCENARIO_STATUSES[s["status"]]]
        for col, value in enumerate(values, start=1):
            cell = ts.cell(row=i + 1, column=col, value=value)
            cell.alignment = wrap
            cell.border = border
            if s["status"] == "fail":
                cell.fill = red_fill
            elif s["status"] in ("gap", "not-run"):
                cell.fill = amber_fill
            elif i % 2 == 0:
                cell.fill = alt_fill
    ts.freeze_panes = "B2"
    ts.auto_filter.ref = f"A1:{get_column_letter(len(TEST_HEADERS))}{max(len(scenarios), 1) + 1}"
    ts.print_title_rows = "1:1"

    # Sheet — Requirements: requirement -> scenarios -> tests coverage matrix
    rs = wb.create_sheet("Requirements")
    header_row(rs, 1, REQUIREMENT_HEADERS, [5, 20, 36, 11, 44, 60, 16])
    reqs = requirement_rows(notes["tests"]) if scenarios else []
    if not reqs:
        rs.cell(row=2, column=2, value="No requirements: this PR has no test scenarios.")
    for n, (i, r, sc, first, span) in enumerate(mapping_rows(reqs), start=2):
        values = [
            i, r["id"], r["title"], r["change"],
            (sc["id"].strip() + " — " + sc["scenario"].strip()) if sc else "— no scenario",
            "\n".join(related_tests(sc)) if sc else "",
            COVERAGE[r["coverage"]],
        ]
        for col, value in enumerate(values, start=1):
            cell = rs.cell(row=n, column=col, value=value)
            cell.alignment = wrap
            cell.border = border
            if r["coverage"] == "failing":
                cell.fill = red_fill
            elif r["coverage"] in ("uncovered", "partial"):
                cell.fill = amber_fill
            elif i % 2 == 0:
                cell.fill = alt_fill
    mapped = max(len(mapping_rows(reqs)), 1)
    rs.freeze_panes = "C2"
    rs.auto_filter.ref = f"A1:{get_column_letter(len(REQUIREMENT_HEADERS))}{mapped + 1}"

    # Sheet 3 — Code changes: sections, then the file table
    cs = wb.create_sheet("Code changes")
    for col, width in enumerate([5, 48, 12, 14, 7, 7, 70], start=1):
        cs.column_dimensions[get_column_letter(col)].width = width
    row = 1

    def heading(text, color=RED_FONT):
        nonlocal row
        cs.cell(row=row, column=1, value=text).font = Font(bold=True, size=13, color=color)
        row += 1

    def line(label, text, fill=None, bold_label=True):
        nonlocal row
        label_cell = cs.cell(row=row, column=2, value=label)
        label_cell.font = Font(bold=bold_label, color=RED_FONT if fill in (red_fill, amber_fill) else None)
        label_cell.alignment = wrap
        cs.merge_cells(start_row=row, start_column=3, end_row=row, end_column=7)
        cell = cs.cell(row=row, column=3, value=text)
        cell.alignment = wrap
        for col in range(2, 8):
            if fill:
                cs.cell(row=row, column=col).fill = fill
        row += 1

    heading("Security highlights")
    highlights = security_highlights(notes["security"], mapping)
    if not highlights:
        line("—", "No security risk raised.", bold_label=False)
    for h in highlights:
        line(f"[{SEVERITIES[h['severity']]}] {h['where']}", h["point"], red_fill if h["severity"] == "high" else amber_fill)
    row += 1
    heading("Security checklist", HEADER_FILL)
    for key, label in SECURITY_CHECKS.items():
        item = notes["security"][key]
        fill = amber_fill if item["status"] == "risk" else None
        line(label, f"{CHECK_STATUSES[item['status']]}" + (f" — {item['note'].strip()}" if item.get("note") else ""), fill, False)
    row += 1
    heading("Review these first")
    critical = [(p, e) for p, e in unique_entries(mapping) if e.get("critical")]
    if not critical:
        line("—", "No file flagged critical.", bold_label=False)
    for path, e in critical:
        line(path, e["review"].strip(), red_fill)
    row += 1
    heading("Open concerns — for the fix")
    raised = concern_rows(mapping, rows)
    if not raised:
        line("—", "No open concerns.", bold_label=False)
    for r in raised:
        label = ("Blocker — " if r["entry"].get("blocker") else "") + r["path"]
        line(label, bullets(r["entry"]["concerns"]), amber_fill)
    resolved = [(p, e) for p, e in unique_entries(mapping) if e.get("resolved")]
    if resolved:
        row += 1
        heading("Resolved by agent", HEADER_FILL)
        for path, e in resolved:
            line(path, bullets(e["resolved"]), green_fill)
    if meta.get("impact"):
        row += 1
        heading("Project impact", HEADER_FILL)
        for point in meta["impact"]:
            line("•", point, bold_label=False)
    row += 1
    table_top = row
    header_row(cs, table_top, FILE_HEADERS, [5, 48, 12, 14, 7, 7, 70])
    for i, r in enumerate(rows, start=1):
        shown_path = f"{r['path']}\n(from {r['old']})" if r["old"] else r["path"]
        values = [i, shown_path, r["status"], r["module"], r["added"], r["deleted"], raised_cell(r["entry"])]
        for col, value in enumerate(values, start=1):
            cell = cs.cell(row=table_top + i, column=col, value=value)
            cell.alignment = wrap
            cell.border = border
            if r["critical"] or r["entry"].get("blocker") or has_high_security(r["entry"]):
                cell.fill = red_fill
                if col in (2, 7):
                    cell.font = Font(bold=True, color=RED_FONT)
            elif is_raised(r["entry"]):
                cell.fill = amber_fill
            elif i % 2 == 0:
                cell.fill = alt_fill
    cs.auto_filter.ref = f"A{table_top}:{get_column_letter(len(FILE_HEADERS))}{table_top + len(rows)}"

    # Sheet 4 — Changed screens (images are on the page; the sheet lists them)
    ss = wb.create_sheet("Changed screens")
    header_row(ss, 1, SCREEN_HEADERS, [5, 22, 30, 11, 70, 60])
    shots = meta.get("screen_rows") or screen_rows(files, notes.get("screens"))
    if not shots:
        ss.cell(row=2, column=2, value="No screenshot baseline changed.")
    for i, r in enumerate(shots, start=1):
        values = [i, r["screen"], r["state"], r["change"], r["description"], r["path"]]
        for col, value in enumerate(values, start=1):
            cell = ss.cell(row=i + 1, column=col, value=value)
            cell.alignment = wrap
            cell.border = border
            if r["change"] == "Removed":
                cell.fill = amber_fill
            elif i % 2 == 0:
                cell.fill = alt_fill
    ss.freeze_panes = "B2"
    ss.auto_filter.ref = f"A1:{get_column_letter(len(SCREEN_HEADERS))}{max(len(shots), 1) + 1}"
    wb.move_sheet("Test cases", offset=3)  # review order: Summary, Code changes, Changed screens, Test cases, Requirements
    wb.move_sheet("Requirements", offset=3)

    # Printed or exported to PDF, each sheet fits one page wide in landscape.
    for sheet in (ws, ts, rs, cs, ss):
        sheet.page_setup.orientation = "landscape"
        sheet.page_setup.fitToWidth = 1
        sheet.page_setup.fitToHeight = 0
        sheet.sheet_properties.pageSetUpPr.fitToPage = True

    out_path.parent.mkdir(parents=True, exist_ok=True)
    wb.save(out_path)


# ---------------------------------------------------------------- page

PAGE_TEMPLATE = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>__TITLE__</title>
<style>
  :root { --navy:#01579B; --ink:#212121; --muted:#5f6368; --line:#d0d7de; --red:#fde2e1; --amber:#fff1d6; --green:#e8f5e9; --redink:#9b1c1c; --alt:#f5f7fa; }
  * { box-sizing: border-box; }
  body { margin: 0; font: 14px/1.45 system-ui, -apple-system, "Segoe UI", Roboto, sans-serif; color: var(--ink); background: #fff; }
  main { max-width: 1280px; margin: 0 auto; padding: 24px 20px 48px; }
  h1 { margin: 0 0 4px; font-size: 22px; color: var(--navy); }
  h2 { margin: 28px 0 10px; font-size: 16px; }
  .bar { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; justify-content: space-between; }
  .meta { display: grid; grid-template-columns: max-content 1fr; gap: 4px 16px; margin: 16px 0; }
  .meta dt { font-weight: 600; color: var(--muted); }
  .meta dd { margin: 0; word-break: break-word; }
  .meta dd.summary { white-space: pre-line; }
  button { font: inherit; font-weight: 600; padding: 8px 14px; border-radius: 8px; border: 1px solid var(--navy); background: var(--navy); color: #fff; cursor: pointer; min-height: 40px; }
  button.secondary { background: #fff; color: var(--navy); }
  button[hidden] { display: none; }
  #status { color: var(--muted); font-size: 13px; }
  [role=tablist] { display: flex; gap: 4px; border-bottom: 2px solid var(--line); margin-top: 24px; }
  [role=tab] { background: #fff; color: var(--muted); border: 0; border-bottom: 3px solid transparent; border-radius: 0; margin-bottom: -2px; padding: 10px 16px; }
  [role=tab][aria-selected=true] { color: var(--navy); border-bottom-color: var(--navy); }
  [role=tab]:focus-visible { outline: 2px solid var(--navy); outline-offset: 2px; }
  .cards { list-style: none; padding: 0; margin: 0; display: grid; gap: 8px; }
  .cards > li { border-radius: 8px; padding: 10px 12px; background: var(--alt); }
  .cards > li.red { background: var(--red); }
  .cards > li.amber { background: var(--amber); }
  .cards > li.green { background: var(--green); }
  .cards .where { font-weight: 700; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 13px; overflow-wrap: anywhere; }
  .cards > li.red .where, .cards > li.amber .where { color: var(--redink); }
  .cards ul, td ul { margin: 4px 0 0; padding-left: 18px; }
  .sev { display: inline-block; font-size: 12px; font-weight: 700; border-radius: 4px; padding: 0 6px; margin-right: 6px; color: #fff; background: var(--redink); }
  .sev.medium { background: #b26a00; }
  .sev.low { background: var(--muted); }
  .checklist { display: grid; grid-template-columns: max-content max-content 1fr; gap: 6px 16px; margin: 0; }
  .checklist .risk { color: var(--redink); font-weight: 700; }
  .checklist .untouched { color: var(--muted); }
  .impact-list { margin: 0; padding-left: 20px; }
  .counts { color: var(--muted); }
  .table-box { overflow-x: auto; border: 1px solid var(--line); border-radius: 8px; }
  table { border-collapse: collapse; width: 100%; min-width: 900px; }
  th, td { text-align: left; vertical-align: top; padding: 8px 10px; border-bottom: 1px solid var(--line); }
  th { position: sticky; top: 0; background: var(--navy); color: #fff; font-weight: 600; }
  tbody tr:nth-child(even) td { background: var(--alt); }
  tbody tr.red td { background: var(--red); }
  tbody tr.amber td { background: var(--amber); }
  td.req { font-weight: 600; }
  td.req small { display: block; font-weight: 400; color: var(--muted); }
  td.path, td.tests { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12.5px; overflow-wrap: anywhere; }
  td.path { min-width: 200px; max-width: 320px; }
  td.num { text-align: right; white-space: nowrap; }
  td .label { font-weight: 600; margin-top: 4px; }
  .old { display: block; color: var(--muted); }
  .legend { display: flex; flex-wrap: wrap; gap: 12px; font-size: 13px; color: var(--muted); margin: 8px 0; }
  .screen-group { margin: 20px 0 28px; }
  .screen-group h2 { margin: 0 0 2px; }
  .screen-group > p { margin: 0 0 10px; color: var(--muted); }
  .shots { display: grid; grid-template-columns: repeat(auto-fill, minmax(min(100%, 300px), 1fr)); gap: 14px; }
  .shot { border: 1px solid var(--line); border-radius: 8px; padding: 10px; background: #fff; }
  .shot .head { display: flex; justify-content: space-between; gap: 8px; align-items: baseline; margin-bottom: 6px; }
  .shot .state { font-weight: 600; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 13px; overflow-wrap: anywhere; }
  .badge { font-size: 12px; font-weight: 700; border-radius: 4px; padding: 1px 6px; white-space: nowrap; }
  .badge.Created { background: var(--green); color: #1b5e20; }
  .badge.Updated { background: #e3f2fd; color: var(--navy); }
  .badge.Removed { background: var(--amber); color: var(--redink); }
  .pair { display: grid; grid-template-columns: repeat(auto-fit, minmax(120px, 1fr)); gap: 8px; }
  .pair figure { margin: 0; }
  .pair figcaption { font-size: 12px; color: var(--muted); }
  .pair img { width: 100%; height: auto; border: 1px solid var(--line); border-radius: 6px; display: block; }
  .overview { max-width: 760px; }
  .overview h2 { margin: 26px 0 8px; font-size: 17px; color: var(--navy); }
  .overview h2:first-child { margin-top: 18px; }
  .overview p { margin: 0 0 8px; }
  .overview ul { margin: 0 0 8px; padding-left: 20px; }
  .overview li { margin: 3px 0; }
  .overview .note { color: var(--muted); }
  .overview .ok { color: #1b5e20; font-weight: 600; }
  .overview .warn { color: var(--redink); font-weight: 600; }
  .overview code { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12.5px; overflow-wrap: anywhere; }
  .overview .thumbs { display: flex; flex-wrap: wrap; gap: 10px; margin: 8px 0; }
  .overview .thumbs img { height: 220px; width: auto; border: 1px solid var(--line); border-radius: 6px; display: block; }
  .overview .thumbs figcaption { font-size: 12px; color: var(--muted); max-width: 110px; }
  details.facts { margin-top: 28px; border-top: 1px solid var(--line); padding-top: 10px; }
  details.facts summary { cursor: pointer; font-weight: 600; color: var(--muted); }
  .swatch { display: inline-block; width: 12px; height: 12px; border-radius: 3px; vertical-align: -1px; margin-right: 4px; }
</style>
</head>
<body>
<main>
  <div class="bar">
    <div>
      <h1 id="title"></h1>
      <div id="status"></div>
    </div>
    <button id="download" type="button" hidden>Download .xlsx</button>
  </div>
  <div role="tablist" aria-label="Reports">
    <button role="tab" id="tab-overview" aria-controls="panel-overview" aria-selected="true">Overview</button>
    <button role="tab" id="tab-code" aria-controls="panel-code" aria-selected="false" tabindex="-1">Code changes</button>
    <button role="tab" id="tab-screens" aria-controls="panel-screens" aria-selected="false" tabindex="-1">Changed screens</button>
    <button role="tab" id="tab-tests" aria-controls="panel-tests" aria-selected="false" tabindex="-1">Test cases</button>
  </div>
  <section role="tabpanel" id="panel-overview" aria-labelledby="tab-overview">
    <div id="overview" class="overview"></div>
    <details class="facts">
      <summary>Technical details</summary>
      <dl class="meta" id="meta"></dl>
    </details>
  </section>
  <section role="tabpanel" id="panel-screens" aria-labelledby="tab-screens" hidden>
    <p class="counts" id="screen-counts"></p>
    <div id="screen-groups"></div>
  </section>
  <section role="tabpanel" id="panel-tests" aria-labelledby="tab-tests" hidden>
    <h2>Needs attention</h2>
    <ul class="cards" id="attention"></ul>
    <section id="requirements-section" hidden>
      <h2>Requirements added or updated</h2>
      <p class="counts" id="requirement-counts"></p>
      <div class="table-box">
        <table>
          <thead><tr><th>#</th><th>Requirement</th><th>Change</th><th>Scenario</th><th>Related test cases</th><th>Coverage</th></tr></thead>
          <tbody id="requirements"></tbody>
        </table>
      </div>
    </section>
  </section>
  <section role="tabpanel" id="panel-code" aria-labelledby="tab-code" hidden>
    <h2>Security highlights</h2>
    <ul class="cards" id="highlights"></ul>
    <h2>Security checklist</h2>
    <dl class="checklist" id="checklist"></dl>
    <h2>Review these first</h2>
    <ul class="cards" id="critical"></ul>
    <h2>Open concerns — for the fix</h2>
    <ul class="cards" id="concerns"></ul>
    <section id="resolved-section" hidden>
      <h2>Resolved by agent</h2>
      <ul class="cards" id="resolved"></ul>
    </section>
    <div class="bar">
      <h2 id="files-heading">Files</h2>
      <button id="toggle" type="button" class="secondary" aria-pressed="false">Show raised only</button>
    </div>
    <p class="legend"><span><span class="swatch" style="background: var(--red)"></span>Critical, blocker or high-severity security</span><span><span class="swatch" style="background: var(--amber)"></span>Concern or security point raised</span></p>
    <div class="table-box">
      <table>
        <thead><tr><th>#</th><th>Path</th><th>Change</th><th>Module</th><th>+</th><th>&minus;</th><th>Raised</th></tr></thead>
        <tbody id="rows"></tbody>
      </table>
    </div>
  </section>
</main>
<script id="review-data" type="application/json">__DATA__</script>
<script>
(function () {
  var data = JSON.parse(document.getElementById("review-data").textContent);
  function el(tag, text, cls) {
    var node = document.createElement(tag);
    if (text !== undefined && text !== null) node.textContent = String(text);
    if (cls) node.className = cls;
    return node;
  }
  function list(points) {
    var ul = el("ul");
    points.forEach(function (p) { ul.appendChild(el("li", p)); });
    return ul;
  }
  function card(where, body, cls, sev) {
    var li = el("li", null, cls);
    var head = el("div", null, "where");
    if (sev) head.appendChild(el("span", data.severities[sev], "sev " + sev));
    head.appendChild(document.createTextNode(where));
    li.appendChild(head);
    li.appendChild(typeof body === "string" ? el("div", body) : body);
    return li;
  }
  function fill(id, items, empty) {
    var node = document.getElementById(id);
    if (!items.length) node.appendChild(el("li", empty));
    items.forEach(function (item) { node.appendChild(item); });
  }

  document.getElementById("title").textContent = data.meta.title;
  var meta = document.getElementById("meta");
  data.meta.facts.forEach(function (pair) {
    meta.appendChild(el("dt", pair[0]));
    meta.appendChild(el("dd", pair[1], pair[0] === "Summary" ? "summary" : null));
  });
  (function () {
    var o = data.overview, box = document.getElementById("overview");
    function section(title) { box.appendChild(el("h2", title)); }
    function bullets(points, tag) {
      var ul = el("ul");
      points.forEach(function (p) { ul.appendChild(el("li", p)); });
      box.appendChild(ul);
    }
    function codeLine(path, text) {
      var li = el("li");
      li.appendChild(el("code", path));
      if (text) li.appendChild(document.createTextNode(" — " + text));
      return li;
    }
    section("What this PR does");
    box.appendChild(el("p", o.description));
    if (o.notIncluded) { var ni = el("p", null, "note"); ni.appendChild(el("strong", "Not included: ")); ni.appendChild(document.createTextNode(o.notIncluded)); box.appendChild(ni); }
    if (o.keyPoints.length) { section("Key points"); bullets(o.keyPoints); }
    if (data.screens.length) {
      section("What users will see");
      var thumbs = el("div", null, "thumbs"), shown = 0;
      var plain = data.screens.filter(function (s) { return !/(dark|font[0-9]+|landscape|compact)$/.test(s.state); });
      (plain.length ? plain : data.screens).forEach(function (s) {
        var src = s.after || s.before;
        if (!src || shown >= 6) return;
        shown++;
        var fig = el("figure"); fig.style.margin = "0";
        var img = el("img"); img.src = src; img.loading = "lazy"; img.alt = s.screen + " " + s.state;
        fig.appendChild(img); fig.appendChild(el("figcaption", s.state.replace(/^[a-z]+_/, "").replace(/_/g, " ")));
        thumbs.appendChild(fig);
      });
      box.appendChild(thumbs);
      box.appendChild(el("p", "Changed screenshots: " + data.screenCounts + ". The Changed screens tab shows every state, before and after.", "note"));
    }
    section("What it touches");
    var ul = el("ul");
    o.modules.forEach(function (m) { ul.appendChild(codeLine(m.name, m.files + (m.files === 1 ? " file" : " files")))});
    box.appendChild(ul);
    if (o.impact.length) { box.appendChild(el("p", "Effects on the rest of the project:")); bullets(o.impact); }
    if (o.lookFirst.length) {
      box.appendChild(el("p", "Worth a close look first:"));
      var lf = el("ul");
      o.lookFirst.forEach(function (f) { lf.appendChild(codeLine(f.path, f.review)); });
      box.appendChild(lf);
    }
    section("Other things to know");
    var priv = el("p");
    priv.appendChild(el("strong", "Privacy and security: "));
    if (!o.securityTouched.length) {
      priv.appendChild(el("span", "nothing changes — PIN lock, export, storage, network, permissions, secrets, logs and dependencies are all untouched.", "ok"));
      box.appendChild(priv);
    } else {
      box.appendChild(priv);
      var sl = el("ul");
      o.securityTouched.forEach(function (c) {
        var li = el("li");
        li.appendChild(el("span", c.label + (c.status === "risk" ? " (risk): " : ": "), c.status === "risk" ? "warn" : "ok"));
        li.appendChild(document.createTextNode(c.note));
        sl.appendChild(li);
      });
      box.appendChild(sl);
      box.appendChild(el("p", "Not touched: " + o.securityUntouched.join(", ") + ".", "note"));
    }
    var hl = data.highlights.length;
    if (hl) box.appendChild(el("p", hl + " security highlight" + (hl === 1 ? "" : "s") + " need your decision — see Code changes.", "warn"));
    var rk = el("p"); rk.appendChild(el("strong", "Risks and open points: "));
    if (!o.risks.length && !o.openConcerns.length) rk.appendChild(document.createTextNode("none raised."));
    box.appendChild(rk);
    if (o.risks.length) bullets(o.risks);
    if (o.openConcerns.length) {
      var oc = el("ul");
      o.openConcerns.forEach(function (c) { c.points.forEach(function (pt) { oc.appendChild(codeLine(c.path, (c.blocker ? "must fix before merge: " : "") + pt)); }); });
      box.appendChild(oc);
    }
    if (o.resolved) box.appendChild(el("p", o.resolved + " review point" + (o.resolved === 1 ? " was" : "s were") + " already fixed by the agent.", "note"));
    var ch = el("p"); ch.appendChild(el("strong", "How it was checked: "));
    ch.appendChild(document.createTextNode(o.checks + (o.checked ? " " + o.checked : "")));
    box.appendChild(ch);
  })();

  // Test cases
  var attention = data.scenarios.filter(function (s) { return s.status !== "pass"; });
  fill("attention", attention.map(function (s) {
    var body = el("div");
    body.appendChild(el("div", s.outcome + " — " + s.scenario));
    return card(s.id, body, s.status === "fail" ? "red" : "amber");
  }), data.testsNone ? "No test scenarios: " + data.testsNone : "Every scenario passes.");
  if (data.requirements.length) {
    document.getElementById("requirements-section").hidden = false;
    document.getElementById("requirement-counts").textContent = data.requirementCounts + " · test cases: " + data.scenarioCounts;
    var reqBody = document.getElementById("requirements");
    data.requirements.forEach(function (r, i) {
      var tone = r.coverage === "failing" ? "red" : (r.coverage === "covered" ? null : "amber");
      var rows = r.mapping.length ? r.mapping : [{scenario: "— no scenario", tests: []}];
      rows.forEach(function (m, j) {
        var tr = el("tr", null, tone);
        if (j === 0) {
          var span = function (td) { td.rowSpan = rows.length; return td; };
          tr.appendChild(span(el("td", i + 1, "num")));
          var name = span(el("td", r.id, "req"));
          if (r.title) { name.appendChild(el("small", r.title)); }
          tr.appendChild(name);
          tr.appendChild(span(el("td", r.change)));
        }
        tr.appendChild(el("td", m.scenario));
        var tests = el("td", null, "verifies");
        tests.appendChild(list(m.tests));
        tr.appendChild(tests);
        if (j === 0) { var cov = el("td", r.label); cov.rowSpan = rows.length; tr.appendChild(cov); }
        reqBody.appendChild(tr);
      });
    });
  }
  // Code changes
  fill("highlights", data.highlights.map(function (h) {
    return card(h.where, h.point, h.severity === "high" ? "red" : "amber", h.severity);
  }), "No security risk raised.");
  var checklist = document.getElementById("checklist");
  data.checklist.forEach(function (c) {
    checklist.appendChild(el("dt", c.label));
    checklist.appendChild(el("dd", c.statusLabel, c.status));
    checklist.appendChild(el("dd", c.note || ""));
  });
  fill("critical", data.files.filter(function (f) { return f.critical; }).map(function (f) {
    return card(f.path, f.review, "red");
  }), "No file flagged critical.");
  fill("concerns", data.files.filter(function (f) { return f.concerns.length && f.firstOfEntry; }).map(function (f) {
    return card((f.blocker ? "Blocker — " : "") + f.path, list(f.concerns), "amber");
  }), "No open concerns.");
  var resolvedFiles = data.files.filter(function (f) { return f.resolved.length && f.firstOfEntry; });
  if (resolvedFiles.length) {
    fill("resolved", resolvedFiles.map(function (f) { return card(f.path, list(f.resolved), "green"); }), "");
    document.getElementById("resolved-section").hidden = false;
  }
  var rows = document.getElementById("rows");
  data.files.forEach(function (f) {
    var tr = el("tr", null, f.tone);
    tr.dataset.raised = f.tone ? "1" : "";
    tr.appendChild(el("td", f.index, "num"));
    var path = el("td", f.path, "path");
    if (f.old) path.appendChild(el("span", "from " + f.old, "old"));
    tr.appendChild(path);
    tr.appendChild(el("td", f.status));
    tr.appendChild(el("td", f.module));
    tr.appendChild(el("td", f.added, "num"));
    tr.appendChild(el("td", f.deleted, "num"));
    var raised = el("td");
    if (f.security.length) {
      raised.appendChild(el("div", "Security", "label"));
      raised.appendChild(list(f.security.map(function (p) { return "[" + data.severities[p.severity] + "] " + p.point; })));
    }
    if (f.concerns.length) {
      raised.appendChild(el("div", f.blocker ? "Blocker" : "Concerns", "label"));
      raised.appendChild(list(f.concerns));
    }
    if (f.review) { raised.appendChild(el("div", "Review focus", "label")); raised.appendChild(el("div", f.review)); }
    if (f.impact.length) { raised.appendChild(el("div", "Project impact", "label")); raised.appendChild(list(f.impact)); }
    if (f.resolved.length) { raised.appendChild(el("div", "Resolved by agent", "label")); raised.appendChild(list(f.resolved)); }
    tr.appendChild(raised);
    rows.appendChild(tr);
  });
  document.getElementById("files-heading").textContent = "Files (" + data.files.length + ")";
  var toggle = document.getElementById("toggle");
  toggle.addEventListener("click", function () {
    var only = toggle.getAttribute("aria-pressed") !== "true";
    toggle.setAttribute("aria-pressed", only ? "true" : "false");
    toggle.textContent = only ? "Show all files" : "Show raised only";
    Array.prototype.forEach.call(rows.children, function (tr) { tr.hidden = only && !tr.dataset.raised; });
  });

  // Changed screens
  document.getElementById("screen-counts").textContent = "Changed screens: " + data.screenCounts;
  var groupsBox = document.getElementById("screen-groups");
  var groups = [];
  data.screens.forEach(function (s) {
    var last = groups[groups.length - 1];
    if (!last || last.name !== s.screen) groups.push(last = { name: s.screen, items: [] });
    last.items.push(s);
  });
  if (!groups.length) groupsBox.appendChild(el("p", "No screenshot baseline changed in this PR."));
  groups.forEach(function (g) {
    var box = el("section", null, "screen-group");
    box.appendChild(el("h2", g.name + " (" + g.items.length + ")"));
    var descriptions = g.items.map(function (s) { return s.description; }).filter(function (d, i, a) { return a.indexOf(d) === i; });
    if (descriptions.length === 1) box.appendChild(el("p", descriptions[0]));
    var grid = el("div", null, "shots");
    g.items.forEach(function (s) {
      var card = el("article", null, "shot");
      var head = el("div", null, "head");
      head.appendChild(el("span", s.state, "state"));
      head.appendChild(el("span", s.change, "badge " + s.change));
      card.appendChild(head);
      if (descriptions.length > 1) card.appendChild(el("p", s.description));
      var pair = el("div", null, "pair");
      [["before", "Before"], ["after", s.change === "Created" ? "New" : "After"]].forEach(function (side) {
        if (!s[side[0]]) return;
        var fig = el("figure");
        var link = el("a");
        link.href = s[side[0]];
        var img = el("img");
        img.src = s[side[0]];
        img.loading = "lazy";
        img.alt = s.screen + " " + s.state + " — " + side[1].toLowerCase();
        link.appendChild(img);
        fig.appendChild(link);
        fig.appendChild(el("figcaption", side[1]));
        pair.appendChild(fig);
      });
      card.appendChild(pair);
      grid.appendChild(card);
    });
    box.appendChild(grid);
    groupsBox.appendChild(box);
  });

  // Tabs
  var tabs = Array.prototype.slice.call(document.querySelectorAll("[role=tab]"));
  function select(tab) {
    tabs.forEach(function (t) {
      var on = t === tab;
      t.setAttribute("aria-selected", on ? "true" : "false");
      t.tabIndex = on ? 0 : -1;
      document.getElementById(t.getAttribute("aria-controls")).hidden = !on;
    });
    tab.focus();
  }
  tabs.forEach(function (tab, i) {
    tab.addEventListener("click", function () { select(tab); });
    tab.addEventListener("keydown", function (e) {
      if (e.key === "ArrowRight" || e.key === "ArrowLeft") {
        select(tabs[(i + (e.key === "ArrowRight" ? 1 : tabs.length - 1)) % tabs.length]);
        e.preventDefault();
      }
    });
  });

  var status = document.getElementById("status");
  var button = document.getElementById("download");
  if (window.claude && typeof window.claude.use === "function") {
    window.claude.use("downloads").then(function (downloads) {
      if (!downloads) return;
      button.hidden = false;
      button.addEventListener("click", function () {
        status.textContent = "";
        var binary = atob(data.meta.xlsxBase64);
        var bytes = new Uint8Array(binary.length);
        for (var i = 0; i < binary.length; i++) bytes[i] = binary.charCodeAt(i);
        downloads.save({ filename: data.meta.xlsx, data: bytes }).then(function () {
          status.textContent = "Workbook saved.";
        }, function (err) {
          if (err && err.code === "declined") return;
          if (err && (err.code === "host_unavailable" || err.code === "unavailable")) button.hidden = true;
          status.textContent = "Could not save the workbook" + (err && err.message ? ": " + err.message : ".");
        });
      });
    });
  }
})();
</script>
</body>
</html>
"""


def overview_data(meta, notes, files, mapping):
    """The plain-language opening page: what it does, key points, what it touches, other things to know."""
    ov = notes.get("overview") or {}
    modules = {}
    for _, path, *_ in files:
        if is_screenshot(path):
            continue
        modules[module_of(path)] = modules.get(module_of(path), 0) + 1
    touched = [
        {"label": label, "status": notes["security"][key]["status"], "note": (notes["security"][key].get("note") or "").strip()}
        for key, label in SECURITY_CHECKS.items()
        if notes["security"][key]["status"] != "untouched"
    ]
    untouched = [label for key, label in SECURITY_CHECKS.items() if notes["security"][key]["status"] == "untouched"]
    entries = unique_entries(mapping)
    tests = notes["tests"]
    scenarios = tests.get("scenarios") or []
    passed = sum(1 for sc in scenarios if sc["status"] == "pass")
    if scenarios:
        checks = f"{passed} of {len(scenarios)} test scenarios pass."
    else:
        checks = f"No test surface: {(tests.get('none') or '').strip()}"
    return {
        "description": meta["summary"].strip(),
        "notIncluded": (ov.get("not_included") or "").strip(),
        "keyPoints": [p.strip() for p in ov.get("key_points") or []],
        "modules": [{"name": n, "files": c} for n, c in sorted(modules.items(), key=lambda kv: (-kv[1], kv[0]))],
        "impact": meta.get("impact") or [],
        "lookFirst": [{"path": path, "review": (e.get("review") or "").strip()} for path, e in entries if e.get("critical")],
        "securityTouched": touched,
        "securityUntouched": untouched,
        "risks": [p.strip() for p in ov.get("risks") or []],
        "openConcerns": [{"path": path, "points": [c.strip() for c in e["concerns"]], "blocker": bool(e.get("blocker"))} for path, e in entries if e.get("concerns")],
        "resolved": sum(len(e.get("resolved") or []) for _, e in entries),
        "checks": checks,
        "checked": (ov.get("checked") or "").strip(),
    }


def write_page(meta, notes, files, mapping, page_path, xlsx_path):
    # Artifacts don't serve .xlsx files, so the workbook travels inside the page for its download button.
    seen = set()
    file_rows = []
    for i, r in enumerate(review_rows(files, mapping), start=1):
        e = r["entry"]
        first = id(e) not in seen
        seen.add(id(e))
        tone = "red" if (r["critical"] or e.get("blocker") or has_high_security(e)) else ("amber" if is_raised(e) else None)
        file_rows.append(
            {
                "index": i,
                "path": r["path"],
                "old": r["old"],
                "status": r["status"],
                "module": r["module"],
                "added": r["added"],
                "deleted": r["deleted"],
                "tone": tone,
                "firstOfEntry": first,
                "critical": r["critical"] and first,
                "blocker": bool(e.get("blocker")),
                "review": (e.get("review") or "").strip(),
                "security": [{"severity": p["severity"], "point": p["point"].strip()} for p in e.get("security") or []],
                "concerns": [c.strip() for c in e.get("concerns") or []],
                "resolved": [c.strip() for c in e.get("resolved") or []],
                "impact": [c.strip() for c in e.get("impact") or []],
            }
        )
    data = {
        "overview": overview_data(meta, notes, files, mapping),
        "meta": {
            "title": meta["title"],
            "xlsx": xlsx_path.name,
            "impact": meta.get("impact") or [],
            "xlsxBase64": base64.b64encode(xlsx_path.read_bytes()).decode("ascii"),
            "facts": [list(f) for f in facts(meta, notes, files, mapping)],
        },
        "severities": SEVERITIES,
        "screenCounts": screen_counts(meta.get("screen_rows") or screen_rows(files, notes.get("screens"))),
        "screens": [
            {k: r.get(k) for k in ("screen", "state", "change", "description", "path", "before", "after")}
            for r in (meta.get("screen_rows") or screen_rows(files, notes.get("screens")))
        ],
        "scenarioCounts": scenario_counts(notes["tests"]),
        "requirementCounts": requirement_summary(notes["tests"]),
        "requirements": [
            {
                "id": r["id"],
                "title": r["title"],
                "source": r["source"],
                "change": r["change"],
                "mapping": [
                    {"scenario": f"{x['id'].strip()} — {x['scenario'].strip()} ({SCENARIO_STATUSES[x['status']]})", "tests": related_tests(x)}
                    for x in r["scenarios"]
                ],
                "coverage": r["coverage"],
                "label": COVERAGE[r["coverage"]],
            }
            for r in (requirement_rows(notes["tests"]) if notes["tests"].get("scenarios") else [])
        ],
        "testsNone": (notes["tests"].get("none") or "").strip(),
        "scenarios": [
            {
                "id": s["id"].strip(),
                "requirement": requirement_of(s),
                "scenario": s["scenario"].strip(),
                
                "tests": [t.strip() for t in s.get("tests") or []],
                "status": s["status"],
                "outcome": SCENARIO_STATUSES[s["status"]],
            }
            for s in scenario_rows(notes["tests"].get("scenarios") or [])
        ],
        "highlights": security_highlights(notes["security"], mapping),
        "checklist": [
            {
                "label": label,
                "status": notes["security"][key]["status"],
                "statusLabel": CHECK_STATUSES[notes["security"][key]["status"]],
                "note": (notes["security"][key].get("note") or "").strip(),
            }
            for key, label in SECURITY_CHECKS.items()
        ],
        "files": file_rows,
    }
    payload = json.dumps(data, ensure_ascii=False).replace("<", "\\u003c")
    title = f"PR Report: {meta['branch']}".replace("&", "&amp;").replace("<", "&lt;")
    page_path.write_text(PAGE_TEMPLATE.replace("__TITLE__", title).replace("__DATA__", payload), encoding="utf-8")


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--base", default=DEFAULT_BASE, help="PR base branch (default: %(default)s)")
    parser.add_argument("--head", default="HEAD")
    parser.add_argument("--notes", help="notes JSON (default: docs/pr-reviews/<branch-slug>.json)")
    parser.add_argument("--out-dir", help="output folder (default: build/pr-reviews/<branch-slug>/)")
    parser.add_argument("--pr", help="PR URL, once it exists")
    parser.add_argument("--template", action="store_true", help="print a notes skeleton and exit")
    args = parser.parse_args()

    branch = git("rev-parse", "--abbrev-ref", args.head).strip()
    slug = branch_slug(branch)
    notes_path = Path(args.notes) if args.notes else NOTES_DIR / f"{slug}.json"
    out_dir = Path(args.out_dir) if args.out_dir else BUILD_DIR / slug
    out_path = out_dir / f"{slug}.xlsx"
    # The notes describe the PR; they are not part of the change being reviewed.
    exclude = {
        str(p.resolve().relative_to(ROOT))
        for p in (NOTES_DIR / f"{slug}.json", notes_path)
        if p.resolve().is_relative_to(ROOT)
    }

    base_ref = resolve_base(args.base)
    files = changed_files(base_ref, args.head, exclude)
    if not files:
        die(f"no changes between {base_ref} and {args.head}")

    if args.template:
        print(json.dumps(template_notes(files, branch), indent=2, ensure_ascii=False))
        return

    if not notes_path.exists():
        die(f"notes file missing: {notes_path}\n  start one with: python3 scripts/pr-review-sheet.py --template > {notes_path}")
    notes = json.loads(notes_path.read_text(encoding="utf-8"))
    mapping, problems = validate_notes(notes, files)
    if problems:
        die("\n  ".join(["notes are incomplete:", *problems]))

    meta = {
        "title": notes["title"],
        "summary": notes["summary"],
        "impact": [str(i).strip() for i in (notes.get("impact") or [])],
        "branch": branch,
        "base": base_ref,
        "head": git("rev-parse", "--short", args.head).strip(),
        "pr": args.pr or notes.get("pr"),
        "generated": datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC"),
    }
    if out_dir.exists():
        shutil.rmtree(out_dir / "screens", ignore_errors=True)
    out_dir.mkdir(parents=True, exist_ok=True)
    meta["screen_rows"] = screen_rows(files, notes.get("screens"))
    images = write_screen_images(base_ref, args.head, meta["screen_rows"], out_dir)
    build_workbook(meta, notes, files, mapping, out_path)
    write_page(meta, notes, files, mapping, out_dir / "index.html", out_path)
    (out_dir / "publish-files.txt").write_text("\n".join(["index.html", *images]) + "\n", encoding="utf-8")
    critical = sum(1 for _, e in unique_entries(mapping) if e.get("critical"))
    shown = out_dir.resolve().relative_to(ROOT) if out_dir.resolve().is_relative_to(ROOT) else out_dir
    print(
        f"pr-review-sheet: wrote {shown}/ ({out_path.name}, index.html) — {len(files)} files, "
        f"{len(security_highlights(notes['security'], mapping))} security highlight(s), {critical} critical, "
        f"{open_concern_count(mapping)} open concern(s), {resolved_count(mapping)} auto-resolved; "
        f"changed screens: {screen_counts(meta['screen_rows'])}; test scenarios: {scenario_counts(notes['tests'])}"
    )
    print(f"  publish files ({1 + len(images)}): listed in {shown}/publish-files.txt — index.html plus screens/…")
    print(f"  artifact title: {artifact_title(branch, meta['pr'])}")


if __name__ == "__main__":
    main()
