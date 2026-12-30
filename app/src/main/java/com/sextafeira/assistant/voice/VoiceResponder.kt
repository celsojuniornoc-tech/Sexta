package com.sextafeira.assistant.voice

import android.content.Context

/**
 * Responsável por decidir O QUE e QUANDO falar: garante que "Sim, chefe."
 * não dispara mais de uma vez por ativação (Módulo 2) e varia as
 * respostas de falha. A partir do Módulo 3, cada fala usa o perfil de voz
 * (pitch/velocidade) e os multiplicadores de velocidade/volume salvos em
 * VoicePreferences — lidos a cada fala, então uma mudança feita na tela
 * de seleção vale imediatamente, mesmo com o serviço já rodando.
 *
 * A síntese em si (SpeechSynthesizer) é injetável e tem um valor padrão
 * (AndroidSpeechSynthesizer), então o SextaFeiraService do Módulo 2 não
 * precisa mudar para continuar funcionando.
 */
class VoiceResponder(
    context: Context,
    private val synthesizer: SpeechSynthesizer = AndroidSpeechSynthesizer(context)
) {

    private val preferencias = VoicePreferences(context)
    private var jaFaleiAtivacaoNestaRodada = false

    /** true quando o motor atual encontrou uma voz em PT-BR instalada.
     *  A tela de seleção usa isto para avisar quando falta o pacote de
     *  voz (o que normalmente precisa de internet para ser baixado). */
    val vozDisponivel: Boolean
        get() = (synthesizer as? AndroidSpeechSynthesizer)?.vozDisponivel ?: true

    private val frasesDeFalha = listOf(
        "Não entendi, pode repetir?",
        "Não consegui entender dessa vez.",
        "Pode falar de novo, por favor?"
    )

    fun speakActivation() {
        if (jaFaleiAtivacaoNestaRodada) return
        jaFaleiAtivacaoNestaRodada = true
        speak("Sim, chefe.")
    }

    fun speakFailure() {
        speak(frasesDeFalha.random())
    }

    fun speak(texto: String) {
        val perfil = preferencias.perfilAtual()
        synthesizer.falar(
            texto = texto,
            pitch = perfil.pitchBase,
            velocidade = perfil.velocidadeBase * preferencias.velocidade,
            volume = preferencias.volume
        )
    }

    /** Igual a speak(), mas só retorna quando a fala terminou. Usado antes
     *  de abrir o microfone para uma resposta do usuário (confirmação,
     *  ditado), para o reconhecedor não escutar a própria assistente. */
    suspend fun speakAndWait(texto: String) {
        val perfil = preferencias.perfilAtual()
        synthesizer.falarEEsperar(
            texto = texto,
            pitch = perfil.pitchBase,
            velocidade = perfil.velocidadeBase * preferencias.velocidade,
            volume = preferencias.volume
        )
    }

    /** Usado pela tela de seleção de voz para tocar a prévia de QUALQUER
     *  perfil (não necessariamente o salvo), com a velocidade/volume que
     *  estiverem nos sliders naquele momento — sem alterar o que está
     *  salvo em VoicePreferences. */
    fun previa(perfil: VoiceProfile, velocidade: Float, volume: Float) {
        synthesizer.falar(
            texto = perfil.fraseDeExemplo,
            pitch = perfil.pitchBase,
            velocidade = perfil.velocidadeBase * velocidade,
            volume = volume
        )
    }

    /** Chamar ao voltar para AGUARDANDO_PALAVRA_CHAVE, para a próxima
     *  ativação poder falar "Sim, chefe." de novo. */
    fun resetCicloDeAtivacao() {
        jaFaleiAtivacaoNestaRodada = false
    }

    fun shutdown() {
        synthesizer.parar()
        synthesizer.desligar()
    }
}
