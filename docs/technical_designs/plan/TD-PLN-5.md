# TD-PLN-5 — Plan description

> **Service:** `feature:plan` · **Requirements:** [REQ-PLN-6](../../product_requirements/plan/REQ-PLN-6.md) · **Screens:** 23 Event, 24 Trip, 25 Group cost (setup and page)
> **Status:** ✅ Implemented

## Scope

REQ-PLN-6 R1–R10, on the shared plan setup form and the shared plan page. Not covered: descriptions on items or funds,
formatting, links, search, the Plans hub.

## Solution per requirement

| Requirement | Solution | Where |
|-------------|----------|-------|
| R1, R4 | Multi-line field as the last child of `PlanSetupFields` for every type; name keeps focus | `PlanSetupScreen.kt`, new `ProMultilineField` |
| R2 | Field takes at most 500 characters (typing and paste); the same cap applies on save and import | `Plan.MAX_DESCRIPTION_LENGTH`, `Plan.normaliseDescription` |
| R3 | One normaliser: trim both ends, blank → null, keep inner line breaks | `core:domain` |
| R5 | `EventCreateFormState.description`, saved in `EventCreateFormSaver`, counted in `hasEntriesComparedTo` | `feature:plan` |
| R6, R7 | `PlanPageUi.about: String?`; `PlanAboutSection` composed only when not null; four lines, then Show more | `PlanDetailScreen.kt`, `PlanSections.kt` |
| R8 | `edit()` already refuses a closed plan; the link is not composed when closed | `PlanUseCases.kt`, `PlanSections.kt` |
| R9 | `description` is CSV column 13; a file without the column keeps the phone's value | `PlanCsv.kt`, `PlanSyncCsv.kt`, import and sync repositories |
| R10 | Additive migration `3.sqm`, nullable column, no backfill | `core:storage` |

## New dependencies

No new dependency — existing Compose, SQLDelight and Kotlin libraries cover it.

## Current state

- `core/domain/.../Plan.kt`: no free text. `FinanceRecord.MAX_NOTE_LENGTH = 500` is the precedent for the limit.
- `core/storage/.../Plan.sq`: table `plan`; trigger `plan_stamp_update` lists its columns, and sync depends on it.
- `PlanCsv` writes 12 plan columns and ignores extra ones. `PlanSyncCsv` nests that CSV, header included, in each bundle.
- Sync and import replace a plan as a whole (`putPlan`, `plans.upsert`), so a value missing from a file is erased today.
- `PlanSetupScreen.kt`, `EventsFlow.kt`, `PlansFeatureEntry.kt`: one form and one flow for all three types.
- `PlanDetailScreen.kt`: one page; `state == null` is the loading skeleton.

## Technical challenges

| # | Challenge | Why it is hard here | Requirement it serves |
|---|-----------|---------------------|-----------------------|
| C1 | Store the text without disturbing stored plans | encrypted database on users' phones; the change stamp is a trigger naming its columns | R10, R9 |
| C2 | Never lose the text to a file that does not know it | whole-plan replacement; phones update at different times | R9 |
| C3 | Shorten long text without the page jumping | whether text needs shortening is known only after measuring it | R6 |

## Options

**C1 — where the text lives**

| Criterion | A — column on `plan` | B — own `plan_description` table |
|-----------|----------------------|----------------------------------|
| Architecture fit | same as every other plan field | extra query and join for one value |
| iOS compatibility | common SQL | common SQL |
| Blast radius | two queries, one trigger | new table, triggers, tombstone, clear-data |
| Risk and reversibility | additive, nullable | additive |
| Testability | upgrade test plus round trip | more paths |
| Effort | small | medium |

**Recommended:** A — one plan, one value. **Rejected:** B — more parts for no gain.

**C2 — a file without the text**

| Criterion | A — read the header; absent means keep | B — treat absent as empty | C — separate sync file |
|-----------|----------------------------------------|---------------------------|------------------------|
| Product principles | never loses user data | erases it silently | never loses it |
| Blast radius | `PlanCsv`, two callers | none | sync file list, merger, deletions |
| Testability | pure function | — | larger |
| Effort | small | none | large |

**Recommended:** A — already how plan rates behave. **Rejected:** B breaks R9; C is out of proportion.

**C3 — deciding whether to shorten**

| Criterion | A — measure before drawing (`rememberTextMeasurer`) | B — draw, then react (`onTextLayout`) | C — count characters |
|-----------|------------------------------------------------------|---------------------------------------|----------------------|
| Product principles | no jump | Show more appears one frame late and pushes the page | wrong for large text and other scripts |
| Testability | first frame is final | needs frame stepping | easy but wrong |
| Effort | small | small | small |

**Recommended:** A — the first frame is right at every text size. **Rejected:** B jumps; C is inaccurate.

## Chosen design

- **Module impact:** `core:domain` → `core:storage` → `shared` (`ui/design`) → `feature:plan` → `app` (tests only).
- **Contracts:** `Plan` gains `description: String? = null` as its last parameter, so existing constructors compile.
  `Plan.MAX_DESCRIPTION_LENGTH = 500` and `Plan.normaliseDescription(raw: String?): String?` sit in its companion.
  `PlanUseCases.create/edit` and `GroupUseCases.create` gain `description: String? = null`. Because `edit` with the
  default would clear the text, its callers are listed under Impact and each passes it.
- **Data:** see Database schema. `plans.csv` gains column 13, `description`. `PlanCsv.hasDescription(content)` reads the header.
- **Logic:** the normaliser cuts at 500 without splitting a surrogate pair, then trims; blank becomes null.
  `putPlan` keeps the phone's text when the column is absent, or when both stamps are equal and the file's text is empty
  (a real clear always gets a newer stamp). `importPlans` keeps it when the column is absent.
- **UI architecture:** no new ViewModel, route or screen. The form carries the raw text; the page state carries `about`.
  Show more is `rememberSaveable`, keyed by the text, so a changed description starts shortened again.
- **Platform seams and iOS:** none; all logic is `commonMain`.
- **Errors:** a failed save keeps the form, text included, and shows the existing message.
- **Security and privacy:** encrypted database only; never logged; no network call or permission added.

### Class relationships

```mermaid
classDiagram
  class Plan {
    +description: String?
    +normaliseDescription(raw) String?
  }
  class PlanUseCases {
    +create(..., description)
    +edit(..., description)
  }
  class PlanRepository {
    <<interface>>
  }
  class PlanCsv {
    +hasDescription(content) Boolean
  }
  class PlanPageUi {
    +about: String?
  }
  PlansFeatureEntry --> PlanUseCases
  PlansFeatureEntry --> GroupUseCases
  GroupUseCases --> PlanUseCases
  PlanUseCases --> PlanRepository
  PlanRepository <|.. SqlDelightPlanRepository
  SqlDelightPlanRepository --> Plan
  SqlDelightSyncDataRepository --> PlanSyncCsv
  PlanSyncCsv --> PlanCsv
  SqlDelightImportExportRepository --> PlanCsv
  PlanPageBuilder --> PlanPageUi
  PlanDetailScreen --> PlanPageUi
  PlanSetupScreen --> ProMultilineField
```

New: `ProMultilineField`. Every other class is changed in place, except `PlanRepository`, whose contract stays the same.

### Database schema

```mermaid
erDiagram
  PLAN ||--o{ PLAN_ITEM : has
  PLAN {
    text id PK
    text name
    text plan_type
    int limit_cents
    int updated_at
    text description
  }
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|
| `plan` | `description` | added, last column | TEXT · null · none | none |

**Migration:** 3 → 4 in `3.sqm`: `ALTER TABLE plan ADD COLUMN description TEXT`, then drop and recreate `plan_stamp_update`
with `description` in its column list. No backfill, and existing stamps do not change. Test: a version 2 database with plans, items and
links is upgraded and read back, and a description edit moves the stamp.

## UX description

- **Goal and entry points:** keep the plan's practical details with the plan. Written in New plan and Edit plan; read on the
  plan page, opened from Plans, Journal, Home or a friend's page.

| Action | Where | What happens | Feedback | Reversible? |
|--------|-------|--------------|----------|-------------|
| Type or paste | Description box, last in the form | text is added up to 500 characters | count updates; at the limit extra text is not taken | yes, edit or leave without saving |
| Enter | in the box | new line | box grows | yes |
| Create / Save changes | pinned button | description saved with the plan | plan page shows it | yes, Edit plan |
| Edit plan | beside About | opens the edit form | ripple | Back returns |
| Show more / Show less | below shortened text | shows all / four lines | card grows or shrinks | yes |

- **Inert areas:** the About card and its text; only its named links react.
- **Touch targets:** the whole box starts typing; both links are 48dp high.
- **States and limits:** none → no section; up to four lines → no Show more; 500 characters; 200% text wraps; dark theme.
- **Non-gesture alternatives:** no gesture is used; links and field are reachable by TalkBack.
- **Back and exit:** Back with changed text asks "Discard this plan?", on screen and by system back alike.
- **Accidental-action check:** the worst stray tap opens Edit plan, which changes nothing until saved.

## State matrix

| Screen | State | Condition |
|--------|-------|-----------|
| Setup | description empty | `form.description` is empty |
| Setup | description filled | 1–499 characters |
| Setup | at the limit | 500 characters |
| Page | loading | `state == null` |
| Page | no About | loaded, `about == null` |
| Page | About, short | `about` fits four lines |
| Page | About, shortened / all shown | `about` exceeds four lines, collapsed / expanded |
| Page | About, read-only | `about != null` and closed |

| Screen | Before | Trigger | Allowed while settling | After | Forbidden intermediate states | Test |
|--------|--------|---------|------------------------|-------|-------------------------------|------|
| Page | loading | plan arrives | skeleton | About, or no About | page without About, then About | `PlanPageTransitionTest` |
| Page | About (old) | save an edit | setup, then old or new text | About (new) | no About | `PlanPageTransitionTest` |
| Page | About | clear and save | setup, then old text | no About | empty About card | `PlanPageTransitionTest` |
| Page | shortened | Show more | — | all shown | — | `PlanPageTransitionTest` |
| Page | any | first frame of long text | — | shortened with Show more | shortened without Show more | `PlanPageTransitionTest` |
| Setup | filled | change type | — | filled | empty field | `PlanDescriptionSetupTest` |
| Setup | filled | save fails | saving | filled, with message | empty field | `PlanDescriptionSetupTest` |

The page state is built from one plan value, so the description arrives in the same emission as the name; there is no
separate load that could show "none" first.

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|
| New plan | Plans hub | hub, or Discard dialog when changed | same | `ProFlatHeader` in setup; dialog first |
| Edit plan | page ⋯ menu, Friends link, **About link (new)** | plan page, or Discard dialog | same | same |
| Plan page | Plans, Journal, Home, friend page | the opener | same | `shellStack` |

Root rule: tab → Home → exit, unchanged. PIN lock: covers all of these; nothing new draws above it.

## Shared components

| UI role | Reuse / extract / new | Component | Screens using it |
|---------|-----------------------|-----------|------------------|
| Multi-line text box with a count | new in `ui/design/` | `ProMultilineField` | plan setup |
| Section heading with link | reuse | plan section wrapper over `ProSectionHeader` | plan page |
| Card | reuse | `PlanCard` | plan page |
| Text link | reuse | `PlanLink` | plan page |

`FriendForm.kt` has its own multi-line note box with the count above it. It keeps its approved look here; moving it
to `ProMultilineField` is a follow-up, because it would change a screen outside this requirement.

## Engineering report

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | one nullable column, version 4 | next field: next `.sqm`, and add it to the stamp trigger |
| Code relationships | domain → storage → feature, unchanged | the normaliser is the one place for length rules |
| Data storage | encrypted database; in export, import and sync | columns are appended; readers use the header to tell absent from empty |
| APIs and contracts | optional last parameters | repository contract untouched |
| Integration | one form field, one page section | items or hub cards can read `Plan.description` directly |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | Length rule | A: domain helper · B: `require` in `Plan` | A | a hand-edited long file is shortened instead of losing the plan |
| 2 | Text box | A: shared component · B: private copy of the name box | A | second multi-line box in the app |
| 3 | Friend note box | A: leave · B: move now | A | outside the approved screens |
| 4 | Equal stamps, empty text in the file | A: keep the phone's · B: Drive wins | A | protects text when an older app echoed the plan |

## Impact analysis

| Changed symbol / contract / resource | Callers and consumers found | Must not regress | Protected by |
|--------------------------------------|-----------------------------|------------------|--------------|
| `Plan` constructor | 27 Kotlin files, tests included | compile and meaning | default value in last place |
| `insertPlan`, `updatePlan` | `SqlDelightPlanRepositories.kt`, `SqlDelightSyncDataRepository.kt` | every field saved | round-trip tests |
| `PlanUseCases.edit` | `PlansFeatureEntry.kt` | an edit never clears the text by accident | edit test; caller passes the form's text |
| `TripBudget.kt` saves | use `plan.copy(...)` | description kept | test |
| `plans.csv`, `plan_bundles.csv` | export, import, sync | older files still read | `PlanLinksTest`, new cases |
| Schema version | `JournalQueriesTest` asserts version 2 | upgrade from 1 still works | test updated to go through 2 and 3 |

## Build plan

| # | Step | Files | Verified by |
|---|------|-------|-------------|
| 1 | Domain field, limit, normaliser | `Plan.kt` | common unit tests |
| 2 | Column, migration, queries, mapping | `Plan.sq`, `3.sqm`, `SqlDelightPlanRepositories.kt` | upgrade and round-trip tests |
| 3 | CSV, import and sync rules | `PlanCsv.kt`, `PlanSyncCsv.kt`, sync and import repositories | file tests |
| 4 | Use cases | `PlanUseCases.kt`, `GroupUseCases` | common unit tests |
| 5 | `ProMultilineField`; form state, saver, field | `ui/design`, `PlanSetupScreen.kt`, `EventsFlow.kt`, `PlansFeatureEntry.kt` | interaction, keyboard and screenshot tests |
| 6 | Page state and About section | `PlanPageUi.kt`, `PlanSections.kt`, `PlanDetailScreen.kt` | transition and screenshot tests |
| 7 | Strings in English, Thai, Burmese; previews; baselines | resources, screenshot tests | wording test, Roborazzi |

## Test plan

| Requirement / case | Test type | Location |
|--------------------|-----------|----------|
| R2, R3 (C4, C5) | common unit | `core/domain` |
| R1, R8 (C1, C2, C8, C10) | common unit | `feature/plan` use-case tests |
| R10 (C14) | JVM database upgrade | `core/storage` |
| R9 (C11–C13), equal stamps | JVM storage | `PlanLinksTest`, `SqlDelightPlanSyncTest` |
| R4, R5 (C3, C6, C7) | Compose interaction | `PlanDescriptionSetupTest`, `PlanEditRoundTripTest` |
| R6, R7 (C9) and state matrix | Compose interaction and transition | `PlanPageTransitionTest` (new) |
| last field stays above the keyboard | Compose layout | `PlanKeyboardInsetTest` |
| designed states, light and dark | Roborazzi | `PlanDescriptionScreenshotTest` |
| wording | unit | `PlanWordingTest` |

**Cannot test in-session:** a real keyboard on a phone, and sync between real phones on two app versions — manual check proposed.

## Risks and mitigations

- The profile picture took version 3 first, so this change is version 4; the upgrade is tested from versions 2 and 3.
- Three phones syncing, one on an older app that then edits the plan: an updated phone that never had the text can pass on an
  empty one with the newer time, and it would replace the text elsewhere. Rare; ends once all phones are updated.
- Rollback: an older app cannot open a version 4 database, as with every schema change; export first.

## Assumptions & sources

| Assumption | Source |
|------------|--------|
| Shortened after four lines | approved sample shows four lines in full |
| Link reads "Edit plan" | existing link to the same form on the Friends section |
| Absent column keeps the phone's value | `PlanBundle.rates` |

## Open questions

| Question | Proposed default |
|----------|------------------|
| Move the friend note box to the new shared text box now? | No, follow-up |

## As-built notes

Built with the chosen option. What differs from the design above:

- `PlanUseCases.edit` takes `description: String?`: `null` leaves the saved text alone, blank text clears it. A caller that does not know descriptions can never erase one.
- The 500-character cut lives in `shared` (`TextLimits.kt`), so the domain rule and the field use one helper. Typing or pasting into a nearly full text cuts only what is new.
- In sync, a bundle of the same version with an empty text also keeps the text here: it is an older app passing the plan on.
- The setup tests are in `PlanDescriptionSetupTest`, the page tests in `PlanPageTransitionTest`, the screens in `PlanDescriptionScreenshotTest` (tall windows, so a whole form or page is compared with its mockup).
