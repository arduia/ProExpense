# compose-product-auditor — planning mode (stage 2, REQ-HOME-1)

Tooling note: the `Skill` tool loaded `.claude/skills/compose-product-auditor` (stale, single-mode copy).
Planning-mode semantics were applied from AGENTS.md Step 3 and `.agents/skills/compose-product-auditor`.

**Summary:** 0 blockers · 1 high · 4 medium · 2 low. All addressed in the design below.

| # | Sev | Dimension | Finding | Design decision |
|---|-----|-----------|---------|-----------------|
| 1 | High | Functional wiring | Rapid double tap on the bell can push two Notifications entries; back would then land on Notifications, not Home (R2). | Single-top navigation; verify in stage 5 (C2 test). |
| 2 | Medium | State completeness | The empty state is the only state a real user will see; a bare "No notifications yet" is a dead end. | Illustration + one neutral explanatory line, no CTA (nothing to do), no promise of features that do not exist. |
| 3 | Medium | Consistency | Rows could read as tappable (chevron/ripple) while doing nothing. | Rows are non-interactive: no chevron, no ripple, no pressed state. |
| 4 | Medium | Boundary data | Long titles/bodies and a single-item list are undesigned. | Title ≤ 2 lines, body ≤ 3 lines, ellipsis; populated artboard shows long, short and body-less rows. |
| 5 | Medium | Consistency | Sub-screen chrome could diverge from Debt/Journal detail. | Reuse the existing sub-screen header (back + title); bottom nav hidden as on other pushed screens. |
| 6 | Low | Accessibility / i18n | Timestamps and relative dates. | Locale-aware formatting; day-grouped like Journal; not colour-only. |
| 7 | Low | Adaptive/theming | Dark mode, 200% font, RTL. | Light + dark artboards; list is a lazy column with stable keys. |

Assumptions: back label follows the Debt deep-link pattern ("Home"); populated state exists for previews and tests only in this change.
