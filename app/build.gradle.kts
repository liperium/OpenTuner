import com.android.build.api.variant.ResValue
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Local and gitignored; see README. Without it, the release APK is unsigned.
val keystoreFile = rootProject.file("keystore.properties")
val keystore = Properties().apply {
    if (keystoreFile.exists()) keystoreFile.inputStream().use { load(it) }
}

android {
    namespace = "app.opentuner"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    buildToolsVersion = "37.0.0" // Must match flake.nix.

    defaultConfig {
        applicationId = "io.github.liperium.opentuner" // Never change it: phones would see another app.
        minSdk = 31
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
    }

    signingConfigs {
        if (keystoreFile.exists()) {
            create("release") {
                storeFile = rootProject.file(keystore.getProperty("storeFile"))
                storePassword = keystore.getProperty("storePassword")
                keyAlias = keystore.getProperty("keyAlias")
                keyPassword = keystore.getProperty("storePassword")
            }
        }
    }

    buildFeatures { resValues = true }

    buildTypes {
        debug { applicationIdSuffix = ".debug" } // Installs next to the release.
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
            signingConfig = signingConfigs.findByName("release")
        }
    }

    testOptions {
        unitTests.isIncludeAndroidResources = true
        unitTests.all { it.maxParallelForks = (Runtime.getRuntime().availableProcessors() / 4).coerceAtLeast(1) }
    }

    // Lists the languages of res in the phone's settings (Android 13+). English is in resources.properties.
    androidResources { generateLocaleConfig = true }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

// Recordings of the debug app tell which code made them.
androidComponents {
    onVariants(selector().withBuildType("debug")) { variant ->
        val commit = providers.exec { commandLine("git", "describe", "--always", "--dirty") }.standardOutput.asText
        variant.resValues.put(variant.makeResValueKey("string", "commit"), commit.map { ResValue(it.trim()) })
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation(platform("androidx.compose:compose-bom:2026.12.00"))
    testImplementation("androidx.compose.ui:ui-test-junit4")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("com.googlecode.soundlibs:jlayer:1.0.1.4") // Decodes the MP3 test recordings. LGPL 2.1, not in the app.
}
