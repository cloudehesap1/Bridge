import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val filamentVersion: String = providers.gradleProperty("filamentVersion").get()

android {
    namespace = "com.bridgechallenge.app"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.bridgechallenge.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0-stage1"

        // Ilk hedef POCO X6 Pro (arm64). Filament AAR cok buyuk; yalnizca arm64 paketliyoruz.
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
        externalNativeBuild {
            cmake {
                cppFlags += "-std=c++17"
            }
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
            version = "3.22.1"
        }
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    // Filament .filamat dosyalari sikistirilmamali (dogrudan okunuyor)
    androidResources {
        noCompress += listOf("filamat", "ktx")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.activity:activity-compose:1.10.1")

    val composeBom = platform("androidx.compose:compose-bom:2025.09.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")

    implementation("com.google.android.filament:filament-android:$filamentVersion")

    testImplementation("junit:junit:4.13.2")
}
