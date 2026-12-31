# Phone tests

The tests in `app/src/androidTest` run the real app: the encrypted database (SQLCipher), its key in the Android
Keystore, dependency injection and startup. The Robolectric tests in `app/src/test` replace the database with a plain
one, so a mistake there would only show on a phone. Everything else (screens, rules, states) belongs in
`app/src/test`, which is faster and covers more.

## Run them

```bash
bash scripts/run-phone-tests.sh                              # on ApkSim, without an emulator
bash scripts/run-phone-tests.sh --device emulator-5554       # on an emulator or a phone
CLASS=PinAfterRestartTest bash scripts/run-phone-tests.sh    # one class
```

`--device` **clears the data of the dev app** (`com.arduia.expense.dev`) on that device. The output of every test is in
`build/phone-tests/`.

## Steps with a restart in between

The script empties the app before every class and starts every test method in a new process. The methods of a class
annotated with `@RunsInSteps` are therefore steps, in the order of their names, and what a later step finds was read
back from the disk. Android Studio and Firebase Test Lab run all methods in one process without that restart, so
`scripts/run-firebase-test-lab.sh` leaves these classes out.

| Class | Proves |
|---|---|
| `MainActivityLaunchTest` | The app starts |
| `SetupAfterRestartTest` | The setup is asked for once (US-ONB-5) |
| `ExpenseAfterRestartTest` | A saved entry is still in the Journal (US-LOG-1) |
| `PinAfterRestartTest` | A new process asks for the PIN, and only the right one opens the app (US-AUTH-4) |
| `BackupAfterRestartTest` | A backup file brings a deleted entry back, for good (US-IE-1, US-IE-2) |

## ApkSim

ApkSim is a part of Google's Android CLI that runs an app on Linux x86_64 or an
Apple Silicon Mac as a normal program. The script downloads the CLI (about 6 MB) to `~/.cache/proexpense/` and ApkSim
(about 320 MB) to `~/.android/cli/`, under the
[Android SDK terms](https://developer.android.com/studio/terms), and switches the CLI's usage statistics off.

- It is experimental, so the CI job `phone tests on ApkSim` shows a failure without blocking a merge. Check a failure
  on an emulator before treating it as a bug in the app.
- It is Android 17 only and has no Google Play services: Google sign-in, Drive, push messages and older Android
  versions still need an emulator or a phone.
- Its Keystore is simulated; it proves our use of it, not the secure hardware of a phone.
- Android 17 removed a method that Espresso before 3.7.0 calls, so do not go below that version.
