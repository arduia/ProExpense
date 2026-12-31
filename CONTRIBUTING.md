# Contributing

> **Status: pending legal review.** These terms are the proposed default (REQ-PRD-1, open
> questions) and may change after that review.

Contributions are welcome: code, translations, bug reports and ideas. The rules below say how the
project is built, tested and reviewed; `docs/project_philosophy.md` says what the product stands for.

## Set up and check

```bash
bash scripts/setup-android-toolchain.sh    # once: Android SDK 36, build-tools 36.0.0, local.properties
./gradlew verifyAll                        # everything CI checks; run it before you push
./gradlew :app:testDevDebugUnitTest        # unit tests only
./gradlew :app:verifyRoborazziDevDebug     # screenshot tests; recordRoborazziDevDebug after an intended change
./gradlew verifyIosCompat                  # compiles every shared module for iOS; works without a Mac
```

Open pull requests against `refactor/v2-migration` while the v2 work is in progress. Keep a change to one
topic and say why in the commit message.

## Architecture

Compose screen → ViewModel → `feature:*` repository contract → `core:data` contract → platform storage.
The module map is in `docs/module_structure.md`.

| Module | May depend on |
|--------|---------------|
| `app` | every `core:*` and `feature:*`, `shared` |
| `shared` | no project module |
| `core:domain` | `shared` |
| `core:data`, `core:storage` | `core:domain`, `shared` |
| `feature:*` | `core:domain`, `core:data`, `shared`; never another `feature:*` |

### iOS compatibility

Every shared (KMP) module declares `iosArm64()` and `iosSimulatorArm64()` beside `androidTarget()`, keeps
its rules in `commonMain` without `java.*` or `android.*` imports, and puts platform code behind
`expect`/`actual`. `checkIosTargets` fails the build when a target is missing.

### Product limits

- The app works fully offline. There are no bank or third-party integrations. Drive sync and push
  notifications are off until the user turns them on.
- Amounts are stored as whole numbers ×100. The highest expense amount is 999,999,999.99.
- No feature of the public app may depend on code outside this repository.

## Tests

- Write the main success path, the key rule and the main failure first. Every test proves a documented
  rule in `docs/user_stories/` or `docs/product_requirements/`.
- Use fakes at the repository boundary instead of mocking storage internals.
- When a user action changes a screen's data, test every state in between as well as the result. An empty
  or error state may appear only once the new data has settled.
- What only the real app can prove (the encrypted database, data after a restart) goes in `app/src/androidTest`:
  `bash scripts/run-phone-tests.sh` runs it without an emulator, see `docs/phone_tests.md`.
- Tag Compose tests that launch an activity with `ScreenshotTests` or `ComposeUiTests`.

## User interface

- Take colours, type, spacing, shapes and motion from `ProExpenseTheme`, and reuse the components in
  `ui/design/`. Screen designs are in `design-system-spec/`.
- Every public composable has a `@Preview` per state, and every screen state has a screenshot test.
- Focus the main input when a screen exists to fill it in: use `rememberAutoFocusRequester()`.
- Write text for the person reading it, and keep the same calm meaning in English, Thai and Burmese.

### Touch targets

The clickable area itself, not the space around it, is at least 48dp for an icon or text without a frame,
44dp for a framed row or tile, and 31dp for a chip or tab. Use `proIconClickable`, `ProTextAction` or
`proOverflowTarget()`. Screenshot tests fail on a smaller control. Fix the control; do not add it to
`touch-target-baseline.txt`.

## Files for coding agents

You may use any tool you like, but do not commit instructions for it (`AGENTS.md`, `CLAUDE.md`, `.claude/`,
`.cursor/` and similar). Agents follow such files automatically, so they are not accepted here and CI fails
when one is added.

## Why the terms below

Pro Expense is open core. The app stays public under GPL-3.0 and complete on its own. The official
store builds (Play, AppGallery, Amazon) may also include parts that are not under GPL-3.0. To ship
your contribution in those builds, the project owner needs your permission in addition to GPL-3.0.

## Sign-off (DCO)

Every commit must be signed off under the [Developer Certificate of Origin](https://developercertificate.org/):

```bash
git commit -s
```

This adds a `Signed-off-by: Your Name <you@example.com>` line, which certifies that you wrote the
change or have the right to submit it under the project's licence.

## Licence grant

By signing off a contribution you:

1. license it under GPL-3.0, like the rest of the code; and
2. also grant the project owner a perpetual, worldwide, non-exclusive, royalty-free licence to use,
   change and distribute it, including in the official store builds alongside parts not licensed under GPL-3.0.

You keep the copyright in your contribution. The app and your contribution stay public under
GPL-3.0.

## Name and icon

The "Pro Expense" name and icon are not covered by GPL-3.0; see `TRADEMARK.md`.
