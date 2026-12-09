plugins {
    id("com.android.application")
}

android {
    namespace = "com.example.edgecutout"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.edgecutout"
        minSdk = 29
        targetSdk = 35
        versionCode = 2
        versionName = "1.1.0"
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
    compileOnly("io.github.libxposed:api:102.0.0")
}
