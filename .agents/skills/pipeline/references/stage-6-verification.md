# Stage 6 — Verification (auto)

**Goal:** prove the implementation satisfies the **requirement**, matches the **approved design**
and causes no regression — not merely that it compiles.

| | |
|---|---|
| **IN** | The implementation, the approved requirement including its **Required verification**, the approved screen designs and their stage 4 annotations, the technical design's impact analysis |
| **OUT** | `verification.md` (from [`../templates/verification.md`](../templates/verification.md)); a fix trail for every finding |
| **Gate** | none — automatic. Stage 7 cannot start until every in-scope item and every Required verification item is ✅, or an escalated item is explicitly waived by the requester |
| **Default gates attached** | Step 3.1 (canvas compare), Step 4.5 (requirement audit), Step 6 (verify, incl. the UI change gate) |

Stage 6 is carried out by the **default workflow**; read its Step 6 and the lint retrospective
before diagnosing any lint failure.

## Process

1. **Run the build gate (default Step 6).** First pass: `./gradlew verifyAll` (build, unit tests,
   lint, screenshot tests, iOS klib compile), or the narrower command for the change type. On later
   rounds re-run only the checks that failed and the ones the fix could affect; run the full gate
   once more when no finding remains, so the full gate runs once before push.
2. **Requirement matrix and Required verification.** For every requirement and case find its test or
   manual check and record the result. Then tick off every item of the requirement's **Required
   verification**. A requirement with no check, or a required item not yet proven, is a finding.
3. **Design conformance (UI changes).** Run the canvas render-and-compare (default Step 3.1,
   `scripts/canvas-render/`) for every screen with a Blue Banking canvas counterpart; compare the
   recorded Roborazzi screenshots of every designed state against the approved screen images, side
   by side — `python3 scripts/design-compare.py --check --base origin/refactor/v2-migration` exits 0
   and its `--html` page (mockup ⇄ baseline per state) is reviewed row by row; pixel-measure sibling sizes in repeated components and edge affordances on scrollable
   rows; run the `compose-product-auditor` skill in **post-implementation mode** on the rendered
   screens. State the result explicitly (clean, or findings fixed and re-verified).
   - **Navigation matrix.** For every row of the technical design's navigation table prove, with a
     test (or a recorded manual check where a test is infeasible), that on-screen back and system
     back reach the same target and that the root rule holds (tab → Home → exit, no stale entry
     left behind, nothing drawn above the PIN lock). A screen with no row, or a row with no proof,
     is a finding.
   - **Shared-component check.** For every shared role in the technical design's table: grep the
     touched modules for hand-built copies of the component (`size` + `clip` + `border` tiles,
     private headers, ad-hoc row paddings) and fail on any; then measure the same role on every
     screen that uses it (tile size, inset, row height and padding, from the recorded screenshots
     or a bounds test) and fail on any difference. One bounds test per shared component is the
     permanent guard.
   - **State verification (Step 6 item 7).** For every row of the technical design's state matrix
     prove that the settled state renders from its condition (preview + Roborazzi baseline) and that
     each transition's test records the intermediate states and finds no forbidden one. Then, in the
     `compose-product-auditor` pass, exercise the transitions on the rendered screen in sequence and
     back (filter → select → search → clear, week forward and back) and look for flicker, stale
     content and an empty or "no results" flash. A row without proof, or any transient empty/error
     state, is a finding.
3a. **Design-match check.** For every row of every **Final design** table, confirm in the recorded
   screenshot that the element is built as stated (component form, icon, shape, selected/unselected
   look). Any difference from the approved mockup is a finding returned to stage 5 — not a decision to
   log. Report it in `verification.md` as ✅ matches / ❌ differs, per screen state.
4. **Regression check.** Run the tests of every module and screen in the technical design's impact
   analysis; confirm the behaviour marked "must not regress" is still covered.
5. **Return findings to implementation (the 5 ⇄ 6 loop).** Send each finding to stage 5 as a fix
   item: what failed, the evidence, the requirement or case ID. After stage 5 fixes them, re-run
   the affected checks so a fix that unmasks a later failure is caught. Log each round in
   `verification.md`. If a finding traces to the design or requirement rather than the code, loop
   back to that stage instead.
6. **Escalate, don't loop forever, and don't stop.** The **same failure** (same requirement, case
   or required-verification item, same underlying cause) gets at most **5 fix rounds**. On the fifth
   failed round: mark it `🚧 escalated` in `verification.md` with the five attempts, what each
   tried and the evidence; then **decide**: apply the best remaining approach (a documented
   workaround, the narrowest safe fallback, or a proposed waiver), add it to the Decision log and
   carry on to stage 7, where `audit-final.md` lists it under "Escalated or waived items" for the
   requester's decision. A finding that makes the feature unsafe to ship (data loss, money,
   security) is a hard blocker and stops the run.
7. **Write `verification.md`.**

## Requirements for the output

- The requirement matrix has no unchecked requirement or case, and every Required verification item
  is ✅ with evidence.
- Every command run is listed with its outcome; the final full gate is green.
- The UI audit verdict and design-conformance result are stated.
- Deviations from the technical design are listed with reasons.
- The navigation matrix and the shared-component check are complete and green.
- The state matrix is complete and green: every state and every transition proven.
- Nothing is deferred as a follow-up except items the requester explicitly accepts or waives; any
  escalated finding is listed with its attempts, the fallback the agent applied and the decision it
  needs. It is never silently dropped or marked ✅.

Not gated, including under `audit: none`: the 5-round limit still applies, but reaching it never
pauses the run; the agent decides, logs and flags (`SKILL.md`, "No interruptions after stage 3").
