#!/usr/bin/env python3
"""Measure each workflow of an agent session (time and tokens) for the private performance page and sheet.

    python3 scripts/agent-performance.py start "Short name"   a new workflow starts with the last user message
    python3 scripts/agent-performance.py mark "6 Verify"      a stage of it starts now
    python3 scripts/agent-performance.py build [--history runs.json] [--scope TEXT] [--pr URL]

`build` reads this session's Claude Code transcript, merges its workflows into the history downloaded from
the artifact and writes build/agent-performance/{index.html,runs.json,rows.json}; rows.json holds this
session's rows for the workflow sheet. Only numbers, tool names,
Gradle task names, branch, stage and
the given workflow names and scopes are kept: never a prompt, reply, command or file content.
Guide: docs/agent_performance.md
"""

import argparse
import collections
import datetime as dt
import json
import os
import re
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "build" / "agent-performance"
MARKS = OUT / "marks"
PAGE = Path(__file__).resolve().with_name("agent-performance.html")
ARTIFACT_TITLE = "Agent performance — Pro Expense"
SHEET_TITLE = "Agent workflow log — Pro Expense"
SHEET_COLUMNS = ["Name", "Scope of change", "Date", "Agent min", "Output tokens", "Most time in", "Most AI in", "New input tokens",
                 "User wait min", "Tool calls", "Failed calls", "PR", "Branch", "Model", "Run ID"]

WAIT, REPORT, VERIFY, EDIT, GIT, EXPLORE = (
    "Waiting on background work", "Reports and artifacts", "Build and verify", "Writing code and docs",
    "Git and pull requests", "Exploring the codebase")
RESEARCH, DELEGATE, REPLY, OTHER = "Research and skills", "Subagents", "Replying to the user", "Other tools"
BASH_RULES = [
    (WAIT, r"\buntil \[|\bsleep \d{2,}"),
    (REPORT, r"pr-review-sheet|pipeline-review|agent-performance|canvas-render"),
    (VERIFY, r"gradlew|unittest|pytest|design-compare\.py|warm-gradle-cache|setup-android-toolchain"),
    (GIT, r"\bgit (commit|push|merge|rebase|checkout)\b|\bgh (api|pr)\b"),
    (EDIT, r"cat >|\bsed -i|\.write\(|\btee "),
]
TOOL_ACTIVITY = {
    "Read": EXPLORE, "Grep": EXPLORE, "Glob": EXPLORE, "Edit": EDIT, "Write": EDIT, "NotebookEdit": EDIT,
    "Agent": DELEGATE, "Skill": RESEARCH, "ToolSearch": RESEARCH, "WebSearch": RESEARCH, "WebFetch": RESEARCH,
    "Monitor": WAIT,
}
USER_TOOLS = {"AskUserQuestion", "ExitPlanMode"}
HEREDOC_RE = re.compile(r"<<-?\s*['\"]?(\w+)['\"]?.*?\n\1(?=\n|$)", re.S)
AREA_RE = re.compile(
    r"(?<![\w.-])((?:feature|core)/[a-z]+|app|shared|iosApp|konsist-test|docs|scripts|design-system-spec|gradle"
    r"|\.agents|\.claude|\.cursor|\.github)/|\b(AGENTS\.md|CLAUDE\.md|(?:settings|build)\.gradle\.kts)")
NO_AREA = "No single area"


def die(message):
    print(f"agent-performance: {message}", file=sys.stderr)
    sys.exit(1)


def parse_time(value):
    return dt.datetime.fromisoformat(value.replace("Z", "+00:00"))


def activity_of(name, tool_input):
    if name == "Bash":
        full = str(tool_input.get("command", ""))
        command = HEREDOC_RE.sub("", full)  # text being written must not decide what the command does
        if len(command) < len(full) / 2:
            return EDIT
        return next((activity for activity, rule in BASH_RULES if re.search(rule, command)), EXPLORE)
    if name.startswith("mcp__claude-artifacts__"):
        return REPORT
    if name.startswith("mcp__") and re.search("context7|docs", name, re.I):
        return RESEARCH
    return TOOL_ACTIVITY.get(name, OTHER)


def areas_of(tool_input):
    text = json.dumps(tool_input).replace(str(ROOT) + "/", "").replace("\\n", " ")
    found = {a or ("Agent instructions" if b.endswith(".md") else "Build files") for a, b in AREA_RE.findall(text)}
    return sorted(found) or [NO_AREA]


def call_name(name, tool_input):
    """A label with no private text: the tool, or the Gradle tasks it ran."""
    command = str(tool_input.get("command", "")) if name == "Bash" else ""
    if "gradlew" in command:
        tasks = re.findall(r"(?<=\s)(:[\w:]+|(?:verify|check|test|assemble|record|compile)[A-Z]?\w*)(?=\s|$)",
                           command.split("gradlew", 1)[1].split("\n")[0])
        return " ".join(["gradlew", *dict.fromkeys(tasks)][:4])
    return name.replace("mcp__", "").replace("__", " / ")


def shares(calls, key):
    """Equal share of a message for each call, then for each activity or area of that call."""
    result = collections.Counter()
    for call in calls:
        values = call[key]
        for value in values:
            result[value] += 1 / len(calls) / len(values)
    return result


def read_entries(path):
    entries = []
    for line in Path(path).read_text(encoding="utf-8").splitlines():
        try:
            entry = json.loads(line)
        except json.JSONDecodeError:
            continue  # the last line may still be being written
        if entry.get("type") in ("user", "assistant") and entry.get("timestamp"):
            entries.append(entry)
    return entries


def blocks_of(entry):
    content = (entry.get("message") or {}).get("content")
    return [b for b in content if isinstance(b, dict)] if isinstance(content, list) else []


def is_human(entry):
    if entry["type"] != "user" or entry.get("isMeta") or any(b.get("type") == "tool_result" for b in blocks_of(entry)):
        return False
    return (entry.get("origin") or {"kind": "human"}).get("kind") == "human"


class Totals:
    """Seconds and output tokens per activity, area and stage."""

    def __init__(self, marks):
        self.marks = marks
        self.seconds = {k: collections.Counter() for k in ("activity", "area", "stage")}
        self.tokens = {k: collections.Counter() for k in ("activity", "area", "stage")}

    def stage_at(self, when):
        return next((name for start, name in reversed(self.marks) if start <= when), "Not marked")

    def add(self, target, amount, activity, area, when):
        for key, split in (("activity", activity), ("area", area), ("stage", {self.stage_at(when): 1})):
            for name, share in split.items():
                target[key][name] += amount * share

    def rows(self, key):
        names = set(self.seconds[key]) | set(self.tokens[key])
        rows = [{"name": n, "seconds": round(self.seconds[key][n]), "tokens": round(self.tokens[key][n])} for n in names]
        return sorted((r for r in rows if r["seconds"] or r["tokens"]), key=lambda r: (-r["seconds"], r["name"]))


def measure(entries, marks=(), subagents=()):
    if not entries:
        die("the transcript has no messages")
    calls, message_calls = {}, collections.defaultdict(list)
    for entry in entries:
        for block in blocks_of(entry):
            if block.get("type") == "tool_use" and block["id"] not in calls:
                tool_input = block.get("input") or {}
                activity = activity_of(block["name"], tool_input)
                call = {"name": block["name"], "label": call_name(block["name"], tool_input), "activity": [activity],
                        "area": [NO_AREA] if activity == WAIT else areas_of(tool_input)}
                calls[block["id"]] = call
                message_calls[entry["message"].get("id")].append(call)

    def split(message_id, key):
        found = message_calls.get(message_id)
        return shares(found, key) if found else {REPLY if key == "activity" else NO_AREA: 1}

    totals, usage, models = Totals(list(marks)), {}, collections.Counter()
    model_s = tool_s = wait_s = user_s = 0.0
    prompts = 0
    pending, finished, errors = {}, [], collections.Counter()
    previous = None
    for entry in entries:
        now = parse_time(entry["timestamp"])
        gap = max(0.0, (now - previous).total_seconds()) if previous else 0.0
        results = [b for b in blocks_of(entry) if b.get("type") == "tool_result"]
        is_prompt = entry["type"] == "user" and not results and not entry.get("isMeta")
        from_human = is_human(entry)
        if pending:
            open_calls = [call for _, call in pending.values()]
            if any(call["name"] in USER_TOOLS for call in open_calls):
                user_s += gap
            else:
                tool_s += gap
                totals.add(totals.seconds, gap, shares(open_calls, "activity"), shares(open_calls, "area"), now)
        elif entry["type"] == "assistant":
            model_s += gap
            message_id = entry["message"].get("id")
            totals.add(totals.seconds, gap, split(message_id, "activity"), split(message_id, "area"), now)
        elif from_human:
            user_s += gap
        elif is_prompt:
            wait_s += gap
            totals.add(totals.seconds, gap, {WAIT: 1}, {NO_AREA: 1}, now)
        prompts += from_human
        previous = max(previous, now) if previous else now

        if entry["type"] == "assistant":
            message = entry["message"]
            if message.get("usage"):
                usage[message.get("id")] = (message["usage"], now)  # repeated on every block: keep the last
                models[message.get("model", "unknown")] += 1
            for block in blocks_of(entry):
                if block.get("type") == "tool_use":
                    pending[block["id"]] = (now, calls[block["id"]])
        for block in results:
            started = pending.pop(block.get("tool_use_id"), None)
            if not started:
                continue
            start, call = started
            finished.append((round((now - start).total_seconds()), call))
            if block.get("is_error"):
                errors[call["activity"][0]] += 1

    tokens = collections.Counter()

    def count(used):
        tokens["output"] += used.get("output_tokens") or 0
        tokens["thinking"] += (used.get("output_tokens_details") or {}).get("thinking_tokens") or 0
        tokens["new_input"] += (used.get("input_tokens") or 0) + (used.get("cache_creation_input_tokens") or 0)
        tokens["cached_input"] += used.get("cache_read_input_tokens") or 0

    for message_id, (used, when) in usage.items():
        count(used)
        totals.add(totals.tokens, used.get("output_tokens") or 0,
                   split(message_id, "activity"), split(message_id, "area"), when)
    requests = len(usage)
    for sub_entries in subagents:
        sub_usage = {e["message"].get("id"): (e["message"]["usage"], parse_time(e["timestamp"]))
                     for e in sub_entries if e["type"] == "assistant" and e["message"].get("usage")}
        requests += len(sub_usage)
        for used, when in sub_usage.values():
            count(used)
            totals.add(totals.tokens, used.get("output_tokens") or 0, {DELEGATE: 1}, {NO_AREA: 1}, when)

    slowest = [{"name": c["label"], "activity": c["activity"][0], "seconds": s}
               for s, c in sorted(finished, key=lambda item: -item[0])[:8] if s >= 1 and c["name"] not in USER_TOOLS]
    return {
        "started": entries[0]["timestamp"], "ended": previous.isoformat().replace("+00:00", "Z"),
        "seconds": {"agent": round(model_s + tool_s + wait_s), "model": round(model_s), "tools": round(tool_s),
                    "waiting": round(wait_s), "user": round(user_s)},
        "tokens": {k: tokens[k] for k in ("output", "thinking", "new_input", "cached_input")},
        "models": [name for name, _ in models.most_common() if name != "<synthetic>"],
        "prompts": prompts, "requests": requests, "subagents": len(subagents), "tool_calls": len(calls),
        "tool_errors": sum(errors.values()), "errors_by_activity": dict(errors),
        "activity": totals.rows("activity"), "area": totals.rows("area"),
        "stage": totals.rows("stage") if marks else [], "slowest": slowest,
    }


def split_workflows(entries, starts):
    """[(name, entries)]: a workflow begins at the last human message before its start mark."""
    prompts = [i for i, e in enumerate(entries) if is_human(e)]
    cuts = {0: None}
    for at, name in starts:
        before = [i for i in prompts if parse_time(entries[i]["timestamp"]) <= at]
        cuts[before[-1] if before else 0] = name
    edges = sorted(cuts)
    if len(edges) > 1 and cuts[0] is None and not any(e["type"] == "assistant" for e in entries[:edges[1]]):
        edges.pop(0)  # nothing was done before the first workflow
    return [(cuts[a], entries[a:b]) for a, b in zip(edges, [*edges[1:], len(entries)])]


def merge(history, run):
    """The same workflow measured again replaces its earlier row and keeps its name, scope and PR."""
    def key(r):
        return r["session"], r["started"]
    earlier = next((r for r in history if key(r) == key(run)), {})
    run = {**run, **{k: run.get(k) or earlier.get(k, "") for k in ("label", "scope", "pr")}}
    return sorted([*(r for r in history if key(r) != key(run)), run], key=lambda r: r["started"])


def sheet_row(run):
    top_ai = max(run["activity"], key=lambda a: a["tokens"], default={"name": ""})
    top_time = run["activity"][0] if run["activity"] else {"name": ""}
    return [run["label"], run["scope"], run["started"][:10], round(run["seconds"]["agent"] / 60, 1), run["tokens"]["output"],
            top_time["name"], top_ai["name"], run["tokens"]["new_input"], round(run["seconds"]["user"] / 60, 1),
            run["tool_calls"], run["tool_errors"], run["pr"], run["branch"], ", ".join(run["models"]),
            f"{run['session']} {run['started'][:16]}"]


def load_history(path):
    if not path:
        return []
    try:
        history = json.loads(Path(path).read_text(encoding="utf-8"))
    except (OSError, json.JSONDecodeError) as error:
        die(f"cannot read the history {path}: {error}")
    if not isinstance(history, list) or not all(isinstance(r, dict) and "session" in r and "started" in r for r in history):
        die(f"{path} is not a list of runs; nothing written, so the history is not lost")
    return history


def session_id():
    raw = os.environ.get("CLAUDE_CODE_REMOTE_SESSION_ID") or os.environ.get("CLAUDE_CODE_SESSION_ID") or "local"
    return re.sub(r"^(cse|session)_", "", raw)


def find_transcript():
    home = Path(os.environ.get("CLAUDE_CONFIG_DIR", Path.home() / ".claude"))
    folder = home / "projects" / re.sub(r"[^A-Za-z0-9]", "-", str(ROOT))
    found = sorted(folder.glob("*.jsonl"), key=lambda p: p.stat().st_mtime)
    return found[-1] if found else die(f"no Claude Code transcript in {folder}; pass --transcript")


def read_marks(session, kind):
    path = MARKS / f"{session}.jsonl"
    marks = map(json.loads, path.read_text(encoding="utf-8").splitlines()) if path.exists() else []
    return sorted((parse_time(m["at"]), m[kind]) for m in marks if kind in m)


def cmd_mark(args):
    MARKS.mkdir(parents=True, exist_ok=True)
    at = getattr(args, "at", None) or dt.datetime.now(dt.timezone.utc).isoformat()
    parse_time(at)
    with open(MARKS / f"{session_id()}.jsonl", "a", encoding="utf-8") as marks:
        marks.write(json.dumps({"at": at, args.kind: args.name}) + "\n")
    print(f"agent-performance: {args.kind} '{args.name}' starts at {at[:19]}")


def cmd_build(args):
    runs = load_history(args.history)
    transcript = Path(args.transcript) if args.transcript else find_transcript()
    subagents = [read_entries(p) for p in sorted(transcript.with_suffix("").glob("subagents/**/*.jsonl"))]
    session = session_id()
    stages = read_marks(session, "stage")
    workflows = split_workflows(read_entries(transcript), read_marks(session, "workflow"))
    branch = subprocess.run(["git", "-C", str(ROOT), "rev-parse", "--abbrev-ref", "HEAD"],
                            capture_output=True, text=True).stdout.strip()
    mine = []
    for index, (name, entries) in enumerate(workflows):
        last = index == len(workflows) - 1
        since = parse_time(entries[0]["timestamp"]) if entries else None
        until = parse_time(workflows[index + 1][1][0]["timestamp"]) if not last else None

        def inside(when):
            return since <= when and (until is None or when < until)
        own_subagents = [[e for e in s if inside(parse_time(e["timestamp"]))] for s in subagents]
        run = measure(entries, [m for m in stages if inside(m[0])], [s for s in own_subagents if s])
        given = {"label": args.label, "scope": args.scope, "pr": args.pr} if last else {}
        run = {"session": session, "branch": branch, "label": given.get("label") or name,
               "scope": given.get("scope"), "pr": given.get("pr"), **run}
        runs = merge(runs, run)
        mine.append(run["started"])
    for run in runs:
        run["label"] = run["label"] or run["branch"]
    rows = [sheet_row(r) for r in runs if r["session"] == session and r["started"] in mine]
    OUT.mkdir(parents=True, exist_ok=True)
    (OUT / "runs.json").write_text("[\n" + ",\n".join(json.dumps(r, ensure_ascii=False) for r in runs) + "\n]\n", encoding="utf-8")
    (OUT / "index.html").write_text(PAGE.read_text(encoding="utf-8"), encoding="utf-8")
    (OUT / "rows.json").write_text(json.dumps({"columns": SHEET_COLUMNS, "rows": rows}, ensure_ascii=False, indent=1), encoding="utf-8")
    print(f"agent-performance: {len(runs)} run(s) in {OUT.relative_to(ROOT)}/ (index.html, runs.json; rows.json for the sheet)\n"
          f"  page: {ARTIFACT_TITLE}\n  sheet: {SHEET_TITLE}, {len(rows)} row(s) from this session:")
    for row in rows:
        print("  " + json.dumps(row, ensure_ascii=False))


def main():
    parser = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    commands = parser.add_subparsers(dest="command", required=True)
    start = commands.add_parser("start")
    start.add_argument("name", help="short name of the workflow")
    start.add_argument("--at", help="ISO time, when the start was not marked at the time")
    start.set_defaults(run=cmd_mark, kind="workflow")
    mark = commands.add_parser("mark")
    mark.add_argument("name", help="stage name")
    mark.set_defaults(run=cmd_mark, kind="stage")
    build = commands.add_parser("build")
    build.add_argument("--history", help="runs.json downloaded from the artifact")
    build.add_argument("--label", help="rename the latest workflow")
    build.add_argument("--scope", help="scope of change of the latest workflow, one line")
    build.add_argument("--pr", help="pull request of the latest workflow")
    build.add_argument("--transcript", help="transcript file (default: the newest one of this project)")
    build.set_defaults(run=cmd_build)
    args = parser.parse_args()
    args.run(args)


if __name__ == "__main__":
    main()
