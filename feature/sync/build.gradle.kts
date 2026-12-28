import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.plugin.KotlinPlatformType
import java.util.Properties

plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.compiler)
}

// Compose runtime is only on the classpath for androidMain -- scope the compiler plugin so it
// doesn't try to instrument iosMain/commonMain (no Compose Multiplatform runtime for iOS here).
composeCompiler {
    targetKotlinPlatforms.set(setOf(KotlinPlatformType.androidJvm))
}

kotlin {
    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    iosArm64()
    iosSimulatorArm64()

    sourceSets {
        commonMain.dependencies {
            implementation(project(":core:domain"))
            implementation(project(":core:data"))
            implementation(project(":core:storage"))
            implementation(project(":shared"))
            implementation(libs.coroutines.core)
            implementation(project.dependencies.platform(libs.koin.bom))
            implementation(libs.koin.core)
            implementation(libs.ktor.client.core)
            implementation(libs.kotlinx.datetime)
            implementation(libs.kotlinx.serialization.json)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
        }
        androidMain.dependencies {
            implementation(project(":core:storage"))
            implementation(libs.ktor.client.okhttp)
            implementation(libs.androidx.credentials)
            implementation(libs.androidx.credentials.play.services.auth)
            implementation(libs.googleid)
            implementation(libs.play.services.auth)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.work.runtime.ktx)
            implementation(libs.androidx.activity.compose)
            implementation("io.insert-koin:koin-compose:4.1.1")
        }
        androidUnitTest.dependencies {
            implementation(kotlin("test"))
            implementation(libs.coroutines.test)
            // Whole syncs with the real database, as several phones run them.
            implementation(libs.sqldelight.sqlite.driver)
        }
    }
}

// Not a secret, but this public repository only holds a placeholder: without a real ID the app hides Google sign-in.
// Set GOOGLE_WEB_CLIENT_ID in local.properties or the environment (docs/google_sign_in.md).
val googleWebClientId: String? =
    (
        providers.environmentVariable("GOOGLE_WEB_CLIENT_ID").orNull?.takeIf(String::isNotBlank)
            ?: providers
                .fileContents(rootProject.layout.projectDirectory.file("local.properties"))
                .asText
                .orNull
                ?.let { text -> Properties().apply { load(text.reader()) }.getProperty("GOOGLE_WEB_CLIENT_ID") }
    )?.trim()?.takeIf(String::isNotEmpty)

if (googleWebClientId == null) {
    logger.lifecycle("Google sign-in is hidden in this build: GOOGLE_WEB_CLIENT_ID is not set (docs/google_sign_in.md).")
}

android {
    namespace = "com.arduia.expense.feature.sync"
    compileSdk =
        libs.versions.compileSdk
            .get()
            .toInt()

    defaultConfig {
        minSdk =
            libs.versions.minSdk
                .get()
                .toInt()
        resValue("string", "sync_google_oauth_client_id", googleWebClientId ?: "REPLACE_WITH_GOOGLE_CLOUD_OAUTH_WEB_CLIENT_ID")
    }

    buildFeatures {
        compose = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
