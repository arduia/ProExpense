# Work Sessions — Standard Format

Every agent session that works on a branch keeps its working memory here, **locally**: the session
folders are gitignored and never committed, so they never show up in a branch, a PR or its review
report. Only this README and `_templates/` are committed. The tracker is how the agent (and a
resumed session in the same container) sees what was planned, what is done and what the gates
returned. A reclaimed container loses it, so anything that must outlive the session goes into a
permanent document instead: the requirement, the technical design, a user story, the PR review
notes or the code.

`AGENTS.md` (Step 1 and Step 7.5) makes this mandatory.

## Layout

```
docs/work/
  README.md                       this standard
  _templates/                     copied by scripts/work-tracker.sh new
    status.md
    implementation.md
  <branch-slug>--<session-id>/    one folder per working session — local, gitignored
    status.md                     a. status tracker
    implementation.md             b. implementation detail
    …                             pipeline runs: verification.md, audit-*.md, design/, patches
```

- `<branch-slug>` is the branch name with `/` replaced by `-`.
- `<session-id>` is the first 8 characters of the session ID after its prefix, for example
  `claude-workflow-refinement--01J6dvJQ`.
- Each session creates its own folder and only ever edits that folder. Two sessions, even on the
  same branch, cannot collide.
- Never `git add -f` a session folder. Delete it locally when the work is done. (Folders committed
  before this rule stay in history; they are not added to.)

## The two files

| File | Purpose | Edited |
|------|---------|--------|
| `status.md` | Working memory: session summary, gate results, planned work, blockers, next action | Often. Rewrite freely, keep it short |
| `implementation.md` | Scope, the approved plan, design decisions, files touched, story/test traceability, risks | Written at planning time, then amended when decisions change |

## Lifecycle

1. **Start.** After Step 1 settles the branch, run `bash scripts/work-tracker.sh new`. It refuses
   to overwrite an existing folder. Fill in the session summary and the plan.
2. **Continuing a branch.** A later session creates its own folder, sets `continues:` to the
   previous folder name, and carries forward the unfinished work. It does not edit the earlier
   folder, which stays as the record of that session.
3. **During.** Update `status.md` at every checkpoint (it is not part of any commit). Move each
   gate row to its result with evidence: the command run and its outcome, a commit SHA, a story ID.
   Mark a gate that does not apply ⏭️ with a reason; never delete the row.
4. **Plans.** Anything planned in the session, including plan-mode output the user approved, is
   written to `implementation.md` before implementation starts.
5. **Close-out.** The Workflow status block in the final message (`AGENTS.md` Step 7.5) is copied
   from the gate table, not written from memory. Set `state: done`, then run
   `bash scripts/work-tracker.sh check`. Push the work, not the tracker.
6. **Resume.** The SessionStart hook runs `bash scripts/work-tracker.sh show` and prints the
   latest local `status.md` for the current branch, so a resumed session picks up from it. A fresh
   container has none: start a new folder and rebuild the state from the branch, the PR and the
   permanent documents.

## `state` values

`planning` · `in-progress` · `blocked` · `verifying` · `done`

## Script

```bash
bash scripts/work-tracker.sh new [--branch B] [--base B] [--session ID]
bash scripts/work-tracker.sh show [--branch B]
bash scripts/work-tracker.sh check [folder]
```

- `new` creates the folder from the templates. The session ID comes from `--session`, then
  `CLAUDE_CODE_REMOTE_SESSION_ID`, then a timestamp.
- `show` prints the latest `status.md` for the branch, picked by its `updated:` value.
- `check` fails while any `{{FILL}}` marker remains, or when a gate row is missing or still ⬜
  with `state: done`. With no argument it checks the latest folder for the current branch.

## Rules

- Nothing secret or personal goes in these files. The repository is public.
- Record results that were actually observed. A gate is ✅ only with evidence beside it.
- These files are the source of truth for session progress. An in-session task list may mirror
  them but never replaces them.
