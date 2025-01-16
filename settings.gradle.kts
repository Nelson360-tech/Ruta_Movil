pluginManagement {
    repositories {
        gradlePluginPortal()  // Repositorio para plugins de Gradle
        google()  // Repositorio de Google
        mavenCentral()  // Repositorio de Maven Central
    }
}

dependencyResolutionManagement {
    repositories {
        google()  // Repositorio de Google para dependencias de Android
        mavenCentral()  // Repositorio de Maven Central
    }
}

rootProject.name = "Ruta_Movil"

// Incluye el módulo principal de la aplicación
include(":app")