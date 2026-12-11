plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.congdu28.quanlytaichinh"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.congdu28.quanlytaichinh"
        minSdk = 26
        targetSdk = 35
        versionCode = 16
        versionName = "2.5"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            ndk {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            }
        }
    }

    val releaseStore = providers.environmentVariable("APK_KEYSTORE_PATH").orNull
    if (releaseStore != null) {
        val releaseKey = signingConfigs.create("release") {
            storeFile = file(releaseStore)
            storePassword = providers.environmentVariable("APK_STORE_PASSWORD").get()
            keyAlias = providers.environmentVariable("APK_KEY_ALIAS").get()
            keyPassword = providers.environmentVariable("APK_KEY_PASSWORD").get()
        }
        buildTypes.getByName("release").signingConfig = releaseKey
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += setOf(
                "META-INF/AL2.0",
                "META-INF/LGPL2.1",
                "META-INF/*.version",
                "DebugProbesKt.bin"
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
    sourceSets.getByName("androidTest").assets.srcDir("$projectDir/schemas")
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin { jvmToolchain(17) }
ksp { arg("room.schemaLocation", "$projectDir/schemas") }

val updateVersion = android.defaultConfig.versionName!!
val updateCode = android.defaultConfig.versionCode!!
val updateManifest = layout.buildDirectory.file("outputs/updates/update.json")
tasks.register("writeUpdateManifest") {
    inputs.property("versionName", updateVersion)
    inputs.property("versionCode", updateCode)
    outputs.file(updateManifest)
    doLast {
        require(Regex("[0-9]+(?:\\.[0-9]+){1,2}").matches(updateVersion)) { "Invalid Android release versionName" }
        updateManifest.get().asFile.apply {
            parentFile.mkdirs()
            writeText("{\"versionName\":\"$updateVersion\",\"versionCode\":$updateCode}\n")
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.02.00"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.fragment:fragment-ktx:1.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.8.7")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation("androidx.work:work-runtime-ktx:2.10.1")
    implementation("com.google.mlkit:barcode-scanning:17.3.0")
    implementation("com.google.mlkit:text-recognition:16.0.1")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")
    implementation("androidx.room:room-runtime:2.7.1")
    implementation("androidx.room:room-ktx:2.7.1")
    ksp("androidx.room:room-compiler:2.7.1")
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20240303")
    androidTestImplementation(platform("androidx.compose:compose-bom:2025.02.00"))
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.room:room-testing:2.7.1")
    androidTestImplementation("com.google.zxing:core:3.5.3")
}
