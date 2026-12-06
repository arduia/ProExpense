# Implementation — refactor/screen-refinements

> The why and how for this session. Written once at planning time, then amended as decisions
> change. Every plan produced in this session (including plan-mode output) is recorded here, on
> the branch. Live progress goes in `status.md`, not here.

## Goal and scope

Make every pushed screen's back control and header one shared component (REQ-UI-1) and make system back follow the on-screen back action across tabs, More steps, QuickLog and overlays (REQ-NAV-1). Requirements: `docs/product_requirements/app-shell/REQ-NAV-1.md`, `REQ-UI-1.md`; design: `docs/technical_designs/app-shell/TD-NAV-1.md` (option A).

**Non-goals:** changing screen content or order; `ProTopBar`, `DetailFieldCard` and onboarding back controls; RTL review (excluded by the requester for this pass).

## Plan

Approved by the user: 2026-12-06 — stage 1 (REQ-NAV-1, REQ-UI-1; round Notifications back becomes the common tile; 14dp option rows) and stage 3 (TD-NAV-1 option A, mockups). Later in the session the requester also chose: header inset 24dp, finish row adoption, add the missing tests, fix the unlisted changes and the PIN-lock overlay gap.

1. Tokens (`Dimensions.kt`, `Shape.kt`) and `ProFlatHeader` rewrite with `outerInset`, `systemBack`.
2. Header call sites (28) and restructure of the nine screens with padded parents.
3. Back handlers: `HomeTabBackHandler`, `MoreFlow`, `QuickLogFlow`; Shared Costs headers pass `systemBack = false`.
4. Row paddings in `ListRows.kt` and adoption in 16 files.
5. PIN-lock gating of overlays (`isOverlayVisible`), story US-AUTH-4 Scenario 7 first.
6. Tests, baselines re-record, detekt baselines, `verifyAll`.

## Design and decisions

| Decision | Choice | Alternatives rejected and why |
|----------|--------|-------------------------------|
| Header geometry | Canvas `VBHeader flat`: 24dp inset, 44dp tile (user-chosen, canvas 36), 1px rule | 22dp (`screenPadding`) as first written in REQ-NAV-1; requirement changed to 24 |
| Touch target | 44dp tile; the 48dp minimum touch target adds 2dp per side, tested 2dp outside | Padding the tile to 48dp (would grow every header) |
| Back ownership | Header registers `BackHandler`; flows that order back themselves pass `systemBack = false` | One global handler (would fight sheet-first back in Shared Costs) |
| Padded parents | `outerInset` lets the header bleed out of a parent's padding | Restructuring all nine screens' columns |
| Row surfaces | Padding modifiers, callers keep fill/border/click | Full surface composables (would force call-site rewrites) |
| Overlay lock | One `isOverlayVisible` applied to six overlays | Per-overlay conditions |
| Mirroring | `ic_back` and `ic_chevron_right` autoMirrored | Mirroring only inside the header |

## Files and modules

| Path | Change | Why |
|------|--------|-----|
| `shared/.../ui/design/FlatHeader.kt`, `Dimensions.kt`, `Shape.kt` | New header, tokens | REQ-UI-1 R1, R1a, R4 |
| `shared/.../ui/design/ListRows.kt` and 16 row call sites | Shared row paddings | REQ-UI-1 R2 |
| `app/.../ExpenseApp.kt`, `HomeTabBackHandler.kt`, `OverlayVisibility.kt` | Tab back, overlay lock | REQ-NAV-1 R6, US-AUTH-4 S7 |
| `MoreFlow.kt`, `QuickLogFlow.kt`, Shared Costs screens | Back handlers / `systemBack = false` | REQ-NAV-1 R3, R4 |
| 28 header screens in 10 modules | Call-site cleanup | REQ-NAV-1 R2 |
| `app/src/test/screenshots/` | 84 re-recorded | REQ-UI-1 C5 |
| detekt baselines (`shared`, `app`) | New signature, previews, composable name | lint gate |

## Story and test traceability

| Story / scenario | Test or check |
|------------------|---------------|
| REQ-NAV-1 C1 / UI R1, R1a | `ProFlatHeaderBoundsTest` |
| REQ-NAV-1 C2 | `MoreFlowBackTest` |
| REQ-NAV-1 C3, R3 | `BackNavigationTest` |
| REQ-NAV-1 C4, C5, C7 | `TabBackNavigationTest` |
| REQ-NAV-1 R3 (QuickLog) | `QuickLogBackTest` |
| REQ-UI-1 C2, C3 | `RowInsetsTest` |
| US-AUTH-4 Scenario 7 | `OverlayVisibilityTest`, `NotificationsOverlayVisibilityTest` |
| REQ-UI-1 C5 | `verifyAll` (`verifyRoborazziDevDebug`) |

Write `n/a` for changes with no logic or unit-test surface (docs, config, build files).

## Risks and unverified items

- `ExpenseApp` has no host test; the tab rule and lock rule are tested through extracted units.
- No device run for REQ-NAV-1 C2-C5.
- RTL not reviewed beyond one baseline and a preview (excluded this pass).
- Two date-picker baselines depend on today's date and were left at the base-branch values; they may fail on a different day (pre-existing).
- `setup-android-toolchain.sh` fails on the `JAVA_TOOL_OPTIONS` notice; Gradle works.
