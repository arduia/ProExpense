# Agent performance log

Every Claude Code session measures itself and adds one run to a single **private** Claude artifact titled
`Agent performance — Pro Expense`, for later review. The page answers: where did the agent need the most
time, where did it need the most AI, and was that more than usual?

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

The numbers stay out of the repository: `build/` is gitignored, and no link to the artifact is committed.

## During the work

At the start of each AGENTS.md step or pipeline stage:

```bash
python3 scripts/agent-performance.py mark "6 Verify"
```

Use the same names every time (`3 Plan`, `4 Tests`, `5 Implement`, `6 Verify`, `7 Push and report`, or
`Stage 5 Implementation` in a pipeline run), so runs can be compared. Time before the first mark shows as
"Not marked".

## At close-out

1. Find the artifact: `list_artifacts` with `query` = `Agent performance — Pro Expense`.
2. **Found:** note its version (`get_artifact`), then save its history to a file with `read_file` and
   `paths: ["runs.json"]`. **Not found:** there is no history yet.
3. Build: `python3 scripts/agent-performance.py build --history <saved file> --label "<short name of the work>"`.
   Leave out `--history` only when the artifact does not exist.
4. Publish `index.html` and `runs.json` from `build/agent-performance/` with `publish_files`: a new
   artifact (that title, `icon` = `chart`), or the existing `slug` with the `base_version` from step 2.
5. **Conflict** (another session published meanwhile): repeat from step 2, so its run is not lost.

Measuring the same session again replaces its row. A damaged history stops the build, so earlier runs are
never overwritten by an empty list. The final reply is written after measuring and is not counted.

Agents without a Claude Code transcript or the artifact tools (e.g. Cursor) skip this and say so.
