# Agent performance log

Every workflow an agent completes in Claude Code is measured and kept in two **private** Claude artifacts:

| Artifact | Holds |
|----------|-------|
| `Agent workflow log — Pro Expense` (a sheet) | One row per workflow: short name, scope of change, date, time, tokens, where most time and AI went, PR |
| `Agent performance — Pro Expense` (a page) | The detail of each run: by activity, project area and stage, the slowest steps, and what needed more than usual |

A workflow is one piece of requested work, from the user's message to its close-out. Follow-ups on the same
work (a fix, opening its PR) belong to it; a new request starts a new one, also in the same session.

## What is recorded

| Measure | Detail |
|---------|--------|
| Time | Agent time (model, tools, background waits); waiting for the user is kept apart |
| AI use | Output, thinking, new input and cached input tokens, model, number of requests |
| Activity | Exploring, writing, build and verify, reports, git, research, waiting, replying |
| Project area | The folders each step names, e.g. `app`, `feature/sync`, `docs` |
| Workflow stage | Only when the run marks its stages (below) |
| Trouble | Failed tool calls and the slowest steps |

Not recorded: prompts, replies, commands and file contents. Not measured: processor and memory use, and
cost in money. Activities come from simple rules in `scripts/agent-performance.py`, so read them as a
guide, not an exact account. A tool's time includes any wait for the user to approve it.

The numbers stay out of the repository: `build/` is gitignored, and no link to either artifact is committed.

## During the work

When a new request comes in, and then at the start of each AGENTS.md step or pipeline stage:

```bash
python3 scripts/agent-performance.py start "Short name"
python3 scripts/agent-performance.py mark "6 Verify"
```

Use the same names every time (`3 Plan`, `4 Tests`, `5 Implement`, `6 Verify`, `7 Push and report`, or
`Stage 5 Implementation` in a pipeline run), so runs can be compared. Time before the first mark shows as
"Not marked".

## At close-out

1. Find the artifact: `list_artifacts` with `query` = `Agent performance — Pro Expense`.
2. **Page found:** note its version (`get_artifact`), then save its history to a file with `read_file` and
   `paths: ["runs.json"]`. **Not found:** there is no history yet.
3. Build: `python3 scripts/agent-performance.py build --history <saved file> --scope "<scope of change, one line>" --pr <PR URL>`
   (leave out `--pr` when there is none).
   Leave out `--history` only when the artifact does not exist.
4. Publish `index.html` and `runs.json` from `build/agent-performance/` with `publish_files`: a new
   artifact (that title, `icon` = `chart`), or the existing `slug` with the `base_version` from step 2.
5. **Conflict** (another session published meanwhile): repeat from step 2, so its run is not lost.

6. **Sheet:** find `Agent workflow log — Pro Expense` with `list_artifacts`, read the Claude Docs guide
   topic `topic.sheets`, then `readSheets` and `readCells`. For each row in
   `build/agent-performance/rows.json`: if its **Run ID** (last column) is in the sheet, update that row,
   else write it below the last one. Match by the header names, keep any column people added, and never
   change another row. If the sheet does not exist, create it from the Sheets artifact type with the
   columns in `rows.json`.

A scope is short and factual, e.g. "Gradle repositories, cache script, docs". Never put brainstorm
content, personal data or secrets in a name or scope.

Measuring the same workflow again replaces its run and keeps its name, scope and PR. A damaged history stops the build, so earlier runs are
never overwritten by an empty list. The final reply is written after measuring and is not counted.

Agents without a Claude Code transcript or the artifact tools (e.g. Cursor) skip this and say so.
