package com.sextafeira.assistant.media

import android.content.ComponentName
import android.content.Context
import android.media.AudioManager
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import androidx.core.app.NotificationManagerCompat

/**
 * getActiveSessions() só funciona se o usuário tiver concedido "Acesso a
 * notificações" para o MediaNotificationListenerService. Sem isso, a
 * chamada lança SecurityException — por isso o acesso é sempre checado
 * antes, em vez de deixar a exceção estourar. Não existe como contornar
 * essa exigência (nem eu deveria tentar): é o mecanismo do próprio
 * Android para proteger o acesso à sessão de mídia de outros apps.
 *
 * Volume não passa pela sessão de mídia — usa AudioManager diretamente
 * no stream de mídia (STREAM_MUSIC), que é uma operação sem permissão
 * especial nenhuma e funciona independente de qual app está tocando algo.
 */
class MediaControlManager(private val context: Context) {

    private val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val sessionManager =
        context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager

    fun temAcessoANotificacoes(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(context)
            .contains(context.packageName)

    private fun sessaoAtiva(): MediaController? {
        if (!temAcessoANotificacoes()) return null
        return try {
            val componente = ComponentName(context, MediaNotificationListenerService::class.java)
            sessionManager.getActiveSessions(componente).firstOrNull()
        } catch (e: SecurityException) {
            null
        }
    }

    fun proximaFaixa(): Boolean {
        val sessao = sessaoAtiva() ?: return false
        sessao.transportControls.skipToNext()
        return true
    }

    fun faixaAnterior(): Boolean {
        val sessao = sessaoAtiva() ?: return false
        sessao.transportControls.skipToPrevious()
        return true
    }

    fun pausar(): Boolean {
        val sessao = sessaoAtiva() ?: return false
        sessao.transportControls.pause()
        return true
    }

    fun retomar(): Boolean {
        val sessao = sessaoAtiva() ?: return false
        sessao.transportControls.play()
        return true
    }

    fun aumentarVolume() {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_RAISE,
            AudioManager.FLAG_SHOW_UI
        )
    }

    fun diminuirVolume() {
        audioManager.adjustStreamVolume(
            AudioManager.STREAM_MUSIC,
            AudioManager.ADJUST_LOWER,
            AudioManager.FLAG_SHOW_UI
        )
    }
}
