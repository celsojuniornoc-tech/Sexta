package com.sextafeira.assistant.voice

import android.content.Context

/**
 * Só 3 valores pequenos — SharedPreferences já resolve sem precisar de
 * mais dependências. velocidade/volume são multiplicadores aplicados POR
 * CIMA do que o perfil já define, então dá pra ajustar fino sem perder a
 * "personalidade" do perfil escolhido.
 */
class VoicePreferences(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("voz_sexta_feira", Context.MODE_PRIVATE)

    var perfilId: String
        get() = prefs.getString(CHAVE_PERFIL, VoiceProfiles.ELEGANTE.id)
            ?: VoiceProfiles.ELEGANTE.id
        set(value) = prefs.edit().putString(CHAVE_PERFIL, value).apply()

    /** Multiplicador 0.5x–2.0x sobre a velocidade base do perfil. */
    var velocidade: Float
        get() = prefs.getFloat(CHAVE_VELOCIDADE, 1.0f)
        set(value) = prefs.edit().putFloat(CHAVE_VELOCIDADE, value).apply()

    /** 0.0–1.0, aplicado diretamente como volume do TTS. */
    var volume: Float
        get() = prefs.getFloat(CHAVE_VOLUME, 1.0f)
        set(value) = prefs.edit().putFloat(CHAVE_VOLUME, value).apply()

    fun perfilAtual(): VoiceProfile = VoiceProfiles.porId(perfilId)

    companion object {
        private const val CHAVE_PERFIL = "perfil_id"
        private const val CHAVE_VELOCIDADE = "velocidade"
        private const val CHAVE_VOLUME = "volume"
    }
}
