#!/usr/bin/env python3
"""
PR review sheet — build docs/pr-reviews/<branch-slug>.xlsx for every PR (AGENTS.md Step 7.2).

The file list comes from git, never from memory: every file changed between the PR base and HEAD
(added, modified, deleted, renamed) gets one row. Summaries and critical flags come from a notes
file the agent writes, docs/pr-reviews/<branch-slug>.json:

    {
      "title": "Open the Notifications screen from the Home bell",
      "summary": "One paragraph on what the PR does and why.",
      "files": {
        "app/src/main/.../ExpenseApp.kt": {
          "summary": "Adds the showNotifications overlay flag and renders the screen.",
          "critical": true,
          "review": "Overlay is hidden while PIN-locked; check the lock condition."
        },
        "app/src/test/screenshots/*.png": {"summary": "Recorded Roborazzi baselines."}
      }
    }

Keys are paths or glob patterns (fnmatch; an exact path wins over a pattern). "critical" and
"review" are optional; every critical file must say what to review. The build fails when a changed
file has no summary, or when a notes key matches no changed file — so the sheet always covers
exactly the PR's diff.

Usage:
    python3 scripts/pr-review-sheet.py [--base refactor/v2-migration] [--head HEAD]
                                       [--notes PATH] [--out PATH] [--pr URL]
    python3 scripts/pr-review-sheet.py --template   # print a notes skeleton for the current diff
"""

import argparse
import fnmatch
import json
import re
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

DEFAULT_BASE = "refactor/v2-migration"
ROOT = Path(__file__).resolve().parent.parent
OUT_DIR = ROOT / "docs" / "pr-reviews"
STATUS_NAMES = {"A": "Added", "M": "Modified", "D": "Deleted", "R": "Renamed", "C": "Copied", "T": "Type changed"}

RED_FILL = "FDE2E1"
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
        if "=>" in path:  # rename: "dir/{old => new}/file" or "old => new"
            path = re.sub(r"\{[^{}]*? => ([^{}]*?)\}", r"\1", path)
            path = path.split(" => ")[-1].replace("//", "/")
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


def write_template(files, title):
    skeleton = {
        "title": title,
        "summary": "",
        "files": {path: {"summary": "", "critical": False, "review": ""} for _, path, _, _, _ in files},
    }
    print(json.dumps(skeleton, indent=2, ensure_ascii=False))


def build_workbook(meta, files, mapping, out_path):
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
    alt_fill = PatternFill("solid", fgColor=ALT_FILL)

    critical = [(path, mapping[path]) for _, path, _, _, _ in files if mapping[path].get("critical")]
    counts = {}
    for status, *_ in files:
        counts[status] = counts.get(status, 0) + 1

    wb = Workbook()

    # Sheet 1 — Summary
    ws = wb.active
    ws.title = "Summary"
    ws.column_dimensions["A"].width = 22
    ws.column_dimensions["B"].width = 110
    ws["A1"] = meta["title"]
    ws["A1"].font = Font(bold=True, size=16, color=HEADER_FILL)
    ws.merge_cells("A1:B1")
    rows = [
        ("Branch", meta["branch"]),
        ("Base", meta["base"]),
        ("Head", meta["head"]),
        ("Pull request", meta.get("pr") or "(not opened yet)"),
        ("Generated", meta["generated"]),
        ("Files changed", f"{len(files)} — " + ", ".join(f"{n} {s.lower()}" for s, n in sorted(counts.items()))),
        ("Critical files", str(len(critical))),
        ("Summary", meta["summary"]),
    ]
    for i, (label, value) in enumerate(rows, start=3):
        label_cell = ws.cell(row=i, column=1, value=label)
        label_cell.font = Font(bold=True)
        label_cell.alignment = Alignment(vertical="top")
        cell = ws.cell(row=i, column=2, value=value)
        cell.alignment = wrap
    row = len(rows) + 4
    ws.cell(row=row, column=1, value="Review these first").font = Font(bold=True, size=13, color=RED_FONT)
    row += 1
    if not critical:
        ws.cell(row=row, column=2, value="No file flagged critical.")
    for path, entry in critical:
        label = ws.cell(row=row, column=1, value="⚠ critical")
        label.font = Font(bold=True, color=RED_FONT)
        label.fill = red_fill
        label.alignment = Alignment(vertical="top")
        cell = ws.cell(row=row, column=2, value=f"{path}\n{entry['review']}")
        cell.alignment = wrap
        cell.fill = red_fill
        row += 1
    ws.cell(row=row + 1, column=1, value="Legend").font = Font(bold=True)
    legend = ws.cell(row=row + 1, column=2, value="Red rows on the Files sheet are critical review points.")
    legend.fill = red_fill

    # Sheet 2 — Files
    fs = wb.create_sheet("Files")
    headers = ["#", "Path", "Change", "Module", "+ lines", "− lines", "Summary of change", "Critical", "Review focus"]
    widths = [5, 70, 12, 18, 9, 9, 70, 10, 60]
    for col, (name, width) in enumerate(zip(headers, widths), start=1):
        cell = fs.cell(row=1, column=col, value=name)
        cell.font = header_font
        cell.fill = header_fill
        cell.alignment = Alignment(vertical="center", wrap_text=True)
        cell.border = border
        fs.column_dimensions[get_column_letter(col)].width = width
    for i, (status, path, old, added, deleted) in enumerate(files, start=1):
        entry = mapping[path]
        is_critical = bool(entry.get("critical"))
        shown_path = f"{path}\n(from {old})" if old else path
        values = [
            i,
            shown_path,
            status,
            module_of(path),
            added,
            deleted,
            entry["summary"],
            "YES" if is_critical else "",
            entry.get("review", ""),
        ]
        for col, value in enumerate(values, start=1):
            cell = fs.cell(row=i + 1, column=col, value=value)
            cell.alignment = wrap
            cell.border = border
            if is_critical:
                cell.fill = red_fill
                if col in (2, 8, 9):
                    cell.font = Font(bold=True, color=RED_FONT)
            elif i % 2 == 0:
                cell.fill = alt_fill
    fs.freeze_panes = "C2"
    fs.auto_filter.ref = f"A1:{get_column_letter(len(headers))}{len(files) + 1}"

    # Printed or exported to PDF, each sheet fits one page wide in landscape.
    for sheet in (ws, fs):
        sheet.page_setup.orientation = "landscape"
        sheet.page_setup.fitToWidth = 1
        sheet.page_setup.fitToHeight = 0
        sheet.sheet_properties.pageSetUpPr.fitToPage = True
    fs.print_title_rows = "1:1"

    out_path.parent.mkdir(parents=True, exist_ok=True)
    wb.save(out_path)


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--base", default=DEFAULT_BASE, help="PR base branch (default: %(default)s)")
    parser.add_argument("--head", default="HEAD")
    parser.add_argument("--notes", help="notes JSON (default: docs/pr-reviews/<branch-slug>.json)")
    parser.add_argument("--out", help="output .xlsx (default: docs/pr-reviews/<branch-slug>.xlsx)")
    parser.add_argument("--pr", help="PR URL, once it exists")
    parser.add_argument("--template", action="store_true", help="print a notes skeleton and exit")
    args = parser.parse_args()

    branch = git("rev-parse", "--abbrev-ref", args.head).strip()
    slug = branch_slug(branch)
    notes_path = Path(args.notes) if args.notes else OUT_DIR / f"{slug}.json"
    out_path = Path(args.out) if args.out else OUT_DIR / f"{slug}.xlsx"
    # The sheet and its notes describe the PR; they are not part of the change being reviewed.
    exclude = {str(p.resolve().relative_to(ROOT)) for p in (notes_path, out_path) if p.resolve().is_relative_to(ROOT)}

    base_ref = resolve_base(args.base)
    files = changed_files(base_ref, args.head, exclude)
    if not files:
        die(f"no changes between {base_ref} and {args.head}")

    if args.template:
        write_template(files, branch)
        return

    if not notes_path.exists():
        die(f"notes file missing: {notes_path}\n  start one with: python3 scripts/pr-review-sheet.py --template > {notes_path}")
    notes = json.loads(notes_path.read_text(encoding="utf-8"))
    for key in ("title", "summary", "files"):
        if not notes.get(key):
            die(f"notes file needs a non-empty '{key}'")

    mapping, missing, unused = match_notes(files, notes["files"])
    problems = []
    if missing:
        problems.append("changed files with no summary:\n    " + "\n    ".join(missing))
    if unused:
        problems.append("notes keys that match no changed file (stale?):\n    " + "\n    ".join(unused))
    for path, entry in mapping.items():
        if not str(entry.get("summary", "")).strip():
            problems.append(f"empty summary for {path}")
        if entry.get("critical") and not str(entry.get("review", "")).strip():
            problems.append(f"critical file without a review focus: {path}")
    if problems:
        die("\n  ".join(["notes do not cover the diff exactly:", *sorted(set(problems))]))

    meta = {
        "title": notes["title"],
        "summary": notes["summary"],
        "branch": branch,
        "base": base_ref,
        "head": git("rev-parse", "--short", args.head).strip(),
        "pr": args.pr or notes.get("pr"),
        "generated": datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC"),
    }
    build_workbook(meta, files, mapping, out_path)
    flagged = sum(1 for e in mapping.values() if e.get("critical"))
    print(f"pr-review-sheet: wrote {out_path.relative_to(ROOT)} — {len(files)} files, {flagged} critical")


if __name__ == "__main__":
    main()
