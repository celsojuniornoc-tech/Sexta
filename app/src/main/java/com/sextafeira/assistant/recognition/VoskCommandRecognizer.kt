package com.sextafeira.assistant.recognition

import android.content.Context
import org.json.JSONObject
import org.vosk.Model
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File

/**
 * Integração com o Vosk para reconhecimento de comandos em PT-BR.
 *
 * O modelo é carregado UMA vez e reaproveitado em todas as janelas de
 * escuta (antes era recarregado a cada janela — lento e pesado em memória;
 * achado na revisão do Módulo 7).
 *
 * Pontos para confirmar antes de compilar (não validei sem acesso ao
 * repositório do Vosk daqui):
 *   - nome/versão exatos do modelo PT-BR atual em
 *     alphacephei.com/vosk/models (na época em que escrevi isto, o modelo
 *     pequeno de português rondava os 30 MB — confirme o nome do arquivo
 *     atual antes de baixar);
 *   - assinatura exata de RecognitionListener/Model/Recognizer na versão
 *     do vosk-android que for realmente usada.
 */
class VoskCommandRecognizer(
    private val context: Context,
    private val modelDir: File // diretório onde o modelo PT-BR foi descompactado
) : CommandRecognizer {

    private var speechService: SpeechService? = null
    private var modelo: Model? = null

    @Synchronized
    private fun obterModelo(): Model =
        modelo ?: Model(modelDir.absolutePath).also { modelo = it }

    override fun preparar() {
        try {
            obterModelo()
        } catch (e: Exception) {
            // Sem modelo, start() reporta o erro na hora de ouvir.
        }
    }

    override fun start(
        onResult: (text: String) -> Unit,
        onPartial: (text: String) -> Unit,
        onError: (message: String) -> Unit
    ) {
        // Cópias com outros nomes: dentro do objeto abaixo, "onResult" e
        // "onError" também são nomes dos métodos do listener.
        val aoResultado = onResult
        val aoParcial = onPartial
        val aoErro = onError

        try {
            val recognizer = Recognizer(obterModelo(), 16000.0f)

            speechService = SpeechService(recognizer, 16000.0f)
            speechService?.startListening(object : RecognitionListener {
                override fun onPartialResult(hypothesis: String?) {
                    extractText(hypothesis)?.let(aoParcial)
                }

                override fun onResult(hypothesis: String?) {
                    extractText(hypothesis)?.let(aoResultado)
                }

                override fun onFinalResult(hypothesis: String?) {
                    extractText(hypothesis)?.let(aoResultado)
                }

                override fun onError(exception: Exception?) {
                    aoErro(exception?.message ?: "Erro desconhecido no reconhecimento")
                }

                override fun onTimeout() {
                    aoErro("timeout")
                }
            })
        } catch (e: Exception) {
            aoErro("Não consegui iniciar o reconhecimento: ${e.message}")
        }
    }

    override fun stop() {
        speechService?.stop()
        speechService?.shutdown()
        speechService = null
    }

    private fun extractText(hypothesisJson: String?): String? {
        if (hypothesisJson.isNullOrBlank()) return null
        return try {
            val text = JSONObject(hypothesisJson).optString("text").trim()
            text.ifBlank { null }
        } catch (e: Exception) {
            null
        }
    }
}
