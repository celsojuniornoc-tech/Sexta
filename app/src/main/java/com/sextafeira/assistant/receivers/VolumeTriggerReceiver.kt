package com.sextafeira.assistant.receivers

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager

/**
 * Segunda forma de ativação: 4 toques seguidos em "aumentar volume".
 *
 * O Android envia um aviso para cada canal de áudio. A contagem é separada
 * por canal (mídia e toque), para o aviso de um não zerar a do outro.
 * Usa a ação não documentada "android.media.VOLUME_CHANGED_ACTION": pode
 * não funcionar com a tela apagada em alguns aparelhos.
 */
class VolumeTriggerReceiver(
    private val context: Context,
    private val janelaMs: Long = 3000L,
    private val toquesNecessarios: Int = 4,
    private val onPadraoDetectado: () -> Unit
) : BroadcastReceiver() {

    private class Contagem {
        var toques = 0
        var inicio = 0L
        var volumeOriginal = 0
    }

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val contagens = mapOf(
        AudioManager.STREAM_MUSIC to Contagem(),
        AudioManager.STREAM_RING to Contagem()
    )

    fun registrar() {
        context.registerReceiver(this, IntentFilter("android.media.VOLUME_CHANGED_ACTION"))
    }

    fun cancelarRegistro() {
        try {
            context.unregisterReceiver(this)
        } catch (e: IllegalArgumentException) {
            // já estava desregistrado
        }
    }

    override fun onReceive(ctx: Context?, intent: Intent?) {
        if (intent == null) return
        val canal = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_TYPE", -1)
        val contagem = contagens[canal] ?: return
        val atual = intent.getIntExtra("android.media.EXTRA_VOLUME_STREAM_VALUE", -1)
        val anterior = intent.getIntExtra("android.media.EXTRA_PREV_VOLUME_STREAM_VALUE", -1)
        if (atual < 0 || anterior < 0) return

        if (atual < anterior) {
            contagem.toques = 0
            return
        }
        // Volume igual só conta quando já está no máximo.
        if (atual == anterior && atual < audioManager.getStreamMaxVolume(canal)) return

        val agora = System.currentTimeMillis()
        if (contagem.toques == 0 || agora - contagem.inicio > janelaMs) {
            contagem.inicio = agora
            contagem.volumeOriginal = anterior
            contagem.toques = 1
        } else {
            contagem.toques++
        }

        if (contagem.toques >= toquesNecessarios) {
            contagens.values.forEach { it.toques = 0 }
            try {
                audioManager.setStreamVolume(canal, contagem.volumeOriginal, 0)
            } catch (e: SecurityException) {
                // o Não Perturbe pode impedir; o gatilho vale mesmo assim
            }
            onPadraoDetectado()
        }
    }
}
