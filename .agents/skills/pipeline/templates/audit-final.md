# <Feature name in plain words> — working feature

*A review page for the finished work. No requirement or case codes here — the detail lives in the
requirement document, the technical design and the PR review report. Keep every line short enough to
read at a glance; a section with nothing to say is dropped.*

> Branch pushed: `origin/<branch>` @ `<sha>`

## 1. Description

<Two short sentences: what the user can now do, and what was built to make it so.>

## 2. What was delivered

| Promised | Result | Proof |
|----------|--------|-------|
| <requirement in plain words> | ✅ done / ⚠️ partly / ❌ not done | <test or check, in a few words> |

**Screens:** <final images, light and dark>

## 3. Design detail

*Done after the mockups were approved; shown here for the first time.*

- **Stress checks:** <n> sizes and font scales drawn — <held / what changed>
- **Edge cases:** <settled in the design, or left open with the default taken>
- **Annotated behaviour:** <n> points, each built and tested

![annotated](design/<screen>-<state>-annotated.png)

## 4. How it was checked

- **Full check:** `<command>` → <result>
- **Screens audited:** <verdict>
- **Matches the approved designs:** <result>
- **Back navigation, shared components, screen states:** <n>/<n> proven

## 5. What differs from the plan

<Deviations from the approved designs, in a line each with the reason — or "nothing".>

## 6. Decisions the agent took

*The agent did not stop to ask after stage 3; each choice below is its recommendation, applied
everywhere it touches. Overrule any row and it is changed as one edit.*

| Question | Chosen | Why | Cost to change |
|----------|--------|-----|----------------|

<Or "none".> **Escalated or waived:** <items that hit the retry limit, with the fallback applied — or "none">

## 7. How to review

- **PR review report:** `PR Report: <branch> (no PR yet)` — code changes, changed screens, test cases (link in the session message, never here)
- <Branch, what to run or open, where to look.>

## 8. Your decision

☐ **Approve — working feature**  ☐ **Changes requested / overrule decision(s):** <which>

*Reply `approved` to continue. After it the agent cleans up, pushes, opens the PR and publishes the report.*
