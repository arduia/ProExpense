pluginManagement {
    repositories {
        google()
        // Maven Central rate-limits shared IPs (HTTP 429); see docs/dependency_downloads.md.
        maven("https://maven-central.storage-download.googleapis.com/maven2") { name = "MavenCentralMirror" }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven-central.storage-download.googleapis.com/maven2") { name = "MavenCentralMirror" }
        mavenCentral()
        // Only the Tesseract OCR binding comes from JitPack (TD-PRD-1 D18); no other group may resolve there.
        exclusiveContent {
            forRepository { maven("https://jitpack.io") }
            filter { includeGroup("cz.adaptech.tesseract4android") }
        }
    }
}

rootProject.name = "ProExpense"

// Android shell
include(":app")

// KMP platform utilities
include(":shared")

// Core layers
include(":core:domain")
include(":core:data")
include(":core:storage")

// MVP feature modules (PRD Phase 1)
include(":feature:logging")
include(":feature:currency")
include(":feature:history")
include(":feature:sharedcost")
include(":feature:auth")
include(":feature:importexport")
include(":feature:sync")
include(":feature:loan")
include(":feature:plan")
include(":feature:reports")
include(":feature:categories")
include(":feature:onboarding")
include(":feature:notifications")

// Architecture-rule tests (Konsist) — see AGENTS.md dependency table
include(":konsist-test")
