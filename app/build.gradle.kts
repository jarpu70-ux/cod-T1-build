plugins {
    id("com.android.application")
}

android {
    namespace = "mx.jorge.codt1"
    compileSdk = 35

    defaultConfig {
        applicationId = "mx.jorge.codt1"
        minSdk = 29
        targetSdk = 35
        versionCode = 35
        versionName = "0.1.34"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    implementation("com.google.zxing:core:3.5.4")
}
