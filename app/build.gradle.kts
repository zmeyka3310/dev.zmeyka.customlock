plugins {
    id("com.android.application")
}

android {
    namespace = "dev.zmeyka.customlock"
    compileSdk = 35

    defaultConfig {
        applicationId = "dev.zmeyka.customlock"
        minSdk = 31
        targetSdk = 34
        versionCode = 2
        versionName = "0.2"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

dependencies {
    compileOnly("de.robv.android.xposed:api:82")
}
