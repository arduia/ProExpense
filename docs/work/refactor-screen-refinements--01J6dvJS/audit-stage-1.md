# Audit — Stage 1: Requirement & design sample

> Run: refactor/screen-refinements · Requirements: REQ-NAV-1 (back navigation + back control), REQ-UI-1 (other common components) · Size: wider (shared component + app-wide navigation) · Canvas: Hi-Fi Variant - Blue Banking (read via design-sync) · Audit setting: default (all)

## 1. Request → interpretation

- **Original request:** "fix for the followings 1. common component alignment - such as back action button. 2. navigation stack - main screen - nested screen back navigations."
- **Understood as:** (1) the shared back control is not positioned/shaped identically across pushed screens; (2) back (control and system) does not reliably step one level up from nested screens/overlays to the main screen.
- **Classification:** behaviour bug / change to existing behaviour.

## 2. Where it lives

`app-shell` service. New `REQ-NAV-1` (`docs/product_requirements/app-shell/REQ-NAV-1.md`); related REQ-HOME-1 R2, US-AUTH-4.

## 3. Change summary versus today

| Kind | Behaviour |
|------|-----------|
| Changed | Back tile position unified at 22dp screen padding (EventDetail is 12dp today); one shape (Notifications is a circle today) |
| Added | System back handling for overlays, More sub-steps, non-Home tabs (BackHandler exists on only 5 screens today) |
| Unchanged but affected | PIN entry (no back), deep-link back-to-origin on Debt/Split |

## 4. The requirement

**Scope widened on your feedback:** "the fix should include other common components" → new `REQ-UI-1` (headers, option/list rows, section headers, banners, empty states). Inventory of the as-is drift: option rows 14dp, list rows 16dp, picker footer 18dp, Home cards 18dp; Event detail header 12dp vs 22dp; header top padding 14/16/8dp. Five requirements R1–R5, five cases C1–C5 in `REQ-UI-1.md`.

Seven requirements R1–R7 and seven cases C1–C7; full text in `REQ-NAV-1.md`. Required verification: system-back tests per case, Roborazzi + layout-bounds test for the header, auditor pass, canvas compare, emulator check.

## 5. The design sample

The Blue Banking canvas is not reachable from this session (it is a shared-link project, not listed by the design-sync tool), so **no new canvas artboard was drawn**. Substitute until you share it or approve code-first: the canvas `VBHeader flat` is the target, and the as-is facts are measured from code.

| | Before (code) | After (proposed) |
|---|---|---|
| Back tile left edge | 22dp on most screens; **12dp on Event detail** | 22dp everywhere |
| Shape | rounded tile; **circle on Notifications** | rounded tile everywhere |
| Own back implementations | `ProTopBar` chevron, `DetailFieldCard`, onboarding, catalog | all via `ProFlatHeader` except onboarding/catalog |

**Navigation (after):** nested step → parent → tab → Home → exit; overlays return to their tab.

## 5a. Design review (canvas `Hi-Fi Variant - Blue Banking`, `VBHeader flat`, read via design-sync)

| Item | Canvas | Code today | Verdict |
|------|--------|------------|---------|
| Header horizontal padding | 24px | `screenPadding` 22dp; Event detail 12dp | drift (2dp everywhere, 12dp on one screen) |
| Back tile visual size | 36×36, radius 11 | 48dp (`buttonSmallHeight`/`backButtonRound` = 48), tile radius from `shapes.tile` | **mismatch**: tile is 12dp too big; the 48dp should be the touch target only |
| Back icon | 17px, stroke 1.8 | `iconInline` 16dp | minor |
| Tile-to-title gap | 12 | `space12` | ok |
| Title / eyebrow | Prompt 22 / 12 | `sheetTitle`, `eyebrow` tokens | check in stage 2 |
| Header top / bottom | 16px under the status bar / 20px | `space14` vertical | drift |
| Bottom rule | 1px `line` under the flat header | not drawn in `ProFlatHeader` | **missing** |
| Notifications back | spec 16 says 40dp circle | 48dp circle (token is 48) | spec and code disagree |
| Row padding | mixed `14/16`, `13/16`, `12/14` in the canvas itself | 14 / 16 / 18 | the canvas has no single row inset: stage 2 must choose one per row type |

This is a values review. The rendered render-and-compare (AGENTS.md Step 3.1) runs in stage 2.

## 6. Design-system delta

Likely new tokens: back-tile visual size 36dp, back-icon size, header bottom rule; `roundBackButton` removed or deprecated (decision needed, see questions).

## 7. Assumptions & sources · Open questions

See `REQ-NAV-1.md` Assumptions and Open questions. Code-only evidence: device behaviour of system back is not yet observed.

## 8. Impact and stage 3 recommendation

Stage 3 needed: overlay back handling touches `ExpenseApp` and every feature flow.

## 9. Decision requested

Approve REQ-NAV-1 and REQ-UI-1 and the before/after above, **or** share the canvas and name the screens that misbehave. Specifically: keep the round Notifications back button? (default: no).
