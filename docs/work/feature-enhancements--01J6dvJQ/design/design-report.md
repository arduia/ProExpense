# Mockup report — REQ-HOME-2 A3–A6 (dismissible budget invitation)

**Built on:** the approved stage 1 sample (card with ×, then a single line). **Canvas:** none (small change; mockups rendered from the Home screenshot baselines, light and dark).

## Deviations from the approved sample

None. Light and dark states were added; direction unchanged.

## States designed

| Case | State | Images |
|------|-------|--------|
| C13 | Card with × | `design/home-card-dismissible-{light,dark}.png` |
| C14–C18 | Dismissed: single line | `design/home-dismissed-{light,dark}.png` |
| C19 | First run: neither shown | unchanged `home_empty` baseline |

No loading, error or validation state: Home's existing gate (`budgetLoaded`, not loading) already hides both until data is ready.

## Navigation map

Home is a tab root: system back and on-screen back behave as today (tab → Home → exit). The card's *Set budget* button and the dismissed line both open the existing Monthly budget editor (an overlay entered from Home); back from it returns to Home. × stays on Home and opens nothing.

## Shared components

| Role | Component |
|------|-----------|
| Card surface | `ProCard` (existing) |
| Dismiss control | close glyph (`ProIconGlyph.Close`) via `proIconClickable` (48 dp); stage 3 decides whether to share `NoticeBanner`'s dismiss |
| Single-line action | `ProTextAction` with a leading add glyph, primary colour (existing) |
| Primary button | `ProButton` (existing) |

## Design-system delta

None.

## Auditor verdict (compose-product-auditor, planning)

Clean, with four flags carried into the build: × shares a row with the title so long titles never run under it; the line wraps instead of truncating at 200% font and in longer languages, with a ripple that hugs the text; content shifts about 120 dp on dismiss, so the shift is animated and respects reduce-motion; the saved flag is read before first draw so the card doesn't flash for a user who dismissed it.

## Open questions (proposed defaults)

| Question | Default |
|----------|---------|
| Animate the collapse? | Yes, with the project's reduce-motion helper |
