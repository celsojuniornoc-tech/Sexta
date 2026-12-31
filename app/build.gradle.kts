fix: corrigir leitura das propriedades do keystore no Gradle
Corrige os erros de compilação Kotlin DSL no app/build.gradle.kts, adicionando a importação de java.util.Properties e corrigindo a chamada do método load().
