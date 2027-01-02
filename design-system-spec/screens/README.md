# Pro Expense — Android Screen Specs

Per-screen specifications for the Finance Tracker MVP, built for a **Jetpack Compose** implementation. Each screen pairs its captured **414 × 868 dp** artboards with expected behaviors, component composition (+ Material 3 mapping), applied design tokens, and edge / error states.

- **Foundations:** [`../tokens.md`](../tokens.md) — color, type, shape, spacing, motion, M3 mapping.
- **Components:** [`../components/`](../components/) — per-component specs.
- **Screenshots:** [`../screenshots/screens/`](../screenshots/screens/) — one PNG per state, named by state id.
- **Conventions:** **light + dark** themes · 1 px = 1 dp · display/amounts **Prompt SemiBold** · on-filled text white.

> **Visual system: Blue Banking.** The adopted style is the *Blue Banking* Hi-Fi variant (Claude
> Design canvas "Pro Expense - Finance Tracker", `Hi-Fi Variant - Blue Banking.html` /
> `variant-blue-*.jsx`): gradient hero headers with overlapping 26 dp-radius content sheets,
> gold accent family, navy-tinted dark palette, restyled bottom nav with a 64 dp center Add
> button. The per-screen `.md` files and PNGs below still show the previous skin — layout,
> flows, states, and behaviors remain authoritative, but where their *visual* styling conflicts
> with [`../tokens.md`](../tokens.md) or the Blue Banking canvas, the canvas wins. Screen specs
> and captures are re-synced screen-by-screen as the restyle lands.

---

**Annotations.** Refined screens carry a
`## Annotations` section for the product concerns the design can't show — behaviour, edge cases,
state changes, failures, rules, privacy — only on the components that have them, each numbered to
match a marker on `<screen>-<state>-annotated.png`. Implementations follow them as written and test
them. Their stress-variant images (`<screen>-<state>-compact|expanded|landscape|font200|long|rtl.png`)
sit beside the state images in `../screenshots/screens/`.

**Design ⇄ build map.** A spec's `## States` table ends with an `Implementation` column naming the
Roborazzi test that renders each state (`` `PlansHubScreenshotTest.hub_content` ``, several allowed),
or `— <reason>` when no baseline shows it. Every image the spec references is committed here.
`python3 scripts/design-compare.py --check` enforces both (CI `review-tooling`); `--html <dir>` writes
the mockup ⇄ baseline page that is reviewed before push.

## Screens

| # | Screen | Flow | States |
|---|---|---|---|
| 01 | [Splash](01-splash.md) | First launch | 2 |
| 02 | [Onboarding](02-onboarding.md) | First launch | 5 |
| 02·P | [Profile Setup](02P-profile-setup.md) | First launch · between Onboarding & Home | 22 |
| 03 | [Home](03-home.md) | Central hub | 4 |
| 04 | [Add Expense](04-add-expense.md) | Quick Log · core | 6 |
| 05 | [Journal](05-journal.md) | Browse history | 23 |
| 06 | [Journal Detail](06-journal-detail.md) | Browse history | 2 |
| 09 | [Loans](09-loans.md) | Loans | 8 |
| 10 | [Shared Costs](10-shared-costs.md) | Bill splitting | 5 |
| 11 | [Category List](11-category-list.md) | More · management | 2 |
| 12 | [Reports](12-reports.md) | Home, More · insight | 23 |
| 13 | [More / Settings](13-more.md) | Hub | 9 |
| 14 | [PIN Setup](14-pin-setup.md) | Security | 4 |
| 15 | [PIN Entry](15-pin-entry.md) | Security | 3 |
| 16 | [Notifications](16-notifications.md) | Home · inbox | 2 (× light/dark) |
| 17 | [Motion and interaction](17-motion-and-interaction.md) | cross-screen · push/pop, tabs, hit areas | 0 (behaviour only) |
| 18 | [People and Person detail](18-people.md) | Money with people, all friends with a filter · REQ-PRD-1, REQ-PRD-4 | 12 |
| 19 | [On-device AI](19-on-device-ai.md) (removed) | More · REQ-PRD-1 | 7 |
| 20 | [Voice and receipt capture](20-capture-voice-receipt.md) (removed) | Quick log · REQ-PRD-1 | 7 |
| 21 | [Home-screen widget](21-home-widget.md) (removed) | Capture · REQ-PRD-1 | 2 |
| 22 | [Plans hub](22-plans-hub.md) | Plans | 6 |
| 23 | [Plan · Event](23-plan-event.md) | Plans | 13 |
| 24 | [Plan · Trip](24-plan-trip.md) | Plans | 9 |
| 25 | [Plan · Group cost](25-plan-group.md) | Plans | 11 |
| 26 | [Date range picker](26-date-range-picker.md) | Plans, Journal | 16 |
| 27 | [Home for each kind of user](27-home-for-each-person.md) | Central hub · replaces the layout of 03 | 35 |
| 28 | [Toast messages](28-toast-messages.md) | Cross-screen | 11 |
| 29 | [Week chart](29-week-chart.md) | Home, Reports | 16 |
| 30 | [Choose dates](30-choose-dates.md) | Reports | 4 |
| 31 | [Download report](31-download-report.md) | Reports | 17 |
| 32 | [Entries behind a figure](32-report-entries.md) | Reports | 1 |
| 33 | [Tax on expenses](33-tax-on-expenses.md) | More | 9 |
| 34 | [Drive PIN](34-drive-pin.md) | More, first launch | 17 |
| 35 | [Same expense?](35-same-expense.md) | More | 4 |
| 36 | [Cloud sync status](36-cloud-sync-status.md) | Home, More | 25 |
| 37 | [Clear data](37-clear-data.md) | More | 68 |
| 38 | [Backup](38-backup.md) | More | 43 |
| 39 | [Service icons](39-service-icons.md) | Home, More | 8 |
| 40 | [People of a split](40-people-of-a-split.md) | Shared costs, Friends, Reports | 19 |
| 41 | [Sign out](41-signout.md) | Your account, Cloud sync | 11 |
| 42 | [Add to your profile](42-merge.md) | Sign-in | 5 |
| 43 | [What friends see](43-visible.md) | Your account, by the eye | 7 |
| 44 | [Your code](44-code.md) | Your account, Friends | 9 |
| 45 | [Connect](45-connect.md) | Friends | 19 |
| 46 | [Friend](46-friend.md) | Friends | 12 |
| 47 | [Friends and choosing a friend](47-friends.md) | Friends, New loan | 2 |
| 48 | [Your account](48-account.md) | More | 18 |

_17 screens · 60 states & edge cases total._

**v2 redesign.** Each screen spec ends with a *v2 redesign (Blue Banking)* section (states in light/dark, scrolling and stress behaviour, numbered annotations) drafted from `docs/product_requirements/`; images are in `../screenshots/screens/v2/`.
