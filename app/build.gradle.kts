plugins {
    id("com.android.application")  // Solo el plugin de Android
}

android {
    namespace = "com.example.rutamovil"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.rutamovil"
        minSdk = 24
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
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
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.appcompat)  // AppCompat para compatibilidad con versiones anteriores
    implementation(libs.androidx.constraintlayout)
    implementation(libs.support.annotations)  // ConstraintLayout
    testImplementation(libs.junit)  // JUnit para pruebas
    androidTestImplementation(libs.androidx.junit.v121)  // JUnit para pruebas en Android
    androidTestImplementation(libs.androidx.espresso.core.v361)  // Espresso para pruebas UI
}
