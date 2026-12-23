"""Tests for scripts/agent-performance.py: what is measured, what is never stored, and the kept history."""

import datetime as dt
import importlib.util
import json
import os
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

SCRIPT = Path(__file__).resolve().parents[1] / "agent-performance.py"
spec = importlib.util.spec_from_file_location("agent_performance", SCRIPT)
perf = importlib.util.module_from_spec(spec)
spec.loader.exec_module(perf)

SECRET = "my-private-text"


def at(second):
    return (dt.datetime(2026, 1, 1, tzinfo=dt.timezone.utc) + dt.timedelta(seconds=second)).isoformat()


def prompt(second, kind="human"):
    return {"type": "user", "timestamp": at(second), "origin": {"kind": kind}, "message": {"content": SECRET}}


def reply(second, mid, blocks, output=100):
    usage = {"input_tokens": 1, "cache_creation_input_tokens": 9, "cache_read_input_tokens": 50, "output_tokens": output}
    return {"type": "assistant", "timestamp": at(second),
            "message": {"id": mid, "model": "m", "usage": usage, "content": blocks}}


def use(call_id, name, **tool_input):
    return {"type": "tool_use", "id": call_id, "name": name, "input": tool_input}


def result(second, call_id, error=False):
    block = {"type": "tool_result", "tool_use_id": call_id, "is_error": error, "content": SECRET}
    return {"type": "user", "timestamp": at(second), "message": {"content": [block]}}


def seconds(run, key="activity"):
    return {r["name"]: r["seconds"] for r in run[key]}


class MeasureTest(unittest.TestCase):
    def test_time_is_split_between_model_tools_and_user(self):
        run = perf.measure([
            prompt(0), reply(10, "a", [use("1", "Bash", command=f"./gradlew verifyAll {SECRET}")]), result(70, "1"),
            reply(75, "b", [{"type": "text", "text": SECRET}]), prompt(1000), reply(1005, "c", [])])
        self.assertEqual(run["seconds"], {"agent": 80, "model": 20, "tools": 60, "waiting": 0, "user": 925})
        self.assertEqual(seconds(run), {perf.VERIFY: 70, perf.REPLY: 10})
        self.assertEqual(run["prompts"], 2)

    def test_usage_repeated_on_each_block_is_counted_once(self):
        run = perf.measure([prompt(0), reply(1, "a", [{"type": "thinking"}]), reply(2, "a", [{"type": "text"}])])
        self.assertEqual(run["tokens"]["output"], 100)
        self.assertEqual(run["tokens"]["new_input"], 10)
        self.assertEqual(run["requests"], 1)

    def test_parallel_calls_share_the_elapsed_time(self):
        run = perf.measure([
            prompt(0), reply(0, "a", [use("1", "Read", file_path="app/src/A.kt"), use("2", "Edit", file_path="docs/x.md")]),
            result(10, "1"), result(30, "2")])
        self.assertEqual(run["seconds"]["tools"], 30)
        self.assertEqual(seconds(run), {perf.EXPLORE: 5, perf.EDIT: 25})
        self.assertEqual(seconds(run, "area"), {"app": 5, "docs": 25})

    def test_waiting_for_a_background_task_is_not_user_time(self):
        run = perf.measure([prompt(0), reply(5, "a", []), prompt(65, kind="task-notification"), reply(66, "b", [])])
        self.assertEqual((run["seconds"]["waiting"], run["seconds"]["user"], run["prompts"]), (60, 0, 1))

    def test_a_question_to_the_user_is_user_time(self):
        run = perf.measure([prompt(0), reply(1, "a", [use("1", "AskUserQuestion")]), result(301, "1")])
        self.assertEqual((run["seconds"]["agent"], run["seconds"]["user"]), (1, 300))

    def test_stages_errors_and_subagents(self):
        entries = [prompt(0), reply(10, "a", [use("1", "Bash", command="git push")]), result(30, "1", error=True)]
        run = perf.measure(entries, marks=[(perf.parse_time(at(20)), "7 Push")], subagents=[[reply(25, "s", [], 40)]])
        self.assertEqual(seconds(run, "stage"), {"Not marked": 10, "7 Push": 20})
        self.assertEqual(run["errors_by_activity"], {perf.GIT: 1})
        self.assertEqual(run["tokens"]["output"], 140)
        self.assertIn({"name": perf.DELEGATE, "seconds": 0, "tokens": 40}, run["activity"])

    def test_waiting_commands_do_not_count_for_a_project_area(self):
        run = perf.measure([prompt(0), reply(0, "a", [use("1", "Bash", command="until [ -f scripts/x ]; do :; done")]), result(9, "1")])
        self.assertEqual(seconds(run, "area"), {perf.NO_AREA: 9})


    def test_text_being_written_does_not_decide_the_activity(self):
        written = "cat > a.md <<'E'\n" + "until [ x ]; ./gradlew verifyAll\n" * 5 + "E\necho ok"
        self.assertEqual(perf.activity_of("Bash", {"command": written}), perf.EDIT)
        self.assertEqual(perf.activity_of("Bash", {"command": "./gradlew test; python3 - <<E\nsleep 45\nE\necho a longer tail here"}), perf.VERIFY)


class BuildTest(unittest.TestCase):
    def setUp(self):
        folder = tempfile.TemporaryDirectory()
        self.addCleanup(folder.cleanup)
        self.root = Path(folder.name)
        (self.root / "scripts").mkdir()
        for name in ("agent-performance.py", "agent-performance.html"):
            (self.root / "scripts" / name).write_text((SCRIPT.parent / name).read_text(encoding="utf-8"), encoding="utf-8")
        self.transcript = self.root / "t.jsonl"
        self.transcript.write_text("\n".join(json.dumps(e) for e in [
            prompt(0), reply(1, "a", [use("1", "Bash", command=f"cat {SECRET}")]), result(5, "1")]) + '\n{"cut', encoding="utf-8")
        self.runs = self.root / "build" / "agent-performance" / "runs.json"

    def script(self, *args, session="cse_one"):
        return subprocess.run([sys.executable, str(self.root / "scripts" / "agent-performance.py"), *args],
                              env=dict(os.environ, CLAUDE_CODE_REMOTE_SESSION_ID=session), capture_output=True, text=True)

    def build(self, *args, **kwargs):
        return self.script("build", "--transcript", str(self.transcript), *args, **kwargs)

    def test_history_is_kept_and_the_same_run_is_replaced(self):
        self.assertEqual(self.build().returncode, 0)
        self.assertEqual(self.build("--history", str(self.runs), session="cse_two").returncode, 0)
        self.assertEqual(self.build("--history", str(self.runs), "--label", "Again", session="cse_two").returncode, 0)
        self.assertEqual([(r["session"], r["label"] == "Again") for r in json.loads(self.runs.read_text())],
                         [("one", False), ("two", True)])

    def test_nothing_private_is_written(self):
        self.build()
        for name in ("runs.json", "rows.json", "index.html"):
            self.assertNotIn(SECRET, (self.runs.parent / name).read_text(encoding="utf-8"))

    def test_each_workflow_of_a_session_is_its_own_row(self):
        entries = [prompt(0), reply(10, "a", []), prompt(100), reply(130, "b", []), prompt(200), reply(260, "c", [])]
        self.transcript.write_text("\n".join(map(json.dumps, entries)), encoding="utf-8")
        self.script("start", "First", "--at", at(3))
        self.script("start", "Second", "--at", at(105))
        self.assertEqual(self.build("--scope", "Docs only", "--pr", "URL").returncode, 0)
        table = json.loads((self.runs.parent / "rows.json").read_text())
        rows = [dict(zip(table["columns"], row, strict=True)) for row in table["rows"]]
        self.assertEqual([(r["Name"], r["Scope of change"], r["PR"], r["Agent min"], r["User wait min"]) for r in rows],
                         [("First", "", "", 0.2, 0.0), ("Second", "Docs only", "URL", 1.5, 1.2)])
        self.assertEqual(len({r["Run ID"] for r in rows}), 2)

    def test_measuring_again_keeps_the_name_scope_and_pr(self):
        self.build("--label", "Named", "--scope", "One module", "--pr", "URL")
        self.build("--history", str(self.runs))
        run, = json.loads(self.runs.read_text())
        self.assertEqual((run["label"], run["scope"], run["pr"]), ("Named", "One module", "URL"))

    def test_a_damaged_history_stops_the_build(self):
        bad = self.root / "bad.json"
        for content in ("{", '{"a": 1}'):
            bad.write_text(content)
            self.assertNotEqual(self.build("--history", str(bad)).returncode, 0)
        self.assertFalse(self.runs.exists())

    def test_a_mark_reaches_the_run(self):
        self.script("mark", "6 Verify")
        self.build()
        self.assertEqual([s["name"] for s in json.loads(self.runs.read_text())[0]["stage"]], ["Not marked"])


if __name__ == "__main__":
    unittest.main()
