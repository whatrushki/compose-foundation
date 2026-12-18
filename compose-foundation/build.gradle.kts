plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    jvmToolchain(21)

    jvm()
    androidTarget {
        publishLibraryVariants("release")
    }
    iosX64()
    iosArm64()
    iosSimulatorArm64()
    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
    }

    sourceSets {
        commonMain.dependencies {
            api(project(":foundation-core"))
            api(project(":foundation-preferences"))
            api(project(":foundation-state"))
            api(project(":foundation-ui"))
            api(project(":foundation-network"))
            api(project(":foundation-updater"))
            api(project(":foundation-crash"))
            api(project(":foundation-navigation"))
            api(project(":foundation-scraper"))
            api(project(":foundation-healthcheck"))
            api(project(":foundation-delivery"))
            api(project(":foundation-auth"))
            api(project(":foundation-theming"))
        }
        androidMain.dependencies {
            api(project(":foundation-firebase"))
            api(project(":foundation-updater-rustore"))
        }
    }
}

android {
    namespace = "app.what.foundation"
    compileSdk = 36

    defaultConfig {
        minSdk = 26
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }
}
