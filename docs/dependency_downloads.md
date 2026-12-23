# Dependency downloads

How the build avoids Maven Central's download limit (HTTP 429, "Too Many Requests"), and how to keep
dependencies from being downloaded again.

## Why it happens

Maven Central limits downloads per IP address. Cloud sessions and CI runners share addresses and often
start with an empty cache, so a build can be refused even when this project downloaded very little.

## What the project does

| Layer | Where | Effect |
|-------|-------|--------|
| Mirror first | `settings.gradle.kts` | Google's public copy of Maven Central is asked first; Maven Central is used only for what the mirror lacks |
| Robolectric too | `build.gradle.kts` | Robolectric downloads its Android runtime jars itself during tests, outside Gradle's repositories, so it is pointed at the same mirror |
| CI caches | `.github/workflows/build-test.yml` | Gradle, Kotlin/Native and Robolectric files are kept between runs |
| Cloud session cache | `scripts/warm-gradle-cache.sh` | Run once by the environment's setup script; new sessions start from the saved result |

The mirror is `https://maven-central.storage-download.googleapis.com/maven2`. It serves the same files
under the same paths and needs no account. Robolectric accepts one repository only, so it has no
fallback: if the mirror lacks a runtime jar after a Robolectric upgrade, remove the two
`robolectric.dependency.repo.*` lines from `build.gradle.kts` to go back to Maven Central.

## Cloud environment setup script

Put this in the environment's **Setup script**:

```bash
if [ -f ProExpense/scripts/warm-gradle-cache.sh ]; then
  bash ProExpense/scripts/warm-gradle-cache.sh || true
fi
```

Keep the task list in the repository script, not in the environment. A setup script that names a
module missing from the checked-out branch fails before it downloads anything, and `|| true` hides it.

## Why not a Claude artifact

Storing the jars in a private Claude artifact was considered and rejected:

- Artifacts store page assets (images, fonts, text, video and similar), not `.jar` files.
- Only a Claude session can read a private artifact. Gradle, CI and the setup script cannot.
- A session reads a file back in parts of at most 4 MiB, one tool call each, while the full cache is
  hundreds of megabytes.

## If a 429 still appears

1. Read which host refused. Only Maven Central is covered by the mirror.
2. Run the same command again: finished downloads are kept.
3. Check that the mirror is still listed before `mavenCentral()` in `settings.gradle.kts`.
