pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Necessário para algumas libs de reconhecimento de voz que não
        // publicam no Maven Central — confirme se ainda é preciso quando
        // for compilar de verdade.
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "SextaFeira"
include(":app")
