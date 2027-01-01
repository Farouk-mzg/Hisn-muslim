import java.util.Base64

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Fonts and the logo are vendored as base64 text under tools/vendored-assets
// (see the README there). Decode them into a generated resource directory so
// the build sees the exact same binary files as the old ZIP did.
val vendoredAssetsDir = rootProject.layout.projectDirectory.dir("tools/vendored-assets")
val vendoredResDir = layout.buildDirectory.dir("generated/vendored-res")

val decodeVendoredAssets by tasks.registering {
    inputs.dir(vendoredAssetsDir)
    outputs.dir(vendoredResDir)
    doLast {
        val srcRoot = vendoredAssetsDir.asFile
        val outRoot = vendoredResDir.get().asFile
        srcRoot.walkTopDown()
            .filter { it.isFile && it.name.endsWith(".b64") }
            .forEach { encoded ->
                val relative = encoded.relativeTo(srcRoot).path.removeSuffix(".b64")
                val target = File(outRoot, relative)
                target.parentFile.mkdirs()
                val bytes = Base64.getMimeDecoder().decode(encoded.readText())
                target.writeBytes(bytes)
            }
    }
}

tasks.named("preBuild") {
    dependsOn(decodeVendoredAssets)
}

android {
    namespace = "com.hisndhikr.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.hisndhikr.app"
        minSdk = 26
        targetSdk = 35
        versionCode = 8
        versionName = "3.0.0"

        vectorDrawables {
            useSupportLibrary = true
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    sourceSets {
        getByName("main") {
            res.srcDirs("src/main/res", vendoredResDir)
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.savedstate.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)

    implementation(libs.androidx.datastore.preferences)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.serialization.json)

    debugImplementation(libs.androidx.compose.ui.tooling)
    testImplementation(libs.junit)
}
