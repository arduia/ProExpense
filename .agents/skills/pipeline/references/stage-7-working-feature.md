# Stage 7 — Working feature (manual audit, then cleanup)

**Goal:** hand over a verified, pushed feature with durable documentation, get the requester's
**manual audit**, and leave only the permanent documents behind.

| | |
|---|---|
| **IN** | Green verification (stage 6) |
| **OUT** | Pushed branch, finalised permanent documents, `audit-final.md`, and — after approval — the local tracker deleted |
| **Gate** | **Manual audit** by the requester (final approval): a human reviews the working feature; never self-approve. Skipped only when the request explicitly says `audit: none` |
| **Default gates attached** | Steps 7 (push), 7.2 (PR review report), 7.5 (close-out), 8 (retrospective) |

## Process

1. **Prepare.** Run default Step 7: verify the full gate is green, then push (`git push -u origin
   <branch>`; the PR is opened only after the requester says `approved` at the manual audit, or when asked). Finalise the permanent documents: requirement and
   technical design status → `✅ Implemented`; requirements, cases, screen specs and the **technical
   design** match what was actually built (fold in the deviations logged in `implementation.md` and
   note the final option chosen); promote anything durable that lives only in the tracker. Build and
   publish the **PR review report** (default Step 7.2), titled `PR Report: <branch> (no PR yet)`, since PRs are opened by hand (`#<n> PR Report: <branch>` only if a PR is already open), and give its link in the session.
   Write `audit-final.md` from [`../templates/audit-final.md`](../templates/audit-final.md) — concise, no document codes in the body (detail lives in the permanent documents and the PR report); its
   "How to review" names the report by title (the link is never committed).
2. **Manual audit (gate).** Set the stage to `⏸ awaiting approval` and present `audit-final.md`:
   requirements delivered, what changed (modules, screens), the final screen images, the stage 4 design
   detail (stress results and annotations, each with its test), verification
   evidence, deviations, **every decision the agent took on its own** (with its reason and the cost
   of changing it), any escalated or waived items, and how to review the change. Approved →
   cleanup. Changes requested → loop back to the affected stage; once the fix is pushed, rebuild and
   republish the report and update `audit-final.md` before presenting again.
3. **Cleanup (auto, only after the requester says `approve`/`approved`; when the intended changes
   ship in more than one PR, only once the last of them is merged — until then nothing is deleted).** Run the default close-out (Step 7.5): set `state: done` in
   `status.md`, run `bash scripts/work-tracker.sh check`, and copy the Workflow status block from
   it (include the pipeline lines from `default-workflow-fit.md`, **Agent decisions** among them). Then delete the pipeline review artifact (`delete_artifact`; the requester confirms) and the session
   tracker folder locally, audit documents included — the first deletion of the run (it was never committed, so the PR's diff and its notes never list it)
   and push any remaining commits.
4. **Open the PR with the report (auto, same run).** After cleanup, open the PR against
   `refactor/v2-migration` (`gh api repos/<owner>/<repo>/pulls`, short description, no claude.ai links),
   rebuild the report with `--pr <URL>` and republish it to the artifact renamed
   `#<n> PR Report: <branch>`.
5. **Final report rebuild.** Rebuild the PR review report on the pushed `HEAD` (`python3 scripts/pr-review-sheet.py`) and republish it to the same artifact
   (still `(no PR yet)` unless a PR exists). Then report the block in the final message; its **PR
   review report** line carries the rebuilt report's title, link and counts. Append a
   Step 8 retrospective entry only if the gate (large change and an unexpected failure) applies.

If the manual audit is explicitly bypassed (`audit: none`), step 2 is skipped and cleanup runs right
after verification is green.

## Requirements for the output

- The branch is pushed and local `HEAD` matches `origin/<branch>`.
- Permanent documents are final; nothing durable exists only in the tracker.
- `audit-final.md` lets the requester approve without opening other files.
- After cleanup the local tracker folder no longer exists, nothing under `docs/work/<session>/` was ever committed, and the working tree is clean.
- The PR review report was rebuilt on the pushed `HEAD` after cleanup, and its link is in the final
  message.

## What is kept and what is deleted

| Kept (permanent, committed) | Deleted at cleanup — never earlier (temporary, local only — never committed) |
|------------------|-------------------------------|
| Business requirement (status `✅ Implemented`) | `status.md`, `implementation.md`, `verification.md` |
| Screen specs and final screen images | `audit-stage-1.md`, `audit-stage-3.md`, `audit-stage-3-design.md`, `audit-final.md`, draft `design/` images |
| Technical design (updated to as-built, `✅ Implemented`) | The pipeline review artifact (Requirement, Technical Solution, UI/UX Design and PR Report tabs) |
| Code, tests, `@Preview`s, Roborazzi baselines | |

Before deleting, check nothing durable lives only in the tracker: decisions future contributors need
belong in the requirement, the technical design, code comments (only where non-obvious) or
`docs/module_structure.md`.
