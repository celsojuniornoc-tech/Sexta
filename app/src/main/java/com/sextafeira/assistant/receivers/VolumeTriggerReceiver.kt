package com.sextafeira.assistant.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager

/**
 * Segunda forma de ativação (Módulo 1): 4 toques seguidos em "aumentar
 * volume", detectados via o broadcast de mudança de volume do sistema.
 * Precisa ficar registrado dinamicamente (o Android não permite mais
 * registrar isso parado no Manifest) e só funciona enquanto o processo do
 * serviço estiver vivo — por isso a orientação de bateria do Módulo 1
 * continua essencial aqui.
 *
 * Importante: isto usa a ação não documentada oficialmente
 * "android.media.VOLUME_CHANGED_ACTION". Funciona na prática em grande
 * parte dos aparelhos, mas não é uma API pública garantida — validar no
 * Poco F3 real antes de confiar nela.
 */
class VolumeTriggerReceiver(
    private val context: Context,
    private val janelaMs: Long = 2000L,
    private val toquesNecessarios: Int = 4,
    private val onPadraoDetectado: () -> Unit
) : BroadcastReceiver() {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private var ultimoVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
    private var volumeOriginal = ultimoVolume
    private var contagem = 0
    private var primeiroToqueEm = 0L

    fun registrar() {
        contagem = 0
        ultimoVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        volumeOriginal = ultimoVolume
        context.registerReceiver(this, IntentFilter("android.media.VOLUME_CHANGED_ACTION"))
    }

    fun cancelarRegistro() {
        try {
            context.unregisterReceiver(this)
        } catch (e: IllegalArgumentException) {
            // já estava desregistrado — sem problema
        }
    }

    override fun onReceive(ctx: Context?, intent: Intent?) {
        val volumeAtual = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val subiu = volumeAtual > ultimoVolume
        ultimoVolume = volumeAtual

        if (!subiu) {
            contagem = 0
            return
        }

        val agora = System.currentTimeMillis()
        if (contagem == 0 || agora - primeiroToqueEm > janelaMs) {
            primeiroToqueEm = agora
            contagem = 1
        } else {
            contagem++
        }

        if (contagem >= toquesNecessarios) {
            contagem = 0
            // Devolve o volume ao que era antes da sequência, para não
            // alterar o volume real do aparelho por causa do gatilho.
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, volumeOriginal, 0)
            onPadraoDetectado()
        }
    }
}
