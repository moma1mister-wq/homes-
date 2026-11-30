plugins {
    alias(libs.plugins.android.application)
}

android {
    namespace = "com.manara.studyorganizer"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.manara.studyorganizer"
        minSdk = 24
        targetSdk = 35
        versionCode = 1
        versionName = "1.0.0"
    }

    buildTypes {
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
