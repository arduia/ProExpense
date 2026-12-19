# RND-SYNC-1 — Google Drive (and alternatives) for group sharing, multi-device sync, sign-in and plans

> **Type:** R&D (research only — no code, no requirement approved) · **Service:** `feature:sync`, `feature:sharedcost` · **Date:** 2026-12-19
> **Status:** 📝 Draft for product-owner review · **Builds on:** REQ-SYNC-1, `docs/user_stories/sync/`, REQ-PRD-1 (product core), REQ-SHC-1/2
> **Confidence legend:** ✅ confirmed in Google's current docs · 🟡 reported by secondary source or recalled, confirm in the spike · ❓ open question

## 1. Summary and recommendation

| # | Need | Recommended approach | Fits product core? |
|---|------|----------------------|--------------------|
| 1 | Share group costs between **different** Google accounts | A **shared Drive folder** the group owner creates with the `drive.file` scope, shared to members by email; each member writes **only their own ledger file** and merges the others with the existing `SnapshotMerger`. Fallback for friends without Google: exchange the same ledger file by share sheet / QR (no Drive). | ✅ user-owned storage, no server — but ✋ needs a product decision (see §8) |
| 2 | Same account, many devices | **Already shipped** (`drive.appdata`, REQ-SYNC-1). Harden: more data types, change feed instead of full listing, periodic sync, optional client-side encryption. | ✅ |
| 3 | Google sign-in step by step | Credential Manager (identity) + Authorization API (Drive scope), non-sensitive scopes only → basic OAuth verification, **no CASA security assessment**. Checklist in §5. | ✅ |
| 4 | Available plans | Drive API itself is free; the user pays only for Google storage beyond the free 15 GB. Pro Expense needs no paid plan of its own. Table in §6. | ✅ free-first |

**Biggest finding:** the private `appDataFolder` used today **cannot be shared** with another account, so group sharing is not "sync with more people" — it is a second storage location (a normal Drive folder) with a different scope and a one-time file-grant step for each invitee (§3.2). That step is the main UX cost.

## 2. What exists today (baseline)

- Scope `drive.appdata` only; data lives in the hidden per-app folder; tokens in `EncryptedSyncTokenStore`; sign-in in `DriveAuthManagerImpl` (Credential Manager + Authorization API), documented in code as **not runtime-verified** (needs a real Google Cloud project and Play Services device).
- Merge is per record by id on `updated_at`, Drive wins ties, tombstones carry deletes (`SnapshotMerger`, `deletions.csv`); `format.json` version guards newer files.
- Out of REQ-SYNC-1 scope: categories, events, repeat rules, periodic sync, **sharing with other people**, encryption of the Drive copy.
- Product core 3: *no Pro Expense server or account; data lives on the phone and, only if the user chooses, in storage the user owns.* Any option below that needs our own backend is rejected on this rule alone.

## 3. Requirement 1 — Group costs shared via Google Drive, multiple accounts

### 3.1 Platform facts that decide the design

| Fact | Status | Source |
|------|--------|--------|
| `drive.file` and `drive.appdata` are **non-sensitive** (basic OAuth verification only). `drive`, `drive.readonly`, `drive.metadata` are **restricted** (restricted-scope verification; security assessment if data is stored on or sent to servers). | ✅ | [Choose Drive API scopes](https://developers.google.com/workspace/drive/api/guides/api-specific-auth) |
| `drive.file` = files the app created, or files the user opened with the app / **picked with the Google Picker**. | ✅ | same |
| A file merely **shared to** a user is **not** visible to the app's `drive.file` token until that user picks it. | 🟡 | [developer-forum thread](https://discuss.google.dev/t/google-drive-sheets-api-with-drive-file-scope-on-shared-folder-files/402266) |
| Picker for mobile/desktop apps: opens in the system browser via the OAuth URL (`trigger_onepick=true`, `prompt=consent`, optional `allow_folder_selection=true`); **only `drive.file` is allowed and it cannot be combined with another scope**; on Android the result (`picked_file_ids`) comes back in `AuthorizationResult.getTokenResponseParams`. | ✅ | [Picker for desktop and mobile](https://developers.google.com/workspace/drive/picker/guides/overview) |
| Sharing by API: `permissions.create` with `type=user`, `emailAddress`, `role=writer`. | ✅ | [Manage sharing](https://developers.google.com/workspace/drive/api/guides/manage-sharing) |
| Change feed: `changes.list` with a saved page token. Push (`files.watch`) needs an HTTPS webhook = a server. | ✅ | [Manage changes](https://developers.google.com/workspace/drive/api/guides/manage-changes), [push](https://developers.google.com/workspace/drive/api/guides/push) |
| Whether picking a **folder** grants access to files later added inside it by another member. | ❓ | **Spike S1** |

### 3.2 Options

| Option | How | Pros | Cons | Verdict |
|--------|-----|------|------|---------|
| **A. Shared folder + `drive.file` + Picker** | Owner's app creates folder `ProExpense group — <name>`; shares by email (writer). Invitee taps the invite, picks the folder once in the Picker; app then reads/writes it. | Non-sensitive scope, no CASA; no server; user sees and owns the data; works with the current Ktor transport | One-time browser picker step per invitee; members need a Google account; Drive polling only (no push); needs a second authorization request (`drive.file` alone) beside `drive.appdata` | ✅ **Recommended** (pending spike S1/S2) |
| B. Full `drive` scope, list "shared with me" | App finds the folder by itself, no picker | Smoothest invite | **Restricted scope**: annual third-party security assessment, review risk, contradicts "least access" | ❌ |
| C. Link-share a read-only summary | One-way "anyone with link" file or the plain-text summary already in REQ-PRD-1 | Zero setup for the reader, works for non-Google friends | Read-only, not a shared ledger; link leakage risk | 🟡 complement, not replacement |
| D. Ledger file exchange (share sheet / QR / nearby) | Export the group ledger file, friends import and **merge** it with the same merger | No account, no network, fully offline, same code | Manual; not live | ✅ **Fallback** for non-Google members |
| E. Other providers | See §3.3 | — | — | see below |
| F. Own backend / Firebase / Supabase | Real-time, invites, push | Best UX | **Violates product core 3** (no server) and adds a data-controller role | ❌ |

### 3.3 Alternatives to Google Drive for multi-account sharing

| Provider | Sharing with other accounts | Android story | Fit |
|----------|----------------------------|---------------|-----|
| Dropbox | App-folder apps **cannot** contain or be shared folders; sharing needs full Dropbox access 🟡 ([forum](https://www.dropboxforum.com/discussions/101000014/is-app-folder-access-sufficient-for-shared-folders/206298)) | Official SDK | ❌ over-broad access |
| OneDrive (Microsoft Graph) | `approot` limits the app to its folder; invite/share via Graph; change notifications reliable only at `approot` level 🟡 ([docs](https://learn.microsoft.com/en-us/graph/onedrive-sharepoint-appfolder)) | MSAL | 🟡 viable second provider later |
| iCloud / CloudKit | Strong shared database with invites | **No Android SDK**; web services only 🟡 ([Apple](https://developer.apple.com/icloud/cloudkit/designing)) | ✅ for iOS-only groups, ❌ cross-platform |
| Self-hosted (WebDAV/Nextcloud, Syncthing) | Full control | Power users only | 🟡 "advanced" option, later |

### 3.4 Recommended group design (Option A, with D as fallback)

- **One folder per group**, owned by the creator, containing `group.json` (name, format version, member list) and **one ledger file per member** (`ledger-<memberId>.csv` + `deletions-<memberId>.csv`). **A member only ever writes their own files** → no two writers touch the same file, so Drive's lack of conditional writes can never lose an edit. Readers merge all ledgers with `SnapshotMerger` (per-record `updated_at`, tombstones), exactly as the personal sync does.
- **Only the group's records go in the folder** (shared costs, settlements, their tombstones) — never personal expenses, loans or categories. This is the main privacy rule and needs a wording test.
- **Identity:** a member is a local Person plus an optional Google email used only for the invite; no Pro Expense identity or server account is created.
- **Invite flow:** owner enters member emails → `permissions.create` (writer) → Drive emails the invitee → invitee opens the app's invite screen → system-browser Picker with `allow_folder_selection=true` → app stores the folder id. Leaving a group = stop syncing and (optionally) remove own permission; the owner removing a member = `permissions.delete`; **a removed member's local copy and past data cannot be recalled** (state this in the UI).
- **Freshness:** poll `changes.list` on app open and in a periodic WorkManager job (platform minimum 15 min). No push without a server — tell users "updates appear when the app syncs".
- **Storage cost:** files count against the owner's Drive quota; a ledger is text (rough estimate: a few hundred bytes per record, so thousands of shared costs stay in the low MB) 🟡.
- **iOS:** merger and file format are shared `commonMain`; only the Drive transport and the Picker redirect differ.

### 3.5 Risks

| Risk | Mitigation |
|------|-----------|
| Picker step feels heavy; drop-off on invite | Explain it in one screen; fallback D for anyone who stalls |
| Folder-pick may not cover files added later (S1) | If so, create the ledger files as members' own `drive.file` files and have each member **pick the group's files once per member**, or keep a single shared file per member listed in `group.json` |
| Workspace (company/school) accounts can block third-party apps or external sharing | Detect the 403 and show a clear message; offer D |
| Friends' emails go to Google when inviting | Already inside the user's own Drive; disclose on the invite screen |
| Concurrent edit of the same record by two members | Per-record last-writer-wins by `updated_at` (existing rule); no manual merge UI (consistent with US-SYNC-5) |
| Clock skew between phones makes "newest wins" wrong | Known limit of REQ-SYNC-1; consider hybrid logical clock before groups ship ❓ |

## 4. Requirement 2 — Multi-device sync, same account

Shipped baseline (REQ-SYNC-1) is the right architecture: private `appDataFolder`, no extra scope, file set equals the export. R&D conclusions:

| Topic | Finding | Recommendation |
|-------|---------|----------------|
| Scope | `drive.appdata` is non-sensitive and the app-folder is invisible to the user and to other apps ✅ | Keep |
| Change detection | Today lists files and compares hashes | Evaluate `changes.list` with `spaces=appDataFolder` to avoid listing every run 🟡 (spike S3) |
| Freshness | Change-triggered auto sync exists; no periodic pull | Add periodic WorkManager pull (≥15 min) respecting the Wi-Fi-only switch |
| Data coverage | Categories, events, repeat rules not synced | Next requirement; categories first (unknown `category_id` falls back today) |
| Conflicts | Per-record last-write-wins, tombstones | Keep; add clock-skew guard (see §3.5) |
| Security | Drive copy is plain CSV, protected by Google account + private scope | Optional client-side encryption (AES-GCM, key derived from PIN/recovery code) as an opt-in; trade-off: lost passphrase = unreadable backup. Product decision ❓ |
| Android ↔ iOS | Merge is shared; iOS transport is a stub | iOS Drive transport via Google Sign-In iOS SDK + REST |
| Second Drive scope | Group sharing adds `drive.file` | Request incrementally; the Picker call must be a **separate** `drive.file`-only request ✅ |

## 5. Requirement 3 — Google sign-in, step by step

All scopes non-sensitive: `drive.appdata` (personal sync) and, for groups, `drive.file`. Identity (`openid`, `email`) comes from sign-in, not a Drive scope.

**A. Google Cloud (once, by the project owner)**
1. Create a Cloud project (dedicated to Pro Expense; owner account = a team/role account, not a personal one).
2. Enable the **Google Drive API**.
3. Configure the **OAuth consent screen / branding**: app name, support email, app logo, **privacy policy URL** and **home page** on a domain the team owns, authorized domain. User type *External*.
4. Add scopes: `.../auth/drive.appdata` (+ `.../auth/drive.file` for groups). No sensitive or restricted scope is added, so verification is the basic kind ✅.
5. While in *Testing*, only listed **test users** can sign in (max 100) — add the team. Move to **In production** before release so every user can sign in.
6. Create credentials:
   - **Android OAuth client** per signing key: package `com.arduia.expense` (+ `.dev` for the dev flavor) with the SHA-1 of the **debug**, **upload** and **Play App Signing** certificates.
   - **Web application OAuth client** — its client ID is the `serverClientId` that Credential Manager and the Authorization API require even on Android (the repo reads it from `sync_google_oauth_client_id`). No client secret goes in the app.
7. Submit for verification (non-sensitive: branding/verification review); keep the privacy policy statement that the app stores data only on the phone and in the user's own Drive.

**B. App (Android) — maps to `DriveAuthManagerImpl`**
1. Dependencies: `androidx.credentials`, `credentials-play-services-auth`, `googleid`, `play-services-auth` (Identity Authorization API).
2. **Identity:** `CredentialManager.getCredential` with `GetSignInWithGoogleOption(serverClientId)` → `GoogleIdTokenCredential` → email for the "Connected as …" label only.
3. **Drive authorization:** `Identity.getAuthorizationClient(activity).authorize(AuthorizationRequest(scopes = [drive.appdata]))`. If the result `hasResolution()`, launch its `PendingIntent` for the consent screen; then read `accessToken`.
4. Call Drive REST with `Authorization: Bearer <accessToken>` through the existing Ktor client; store the token in `EncryptedSyncTokenStore`.
5. **Expiry:** access tokens are short-lived (about an hour); no refresh token is issued to the app because there is no backend, so re-call `authorize()` — it returns a fresh token without UI while consent stands, and `SignInExpired` (REQ-SYNC-1 R9) covers the case where it needs UI 🟡 (confirm in spike S4).
6. **Group scope:** a second `authorize()` for `drive.file`; the Picker URL flow is **only** `drive.file`.
7. **Disconnect:** clear the local token store and `CredentialManager.clearCredentialState`; explain that the Drive copy stays until the user deletes it (US-SYNC-6). Revoking at the Google Account page also works.
8. Never log tokens, email or file names (existing rule).

**C. iOS (later):** Google Sign-In iOS SDK with the iOS OAuth client, `addScopes` for Drive, same REST calls, same merger.

**D. Release checklist:** consent screen in production · all three SHA-1s registered · privacy policy live · Play Data Safety form states Drive access and "data stays on device and in user's own Drive" · verify on a real device with Play Services (not possible in this cloud environment).

## 6. Requirement 4 — Available plans

### 6.1 What the user pays Google

| Plan | Storage | Cost | Note |
|------|---------|------|------|
| Free Google account | 15 GB shared across Gmail, Drive, Photos | Free ✅ | Pro Expense data is tiny; free tier is enough |
| Google One Basic / Standard / Premium | 100 GB / 200 GB / 2 TB | Region-priced (one regional page lists Basic at US$1.99/month) | 🟡 [Google One plans](https://one.google.com/about/plans) — prices and tiers differ by country and change; check before quoting |
| Google AI tiers (Plus/Pro) | Larger bundles (regional pages disagree: 400 GB–5 TB) | Higher | 🟡 not relevant to us |
| Google Workspace (business/school) | Admin-defined | Org-paid | Admin may restrict third-party apps and external sharing |

### 6.2 What it costs the project

| Item | Cost | Source / note |
|------|------|---------------|
| Drive API calls | **No per-call charge** | Limits only. Docs currently show two models: the older 12,000 queries per 60 s per user and a newer quota-unit model (reads 5 units, lists 100, 1,000,000 units per minute per user per project; upload cap 1 TiB/day, **marked not yet enforced**) ✅ [limits](https://developers.google.com/workspace/drive/api/guides/limits), [quotas](https://developers.google.com/workspace/drive/api/guides/quotas). Our traffic (a few files per sync) is orders of magnitude below either. |
| OAuth verification, non-sensitive scopes | Free; needs privacy policy and branding | ✅ |
| Restricted-scope security assessment | Paid third-party assessment, annual | ✅ avoided by never using `drive` / `drive.readonly` / `drive.metadata` |
| Google Cloud project | Free for this use (no billable API) | 🟡 |
| Pro Expense's own plan | **None**: owning and protecting data (PIN, export, import, own-storage sync) stays free forever, no ads (REQ-PRD-1 core 1) | Group sharing, if built, must be free too |

### 6.3 Alternatives' free tiers (for a future multi-provider choice)

| Provider | Free storage | Plan note |
|----------|--------------|-----------|
| Google Drive | 15 GB | see above |
| OneDrive | about 5 GB | 🟡 recalled, not verified in this research |
| Dropbox Basic | about 2 GB | 🟡 recalled, not verified |
| iCloud | about 5 GB | 🟡 recalled; Apple devices only for CloudKit |

## 7. Alignment with the project

| Rule | Group sharing (A) | Multi-device (shipped) |
|------|-------------------|------------------------|
| No server / no Pro Expense account | ✅ Drive is the user's own storage; invitee uses own Google account | ✅ |
| Free first, no ads | ✅ | ✅ |
| Open core (public GPL app complete on its own) | ✅ feature lives in the public repo | ✅ |
| Offline-first | ✅ local database stays the source of truth; sync is additive | ✅ |
| Privacy / least access | ✅ non-sensitive scope; only group records leave the phone | ✅ |
| `feature:*` must not depend on other features | ⚠️ groups touch shared costs and sync → new contracts in `core:data`, composed in `app` | ✅ |
| MVP scope text "social or sharing features stay out" | ⚠️ needs an explicit PRD update | ✅ |
| Max amount, `format.json` versioning | ✅ group files reuse the export format and version rule | ✅ |

## 8. Decisions needed from the product owner

1. **Is group sharing in scope?** REQ-SYNC-1 excludes "sharing with other people" and the PRD keeps "social or sharing features" out. Going ahead needs a new requirement (suggest `REQ-SYNC-2`) and user stories before any build.
2. **Accept the one-time Picker step** for invitees, with file exchange (D) as the no-Google fallback?
3. **Client-side encryption** of the Drive copy now or later?
4. **Second provider** (OneDrive first) in scope, or Drive-only for now?

## 9. Proposed spikes (each small, needs a real Google Cloud project and a device)

| ID | Question | Pass condition |
|----|----------|----------------|
| S1 | After the invitee picks the shared folder, can the app list and read files another member adds later? | Both phones see each other's new ledger within one sync without a second pick |
| S2 | End-to-end invite on two real Google accounts on Android: share → pick → write → read → remove member | Works with `drive.file` only |
| S3 | `changes.list` with `spaces=appDataFolder` for the personal sync | Returns only our files' changes; token persists |
| S4 | Silent re-authorization after the access token expires | `authorize()` returns a token without UI; failure maps to `SignInExpired` |
| S5 | Workspace account with external sharing disabled | Clear error, fallback D offered |

## 10. Suggested sequence

1. Product decisions (§8) → requirement `REQ-SYNC-2` + stories (`/pipeline` stage 1).
2. Spikes S1–S5 on a throw-away branch; update this document with results.
3. Harden multi-device (periodic pull, categories) — independent of groups.
4. Group sharing build: `core:data` contracts → `feature:sync` shared-folder transport → `feature:sharedcost` ledger export/merge → `app` composition.
5. iOS transport and optional second provider.

## Sources

- [Choose Google Drive API scopes](https://developers.google.com/workspace/drive/api/guides/api-specific-auth)
- [Google Picker overview — desktop and mobile apps](https://developers.google.com/workspace/drive/picker/guides/overview)
- [Manage sharing / permissions](https://developers.google.com/workspace/drive/api/guides/manage-sharing)
- [Manage changes](https://developers.google.com/workspace/drive/api/guides/manage-changes) · [Push notifications](https://developers.google.com/workspace/drive/api/guides/push)
- [Drive usage limits](https://developers.google.com/workspace/drive/api/guides/limits) · [Drive quotas](https://developers.google.com/workspace/drive/api/guides/quotas)
- [Google One plans](https://one.google.com/about/plans)
- [Developer forum — `drive.file` on shared folders](https://discuss.google.dev/t/google-drive-sheets-api-with-drive-file-scope-on-shared-folder-files/402266)
- [Dropbox forum — app folder vs shared folders](https://www.dropboxforum.com/discussions/101000014/is-app-folder-access-sufficient-for-shared-folders/206298)
- [Microsoft Graph — OneDrive app folder](https://learn.microsoft.com/en-us/graph/onedrive-sharepoint-appfolder)
- [Apple — CloudKit design](https://developer.apple.com/icloud/cloudkit/designing)
