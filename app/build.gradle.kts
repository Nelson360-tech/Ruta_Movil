@file:Suppress("DEPRECATION")

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("kotlin-parcelize") // Agregado para Parcelable si es necesario
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.0" // Usa la versión correcta para Kotlin y Compose
}

android {
    namespace = "com.example.rutamovil"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.example.rutamovil"
        minSdk = 21
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Habilitar Jetpack Compose
    buildFeatures {
        compose = true  // Habilita Jetpack Compose
    }

    composeOptions {
        kotlinCompilerExtensionVersion = "1.4.3"  // Versión estable de la extensión del compilador de Compose
        kotlinCompilerVersion = "1.5.3"  // Asegúrate de que la versión de Kotlin esté alineada con Compose
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }

    kotlinOptions {
        jvmTarget = "11"
    }
}

dependencies {
    // Kotlin Standard Library (para usar Kotlin)
    implementation(libs.kotlin.stdlib.jdk8)

    // Dependencias básicas de AndroidX
    implementation(libs.androidx.appcompat.v161)  // Para compatibilidad con versiones anteriores de Android
    implementation(libs.androidx.core.ktx.v190)      // Extensiones de Kotlin para Android

    // Dependencia de Material Components
    implementation(libs.material)

    // Dependencias de Jetpack Compose
    implementation(libs.ui)
    implementation(libs.androidx.material)
    implementation(libs.ui.tooling.preview)
    implementation(libs.androidx.navigation.compose)

    // Dependencia de Material3 para Compose
    implementation(libs.material3)
    implementation(libs.support.annotations) // Usa la versión correcta de material3 para Compose

    // Librerías de pruebas
    testImplementation(libs.junit)             // Para pruebas unitarias
    androidTestImplementation(libs.androidx.junit)  // Para pruebas de integración
    androidTestImplementation(libs.androidx.espresso.core)  // Para pruebas de UI
}
