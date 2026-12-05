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
   by side; pixel-measure sibling sizes in repeated components and edge affordances on scrollable
   rows; run the `compose-product-auditor` skill in **post-implementation mode** on the rendered
   screens. State the result explicitly (clean, or findings fixed and re-verified).
4. **Regression check.** Run the tests of every module and screen in the technical design's impact
   analysis; confirm the behaviour marked "must not regress" is still covered.
5. **Return findings to implementation (the 5 ⇄ 6 loop).** Send each finding to stage 5 as a fix
   item: what failed, the evidence, the requirement or case ID. After stage 5 fixes them, re-run
   the affected checks so a fix that unmasks a later failure is caught. Log each round in
   `verification.md`. If a finding traces to the design or requirement rather than the code, loop
   back to that stage instead.
6. **Escalate, don't loop forever.** The **same failure** (same requirement, case or
   required-verification item, same underlying cause) gets at most **5 fix rounds**. On the fifth
   failed round: mark it `🚧 escalated` in `verification.md` with the five attempts, what each
   tried and the evidence; stop working on that finding and continue everything that does not
   depend on it; **ask the requester for a suggestion** (a direction, a constraint change, or a
   waiver), presenting the attempts and your best remaining hypotheses. Their reply re-enters the
   loop with the counter reset. If nothing else can proceed, stop and wait.
7. **Write `verification.md`.**

## Requirements for the output

- The requirement matrix has no unchecked requirement or case, and every Required verification item
  is ✅ with evidence.
- Every command run is listed with its outcome; the final full gate is green.
- The UI audit verdict and design-conformance result are stated.
- Deviations from the technical design are listed with reasons.
- Nothing is deferred as a follow-up except items the requester explicitly accepts or waives; any
  escalated finding is listed with its attempts and the requester has been asked for a suggestion.
  It is never silently dropped or marked ✅.

Not gated, including under `audit: none`: the 5-round limit and the request for a suggestion still
apply, because a failure that cannot be fixed is the one case where the agent must ask.
