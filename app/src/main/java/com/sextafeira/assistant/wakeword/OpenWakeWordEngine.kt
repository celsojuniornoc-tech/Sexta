package com.sextafeira.assistant.wakeword

import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.isActive as coroutineIsActive

/**
 * ESQUELETO — ainda não é um motor de wake word funcional.
 *
 * O que falta para isto rodar de verdade:
 *   1. Um modelo "sexta-feira.onnx" treinado com o pipeline do
 *      openWakeWord (não existe pronto — precisa ser treinado com
 *      amostras de áudio da frase, normalmente geradas por TTS +
 *      augmentação, fora deste projeto).
 *   2. Colocar esse .onnx em app/src/main/assets/.
 *   3. Confirmar a API exata do onnxruntime-android (classe OrtSession,
 *      formato de entrada/saída) contra a versão realmente usada — não
 *      tive como validar isso sem rodar o código.
 *
 * O que ESTE arquivo já resolve: a captura de áudio em 16kHz mono
 * (formato que praticamente todo motor de wake word espera), o loop de
 * leitura em background, o cooldown para não disparar duas vezes
 * seguidas, e o contrato (start/stop/isActive) que o resto do app usa —
 * trocar por outro motor no futuro não deveria exigir mudar o
 * SextaFeiraService.
 */
class OpenWakeWordEngine(
    private val confidenceThreshold: Float = 0.5f,
    private val cooldownMillis: Long = 2000L
) : WakeWordEngine {

    private val sampleRate = 16_000
    private var audioRecord: AudioRecord? = null
    private var job: Job? = null
    private var active = false
    private var lastTriggerAt = 0L

    override fun start(onWakeWordDetected: () -> Unit) {
        if (active) return
        active = true

        val minBufferSize = AudioRecord.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        )

        audioRecord = AudioRecord(
            MediaRecorder.AudioSource.VOICE_RECOGNITION,
            sampleRate,
            AudioFormat.CHANNEL_IN_MONO,
            AudioFormat.ENCODING_PCM_16BIT,
            minBufferSize * 2
        )
        audioRecord?.startRecording()

        job = CoroutineScope(Dispatchers.Default).launch {
            val buffer = ShortArray(minBufferSize)
            while (coroutineIsActive && active) {
                val read = audioRecord?.read(buffer, 0, buffer.size) ?: 0
                if (read > 0) {
                    val score = runInference(buffer, read)
                    val now = System.currentTimeMillis()
                    if (score >= confidenceThreshold && now - lastTriggerAt > cooldownMillis) {
                        lastTriggerAt = now
                        onWakeWordDetected()
                    }
                }
            }
        }
    }

    override fun stop() {
        active = false
        job?.cancel()
        job = null
        audioRecord?.stop()
        audioRecord?.release()
        audioRecord = null
    }

    override fun isActive(): Boolean = active

    /**
     * TODO real: carregar o modelo .onnx uma vez (OrtEnvironment/OrtSession)
     * e rodar a inferência de verdade aqui. Por ora retorna 0f sempre, para
     * deixar claro que isto NÃO está detectando nada ainda — é só o encaixe
     * onde a inferência real entra.
     */
    private fun runInference(buffer: ShortArray, length: Int): Float {
        return 0f
    }
}
