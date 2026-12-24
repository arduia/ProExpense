# Retrospectives — Post-Mortem Guard Log

> Append-only. Written automatically when Step 8 triggers (large change + unexpected gate failure).
> Promote durable guards into `AGENTS.md` so lessons are enforced, not just logged.
>
> **Every entry's guard needs a `Verified:` line** — the command actually run after applying the
> fix, its result, and the date. A guard written as a prescription ("tag them and exclude...")
> without evidence it was carried out is not closed; it's a TODO wearing a "Guards:" label, and it
> can silently rot exactly like the 2026-06-20 entry below did (see the 2026-07-18 follow-up).
> When re-verifying an older entry, append a dated `Verified:` line rather than editing the
> original text — this file is append-only.

---

<!-- Entries below this line -->

## 2026-06-20 — Float money conversion + cache-masked test failure

**What slipped:** Three ViewModels (shared cost, event create, debt add) converted user
amounts to cents with `(text.toDouble() * 100).toLong()`, which mis-rounds values like
`4.35 → 434` and `0.29 → 28`. Existing tests only used whole-number inputs, so the bug was
invisible. Separately, `AmountInputLogicTest.applyKey` asserted a wrong expectation that
contradicted the 2-decimal rule; `./gradlew test` reported success anyway because the
`:feature:logging` test task was served from the build cache (UP-TO-DATE) and never re-run.

**Root cause:** (1) No shared, float-safe amount parser — each flow re-implemented conversion.
(2) Trusting a green `./gradlew test` whose results were cached, masking a real failure.

**Guards:**
- Parse money via `com.arduia.expense.domain.parseAmountToCents` (string-based, no floating
  point). Never use `(double * 100).toLong()` for currency.
- When verifying after a fix, force execution (`--rerun-tasks`) or use `./gradlew verifyAll`;
  do not trust a cached `./gradlew test` as proof a previously-failing test now passes.

## 2026-06-20 — PIN lockout bypass + release-variant screenshot tests

**What slipped (both masked by the build cache above):**
1. `PinEntryViewModel.onBiometricUnlock` only checked the UI `mode == LOCKOUT`, not the
   lockout repository, so a biometric unlock could bypass an active lockout — a brute-force
   protection hole. Lockout-trigger tests also used `advanceUntilIdle()`, which fast-forwards
   the 30s countdown ticker and resets the lockout before the assertion.
2. Roborazzi/Compose UI tests failed under `testDevReleaseUnitTest` ("Unable to resolve
   activity for ComponentActivity") because `compose-ui-test-manifest` is `debugImplementation`
   only and isn't merged into the release variant.

**Guards:**
- Auth guards must consult the authoritative repository state (lockout), never just UI state.
- For lockout/ticker assertions use `runCurrent()`, not `advanceUntilIdle()`.
- Robolectric Compose UI tests are debug-only; tag them `@Category(ComposeUiTests/ScreenshotTests)`
  and exclude those categories from the release unit-test variant.

**Verified: 2026-07-18 — was incomplete, now fixed.** Only the `ScreenshotTests` half of this guard
had actually landed — `app/build.gradle.kts` excluded it, but the `ComposeUiTests` marker named
above was never created, and no plain Compose-interaction test (as opposed to a Roborazzi
screenshot test) carried any category tag. 28 test classes across `app` (SharedCost, Journal,
Category, Debt, Reports, ...) were silently failing under `:app:testDevReleaseUnitTest` with the
exact "Unable to resolve activity for ComponentActivity" error this entry describes — invisible to
every documented gate because `verifyAll` never ran that variant either (only
`:app:testDevDebugUnitTest`). It surfaced by accident when an unrelated task ran the bare
`./gradlew test`. Root cause of *why it rotted*: this entry recorded the guard as a prescription
with no completion evidence, and no gate ever exercised the release variant to force that evidence
— see the 2026-07-18 entry below for the process fix (not just the code fix). Fixed by: creating
`ComposeUiTests` (`app/src/test/java/.../testing/ComposeUiTests.kt`), tagging all 28 classes,
adding it to `excludeCategories` in `app/build.gradle.kts`, and confirming
`:app:testDevReleaseUnitTest` — `BUILD SUCCESSFUL`, 25 tests run (pure-logic classes only), the 28
UI classes correctly absent from the results.

## 2026-07 — App-module string duplicates silently shadowed feature-module string updates

**What slipped:** `app/src/main/res/values/strings.xml` still carried a near-complete legacy copy
of almost every `feature:*` module's `strings.xml` (leftover from before the KMP module split —
~280 duplicate `<string>`/`<plurals>` names across Reports, Journal, Debt, Events, PIN, Categories,
Shared Costs, and more). Android's library-vs-app resource merge order makes the *app* module's
copy win for any resource name defined in both places. A Reports string update earlier in this
session (generalizing "this month" → "this period" copy for the new weekly-granularity feature,
plus fixing the chevron labels) passed `verifyAll` and Roborazzi screenshot verification cleanly —
but never actually reached the built app, because the stale app-module duplicate silently won the
merge. The defect was only caught by accident: a new Compose UI test asserted on the chevron's
*content description* (an accessibility label, invisible in a screenshot pixel diff), which is
exactly the kind of change Roborazzi cannot catch.

**Root cause:** No automated check flags a resource name defined in both an app module and a
library module it depends on — AGP allows the override intentionally, so it fails silently rather
than erroring. Screenshot tests only catch *visible* text changes, not content descriptions,
`stringResource` calls that resolve to unreachable app-module copies with identical rendered
pixels by coincidence, or any string not currently exercised by a baseline.

**Guards:**
- When adding or changing a string in a `feature:*` module's `strings.xml`, grep
  `app/src/main/res/values/strings.xml` for the same resource name first — if present, the feature
  module's copy may be silently shadowed. Removed all ~280 stale app-module duplicates in this pass
  (`comm -12` diff between `app` and all `feature/*/src/androidMain/res/values/strings.xml` names);
  only one (`shared_new_split`) had a different value ("+ New split" → "New split") and needed a
  screenshot re-record.
- A Roborazzi-clean diff is not proof a string change reached the app — accessibility-only text
  (content descriptions, TalkBack labels) needs a Compose UI test asserting on the actual node,
  not just a screenshot.

## 2026-07-02 — Oversized date-range chip survived a dedicated product audit

**What slipped:** The Journal date-range chip rendered at 59dp next to 28dp FilterChips in the
same row — more than double their height — because its clear (X) icon used `proIconClickable`,
whose `minimumInteractiveComponentSize()` puts a 48dp floor on the icon's layout box and
inflates the whole chip. The defect shipped with the original date-range feature (`a89fff8`),
was recorded into Roborazzi baselines as truth, and then survived a full
`compose-product-auditor` review whose screenshots showed the mismatch plainly. It was only
fixed when the user reported it.

**Root cause:** (1) The audit's consistency dimension was applied by eye — sibling components
in the same container were never compared by measured size, and a 2× height difference hid in
plain sight. (2) `proIconClickable`'s layout-inflating minimum size was a known footgun
(`ProTextAction` in `Interaction.kt` already carries a comment about the same ballooning) but
was never promoted into a guard, so it kept being reached for as the default icon-click
modifier in compact containers. (3) Screenshot verification structurally cannot catch this
class of defect: a wrong baseline is self-consistent, and verify only detects change.

**Guards:**
- Never nest `minimumInteractiveComponentSize`-applying modifiers (`proIconClickable`,
  `proSelectable`) inside compact components (chips, pills, dense list rows). For a secondary
  micro-target inside an already-tappable surface, use `clip(CircleShape)` +
  `proCircularRippleClickable` (non-inflating) instead.
- Repeated/sibling components in one container (a chip row, a button group) must be asserted
  for equal rendered size with a Compose UI test on layout bounds (see
  `JournalChipRowConsistencyTest`) — pixels lie once a defect is recorded as the baseline.
- Product audits must **measure** sibling sizes in reviewed screenshots (pixel-measure the
  bounding boxes), not eyeball them — promoted into `compose-product-auditor` skill and G5.

## 2026-07-13 — Category icon picker's scrollable row shipped with a hard-cut trailing edge

**What slipped:** Expanding the category icon picker from 4 to 20 icons required making its row
scrollable (`horizontalScroll`) instead of a fixed inline row. The fix was applied and screenshots
were recorded/verified green, but the row's overflow edge was a flat, abrupt clip through the
last tile with no fade/peek/indicator — reading as broken/cut-off content, not "swipe for more."
The user caught it by eye from a shared screenshot; neither the planning-phase nor the pre-push
visual-verification pass caught it, because `compose-product-auditor` was never actually invoked
in either phase — the agent reasoned informally ("add `horizontalScroll`, done") instead of
running the skill, and at pre-push only confirmed the code change rendered as intended (right
icons, right order, scrollable), which is a different check from auditing whether the result
would confuse a user. A first attempted fix (a `drawWithContent` + `BlendMode.DstIn` fade
modifier) also silently failed to appear on-screen because the fade modifier was nested *inside*
`horizontalScroll` in the chain, so it measured the full unclipped content width (~1070dp for 20
tiles) and drew its gradient off-screen near the last tile instead of at the visible viewport
edge — confirmed by pixel-sampling the recorded PNG before and after reordering the modifiers.

**Root cause:** (1) The `compose-product-auditor` skill was never invoked as a tool call in
either mandated phase — "consult the skill" was satisfied by informal reasoning, not by running
it, so its own documented dimension ("audit transient states... check drag, fling, and overscroll
edges too") never actually got applied. (2) Pre-push, "the screenshot looks right" was checked
only against "did my change take effect," not against "would this confuse a user" — two
different questions that were conflated. (3) The `drawWithContent`/`graphicsLayer` fade fix has a
non-obvious modifier-ordering requirement (must wrap `horizontalScroll`, not nest inside it) with
no compiler error when done wrong — it just silently draws off-screen.

**Guards:**
- `AGENTS.md` Step 3 and Step 6/G5 UI/UX audit gates now require literally invoking the `Skill`
  tool for `compose-product-auditor` in both phases (planning and post-implementation) and
  stating its verdict in-session — informal reasoning or summarizing the skill from memory no
  longer satisfies the gate.
- New G5 bullet: any scrollable row's clipped edge must fade/peek, never a hard cut; verify by
  pixel-sampling the recorded baseline near the clip boundary (abrupt color jump = defect, gradual
  ramp = correct), not by eyeballing a shrunk screenshot.
- New G5 bullet: an edge-fade/affordance modifier must wrap the scroll modifier (apply outside it
  in the chain) — nested inside, it measures the unclipped content size and renders off-screen.

## 2026-07-18 — A logged guard regressed silently because nothing re-verified it

**What slipped:** The 2026-06-20 entry above ("PIN lockout bypass + release-variant screenshot
tests") prescribed tagging Robolectric Compose UI tests with a `ComposeUiTests`/`ScreenshotTests`
category and excluding both from the release unit-test variant. Only the `ScreenshotTests` half
was ever implemented. `ComposeUiTests` was never created, and 28 plain Compose-interaction test
classes (not Roborazzi screenshot tests) were left completely untagged. This was invisible for an
unknown length of time and was found by accident — an agent session ran the bare `./gradlew test`
(not a documented command) while double-checking an unrelated schema change, and 54 of 79 tests
failed with the exact "Unable to resolve activity for ComponentActivity" error the 2026-06-20 entry
already diagnosed.

**Root cause:** (1) This log's own header says "Promote durable guards into `AGENTS.md` so lessons
are enforced, not just logged" — that promotion never happened for this guard. `AGENTS.md`'s
Testing Contract said nothing about a `ComposeUiTests` category or the debug-only
`compose-ui-test-manifest` constraint, so no future session had any reason to apply it to a new
test file. (2) No gate in the documented 8-step workflow ever runs `testDevReleaseUnitTest` —
`verifyAll`'s `dependsOn` only lists `:app:testDevDebugUnitTest`. A guard about release-variant
behavior has no way to be re-confirmed if no gate ever exercises the release variant. (3) The
retrospective entry itself recorded the guard as a prescription ("tag them... and exclude...")
with no `Verified:` line proving it was carried out — so a half-applied fix and a fully-applied fix
were indistinguishable just by reading the log.

**Guards:**
- Every retrospective entry's "Guards:" section now needs a dated `Verified:` line (command run +
  result) before it counts as closed — see the file header. A guard without evidence is a TODO,
  not a completed fix.
- `AGENTS.md` Testing Contract Core Rule 9 now states the `ComposeUiTests`/`ScreenshotTests`
  tagging requirement directly, so it's discoverable without reading this log.
- `verifyAll` now depends on `:app:testDevReleaseUnitTest` (root `build.gradle.kts`), so an
  untagged Compose UI test breaks the standard gate immediately instead of only surfacing when
  someone happens to run the undocumented bare `./gradlew test`.

## 2026-07-18 — Home's bottom-nav overlay hides the last transaction row on shorter screens (found by new device-size tests, not yet fixed)

**What was found:** Added compact-phone (`w360dp-h800dp`) and tablet (`w800dp-h1280dp`) Roborazzi
baselines alongside RTL variants for `HomeScreenScreenshotTest`/`AddExpenseScreenshotTest`, per an
explicit request to add device-config coverage beyond the single Pixel-9-Pro-sized baseline every
existing test used. The `home_casual_compactPhone` baseline shows the last "Recent" row
("Groceries · $42.00") rendered partially underneath `HomeBottomNav`'s overlay — confirmed by
cropping and comparing pixel-for-pixel against the same state at the standard height, where the
row sits with clear space above the nav bar. Not a rendering artifact: `HomeShell.kt` overlays
`HomeBottomNav` via `Box` + `Modifier.align(Alignment.BottomCenter)` on top of `HomeScreenContent`,
and `HomeScreen.kt`'s `LazyColumn` only reserves clearance via a **fixed**
`contentPadding(bottom = dimens.navShellBottomInset)` where `navShellBottomInset = 140.dp`
(`Dimensions.kt:182`) is a hardcoded constant, not derived from the nav bar's actual measured
height or the available screen height. On a screen ~150dp shorter than the baseline artboard, that
fixed reservation isn't enough and real transaction data ends up occluded.

**Root cause:** No test at any screen height shorter than the single Pixel 9 Pro baseline existed
before this session, so a fixed-dp inset assumption had no way to be caught. This is the same
class of gap the 2026-07-13 entry below describes for scrollable-row edge affordances — a
single fixed artboard structurally cannot catch a layout assumption that only breaks at a
different size.

**Not yet fixed** — flagged to the user with the cropped-pixel evidence rather than silently
committing the baseline as "correct" truth (see this file's own header re: guards without
verification). Awaiting a decision on the fix approach (derive the inset from actual measured nav
bar height / `WindowInsets` vs. a different reserved-space strategy) before the baseline can be
considered to represent intended behavior rather than a documented known defect.

**Guards:**
- Any Roborazzi test class that only exercises the single Pixel-9-Pro-sized artboard is
  structurally blind to shorter/narrower/wider device classes — new screen-level screenshot test
  classes should include at least one compact-phone (`ProArtboard.COMPACT_PHONE_*`) and one tablet
  (`ProArtboard.TABLET_*`) variant of their most representative state, not just the default size.
- Fixed dp constants reserving space for an overlaid system-chrome element (nav bars, bottom
  sheets) are a recurring risk category — prefer deriving reserved space from the actual
  element's measured size/insets where the API allows it.

## 2026-07-27 — Home's floating spend card lost its rounded top corners to a parent `clip()`, missed by both Step 3.1 and the product auditor

**What slipped:** `ProSheetSurface` used `Modifier.clip(shapes.sheet).background(colors.paper)`.
`clip()` clips *all descendant painting*, not just the background fill — so `HomeScreen.kt`'s
spend card, floated up into the gradient header via `Modifier.offset(y = -HomeSpendCardFloat)`,
had the portion of its own rounded top corner that overflowed the sheet's bounds silently cut off.
The card rendered with a hard flat top edge instead of its declared `shapes.card` rounding. The
canvas source sets `border-radius` on the equivalent sheet `<div>` **without** `overflow: hidden`,
which in CSS shapes the fill but never clips children — the Compose port didn't have an equivalent
distinction and used the clipping variant by default. Once fixed, the same clip had also been
masking that the card's float distance was too large (overlapping the greeting text) — a second,
previously-invisible bug that only became visible after the first was corrected.

**Root cause:** Two independent factors let this ship and then survive a full "review all screens
for canvas alignment" pass this same session: (1) the defect is invisible at whole-screen zoom —
three sides of the card, its color, shadow, border, and position all matched, so a normal
side-by-side canvas comparison read as "confirmed matching"; it only became visible cropped in
tight on the exact overlap corner, which nothing in the workflow prompted. (2) the
`compose-product-auditor` skill's audit dimensions target usability/confusion defects (cropped
text, dead controls, misaligned siblings, stale state) — none of its Consistency-dimension checks
covered a floated element's own shape surviving an ancestor's `clip()`; the closest existing bullet
(pager clipping) only covers the transient-swipe case, not a static overlap.

**Fixed:** `ProSheetSurface` now uses `.background(colors.paper, shapes.sheet)` (shapes the fill
without clipping children); `HomeHeader` reserves extra bottom space (`dimens.space26`) so the
float lands with a clean gap below the greeting instead of overlapping it, matching canvas's
larger header bottom-padding on Home specifically.

**Guards:**
- Added a new Consistency-dimension bullet to
  `.agents/skills/compose-product-auditor/SKILL.md` — "Floated/overlapping elements keep their own
  shape" — instructing the auditor to check every element with a deliberate negative `offset()`
  for ancestor-`clip()` corner loss, by cropping into the exact overlap edge rather than judging
  at whole-screen zoom, with the `.background(color, shape)` fix pattern spelled out.
- General principle for future canvas ports: a source `border-radius`-without-`overflow:hidden`
  container has no single Compose equivalent — the port must consciously choose `clip(shape)` (if
  children should never overflow) vs `background(color, shape)` (if a specific child is meant to
  float past the bounds), not default to `clip()` reflexively.

**Verified:** `./gradlew verifyAll` green; visually re-confirmed against `VBHomeSpendTrip-light/
dark.png` canvas renders and the compact/tablet/RTL/empty Home screenshot variants — 2026-07-27.

## 2026-12-05 — Home empty state clipped its own button on a real phone; the stress review had the evidence

**What slipped:** On a phone at about 115% text, Home's empty state cut the "Log your first
expense" pill mid-glyph and dropped the "or tap + below" hint. The 16-screen stress review had
rendered this exact state at 200% (subtitle cut, pill and hint gone) and in landscape (whole block
hidden behind the bottom nav) and reported neither.

**Root cause:** Home's empty/loading states are a fixed `Column` (no scroll); the empty block gets
`weight(1f)` of what's left under the header. When content is taller, Compose squeezes the last
children — the pill measured shorter than its text, the hint at zero height. The review missed it
because: (1) a cut at the bottom edge of a still image was read as scrollable overflow — nothing
told the reviewer to check the code for a scroll modifier; (2) the "compact" render narrowed only
the width (360×952), so no short-height variant ran; (3) landscape was skipped as "portrait-locked",
though it stands in for split screen and tall system bars; (4) only 100% and 200% text were
rendered, nothing in the 115–130% range where real users sit; (5) `.claude/skills/compose-product-auditor`
was a stale copy, not a symlink, so the Skill tool loaded an older auditor without planning mode or
the newer checks.

**Guards:**
- `compose-product-auditor`: new "Fixed containers that can outgrow the screen (clip vs scroll)"
  check — render 360×640, 130%/200% and a short window; confirm the scroll modifier in code; look
  for missing elements, not only cut ones. Large-font check now includes 130%; short windows count
  for portrait-locked apps; stress renders must change both dimensions.
- `design-spec-refinement`: stress matrix adds `font130`, makes `compact` 360×640 in both dimensions
  and `landscape` mandatory; new "Clip or scroll?" and "Stress-rendering an implemented screen"
  sections; quality bar requires every baseline element in every variant.
- `.claude/skills/compose-product-auditor` is now a symlink to `.agents/skills/`, like the others.
- Fixed: Home's empty/loading page now scrolls as one page (header included), with spacers keeping
  the empty block centred on tall screens (`home_empty` baseline pixel-identical). Guarded by
  `HomeEmptyShortScreenTest` (360×640 at 130%/200%: pill keeps its 52dp height and the hint is
  reachable — both failed on the old code) and new screenshots `home_empty_short`,
  `_short_font130`, `_font130`, `_font200`, `_landscape`.
- Pending (round 6): sweep the other fixed empty/loading states the same way.

## 2026-12-21 — feature/events-enhancement: a failing test and a hidden button shipped past green gates

**What slipped:** (1) A `FriendSelectionTest` assertion was changed in the same push as the inline-friends
rework and asserted the opposite of the code (`exactMatch` false for an exact name); it reached the
branch and only failed in the next round. (2) The plan setup screen auto-focuses its name field, so the
keyboard opened over the pinned Create button (and over "Use THB" on the currency screen) — every
screenshot and interaction test was green because Robolectric never shows a keyboard.

**Root cause:** (1) the verify run before that push was read from an earlier log/run, not from a run
started after the last test edit; (2) no test ever gave a screen an IME inset, and the product audit
judged settled screenshots, where a keyboard does not exist.

**Guards:**
- Start the gate run after the last edit and read its own `RC=` line; never reuse a log from before
  a test change (AGENTS.md "Run to completion" already says so — this is the case that broke it).
- A screen with an auto-focused field or a pinned action gets a keyboard-inset test: dispatch a
  `WindowInsetsCompat` IME inset to the ComposeView (edge-to-edge) and assert the action's bounds end
  above it (pattern: `PlanKeyboardInsetTest`, which fails on the old code). Fix with `imePadding()`
  on the screen column; give name fields an ImeAction that does the next step.

## 2026-12-22 — Tiny tap targets passed every gate (connected plans)

- **Slipped:** the fund history delete icon and other icon buttons had a 16dp click and ripple; a shared
  checkbox was shrunk to 22dp; links were 17dp tall; field padding did not focus the field.
- **Root cause:** `proIconClickable` reserved 48dp of room but left the click at the icon's size, so
  previews and screenshots looked right; the UI audit judged pictures and measured nothing; the
  checkbox change was made to match a mockup.
- **Guard:** `captureRoboImageWithTolerance()` now fails on small controls (`TouchTargets.kt`);
  `AGENTS.md` "Touch targets" and gate 4a; the auditor measures and reads the baseline.


## 2026-12-24 — Reports crashed without repeating bills and sat under the status bar (REQ-REP-2)

- **Slipped:** the page crashed for anyone without a repeating bill in the dates, a file with the same data
  would have too, and the page and its entries list drew their titles under the status bar.
- **Root cause:** a row was built first and dropped with `takeIf` afterwards, so its words ran on an empty
  list; every test and picture used one rich sample month. Robolectric has no system bars, so a screen
  without `statusBarsPadding()` looks right in every baseline.
- **Guard:** a feature that sums several kinds of data gets a test with each kind missing or alone
  (`ReportSparseDataTest`); a new full screen or sheet gets a test with fake bars
  (`showFakeSystemBars()`, pattern `ReportInsetsTest`). Build optional rows inside the condition, not
  before `takeIf`.
