package com.sextafeira.assistant.recognition

import android.content.Context
import org.json.JSONObject
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import java.io.File

/**
 * Reconhecimento de comandos em PT-BR com o Vosk. O modelo vem de
 * [ModeloVosk]; o parâmetro modelDir é mantido só por compatibilidade com o
 * SextaFeiraService.
 */
class VoskCommandRecognizer(
    private val context: Context,
    @Suppress("unused") private val modelDir: File
) : CommandRecognizer {

    private var speechService: SpeechService? = null
    private var reconhecedor: Recognizer? = null

    override fun preparar() {
        try {
            ModeloVosk.obter(context)
        } catch (e: Exception) {
            // Sem modelo, start() reporta o erro na hora de ouvir.
        }
    }

    @Synchronized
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

        stop()
        try {
            val novo = Recognizer(ModeloVosk.obter(context), 16000.0f)
            reconhecedor = novo
            speechService = SpeechService(novo, 16000.0f)
            speechService?.startListening(object : RecognitionListener {
                override fun onPartialResult(hypothesis: String?) {
                    extractText(hypothesis, "partial")?.let(aoParcial)
                }

                override fun onResult(hypothesis: String?) {
                    extractText(hypothesis, "text")?.let(aoResultado)
                }

                override fun onFinalResult(hypothesis: String?) {
                    extractText(hypothesis, "text")?.let(aoResultado)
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

    @Synchronized
    override fun stop() {
        speechService?.stop()
        speechService?.shutdown()
        speechService = null
        reconhecedor?.close()
        reconhecedor = null
    }

    private fun extractText(hypothesisJson: String?, campo: String): String? {
        if (hypothesisJson.isNullOrBlank()) return null
        return try {
            JSONObject(hypothesisJson).optString(campo).trim().ifBlank { null }
        } catch (e: Exception) {
            null
        }
    }
}
