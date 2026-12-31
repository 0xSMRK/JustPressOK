import java.io.File

plugins {
    id("com.android.application")
}

android {
    namespace = "justpressok.tv"
    compileSdk = 36

    defaultConfig {
        // Permanent. Changing it would force every user to reinstall and set up again.
        applicationId = "justpressok.tv"
        minSdk = 25 // Fire OS 6
        targetSdk = 36
        versionCode = 3
        versionName = "0.1.2"
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // The key stays outside the repository. Without it, the release build is unsigned.
    val signingDir = System.getenv("JUSTPRESSOK_SIGNING")?.let(::File)
    if (signingDir != null) {
        signingConfigs.create("release") {
            val secret = signingDir.resolve("password.txt").readText().trim()
            storeFile = signingDir.resolve("justpressok.p12")
            storePassword = secret
            keyAlias = "justpressok"
            keyPassword = secret
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"))
        }
    }
}

dependencies {
    val media3 = "1.11.2"
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-exoplayer-hls:$media3")
    implementation("androidx.media3:media3-ui:$media3")

    testImplementation("junit:junit:4.13.2")
    // android.jar only ships stubs of org.json for unit tests.
    testImplementation("org.json:json:20240303")
}
