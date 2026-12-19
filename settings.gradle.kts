pluginManagement {
    repositories {
        gradlePluginPortal()
        google()
        mavenCentral()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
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
include(":feature:debt")
include(":feature:eventbudget")
include(":feature:plan")
include(":feature:reports")
include(":feature:categories")
include(":feature:onboarding")
include(":feature:notifications")

// Architecture-rule tests (Konsist) — see AGENTS.md dependency table
include(":konsist-test")
