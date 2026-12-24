# TD-<SERVICE>-<n> — <Title>

> **Service:** `feature:<service>` · **Requirements:** <REQ-IDs> · **Screens:** <ids or none>
> **Status:** 📝 Proposed  *(→ ✅ Approved → ✅ Implemented)*

## Scope

<Requirement IDs and screens covered. Explicitly not covered: …>

## External interactions

*Everything outside the app binary this change touches: the source of the diagram that opens the
Technical Solution Audit. One row per surface, untouched ones included, each checked in the code.*

| Surface | Added / changed / removed (before → after) | App writes or reads it | Existing installs and data (safe · migration · breaking) |
|---------|--------------------------------------------|------------------------|-----------------------------------------------------------|
| Database schema | | | |
| Shared preferences & keys | | | |
| Files on the device | | | |
| Export & import format | | | |
| Network API (endpoint, request, response) | | | |
| Push messages | | | |
| Android system & other apps (permissions, intents, links, widget, notifications) | | | |

## Solution per requirement

*Wider or new change: one line per requirement. Copied into the Technical Solution Audit.*

| Requirement | Solution | Where (module · storage · component) |
|-------------|----------|---------------------------------------|

## New dependencies

*Only when a new library or SDK is needed; otherwise "No new dependency — existing <libraries> cover it."*

| Dependency · version | Why it is needed | Stability | Community support | Security | Market feedback |
|----------------------|------------------|-----------|-------------------|----------|-----------------|

## Current state

<As-is code relevant to the change, with file paths.>

## Technical challenges

| # | Challenge | Why it is hard here | Requirement it serves |
|---|-----------|---------------------|-----------------------|

## Options

*Per challenge: two or three solutions at most, the recommendation and why it suits the project and its goal.*

| Criterion | Option A — <name> | Option B — <name> | Option C — <minimum / extend existing> |
|-----------|-------------------|-------------------|-----------------------------------------|
| Architecture fit | | | |
| iOS compatibility | | | |
| Product principles | | | |
| Blast radius | | | |
| Risk and reversibility | | | |
| Testability | | | |
| Effort and size | | | |

**Recommended:** Option <X> — <reasoning, one or two sentences per deciding criterion>.
**Rejected:** <option> — <one-line reason>.

## Chosen design

- **Module impact** (dependency order): <modules/files added, changed, removed>
- **Contracts:** <repository interfaces, domain models, `Result<T>` usage, public API changes>
- **Data:** <entities, schema changes, migration, defaults/backfill, amount ×100 and currency handling>
- **Logic:** <where each business rule lives (`commonMain` vs platform); how limits and invariants are enforced>
- **UI architecture:** <route vs content composables, ViewModel state and events, navigation, reused design-system components, preview fakes>
- **Platform seams and iOS:** <`expect`/`actual`; impact on `iosArm64` / `iosSimulatorArm64`>
- **Errors and edge handling:** <failure modes → how each surfaces>
- **Security and privacy:** <data exposure, permissions, no new network calls unless required>

### Class relationships

```mermaid
classDiagram
  class ExampleViewModel {
    +state: StateFlow~ExampleUiState~
  }
  class ExampleRepository {
    <<interface>>
  }
  ExampleViewModel --> ExampleRepository
  ExampleRepository <|.. RoomExampleRepository
  RoomExampleRepository --> ExampleDao
```

<Mark each class new / changed / existing in a note or a `%%` comment. Replace the example.>

### Database schema

```mermaid
erDiagram
  EXPENSE ||--o{ EXPENSE_TAG : has
  EXPENSE {
    long id PK
    long amount_x100
    string currency
  }
```

| Table | Column | Change | Type · null · default | Index / key |
|-------|--------|--------|-----------------------|-------------|
| | | added / changed / removed | | |

**Migration:** <version N → N+1, steps, backfill, downgrade/compatibility, test> — or **No schema change:** <reason>.

## UX description

*Required with UI/UX impact; "No UI/UX impact" otherwise. Written for the requester, in plain words, so
the interaction can be approved before anything is built.*

- **Goal and entry points:** <what the user is trying to do; every way into the screen>
- **Interaction, step by step:** one row per action the user can take.

| Action | Where (control / area) | What happens | Feedback (visual · haptic · announcement) | Reversible? |
|--------|------------------------|--------------|-------------------------------------------|-------------|

- **Inert areas:** <every part of the screen that must NOT react to a tap or drag — and why, so
  broad surfaces never change data by accident (selection, deletion, reorder happen only through a
  named control)>
- **Touch targets:** <control size vs 48dp target; spacing between neighbouring targets>
- **States and limits:** <empty, one item, many items, last-item and other rules, errors, large
  text, dark theme, long content — what the user sees in each>
- **Non-gesture alternatives:** <how a drag, long-press or swipe is done by TalkBack / keyboard>
- **Back and exit:** <what on-screen back, system back and outside-tap do, and whether changes are saved>
- **Accidental-action check:** <for each action: the worst a stray tap or drag can do, and the guard>

## State matrix

*Required with UI/UX impact. Every state each touched screen can show, and every transition a user
action triggers. An empty, error or "no results" state appears only once the data for the current
query has settled as empty.*

| Screen | State | Condition (from the UI state model) |
|--------|-------|-------------------------------------|

| Screen | Before | Trigger | Allowed while settling | After | Forbidden intermediate states | Test |
|--------|--------|---------|------------------------|-------|-------------------------------|------|

How the state model rules out the forbidden states: <e.g. keep the previous result until the new one arrives; "empty" derived from a settled result, not from an empty list that is also the loading value>

## Navigation stack

| Screen | Entered from | On-screen back → | System back → | `BackHandler` owner · order |
|--------|--------------|------------------|---------------|-----------------------------|

Root rule: tab → Home → exit. PIN lock: <what covers what>.

## Shared components

| UI role | Reuse / extract / new | Component (`ui/design/`) | Screens using it |
|---------|-----------------------|--------------------------|------------------|

## Engineering report

*How the solution absorbs future updates and changes.*

| Area | The design | When this changes later |
|------|------------|-------------------------|
| Database schema | | |
| Code relationships | | |
| Data storage | | |
| APIs and contracts | | |
| Integration | | |

## Engineering trade-offs

| # | Decision | Options and their cost | Recommended | Why |
|---|----------|------------------------|-------------|-----|
| 1 | <e.g. who owns the filter state> | A: … · B: … | A | |

## Impact analysis

| Changed symbol / contract / resource | Callers and consumers found (search used) | Must not regress | Protected by |
|--------------------------------------|-------------------------------------------|------------------|--------------|
| | | | test / unchanged contract / migration |

## Build plan

| # | Step (dependency order) | Files | Verified by |
|---|-------------------------|-------|-------------|
| 1 | | | |

## Test plan

| Requirement / case / Required-verification item | Test type | Location |
|--------------------------------------------------|-----------|----------|
| | | |

**Cannot test in-session:** <area or scenario — why — manual check proposed>, or "none".

## Risks and mitigations

- <risk> — <mitigation; rollback or compatibility note>

## Assumptions & sources

| Assumption | Source |
|------------|--------|

## Open questions

| Question | Proposed default |
|----------|------------------|

## As-built notes *(filled at stage 7)*

- Final option: <…> · Deviations folded in from `implementation.md`: <…>
