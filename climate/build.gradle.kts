plugins {
    id("com.android.application")
}

android {
    // Java package of the AOSP sources (keeps their R references unchanged).
    namespace = "com.android.car.hvac"
    compileSdk {
        version = release(36) { minorApiLevel = 1 }
    }

    signingConfigs {
        // The PUBLIC Android Open Source Project platform test key. This head unit's
        // ROM (AutoCan, HLauncher, FirstMate, AutoSetting) is signed with exactly this
        // key, so an app signed with it may run as the system user like AutoCan does,
        // which is what lets Climate write to the CAN box. Not a secret: it ships in
        // the AOSP source tree (build/target/product/security/platform.*).
        create("aospPlatform") {
            storeFile = file("aosp-platform-testkey.p12")
            storePassword = "android"
            keyAlias = "platform"
            keyPassword = "android"
        }
    }

    defaultConfig {
        applicationId = "com.openlauncher.climate"
        minSdk = 21
        targetSdk = 36
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("aospPlatform")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("aospPlatform")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation(project(":climate-core"))
    implementation("androidx.annotation:annotation:1.9.1")

    // JVM tests on the real Android framework (pinned to the head unit's API 28)
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.18.1")
    testImplementation("androidx.test:core:1.7.0")
}
