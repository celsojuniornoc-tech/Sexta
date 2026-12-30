plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.sextafeira.assistant"
    compileSdk = 33

    defaultConfig {
        applicationId = "com.sextafeira.assistant"
        // minSdk 29 (Android 10) já cobre foregroundServiceType; o
        // aparelho-alvo (Poco F3) está em 33, então não há necessidade
        // de suportar versões mais antigas para este projeto pessoal.
        minSdk = 29
        targetSdk = 33
        versionCode = 7
        versionName = "0.7.0" // Módulo 7 — revisão geral

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    // Assinatura de release: NUNCA com senha/keystore no código. Se
    // existir um keystore.properties local (fora do Git — ver
    // .gitignore), ele é lido daqui; sem o arquivo, o release simplesmente
    // sai sem assinatura de verdade (debug), em vez de falhar. Ver
    // ASSINATURA.md para o passo a passo de gerar sua própria chave.
    val arquivoKeystore = rootProject.file("keystore.properties")
    val propsKeystore = java.util.Properties().apply {
        if (arquivoKeystore.exists()) load(arquivoKeystore.inputStream())
    }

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

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    // registerForActivityResult/ActivityResultContracts (MainActivity,
    // MinhaAgendaActivity) provavelmente já viriam transitivamente pelo
    // appcompat, mas prefiro declarar explícito a confiar numa resolução
    // transitiva que não tive como verificar daqui.
    implementation("androidx.activity:activity-ktx:1.8.2")
    implementation("com.google.android.material:material:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")

    // Reconhecimento de comando offline em PT-BR.
    // NÃO validei este artefato/versão contra o Maven Central daqui —
    // confirme o nome e a versão atual antes de compilar.
    implementation("com.alphacephei:vosk-android:0.3.47")
    implementation("net.java.dev.jna:jna:5.13.0@aar")

    // Motor de wake word local (openWakeWord rodando via ONNX Runtime).
    // O modelo .onnx treinado para "Sexta-feira" ainda não existe —
    // precisa ser gerado fora deste projeto (ver README).
    implementation("com.microsoft.onnxruntime:onnxruntime-android:1.17.0")

    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
}
