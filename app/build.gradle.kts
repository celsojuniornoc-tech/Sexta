
import java.util.Properties
val arquivoKeystore = rootProject.file("keystore.properties")
val propsKeystore = Properties()

if (arquivoKeystore.exists()) {
    arquivoKeystore.inputStream().use { input ->
        propsKeystore.load(input)
    }
}

fix: corrigir carregamento das propriedades do keystore
