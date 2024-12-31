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
    implementation("org.jetbrains.kotlin:kotlin-stdlib-jdk8:2.0.0")

    // Dependencias básicas de AndroidX
    implementation("androidx.appcompat:appcompat:1.6.1")  // Para compatibilidad con versiones anteriores de Android
    implementation("androidx.core:core-ktx:1.9.0")      // Extensiones de Kotlin para Android

    // Dependencia de Material Components
    implementation("com.google.android.material:material:1.9.0")

    // Dependencias de Jetpack Compose
    implementation("androidx.compose.ui:ui:1.4.3")
    implementation("androidx.compose.material:material:1.4.3")
    implementation("androidx.compose.ui:ui-tooling-preview:1.4.3")
    implementation("androidx.navigation:navigation-compose:2.6.0")

    // Dependencia de Material3 para Compose
    implementation("androidx.compose.material3:material3:1.0.0") // Usa la versión correcta de material3 para Compose

    // Librerías de pruebas
    testImplementation("junit:junit:4.13.2")             // Para pruebas unitarias
    androidTestImplementation("androidx.test.ext:junit:1.1.5")  // Para pruebas de integración
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")  // Para pruebas de UI
}
