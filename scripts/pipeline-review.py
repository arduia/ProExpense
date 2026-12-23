#!/usr/bin/env python3
"""
Pipeline review — build the artifact page for a /pipeline run's approval gates (pipeline skill,
"Gates and bypass"), the same way scripts/pr-review-sheet.py builds the PR review report.

The committed source is the run's audit documents in its session folder
(docs/work/<branch-slug>--<session-id>/audit-stage-1.md, audit-stage-3.md, audit-stage-3-design.md,
audit-final.md) and the design images they embed (design/*.png). This script copies them into
build/pipeline-reviews/<branch-slug>/ (gitignored) and writes index.html: one tab per audit
document, the latest gate open first, named Requirement Audit (stage 1), Technical Solution
Audit and UI/UX Design Audit (stage 3, one approval for both) and PR Report (the final manual audit). The agent publishes that folder as one private Claude
artifact per pipeline run, titled "Pipeline review — <REQ-ID> <branch>", and republishes it at every
gate. The markdown is rendered in the page (marked + DOMPurify, pinned from cdnjs), and ```mermaid
blocks — the class diagram and database schema of the technical solution — are drawn with Mermaid,
loaded only when a diagram is present.

The build fails when the folder has no audit document, the Technical Solution Audit has no current
external interaction diagram (scripts/interaction-graph.py), an embedded image is missing, an image points
outside the session folder, or a document carries a claude.ai link (the repository is public; links
are given in the Claude session only).

Brainstorm mode (`--kind brainstorm`, brainstorm skill): the same page for a /brainstorm run, built
from the session folder's brainstorm-stage-1.md … brainstorm-stage-3.md, one tab per stage
(Problem & Goal, Available Options, Details & Final Approval), into
build/brainstorm-reviews/<branch-slug>/. While the stages run it is the working review page,
"Brainstorm review — <Project> · <branch> — <BRN-ID> <topic>"; after the final approval `--final`
titles it "Brainstorm — <Project> · <branch> — <BRN-ID> <topic>", the artifact kept for later. The
brainstorm ID and topic are read from the stage document's title, `# BRN-<SERVICE>-<n> <topic> — Stage <n>…`.

Usage:
    python3 scripts/pipeline-review.py [--session docs/work/<folder>] [--req REQ-ID] [--out-dir DIR]
    python3 scripts/pipeline-review.py --kind brainstorm [--final] [--session …] [--brn BRN-ID] [--topic T]
"""

import argparse
import importlib.util
import json
import re
import shutil
import subprocess
import sys
from datetime import datetime, timezone
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
WORK_DIR = ROOT / "docs" / "work"
BUILD_DIR = ROOT / "build" / "pipeline-reviews"
BRAINSTORM_BUILD_DIR = ROOT / "build" / "brainstorm-reviews"
PROJECT_NAME = "Pro Expense"
AUDITS = [
    ("audit-stage-1.md", "Requirement Audit"),
    ("audit-stage-3.md", "Technical Solution Audit"),
    ("audit-stage-3-design.md", "UI/UX Design Audit"),
    ("audit-final.md", "PR Report"),
]
BRAINSTORM_STAGES = [
    ("brainstorm-stage-1.md", "Problem & Goal"),
    ("brainstorm-stage-2.md", "Available Options"),
    ("brainstorm-stage-3.md", "Details & Final Approval"),
]
MARKED = "https://cdnjs.cloudflare.com/ajax/libs/marked/18.3.0/lib/marked.umd.min.js"
PURIFY = "https://cdnjs.cloudflare.com/ajax/libs/dompurify/3.4.18/purify.min.js"
MERMAID = "https://cdnjs.cloudflare.com/ajax/libs/mermaid/11.16.1/mermaid.min.js"
IMAGE_RE = re.compile(r"!\[[^\]]*\]\(\s*<?([^)\s>]+)>?(?:\s+\"[^\"]*\")?\s*\)|<img[^>]+src=[\"']([^\"']+)[\"']", re.I)
CLAUDE_LINK_RE = re.compile(r"https?://(?:[\w-]+\.)*claude\.ai/\S*", re.I)
REQ_RE = re.compile(r"Requirement:\**\s*`?(REQ-[A-Z0-9]+-\d+)`?")
BRN_RE = re.compile(r"^#\s+(BRN-[A-Z0-9]+-\d+)\s+(.+?)\s+—\s+Stage\b", re.M)


def die(message):
    print(f"pipeline-review: {message}", file=sys.stderr)
    sys.exit(1)


def branch_slug(branch):
    return re.sub(r"[^A-Za-z0-9._-]+", "-", branch).strip("-")


def current_branch():
    result = subprocess.run(["git", "rev-parse", "--abbrev-ref", "HEAD"], cwd=ROOT, capture_output=True, text=True)
    return result.stdout.strip() or "unknown"


def header_value(status_md, key):
    lines = status_md.read_text(encoding="utf-8").splitlines()
    if not lines or lines[0] != "---":
        return ""
    for line in lines[1:]:
        if line == "---":
            break
        if line.startswith(f"{key}:"):
            return line.split(":", 1)[1].strip()
    return ""


def latest_session(slug, work_dir=WORK_DIR):
    """The branch's session folder most recently updated (status.md `updated:`)."""
    folders = [d for d in work_dir.glob(f"{slug}--*") if (d / "status.md").is_file()]
    if not folders:
        return None
    return max(folders, key=lambda d: header_value(d / "status.md", "updated"))


def images_of(text):
    return [a or b for a, b in IMAGE_RE.findall(text)]


def interaction_diagram_problem(text):
    """Why the audit's external interaction diagram is missing, invalid or older than its spec; None when current."""
    spec = importlib.util.spec_from_file_location("interaction_graph", ROOT / "scripts" / "interaction-graph.py")
    graph = importlib.util.module_from_spec(spec)
    spec.loader.exec_module(graph)
    try:
        return None if graph.embed(text) == text else "the external interaction diagram is not drawn from its current spec"
    except SystemExit as error:
        return str(error)


def collect(session, documents=None):
    """Return (docs, problems): docs is [{file, label, text, images}] in gate order."""
    documents = documents or AUDITS
    docs, problems = [], []
    for name, label in documents:
        path = session / name
        if not path.is_file():
            continue
        text = path.read_text(encoding="utf-8")
        for link in CLAUDE_LINK_RE.findall(text):
            problems.append(f"{name}: claude.ai link in a committed document: {link} — give it in the session instead")
        if name == "audit-stage-3.md" and (problem := interaction_diagram_problem(text)):
            problems.append(f"{name}: {problem} — fix it and run python3 scripts/interaction-graph.py --embed {path}")
        images = []
        for src in images_of(text):
            if re.match(r"^[a-z]+:", src, re.I):
                problems.append(f"{name}: image must be a file in the session folder, not {src}")
                continue
            target = (session / src).resolve()
            if not target.is_relative_to(session.resolve()):
                problems.append(f"{name}: image outside the session folder: {src}")
            elif not target.is_file():
                problems.append(f"{name}: missing image: {src}")
            else:
                images.append(src)
        docs.append({"file": name, "label": label, "text": text, "images": images})
    if not docs:
        problems.append(f"no audit document in {session} (expected one of: {', '.join(n for n, _ in documents)})")
    return docs, sorted(set(problems))


def requirement_id(docs, override=None):
    if override:
        return override
    for doc in docs:
        match = REQ_RE.search(doc["text"])
        if match:
            return match.group(1)
    return None


def artifact_title(branch, req=None):
    """One artifact per pipeline run, republished at every gate."""
    return f"Pipeline review — {req} {branch}" if req else f"Pipeline review — {branch}"


def brainstorm_id(docs, brn=None, topic=None):
    """(BRN-ID, topic) from the first `# BRN-… <topic> — Stage …` title; overrides win."""
    found_brn, found_topic = None, None
    for doc in docs:
        match = BRN_RE.search(doc["text"])
        if match:
            found_brn, found_topic = match.group(1), match.group(2).strip().strip("*").strip()
            break
    return brn or found_brn, topic or found_topic


def brainstorm_title(branch, brn=None, topic=None, final=False, project=PROJECT_NAME):
    """Paired with project and branch so a later session finds and resumes it."""
    head = "Brainstorm" if final else "Brainstorm review"
    name = " ".join(part for part in (brn, topic) if part)
    return f"{head} — {project} · {branch}" + (f" — {name}" if name else "")


PAGE_TEMPLATE = """<!DOCTYPE html>
<html lang="en">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>__TITLE__</title>
<style>
  :root { color-scheme: light dark; --navy: light-dark(#01579B, #8cc4f0); --ink: light-dark(#212121, #e8eaed); --bg: light-dark(#fff, #16181b); --muted: light-dark(#5f6368, #9aa0a6); --line: light-dark(#d0d7de, #3c4043); --alt: light-dark(#f5f7fa, #1f2226); }
  :root[data-theme=light] { color-scheme: light; } :root[data-theme=dark] { color-scheme: dark; }
  * { box-sizing: border-box; min-width: 0; }
  body { margin: 0; font: 16px/1.55 system-ui, -apple-system, "Segoe UI", Roboto, sans-serif; color: var(--ink); background: var(--bg); overflow-x: clip; }
  main { max-width: 1100px; margin: 0 auto; padding: 24px max(4vw, 16px) 56px; }
  header h1 { margin: 0 0 4px; font-size: 24px; line-height: 1.2; color: var(--navy); }
  header p { margin: 0; color: var(--muted); font-size: 14px; }
  [role=tablist] { display: flex; flex-wrap: wrap; gap: 4px; border-bottom: 2px solid var(--line); margin-top: 20px; }
  [role=tab] { font: inherit; font-weight: 600; background: none; color: var(--muted); border: 0; border-bottom: 3px solid transparent; margin-bottom: -2px; padding: 10px 14px; min-height: 44px; cursor: pointer; }
  [role=tab][aria-selected=true] { color: var(--navy); border-bottom-color: var(--navy); }
  [role=tab]:focus-visible { outline: 2px solid var(--navy); outline-offset: 2px; }
  .doc h1 { font-size: 22px; } .doc h2 { font-size: 18px; margin-top: 32px; } .doc h3 { font-size: 16px; }
  .doc img { max-width: 100%; height: auto; border: 1px solid var(--line); border-radius: 8px; }
  .doc table { border-collapse: collapse; display: block; overflow-x: auto; max-width: 100%; }
  .doc th, .doc td { border: 1px solid var(--line); padding: 6px 10px; text-align: left; vertical-align: top; }
  .doc th { background: var(--alt); }
  .doc td img { min-width: 180px; max-width: 320px; }
  .doc td ul { margin: 0; padding-left: 1.2em; }
  .doc blockquote { margin: 0; padding: 4px 14px; border-left: 4px solid var(--navy); background: var(--alt); }
  .doc code { background: var(--alt); padding: 1px 4px; border-radius: 4px; overflow-wrap: anywhere; }
  .doc pre { overflow-x: auto; background: var(--alt); padding: 12px; border-radius: 8px; }
  .doc .diagram { overflow-x: auto; padding: 12px; background: #fff; border: 1px solid var(--line); border-radius: 8px; margin: 12px 0; }
  .fallback { white-space: pre-wrap; font: 14px/1.5 ui-monospace, SFMono-Regular, Menlo, monospace; }
</style>
</head>
<body>
<main>
  <header>
    <h1 id="title"></h1>
    <p id="facts"></p>
  </header>
  <div role="tablist" aria-label="Approval gates" id="tabs"></div>
  <div id="panels"></div>
</main>
<script id="review-data" type="application/json">__DATA__</script>
<script src="__MARKED__"></script>
<script src="__PURIFY__"></script>
<script>
{
  const data = JSON.parse(document.getElementById("review-data").textContent);
  document.getElementById("title").textContent = data.title;
  document.getElementById("facts").textContent = data.facts;
  const tabs = document.getElementById("tabs"), panels = document.getElementById("panels");
  const render = (text) => {
    if (window.marked && window.DOMPurify) {
      const div = document.createElement("div");
      div.className = "doc";
      div.innerHTML = DOMPurify.sanitize(marked.parse(text));
      return div;
    }
    const pre = document.createElement("pre");
    pre.className = "fallback";
    pre.textContent = text;
    return pre;
  };
  const buttons = data.docs.map((doc, i) => {
    const tab = document.createElement("button");
    tab.setAttribute("role", "tab");
    tab.id = "tab-" + i;
    tab.setAttribute("aria-controls", "panel-" + i);
    tab.textContent = doc.label;
    const panel = document.createElement("section");
    panel.setAttribute("role", "tabpanel");
    panel.id = "panel-" + i;
    panel.setAttribute("aria-labelledby", tab.id);
    panel.appendChild(render(doc.text));
    tabs.appendChild(tab);
    panels.appendChild(panel);
    return tab;
  });
  const select = (tab, focus) => {
    buttons.forEach((t) => {
      const on = t === tab;
      t.setAttribute("aria-selected", on ? "true" : "false");
      t.tabIndex = on ? 0 : -1;
      document.getElementById(t.getAttribute("aria-controls")).hidden = !on;
    });
    if (focus) tab.focus();
  };
  buttons.forEach((tab, i) => {
    tab.addEventListener("click", () => select(tab, true));
    tab.addEventListener("keydown", (e) => {
      if (e.key !== "ArrowRight" && e.key !== "ArrowLeft") return;
      select(buttons[(i + (e.key === "ArrowRight" ? 1 : buttons.length - 1)) % buttons.length], true);
      e.preventDefault();
    });
  });
  if (buttons.length) select(buttons[buttons.length - 1], false);

  const diagrams = Array.from(document.querySelectorAll(".doc pre > code.language-mermaid")).map((code) => {
    const box = document.createElement("div");
    box.className = "diagram";
    box.textContent = code.textContent;
    code.parentElement.replaceWith(box);
    return box;
  });
  if (diagrams.length) {
    const script = document.createElement("script");
    script.src = "__MERMAID__";
    script.onload = () => {
      window.mermaid.initialize({ startOnLoad: false, securityLevel: "strict", theme: "default" });
      diagrams.forEach((box, i) => {
        window.mermaid.render("diagram-" + i, box.textContent)
          .then(({ svg }) => { box.innerHTML = svg; box.dataset.rendered = "1"; })
          .catch(() => { box.classList.add("fallback"); });
      });
    };
    document.body.appendChild(script);
  }
}
</script>
</body>
</html>
"""


def write_site(session, docs, out_dir, title, facts):
    if out_dir.exists():
        shutil.rmtree(out_dir)
    out_dir.mkdir(parents=True)
    for doc in docs:
        for src in doc["images"]:
            target = out_dir / src
            target.parent.mkdir(parents=True, exist_ok=True)
            shutil.copyfile(session / src, target)
    data = {"title": title, "facts": facts, "docs": [{"label": d["label"], "text": d["text"]} for d in docs]}
    payload = json.dumps(data, ensure_ascii=False).replace("<", "\\u003c")
    page = (
        PAGE_TEMPLATE.replace("__TITLE__", title.replace("&", "&amp;").replace("<", "&lt;"))
        .replace("__MARKED__", MARKED)
        .replace("__PURIFY__", PURIFY)
        .replace("__MERMAID__", MERMAID)
        .replace("__DATA__", payload)
    )
    (out_dir / "index.html").write_text(page, encoding="utf-8")
    return sorted({src for d in docs for src in d["images"]})


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    parser.add_argument("--session", help="session folder (default: the current branch's latest)")
    parser.add_argument("--req", help="requirement ID for the title (default: read from the audit documents)")
    parser.add_argument("--out-dir", help="output folder (default: build/pipeline-reviews/<branch-slug>/)")
    parser.add_argument("--kind", choices=["pipeline", "brainstorm"], default="pipeline", help="which run to render")
    parser.add_argument("--final", action="store_true", help="brainstorm: title for the artifact kept after the final approval")
    parser.add_argument("--brn", help="brainstorm ID for the title (default: read from the stage documents)")
    parser.add_argument("--topic", help="brainstorm topic for the title (default: read from the stage documents)")
    args = parser.parse_args()
    brainstorm = args.kind == "brainstorm"

    branch = current_branch()
    slug = branch_slug(branch)
    session = Path(args.session).resolve() if args.session else latest_session(slug)
    if not session or not session.is_dir():
        die(f"no session folder for branch '{branch}'; pass --session docs/work/<folder>")
    docs, problems = collect(session, BRAINSTORM_STAGES if brainstorm else AUDITS)
    if problems:
        die("\n  ".join(["stage documents are not ready:" if brainstorm else "audit documents are not ready:", *problems]))
    generated = datetime.now(timezone.utc).strftime("%Y-%m-%d %H:%M UTC")
    if brainstorm:
        brn, topic = brainstorm_id(docs, args.brn, args.topic)
        title = brainstorm_title(branch, brn, topic, args.final)
        facts = f"{PROJECT_NAME} · branch {branch} · {len(docs)} of {len(BRAINSTORM_STAGES)} stage(s) · generated {generated}"
    else:
        title = artifact_title(branch, requirement_id(docs, args.req))
        facts = f"Branch {branch} · {len(docs)} gate document(s) · generated {generated}"
    default_dir = (BRAINSTORM_BUILD_DIR if brainstorm else BUILD_DIR) / slug
    out_dir = Path(args.out_dir) if args.out_dir else default_dir
    images = write_site(session, docs, out_dir, title, facts)
    shown = out_dir.resolve().relative_to(ROOT) if out_dir.resolve().is_relative_to(ROOT) else out_dir
    print(f"pipeline-review: wrote {shown}/ (index.html + {len(images)} image(s)) — {', '.join(d['file'] for d in docs)}")
    print(f"  artifact title: {title}")
    print("  publish files: index.html" + "".join(f", {src}" for src in images))


if __name__ == "__main__":
    main()
