# Release readiness

`bash scripts/release-check.sh` builds `:app:assembleProductionRelease` and prints the APK size and the
share of native libraries. Run it before each release and record the numbers here.

## Last recorded run (REQ-PRD-2)

| Item | Value |
|------|-------|
| Build | `assembleProductionRelease` — BUILD SUCCESSFUL (unsigned APK) |
| APK size | 91.37 MiB |
| Native libraries | 84.85 MiB — 93.3 % of the compressed content (on-device AI runtime) |

The native share dominates the size; the model files are downloaded on demand and are not in the APK.

## Maintainer checklist (cannot be done by the script)

- [ ] Publish the model release and update the catalog checksum.
- [ ] Device check: notification-blocked flow on Android 13+ (More → Reminders → Open settings).
- [ ] Device check: the reminder worker runs overnight and posts a late-loan reminder.
- [ ] Sign the APK with the release key.
