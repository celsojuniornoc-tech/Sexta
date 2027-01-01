package com.sextafeira.assistant.wakeword

import android.os.Handler
import android.os.Looper
import android.widget.Toast
import com.sextafeira.assistant.SextaFeiraApp
import com.sextafeira.assistant.recognition.ModeloVosk
import org.json.JSONObject
import org.vosk.Recognizer
import org.vosk.android.RecognitionListener
import org.vosk.android.SpeechService
import kotlin.concurrent.thread

/**
 * Detecta "Sexta-feira" usando o Vosk com vocabulário restrito. O nome da
 * classe foi mantido para não mexer no serviço; o openWakeWord não é usado
 * (o modelo .onnx dele nunca foi treinado).
 */
class OpenWakeWordEngine(
    private val cooldownMillis: Long = 2000L
) : WakeWordEngine {

    private val principal = Handler(Looper.getMainLooper())
    private var speechService: SpeechService? = null
    private var reconhecedor: Recognizer? = null
    @Volatile private var ativo = false
    @Volatile private var geracao = 0
    private var ultimoDisparo = 0L

    @Synchronized
    override fun start(onWakeWordDetected: () -> Unit) {
        if (ativo) return
        ativo = true
        val minha = ++geracao
        // Carregar o modelo é demorado: fora da thread principal.
        thread { abrir(minha, onWakeWordDetected) }
    }

    private fun abrir(minha: Int, aoDetectar: () -> Unit) {
        try {
            val modelo = ModeloVosk.obter(SextaFeiraApp.contexto)
            synchronized(this) {
                if (!ativo || minha != geracao) return
                val novo = Recognizer(modelo, 16000.0f, "[\"sexta feira\", \"[unk]\"]")
                reconhecedor = novo
                speechService = SpeechService(novo, 16000.0f)
                speechService?.startListening(object : RecognitionListener {
                    override fun onPartialResult(hypothesis: String?) {
                        avaliar(hypothesis, "partial")
                    }

                    override fun onResult(hypothesis: String?) {
                        avaliar(hypothesis, "text")
                    }

                    override fun onFinalResult(hypothesis: String?) {
                        avaliar(hypothesis, "text")
                    }

                    override fun onError(exception: Exception?) {
                        avisar("Erro no microfone: ${exception?.message}")
                    }

                    override fun onTimeout() {}

                    private fun avaliar(json: String?, campo: String) {
                        if (json == null || !ativo || minha != geracao) return
                        if (!JSONObject(json).optString(campo).contains("sexta feira")) return
                        val agora = System.currentTimeMillis()
                        if (agora - ultimoDisparo < cooldownMillis) return
                        ultimoDisparo = agora
                        aoDetectar()
                    }
                })
            }
        } catch (e: Exception) {
            synchronized(this) { if (minha == geracao) ativo = false }
            avisar("Não consegui ouvir: ${e.message}")
        }
    }

    private fun avisar(mensagem: String) {
        principal.post { Toast.makeText(SextaFeiraApp.contexto, mensagem, Toast.LENGTH_LONG).show() }
    }

    @Synchronized
    override fun stop() {
        ativo = false
        geracao++
        speechService?.stop()
        speechService?.shutdown()
        speechService = null
        reconhecedor?.close()
        reconhecedor = null
    }

    override fun isActive(): Boolean = ativo
}
