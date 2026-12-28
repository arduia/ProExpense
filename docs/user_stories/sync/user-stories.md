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
| [US-SYNC-8](US-SYNC-8.md) | See that my records are safe in my cloud | 🟡 Should |

**Scope note:** sync carries expenses, categories and their order, people, loans, splits, settlements, plans, repeating bills and deletions as encrypted files, one per phone and month, in the private Drive `appDataFolder` (REQ-SYNC-3). The monthly budget, default category, week and month start, tax settings, home currency and friend photos go with them. App lock, language, look and notifications stay on the phone.

**Status (2026-12):** REQ-SYNC-1 implements push, pull and merge (US-SYNC-2…5, US-SYNC-7) plus the opt-in "Sync automatically" and "Wi-Fi only" switches. Requirement: `docs/product_requirements/sync/REQ-SYNC-1.md`; design: `docs/technical_designs/sync/TD-SYNC-1.md`. REQ-SYNC-2 gives the profile copy and record sync one Google account and one screen (US-SYNC-1, US-SYNC-6; TD-SYNC-3). REQ-SYNC-3 replaces the readable files with encrypted monthly ones, adds the Drive PIN and the "Same expense?" check (TD-SYNC-4).
