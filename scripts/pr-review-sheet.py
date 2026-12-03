#!/usr/bin/env python3
"""
PR review sheet — build the review workbook and its artifact page for every PR (AGENTS.md Step 7.2).

Outputs go to build/pr-reviews/<branch-slug>/ (gitignored): <branch-slug>.xlsx and index.html, a
page that shows the same review and carries the workbook for its Download button. The agent
publishes index.html as a private Claude artifact; only the notes file below is committed.

The file list comes from git, never from memory: every file changed between the PR base and HEAD
(added, modified, deleted, renamed) gets one row. Summaries and critical flags come from a notes
file the agent writes, docs/pr-reviews/<branch-slug>.json:

    {
      "title": "Open the Notifications screen from the Home bell",
      "summary": "One paragraph on what the PR does and why.",
      "files": {
        "app/src/main/.../ExpenseApp.kt": {
          "summary": "Shows the Notifications overlay from Home.",
          "changes": [
            "Adds a saveable showNotifications flag.",
            "Renders NotificationsScreen above Home while the flag is set.",
            "Hides it while the app is PIN-locked."
          ],
          "verdict": "concern",
          "judgment": ["Other overlays still draw above the PIN lock; only this one is gated."],
          "critical": true,
          "review": "Overlay is hidden while PIN-locked; check the lock condition."
        },
        "app/src/test/screenshots/*.png": {
          "summary": "Recorded Roborazzi baselines.",
          "changes": ["Empty and populated states, light and dark."],
          "verdict": "ok",
          "judgment": ["Baselines match the approved designs."]
        }
      }
    }

Keys are paths or glob patterns (fnmatch; an exact path wins over a pattern). Each entry has a
short one-line "summary" (what the change is, at most SUMMARY_MAX_CHARS characters) and a
non-empty "changes" list of bullet points (what changed in that file), plus the agent's own code-review
judgment: "verdict" ("ok", "concern" or "blocker") and a non-empty "judgment" list of points (why it
looks good, or the concerns raised). "critical" and "review" are optional; every critical file must say
what the human reviewer should check. Optional "resolved" lists the concerns the agent fixed itself
(AGENTS.md Step 7.2, auto-resolve); they are shown under "Resolved by agent". Docs files (DOC_PATTERNS) and code changes that only touch
comments ("light": true) need no verdict or judgment — they are shown as not reviewed in detail. Optional "impact" lists — per file and at the top level — say
how the change affects the rest of the project (other modules, callers, shared workflows, agents,
product rules); leave them out when there is no such effect, and nothing is shown. The build fails when a changed
file has no summary, or when a notes key matches no changed file — so the sheet always covers
exactly the PR's diff.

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
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

DEFAULT_BASE = "refactor/v2-migration"
SUMMARY_MAX_CHARS = 140
VERDICTS = {"ok": "✅ Looks good", "concern": "⚠️ Concern", "blocker": "❌ Blocker"}
SKIPPED = "skipped"
SKIPPED_LABEL = "— Not reviewed (docs/comments)"
RAISED = ("concern", "blocker")
# Documentation needs a summary but no detailed code review (AGENTS.md Step 7.2).
DOC_PATTERNS = ("*.md", "*.markdown", "*.txt", "*.rst", "*.adoc", "docs/*", "LICENSE*")


def is_doc_path(path):
    return any(fnmatch.fnmatch(path, pattern) for pattern in DOC_PATTERNS)


def is_light(path, entry):
    """Docs files, or code files whose change only touches comments ("light": true)."""
    return bool(entry.get("light")) or is_doc_path(path)


def effective_verdict(path, entry):
    if entry.get("verdict") in VERDICTS:
        return entry["verdict"]
    return SKIPPED if is_light(path, entry) else entry.get("verdict")


def verdict_label(verdict):
    return SKIPPED_LABEL if verdict == SKIPPED else VERDICTS[verdict]
ROOT = Path(__file__).resolve().parent.parent
NOTES_DIR = ROOT / "docs" / "pr-reviews"
BUILD_DIR = ROOT / "build" / "pr-reviews"
STATUS_NAMES = {"A": "Added", "M": "Modified", "D": "Deleted", "R": "Renamed", "C": "Copied", "T": "Type changed"}

RED_FILL = "FDE2E1"
AMBER_FILL = "FFF1D6"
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
        return f"PR review — #{match.group(1)} {branch}"
    return f"PR review — {branch} (no PR yet)"


def is_point_list(value):
    return isinstance(value, list) and bool(value) and all(str(v).strip() for v in value)


def validate_notes(notes, files):
    """Return (mapping, problems): mapping is path -> notes entry; problems is a sorted list of messages."""
    problems = []
    for key in ("title", "summary", "files"):
        if not notes.get(key):
            problems.append(f"notes file needs a non-empty '{key}'")
    if problems:
        return {}, problems
    mapping, missing, unused = match_notes(files, notes["files"])
    if missing:
        problems.append("changed files with no summary:\n    " + "\n    ".join(missing))
    if unused:
        problems.append("notes keys that match no changed file (stale?):\n    " + "\n    ".join(unused))
    for path, entry in mapping.items():
        summary = str(entry.get("summary", "")).strip()
        if not summary:
            problems.append(f"empty summary for {path}")
        elif "\n" in summary or len(summary) > SUMMARY_MAX_CHARS:
            problems.append(
                f"summary for {path} must be one short line (≤ {SUMMARY_MAX_CHARS} chars); put details in 'changes'"
            )
        if not is_point_list(entry.get("changes")):
            problems.append(f"'changes' for {path} must be a non-empty list of bullet points")
        light = is_light(path, entry)
        if light and entry.get("verdict") is None and entry.get("judgment") is None:
            pass  # docs or comment-only change: summary and bullets are enough
        else:
            if entry.get("verdict") not in VERDICTS:
                problems.append(f"'verdict' for {path} must be one of: {', '.join(VERDICTS)}")
            if not is_point_list(entry.get("judgment")):
                problems.append(f"'judgment' for {path} must be a non-empty list of review points")
        for optional in ("impact", "resolved"):
            if entry.get(optional) is not None and not is_point_list(entry.get(optional)):
                problems.append(f"'{optional}' for {path} must be a list of non-empty points (or left out)")
        if entry.get("critical") and not str(entry.get("review", "")).strip():
            problems.append(f"critical file without a review focus: {path}")
    if notes.get("impact") is not None and not is_point_list(notes.get("impact")):
        problems.append("top-level 'impact' must be a list of non-empty points (or left out)")
    return mapping, sorted(set(problems))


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


def write_template(files, title):
    skeleton = {
        "title": title,
        "summary": "",
        "files": {
            path: (
                {"summary": "", "changes": [""]}
                if is_doc_path(path)
                else {"summary": "", "changes": [""], "verdict": "ok", "judgment": [""], "critical": False, "review": ""}
            )
            for _, path, _, _, _ in files
        },
    }
    print(json.dumps(skeleton, indent=2, ensure_ascii=False))


def review_rows(files, mapping):
    """Rows in review order: blockers, critical files, concerns, then the rest (path order within)."""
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
            "verdict": effective_verdict(path, mapping[path]),
        }
        for status, path, old, added, deleted in files
    ]
    rows.sort(
        key=lambda r: (
            r["verdict"] != "blocker",
            not r["critical"],
            r["verdict"] != "concern",
            r["verdict"] == SKIPPED,
            r["path"],
        )
    )
    return rows


def verdict_counts(rows):
    counts = {v: 0 for v in [*VERDICTS, SKIPPED]}
    for r in rows:
        counts[r["verdict"]] += 1
    text = ", ".join(f"{VERDICTS[v]} {counts[v]}" for v in VERDICTS)
    if counts[SKIPPED]:
        text += f", not reviewed (docs/comments) {counts[SKIPPED]}"
    return text


def judgment_cell(entry, verdict):
    text = verdict_label(verdict)
    if entry.get("judgment"):
        text += "\n" + "\n".join(f"• {j.strip()}" for j in entry["judgment"])
    if entry.get("impact"):
        text += "\nProject impact:\n" + "\n".join(f"• {i.strip()}" for i in entry["impact"])
    if entry.get("resolved"):
        text += "\nResolved by agent:\n" + "\n".join(f"• {i.strip()}" for i in entry["resolved"])
    return text


def summary_cell(entry):
    """Short description, then one bullet per change."""
    return entry["summary"].strip() + "\n" + "\n".join(f"• {c.strip()}" for c in entry["changes"])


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

    amber_fill = PatternFill("solid", fgColor=AMBER_FILL)
    rows_in_order = review_rows(files, mapping)
    critical = [r for r in rows_in_order if r["critical"]]
    flagged = [r for r in rows_in_order if r["verdict"] in RAISED]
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
    facts = [
        ("Branch", meta["branch"]),
        ("Base", meta["base"]),
        ("Head", meta["head"]),
        ("Pull request", meta.get("pr") or "(not opened yet)"),
        ("Generated", meta["generated"]),
        ("Files changed", f"{len(files)} — " + ", ".join(f"{n} {s.lower()}" for s, n in sorted(counts.items()))),
        ("Critical files", str(len(critical))),
        ("Reviewer verdicts", verdict_counts(rows_in_order)),
        ("Resolved by agent", str(sum(len(r["entry"].get("resolved") or []) for r in rows_in_order))),
        ("Summary", meta["summary"]),
    ]
    for i, (label, value) in enumerate(facts, start=3):
        label_cell = ws.cell(row=i, column=1, value=label)
        label_cell.font = Font(bold=True)
        label_cell.alignment = Alignment(vertical="top")
        cell = ws.cell(row=i, column=2, value=value)
        cell.alignment = wrap
    row = len(facts) + 4

    def section(title, items, empty, fill, text_of):
        nonlocal row
        ws.cell(row=row, column=1, value=title).font = Font(bold=True, size=13, color=RED_FONT)
        row += 1
        if not items:
            ws.cell(row=row, column=2, value=empty)
            row += 1
        for r in items:
            label = ws.cell(row=row, column=1, value=verdict_label(r["verdict"]) if fill is amber_fill else "critical")
            label.font = Font(bold=True, color=RED_FONT)
            label.fill = fill
            label.alignment = Alignment(vertical="top")
            cell = ws.cell(row=row, column=2, value=f"{r['path']}\n{text_of(r)}")
            cell.alignment = wrap
            cell.fill = fill
            row += 1
        row += 1

    if meta.get("impact"):
        ws.cell(row=row, column=1, value="Project impact").font = Font(bold=True, size=13, color=HEADER_FILL)
        row += 1
        for point in meta["impact"]:
            cell = ws.cell(row=row, column=2, value=f"• {point}")
            cell.alignment = wrap
            row += 1
        row += 1
    section("Review these first", critical, "No file flagged critical.", red_fill, lambda r: r["entry"]["review"])
    section(
        "Reviewer concerns",
        flagged,
        "No concerns raised.",
        amber_fill,
        lambda r: "\n".join(f"• {j}" for j in r["entry"]["judgment"]),
    )
    resolved_rows = [r for r in rows_in_order if r["entry"].get("resolved")]
    if resolved_rows:
        ws.cell(row=row, column=1, value="Resolved by agent").font = Font(bold=True, size=13, color=HEADER_FILL)
        row += 1
        for r in resolved_rows:
            cell = ws.cell(row=row, column=2, value=r["path"] + "\n" + "\n".join(f"• {p}" for p in r["entry"]["resolved"]))
            cell.alignment = wrap
            row += 1
        row += 1
    ws.cell(row=row, column=1, value="Legend").font = Font(bold=True)
    legend = ws.cell(row=row, column=2, value="Red rows on the Files sheet are critical — they are listed first.")
    legend.fill = red_fill
    legend2 = ws.cell(row=row + 1, column=2, value="Amber judgment cells carry a reviewer concern or blocker.")
    legend2.fill = amber_fill

    # Sheet 2 — Files (what to look at first on the left; bookkeeping columns last)
    fs = wb.create_sheet("Files")
    headers = ["#", "Path", "Summary of change", "Reviewer judgment", "Review focus", "Change", "Module", "+", "−"]
    widths = [5, 48, 64, 52, 48, 11, 14, 7, 7]
    for col, (name, width) in enumerate(zip(headers, widths), start=1):
        cell = fs.cell(row=1, column=col, value=name)
        cell.font = header_font
        cell.fill = header_fill
        cell.alignment = Alignment(vertical="center", wrap_text=True)
        cell.border = border
        fs.column_dimensions[get_column_letter(col)].width = width
    for i, r in enumerate(rows_in_order, start=1):
        entry = r["entry"]
        shown_path = f"{r['path']}\n(from {r['old']})" if r["old"] else r["path"]
        values = [
            i,
            shown_path,
            summary_cell(entry),
            judgment_cell(entry, r["verdict"]),
            entry.get("review", ""),
            r["status"],
            r["module"],
            r["added"],
            r["deleted"],
        ]
        for col, value in enumerate(values, start=1):
            cell = fs.cell(row=i + 1, column=col, value=value)
            cell.alignment = wrap
            cell.border = border
            if r["critical"]:
                cell.fill = red_fill
                if col in (2, 5):
                    cell.font = Font(bold=True, color=RED_FONT)
            elif i % 2 == 0:
                cell.fill = alt_fill
            if col == 4 and r["verdict"] in RAISED:
                cell.fill = amber_fill
                cell.font = Font(bold=r["verdict"] == "blocker", color=RED_FONT)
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


PAGE_TEMPLATE = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>__TITLE__</title>
<style>
  :root { --navy:#01579B; --ink:#212121; --muted:#5f6368; --line:#d0d7de; --red:#fde2e1; --amber:#fff1d6; --redink:#9b1c1c; --alt:#f5f7fa; }
  * { box-sizing: border-box; }
  body { margin: 0; font: 14px/1.45 system-ui, -apple-system, "Segoe UI", Roboto, sans-serif; color: var(--ink); background: #fff; }
  main { max-width: 1280px; margin: 0 auto; padding: 24px 20px 48px; }
  h1 { margin: 0 0 4px; font-size: 22px; color: var(--navy); }
  h2 { margin: 28px 0 10px; font-size: 16px; }
  .bar { display: flex; flex-wrap: wrap; gap: 12px; align-items: center; justify-content: space-between; }
  .meta { display: grid; grid-template-columns: max-content 1fr; gap: 4px 16px; margin: 16px 0; }
  .meta dt { font-weight: 600; color: var(--muted); }
  .meta dd { margin: 0; word-break: break-word; }
  .summary { white-space: pre-line; }
  button { font: inherit; font-weight: 600; padding: 8px 14px; border-radius: 8px; border: 1px solid var(--navy); background: var(--navy); color: #fff; cursor: pointer; min-height: 40px; }
  button.secondary { background: #fff; color: var(--navy); }
  button[hidden] { display: none; }
  #status { color: var(--muted); font-size: 13px; }
  .critical-list { list-style: none; padding: 0; margin: 0; display: grid; gap: 8px; }
  .critical-list > li { background: var(--red); border-left: 0; border-radius: 8px; padding: 10px 12px; }
  .critical-list .path { font-weight: 700; color: var(--redink); font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 13px; }
  .table-box { overflow-x: auto; border: 1px solid var(--line); border-radius: 8px; }
  table { border-collapse: collapse; width: 100%; min-width: 1100px; }
  th, td { text-align: left; vertical-align: top; padding: 8px 10px; border-bottom: 1px solid var(--line); }
  th { position: sticky; top: 0; background: var(--navy); color: #fff; font-weight: 600; }
  tbody tr:nth-child(even) td { background: var(--alt); }
  tbody tr.critical td { background: var(--red); }
  tr.critical .path, tr.critical .focus { color: var(--redink); font-weight: 700; }
  td.judgment { min-width: 240px; }
  td.judgment .verdict { font-weight: 700; }
  td.judgment ul { margin: 4px 0 0; padding-left: 18px; }
  td.judgment.flagged { background: var(--amber) !important; color: var(--redink); }
  td.judgment.skipped .verdict { font-weight: 400; color: var(--muted); }
  .concern-list { list-style: none; padding: 0; margin: 0; display: grid; gap: 8px; }
  .concern-list > li { background: var(--amber); border-radius: 8px; padding: 10px 12px; }
  .concern-list ul li { margin: 2px 0; }
  .concern-list .path { font-weight: 700; color: var(--redink); font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 13px; }
  .concern-list ul { margin: 4px 0 0; padding-left: 18px; }
  .impact-list { margin: 0; padding-left: 20px; }
  .resolved-list { list-style: none; padding: 0; margin: 0; display: grid; gap: 8px; }
  .resolved-list > li { background: #e8f5e9; border-radius: 8px; padding: 10px 12px; }
  .resolved-list .path { font-weight: 700; font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 13px; }
  .resolved-list ul { margin: 4px 0 0; padding-left: 18px; }
  .impact-list li { margin: 4px 0; }
  td.judgment .impact-label { margin-top: 6px; font-weight: 600; color: var(--navy); }
  td.judgment.flagged .impact-label { color: var(--redink); }
  .legend { display: flex; flex-wrap: wrap; gap: 12px; font-size: 13px; color: var(--muted); margin: 8px 0 0; }
  .swatch { display: inline-block; width: 12px; height: 12px; border-radius: 3px; vertical-align: -1px; margin-right: 4px; }
  td.path { font-family: ui-monospace, SFMono-Regular, Menlo, monospace; font-size: 12.5px; min-width: 180px; max-width: 240px; overflow-wrap: anywhere; }
  td.focus { min-width: 200px; }
  td.num { text-align: right; white-space: nowrap; }
  .old { display: block; color: var(--muted); font-weight: 400; }
  td.summary-cell { min-width: 300px; }
  td.summary-cell .lead { font-weight: 600; }
  td.summary-cell ul { margin: 4px 0 0; padding-left: 18px; }
  td.summary-cell li { margin: 2px 0; }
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
  <dl class="meta" id="meta"></dl>
  <section id="impact-section" hidden>
    <h2>Project impact</h2>
    <ul class="impact-list" id="impact"></ul>
  </section>
  <h2>Review these first</h2>
  <ul class="critical-list" id="critical"></ul>
  <h2>Reviewer concerns</h2>
  <ul class="concern-list" id="concerns"></ul>
  <section id="resolved-section" hidden>
    <h2>Resolved by agent</h2>
    <ul class="resolved-list" id="resolved"></ul>
  </section>
  <div class="bar">
    <h2 id="files-heading">Files</h2>
    <button id="toggle" type="button" class="secondary" aria-pressed="false">Show critical only</button>
  </div>
  <p class="legend"><span><span class="swatch" style="background: var(--red)"></span>Critical file — listed first</span><span><span class="swatch" style="background: var(--amber)"></span>Reviewer concern or blocker</span></p>
  <div class="table-box">
    <table>
      <thead><tr><th>#</th><th>Path</th><th>Summary of change</th><th>Reviewer judgment</th><th>Review focus</th><th>Change</th><th>Module</th><th>+</th><th>&minus;</th></tr></thead>
      <tbody id="rows"></tbody>
    </table>
  </div>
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
  document.getElementById("title").textContent = data.meta.title;
  var meta = document.getElementById("meta");
  data.meta.facts.forEach(function (pair) {
    meta.appendChild(el("dt", pair[0]));
    var dd = el("dd", pair[1]);
    if (pair[0] === "Summary") dd.className = "summary";
    meta.appendChild(dd);
  });
  if (data.meta.impact && data.meta.impact.length) {
    var impact = document.getElementById("impact");
    data.meta.impact.forEach(function (point) { impact.appendChild(el("li", point)); });
    document.getElementById("impact-section").hidden = false;
  }
  var critical = document.getElementById("critical");
  var flagged = data.files.filter(function (f) { return f.critical; });
  if (!flagged.length) critical.appendChild(el("li", "No file flagged critical."));
  flagged.forEach(function (f) {
    var li = el("li");
    li.appendChild(el("div", f.path, "path"));
    li.appendChild(el("div", f.review));
    critical.appendChild(li);
  });
  var concerns = document.getElementById("concerns");
  var raised = data.files.filter(function (f) { return f.verdict === "concern" || f.verdict === "blocker"; });
  if (!raised.length) concerns.appendChild(el("li", "No concerns raised."));
  raised.forEach(function (f) {
    var li = el("li");
    li.appendChild(el("div", f.verdictLabel + " — " + f.path, "path"));
    var ul = el("ul");
    f.judgment.forEach(function (j) { ul.appendChild(el("li", j)); });
    li.appendChild(ul);
    concerns.appendChild(li);
  });
  var resolvedFiles = data.files.filter(function (f) { return f.resolved && f.resolved.length; });
  if (resolvedFiles.length) {
    var resolvedList = document.getElementById("resolved");
    resolvedFiles.forEach(function (f) {
      var li = el("li");
      li.appendChild(el("div", f.path, "path"));
      var ul = el("ul");
      f.resolved.forEach(function (p) { ul.appendChild(el("li", p)); });
      li.appendChild(ul);
      resolvedList.appendChild(li);
    });
    document.getElementById("resolved-section").hidden = false;
  }
  var rows = document.getElementById("rows");
  data.files.forEach(function (f) {
    var tr = el("tr");
    if (f.critical) tr.className = "critical";
    tr.appendChild(el("td", f.index, "num"));
    var path = el("td", f.path, "path");
    if (f.old) path.appendChild(el("span", "from " + f.old, "old"));
    tr.appendChild(path);
    var summary = el("td", null, "summary-cell");
    summary.appendChild(el("div", f.summary, "lead"));
    var list = el("ul");
    f.changes.forEach(function (c) { list.appendChild(el("li", c)); });
    summary.appendChild(list);
    tr.appendChild(summary);
    var flagged = f.verdict === "concern" || f.verdict === "blocker";
    var judgment = el("td", null, flagged ? "judgment flagged" : (f.verdict === "skipped" ? "judgment skipped" : "judgment"));
    judgment.appendChild(el("div", f.verdictLabel, "verdict"));
    var jl = el("ul");
    f.judgment.forEach(function (j) { jl.appendChild(el("li", j)); });
    judgment.appendChild(jl);
    if (f.impact && f.impact.length) {
      judgment.appendChild(el("div", "Project impact", "impact-label"));
      var il = el("ul");
      f.impact.forEach(function (i) { il.appendChild(el("li", i)); });
      judgment.appendChild(il);
    }
    if (f.resolved && f.resolved.length) {
      judgment.appendChild(el("div", "Resolved by agent", "impact-label"));
      var rl = el("ul");
      f.resolved.forEach(function (p) { rl.appendChild(el("li", p)); });
      judgment.appendChild(rl);
    }
    tr.appendChild(judgment);
    tr.appendChild(el("td", f.review || "", "focus"));
    tr.appendChild(el("td", f.status));
    tr.appendChild(el("td", f.module));
    tr.appendChild(el("td", f.added, "num"));
    tr.appendChild(el("td", f.deleted, "num"));
    rows.appendChild(tr);
  });
  document.getElementById("files-heading").textContent = "Files (" + data.files.length + ")";
  var toggle = document.getElementById("toggle");
  toggle.addEventListener("click", function () {
    var only = toggle.getAttribute("aria-pressed") !== "true";
    toggle.setAttribute("aria-pressed", only ? "true" : "false");
    toggle.textContent = only ? "Show all files" : "Show critical only";
    Array.prototype.forEach.call(rows.children, function (tr) {
      tr.hidden = only && tr.className !== "critical";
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


def write_page(meta, files, mapping, page_path, xlsx_path):
    # Artifacts don't serve .xlsx files, so the workbook travels inside the page for its download button.
    xlsx_name = xlsx_path.name
    counts = {}
    for status, *_ in files:
        counts[status] = counts.get(status, 0) + 1
    flagged = sum(1 for _, p, _, _, _ in files if mapping[p].get("critical"))
    data = {
        "meta": {
            "title": meta["title"],
            "xlsx": xlsx_name,
            "impact": meta.get("impact", []),
            "xlsxBase64": base64.b64encode(xlsx_path.read_bytes()).decode("ascii"),
            "facts": [
                ["Branch", meta["branch"]],
                ["Base", meta["base"]],
                ["Head", meta["head"]],
                ["Pull request", meta.get("pr") or "(not opened yet)"],
                ["Generated", meta["generated"]],
                ["Files changed", f"{len(files)} — " + ", ".join(f"{n} {s.lower()}" for s, n in sorted(counts.items()))],
                ["Critical files", str(flagged)],
                ["Reviewer verdicts", verdict_counts(review_rows(files, mapping))],
                ["Resolved by agent", str(sum(len(mapping[p].get("resolved") or []) for _, p, _, _, _ in files))],
                ["Summary", meta["summary"]],
            ],
        },
        "files": [
            {
                "index": i,
                "path": r["path"],
                "old": r["old"],
                "status": r["status"],
                "module": r["module"],
                "added": r["added"],
                "deleted": r["deleted"],
                "summary": r["entry"]["summary"].strip(),
                "changes": [c.strip() for c in r["entry"]["changes"]],
                "verdict": r["verdict"],
                "verdictLabel": verdict_label(r["verdict"]),
                "judgment": [j.strip() for j in r["entry"].get("judgment", [])],
                "impact": [i.strip() for i in r["entry"].get("impact", [])],
                "resolved": [i.strip() for i in r["entry"].get("resolved", [])],
                "critical": r["critical"],
                "review": r["entry"].get("review", ""),
            }
            for i, r in enumerate(review_rows(files, mapping), start=1)
        ],
    }
    payload = json.dumps(data, ensure_ascii=False).replace("<", "\\u003c")
    title = f"PR review — {meta['branch']}".replace("&", "&amp;").replace("<", "&lt;")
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
        write_template(files, branch)
        return

    if not notes_path.exists():
        die(f"notes file missing: {notes_path}\n  start one with: python3 scripts/pr-review-sheet.py --template > {notes_path}")
    notes = json.loads(notes_path.read_text(encoding="utf-8"))
    mapping, problems = validate_notes(notes, files)
    if problems:
        die("\n  ".join(["notes do not cover the diff exactly:", *problems]))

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
    build_workbook(meta, files, mapping, out_path)
    write_page(meta, files, mapping, out_dir / "index.html", out_path)
    flagged = sum(1 for e in mapping.values() if e.get("critical"))
    raised = sum(1 for e in mapping.values() if e.get("verdict") in RAISED)
    fixed = sum(len(e.get("resolved") or []) for e in mapping.values())
    shown = out_dir.resolve().relative_to(ROOT) if out_dir.resolve().is_relative_to(ROOT) else out_dir
    print(f"pr-review-sheet: wrote {shown}/ ({out_path.name}, index.html) — {len(files)} files, {flagged} critical, {raised} open concern(s), {fixed} auto-resolved")
    print(f"  artifact title: {artifact_title(branch, meta['pr'])}")


if __name__ == "__main__":
    main()
