package com.sextafeira.assistant.voice

/**
 * Abstrai COMO o texto vira áudio. Hoje só existe AndroidSpeechSynthesizer
 * (TextToSpeech nativo, local). Uma voz neural por nuvem (ElevenLabs,
 * Azure, Google Cloud TTS...) entraria aqui como uma segunda
 * implementação — precisaria de internet e, na prática, de uma chave de
 * API paga, então não implementei uma agora: falta você decidir qual
 * provedor, e eu não teria como testar a qualidade de voz daqui mesmo se
 * implementasse.
 */
interface SpeechSynthesizer {
    val requerInternet: Boolean
    fun falar(texto: String, pitch: Float, velocidade: Float, volume: Float)

    /**
     * Fala e só retorna quando a fala terminou. Necessário (Módulo 6) para
     * abrir o microfone DEPOIS da pergunta — senão o reconhecedor escuta a
     * própria voz da assistente e a trata como resposta do usuário. A
     * implementação padrão não espera; AndroidSpeechSynthesizer espera.
     */
    suspend fun falarEEsperar(texto: String, pitch: Float, velocidade: Float, volume: Float) {
        falar(texto, pitch, velocidade, volume)
    }

    fun parar()
    fun desligar()
}
