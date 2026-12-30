package com.sextafeira.assistant.wakeword

/**
 * Abstração do motor de palavra-chave. A ideia é poder trocar a
 * implementação (openWakeWord, Porcupine, Vosk com gramática restrita...)
 * sem mexer no serviço. Só uma implementação de escuta deve estar ativa
 * por vez — o serviço garante isso parando este motor antes de ligar o
 * CommandRecognizer, e vice-versa, já que os dois disputam o microfone.
 */
interface WakeWordEngine {
    fun start(onWakeWordDetected: () -> Unit)
    fun stop()
    fun isActive(): Boolean
}
