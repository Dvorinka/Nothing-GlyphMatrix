plugins {
    id("com.android.application")
}

android {
    namespace = "com.nothing.glyphmatrix.musicvisualizer"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.nothing.glyphmatrix.musicvisualizer"
        minSdk = 33
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
    buildFeatures {
        viewBinding = false
    }
}

dependencies {
    // Shared Glyph Matrix SDK in the Nothing-GlyphMatrix workspace
    implementation(files("${rootProject.projectDir.parentFile}/sdk/glyph-matrix-sdk-2.0.aar"))

    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
}
