# Google Drive Cloud Sync — User Stories

> Service: `feature:sync` · Screen: 13 More → Google Drive (new)
> PRD use case: Google Drive Cloud Sync (opt-in, MVP). Legend & format:
> [`../README.md`](../README.md) · [`../TEMPLATE.md`](../TEMPLATE.md).
>
> Each story lives in its own file (one story per document). This page indexes them.

| ID | Title | Priority |
|---|---|---|
| [US-SYNC-1](US-SYNC-1.md) | Connect my Google Drive account | 🔴 Must |
| [US-SYNC-2](US-SYNC-2.md) | First sync after connecting | 🔴 Must |
| [US-SYNC-3](US-SYNC-3.md) | My edits push to Drive | 🔴 Must |
| [US-SYNC-4](US-SYNC-4.md) | Changes from another device pull down | 🔴 Must |
| [US-SYNC-5](US-SYNC-5.md) | Two devices edit the same month | 🔴 Must |
| [US-SYNC-6](US-SYNC-6.md) | Turn sync off or remove my Google account | 🔴 Must |
| [US-SYNC-7](US-SYNC-7.md) | Sync fails gracefully | 🟡 Should |

**Scope note:** sync carries the same file set as export — expenses, loans, splits, settlements, same-person answers and deletions (`expenses.csv`, `debts.csv`, `shared_costs.csv`, `settlements.csv`, `person_aliases.csv`, `friends.csv`, `plan_bundles.csv` — one row per plan with its items, people, fund, settlements and category plans —, `deletions.csv`, `format.json`) — through the private Drive `appDataFolder`. Categories are not synced yet, so an unknown `category_id` falls back to Uncategorized.

**Status (2026-12):** REQ-SYNC-1 implements push, pull and merge (US-SYNC-2…5, US-SYNC-7) plus the opt-in "Sync automatically" and "Wi-Fi only" switches. Requirement: `docs/product_requirements/sync/REQ-SYNC-1.md`; design: `docs/technical_designs/sync/TD-SYNC-1.md`. REQ-SYNC-2 gives the profile copy and record sync one Google account and one screen (US-SYNC-1, US-SYNC-6; TD-SYNC-3).
