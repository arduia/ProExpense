# Design report — More hub Notifications row (REQ-NOTIF-1)

> Skill: `design-spec-refinement`, run on the implemented row (no separate raw mockup exists; the
> spec's `more-hub.png` predates the row). Images are Roborazzi renders of the real composable,
> since no canvas source for the More hub is available in this container.

## 1. Summary

The Notifications toggle row (REQ-NOTIF-1 R3) was never visible in any baseline: it sits below the
fold on the phone artboard. Rendered on a tall artboard it showed two defects, both fixed: the row
was ~12dp taller than its neighbours, and it shared the bell glyph with "App version". Four product
concerns the picture can't show are annotated (①–④). Two older large-text issues (settings labels, bottom-nav labels) were fixed here at the user's request.

## 2. Final design

| State | Light | Dark |
|-------|-------|------|
| Toggle on (C8) | `app/src/test/screenshots/…MoreNotificationsRowScreenshotTest.more_hub_notifications_on.png` | `…more_hub_notifications_on_dark.png` |
| Toggle off (C7) | `…more_hub_notifications_off.png` | — (same tokens as on-dark) |

Spec copies: `design-system-spec/screenshots/screens/more-hub-notifications-{light,dark,annotated}.png`.

## 3. Stress variants

| Variant | Image | Result |
|---------|-------|--------|
| compact 360 wide | `…more_hub_notifications_compact.png` | Holds. "Google Drive Sync" now wraps to 2 lines instead of truncating (fixed) |
| expanded 800×1280 | not drawn | Rows fill the card width; the switch stays at the trailing edge. No fixed widths in the row |
| landscape 844×390 | not drawn | The hub scrolls; the row has no fixed height, so nothing is pinned below the fold |
| font 200% | `…more_hub_notifications_font200.png` | Holds. Values stack under labels (no more "Goo…"); bottom-nav labels capped at 130% and fit the bar (both fixed) |
| long content | — | Label is fixed copy; translations ellipsize on one line (existing `maxLines = 1`) |
| RTL | not drawn | Row is a plain `Row`; icon/label/switch mirror automatically |

## 4. Changes from the implemented design

| # | What changed | Why |
|---|--------------|-----|
| 1 | Toggle rows are `toggleable` as a whole (role Switch); the `Switch` has no own click handler | The Switch's 48dp floor made toggle rows 73dp vs 61dp siblings (measured; sibling-size rule). The row is now the ≥48dp target, a label tap flips it, TalkBack reads one "Notifications, switch, on" node |
| 2 | "App version" icon Bell → Note | Two settings shared the bell; the bell now means only Notifications |
| 3 | Settings label wraps to 2 lines; value stacks under it at ≥150% font scale | Stress: labels truncated to "Goo…" / "PIN authenticati…" (user asked to fix here) |
| 4 | Bottom-nav labels capped at 130% font scale, one line | Stress: labels clipped below the fixed 72dp bar at 200% (user asked to fix here) |

## 5. Component inventory

| Component | Maps to | New? |
|-----------|---------|------|
| Settings card + rows | `MoreSettingRow` (`ui/more/MoreComponents.kt`), `ProCard` tokens | No |
| Leading icon disc | `quickAccessIconSize` + `paperAlt` + `ProIconGlyph.Bell` | No |
| Switch | M3 `Switch` with project colours | No |

## 5a. Annotations

| State | Annotated image |
|-------|-----------------|
| Toggle on | `design-system-spec/screenshots/screens/more-hub-notifications-annotated.png` |

| # | Component | Concern | What happens | Requirement |
|---|-----------|---------|--------------|-------------|
| ① | Toggle | behaviour · failure | Tap when off → permission dialog on 13+; denied → stays off + toast | R4, R5 |
| ② | Toggle | behaviour · failure | Blocked with no dialog → system settings; result applied on return | R12 |
| ③ | Toggle | state | Shows on only while stored on **and** permitted; re-checked on resume | R11 |
| ④ | Toggle | behaviour · rule · privacy | Off deletes the token; quick taps apply in order | R6, R14 |

Full text: `design-system-spec/screens/13-more.md` → `## Annotations`.

## 6. Concerns

| Concern | Source | Resolution |
|---------|--------|------------|
| Toggle row 12dp taller than siblings | stress (sibling measure) | ✅ resolved — row-level `toggleable`; `MoreSettingRowConsistencyTest` (fails without the fix); re-rendered |
| Bell glyph on two rows | alignment | ✅ resolved — App version uses Note; re-rendered |
| "Google Drive Sync" label ellipsizes at 360dp / 200% | stress | ✅ resolved — wrap + stacked value; `largeText_stacksValueUnderLabel`; re-rendered |
| Bottom-nav labels clipped at 200% | stress / auditor | ✅ resolved — label scale capped at 1.3; 200% preview; re-rendered |

## 7. Open questions for the user

| Question | Proposed default |
|----------|------------------|
| Nav labels stop growing at 130% text. Keep the cap, or let the bar grow taller? | Keep the cap (common tab-bar practice; TalkBack reads full labels) |
| The row-tap change also applies to the other toggle rows (Biometric unlock, Stay unlocked). Keep it app-wide? | Yes — same component, same standard Android behaviour; their baseline (`edge_more_hub_pin_on`) re-recorded |

## 8. Quality bar

- [x] Every REQ-NOTIF-1 toggle case maps to a drawn state or an annotation (C7–C11, C14–C16, C19)
- [x] Only existing tokens and components
- [x] Consistent with neighbouring rows (height measured and tested)
- [x] Touch target ≥ 48dp (row 60dp); state not shown by colour alone (switch thumb position); label present
- [x] Stress variants checked; nothing in the row crops or hides an action
- [x] Behaviour the design can't show is annotated ①–④ with markers
