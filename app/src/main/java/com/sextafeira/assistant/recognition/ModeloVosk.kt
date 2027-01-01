package com.sextafeira.assistant.recognition

import android.content.Context
import org.vosk.Model
import java.io.File

/**
 * Carrega o modelo PT-BR uma única vez, compartilhado entre a palavra-chave
 * e os comandos. Na primeira execução, copia o modelo dos assets do APK para
 * o armazenamento interno (o Vosk só lê de arquivos comuns).
 */
object ModeloVosk {

    private const val PASTA = "vosk-model-pt-br"
    private var modelo: Model? = null

    @Synchronized
    fun obter(context: Context): Model {
        modelo?.let { return it }

        val destino = File(context.filesDir, PASTA)
        val pronto = File(destino, ".completo")
        if (!pronto.exists()) {
            check(context.assets.list(PASTA).orEmpty().isNotEmpty()) { "Modelo de voz ausente no APK" }
            destino.deleteRecursively()
            copiar(context, PASTA, destino)
            pronto.createNewFile()
        }
        return Model(destino.absolutePath).also { modelo = it }
    }

    private fun copiar(context: Context, origem: String, destino: File) {
        val filhos = context.assets.list(origem).orEmpty()
        if (filhos.isEmpty()) {
            context.assets.open(origem).use { entrada ->
                destino.outputStream().use { entrada.copyTo(it) }
            }
        } else {
            destino.mkdirs()
            filhos.forEach { copiar(context, "$origem/$it", File(destino, it)) }
        }
    }
}
