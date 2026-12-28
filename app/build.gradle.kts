plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.edinei.ferrofix"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.edinei.ferrofix"
        minSdk = 26
        targetSdk = 34
        versionCode = 11
        versionName = "1.7"
    }

    buildTypes {
        release {
            // APK de release sem minificação, para simplificar o primeiro build.
            // Para publicar na Play Store, configure uma chave de assinatura própria.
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

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}
