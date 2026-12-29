# KMP Module Structure

Authoritative map for the Finance Tracker KMP multi-module project. Aligned with
`docs/finance_tracker_product.md` MVP scope.

## Layer Overview

```
app/                         Android Compose shell (UI only)
shared/                      Platform utilities (expect/actual)
core/
├── domain/                  Shared domain models
├── data/                    Repository contracts, Result wrapper
└── storage/                 Local persistence contracts (offline-first)
feature/
├── logging/                 Quick Manual Logging (MVP)
├── currency/                Multi-Currency (MVP)
├── history/                 Record History (MVP)
├── sharedcost/              Shared Costs (MVP)
├── auth/                    PIN Auth (MVP)
├── importexport/            Secure Import & Export (MVP)
├── sync/                    Google Drive Cloud Sync (opt-in, MVP)
├── notifications/           Push notifications via FCM (opt-in, REQ-NOTIF-1)
├── loan/                    Loans (Phase 2 UI)
├── plan/                    Plans: Events, Trips, Group costs (Phase 2 UI)
├── reports/                 Reports by dates and topic, downloadable report
├── categories/              Category management (Phase 2 UI)
└── onboarding/              First-launch onboarding flow
iosApp/                      SwiftUI shell (future)
```

## Dependency Rules

| Module | May depend on |
|--------|---------------|
| `app` | all `core:*`, all `feature:*`, `shared` |
| `shared` | nothing (project modules) |
| `core:domain` | `shared` |
| `core:data` | `core:domain`, `shared` |
| `core:storage` | `core:domain`, `shared` |
| `feature:*` | `core:domain`, `core:data`, `shared` (`importexport` and `sync` also use `core:storage`) |
| `feature:*` | **must not** depend on other `feature:*` modules |

## MVP Feature Mapping (PRD)

| PRD Use Case | Module | Key contracts |
|--------------|--------|---------------|
| Quick Manual Logging | `:feature:logging` | `LoggingRepository`, `LogRecordInput` |
| Multi-Currency | `:feature:currency` | `CurrencyRepository`, `CurrencySettings` |
| Record History | `:feature:history` | `HistoryRepository`, `RecordHistoryFilter` |
| Shared Costs | `:feature:sharedcost` | `SharedCostRepository`, `SettlementSummary` |
| Auth Setup (PIN) | `:feature:auth` | `PinAuthRepository` |
| Secure Import & Export | `:feature:importexport` | `ImportExportRepository`, `ExportFormat` |
| Google Drive Cloud Sync (opt-in) | `:feature:sync` | `SyncRowRepository`, `SyncAccountRepository`, `DuplicateCheckRepository`, `DriveRemoteDataSource`, `SegmentCipher` |
| Push notifications (opt-in) | `:feature:notifications` | `NotificationsController`, `NotificationSettingsStore`, `PushRegistration`, `IncomingMessagePolicy` |
| Local Storage / Offline | `:core:storage` | `LocalDataStore` |

## Shared Domain Models (`core:domain`)

- `Amount` — money stored as integer cents (max 999,999,999.99)
- `FinanceRecord` — core expense/income entry
- `Category`, `CurrencyCode`, `Participant`, `SharedCost`
- `RecordType` — expense vs income

## Post-MVP Features (not scaffolded yet)

Add as new `feature:*` modules when implementing Phase 2:

- `feature:journal` — Financial Journal *(UI lives in `:feature:history` today)*
- `feature:localization` — Localization experience

Phase 2 UI modules already scaffolded: `feature:loan`, `feature:plan`, `feature:reports`, `feature:categories`, `feature:onboarding`.

## Platform Implementations (upcoming)

| Layer | Android | iOS |
|-------|---------|-----|
| Database (repositories shared in `core:storage` commonMain) | SQLCipher via `AndroidSqliteDriver` + Keystore-wrapped key | SQLDelight `NativeSqliteDriver` + Keychain-stored key (compile-verified; SQLCipher-iOS linking is Phase 3) |
| PIN | Keystore (`feature:auth` androidMain) | Keychain (`iosMain`, not started) |
| Drive sync OAuth/transport | Credential Manager + Google Identity Services, Ktor/OkHttp (`feature:sync` androidMain) | Not started |
| UI | Jetpack Compose (`app`) | SwiftUI (`iosApp`) |

## iOS Compatibility (mandatory)

Every module above declares `iosArm64()` + `iosSimulatorArm64()` in addition to `androidTarget()`.
This is enforced by the `checkIosTargets` Gradle task (fails the build if a KMP module is missing
either target) and verified end-to-end by `verifyIosCompat` (cross-compiles iOS klibs for every
module; part of `verifyAll`). See `docs/ios_compatibility_plan.md` for the phased roadmap and
`CONTRIBUTING.md` → "iOS compatibility" for the enforcement rules new modules must follow.
