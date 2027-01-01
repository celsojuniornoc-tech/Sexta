import java.net.URI
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

// Precisa ficar depois do bloco plugins { } (o Gradle exige que ele venha
// primeiro). Usar Properties com import evita o erro "Unresolved reference:
// util", porque dentro do script "java" é uma extensão do Gradle.
val arquivoKeystore = rootProject.file("keystore.properties")
val propsKeystore = Properties()

if (arquivoKeystore.exists()) {
    arquivoKeystore.inputStream().use { input ->
        propsKeystore.load(input)
    }
}

android {
    namespace = "com.sextafeira.assistant"
    // 34 é exigido por core-ktx 1.12.0 e activity-ktx 1.8.2.
    compileSdk = 34

    defaultConfig {
        applicationId = "com.sextafeira.assistant"
        // minSdk 29 (Android 10) já cobre foregroundServiceType.
        minSdk = 29
        targetSdk = 33
        versionCode = 8
        versionName = "0.7.1"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Assinatura de release: NUNCA com senha/keystore no código. Ver
    // ASSINATURA.md.
    signingConfigs {
        if (arquivoKeystore.exists()) {
            create("release") {
                storeFile = file(propsKeystore.getProperty("storeFile"))
                storePassword = propsKeystore.getProperty("storePassword")
                keyAlias = propsKeystore.getProperty("keyAlias")
                keyPassword = propsKeystore.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (arquivoKeystore.exists()) {
                signingConfig = signingConfigs.getByName("release")
            }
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

// Modelo de voz PT-BR do Vosk (~32 MB, licença Apache 2.0). Não fica no Git:
// é baixado antes do build e empacotado nos assets do APK.
val baixarModeloVosk by tasks.registering {
    val destino = file("src/main/assets/vosk-model-pt-br")
    val zip = layout.buildDirectory.file("vosk-model.zip")
    onlyIf { !destino.resolve("final.mdl").exists() && !destino.resolve("am/final.mdl").exists() }
    doLast {
        val nome = "vosk-model-small-pt-0.3"
        val arquivo = zip.get().asFile
        arquivo.parentFile.mkdirs()
        URI("https://alphacephei.com/vosk/models/$nome.zip").toURL().openStream().use { entrada ->
            arquivo.outputStream().use { entrada.copyTo(it) }
        }
        copy {
            from(zipTree(arquivo))
            into(destino)
            // Remove a pasta de topo do zip.
            eachFile { relativePath = RelativePath(true, *relativePath.segments.drop(1).toTypedArray()) }
            includeEmptyDirs = false
        }
    }
}

tasks.named("preBuild") { dependsOn(baixarModeloVosk) }

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.activity:activity-ktx:1.8.2")
    implementation("com.google.android.material:material:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Palavra-chave e comandos offline em PT-BR.
    // @aar evita trazer uma segunda cópia do JNA (declarado logo abaixo).
    implementation("com.alphacephei:vosk-android:0.3.47@aar")
    implementation("net.java.dev.jna:jna:5.13.0@aar")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
}
