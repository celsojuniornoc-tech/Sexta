package com.sextafeira.assistant.recognition

/**
 * Diferente do WakeWordEngine (uma frase fixa), aqui é reconhecimento de
 * vocabulário aberto — por isso fica numa interface separada, como o
 * Módulo 2 pediu, e só é ligado durante a janela de "aguardando comando",
 * nunca o tempo todo.
 */
interface CommandRecognizer {
    fun start(
        onResult: (text: String) -> Unit,
        onPartial: (text: String) -> Unit = {},
        onError: (message: String) -> Unit = {}
    )
    fun stop()

    /** Carrega o que for pesado (modelo) antes da primeira escuta, para a
     *  primeira janela de comando não demorar. Opcional. */
    fun preparar() {}
}
