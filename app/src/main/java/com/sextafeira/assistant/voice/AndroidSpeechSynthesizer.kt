package com.sextafeira.assistant.voice

import android.content.Context
import android.os.Bundle
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap

/**
 * Motor local — o único que da pra garantir que roda 100% offline após a
 * inicialização. A ressalva real: se o aparelho ainda não tem o pacote de
 * voz em PT-BR baixado, o Android pode precisar de internet na primeira
 * vez para buscá-lo (isso é controlado pelas Configurações do sistema,
 * não por este app). vozDisponivel reporta se uma voz PT-BR foi
 * encontrada, para a tela de seleção avisar quando não encontrar.
 */
class AndroidSpeechSynthesizer(context: Context) : SpeechSynthesizer {

    override val requerInternet = false

    var pronto = false
        private set

    var vozDisponivel = false
        private set

    private lateinit var tts: TextToSpeech

    /** Falas em andamento que alguém está esperando terminar. */
    private val aguardando = ConcurrentHashMap<String, CompletableDeferred<Unit>>()

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            pronto = status == TextToSpeech.SUCCESS
            if (pronto) {
                tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                    override fun onStart(utteranceId: String?) {}
                    override fun onDone(utteranceId: String?) {
                        utteranceId?.let { aguardando.remove(it)?.complete(Unit) }
                    }
                    @Deprecated("Deprecated in Java")
                    override fun onError(utteranceId: String?) {
                        utteranceId?.let { aguardando.remove(it)?.complete(Unit) }
                    }
                    override fun onStop(utteranceId: String?, interrupted: Boolean) {
                        utteranceId?.let { aguardando.remove(it)?.complete(Unit) }
                    }
                })
                val resultado = tts.setLanguage(Locale.forLanguageTag("pt-BR"))
                vozDisponivel = resultado == TextToSpeech.LANG_AVAILABLE ||
                    resultado == TextToSpeech.LANG_COUNTRY_AVAILABLE ||
                    resultado == TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
            }
        }
    }

    override fun falar(texto: String, pitch: Float, velocidade: Float, volume: Float) {
        falarComId(texto, pitch, velocidade, volume, UUID.randomUUID().toString())
    }

    private fun falarComId(texto: String, pitch: Float, velocidade: Float, volume: Float, id: String) {
        if (!pronto) return
        tts.setPitch(pitch)
        tts.setSpeechRate(velocidade)
        val params = Bundle().apply {
            putFloat(TextToSpeech.Engine.KEY_PARAM_VOLUME, volume.coerceIn(0f, 1f))
        }
        tts.speak(texto, TextToSpeech.QUEUE_FLUSH, params, id)
    }

    override suspend fun falarEEsperar(texto: String, pitch: Float, velocidade: Float, volume: Float) {
        if (!pronto) return
        val id = UUID.randomUUID().toString()
        val fim = CompletableDeferred<Unit>()
        aguardando[id] = fim
        falarComId(texto, pitch, velocidade, volume, id)
        // Teto de 20 s: se o motor nunca avisar que terminou, não trava o fluxo.
        withTimeoutOrNull(20_000L) { fim.await() }
        aguardando.remove(id)
    }

    override fun parar() {
        tts.stop()
    }

    override fun desligar() {
        tts.stop()
        tts.shutdown()
    }
}
