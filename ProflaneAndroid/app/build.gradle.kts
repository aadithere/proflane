plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.proflane.app"
    compileSdk = 37

    // Override with -Pproflane.apiBase=https://your.host when the backend is hosted.
    val apiBase = (project.findProperty("proflane.apiBase") as String?)
        ?: "http://10.0.2.2:8787" // the emulator's route to the host machine

    defaultConfig {
        applicationId = "com.proflane.app"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "1.1.0"
        buildConfigField("String", "API_BASE", "\"$apiBase\"")
    }

    signingConfigs {
        // A local upload key so release APKs install on a device. Replace it with your
        // own key before you publish to Google Play.
        create("release") {
            storeFile = file("proflane-release.jks")
            storePassword = "proflane"
            keyAlias = "proflane"
            keyPassword = "proflane"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("release")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.activity:activity-compose:1.12.0")

    implementation(platform("androidx.compose:compose-bom:2026.03.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.navigation:navigation-compose:2.10.2")

    implementation("com.squareup.okhttp3:okhttp:4.12.0")

    debugImplementation("androidx.compose.ui:ui-tooling")
}
