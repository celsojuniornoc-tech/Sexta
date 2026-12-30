package com.sextafeira.assistant.voice

/**
 * Um "perfil" é uma direção de interpretação em cima da MESMA voz do
 * sistema — pitch e velocidade de base diferentes, pensados para lerem
 * como mais contida/grave (Elegante), mais suave/pausada (Aveludada) ou
 * mais ágil/direta (Executiva). O quanto isso realmente soa "aveludado"
 * depende de qual voz PT-BR está instalada no aparelho, que eu não
 * controlo daqui — por isso a tela de prévia existe: para confirmar de
 * ouvido, não só no papel.
 */
data class VoiceProfile(
    val id: String,
    val nome: String,
    val fraseDeExemplo: String,
    val pitchBase: Float,
    val velocidadeBase: Float
)

object VoiceProfiles {
    val ELEGANTE = VoiceProfile(
        id = "elegante",
        nome = "Elegante",
        fraseDeExemplo = "Sim, chefe. Estou à sua disposição.",
        pitchBase = 0.9f,
        velocidadeBase = 0.95f
    )

    val AVELUDADA = VoiceProfile(
        id = "aveludada",
        nome = "Aveludada",
        fraseDeExemplo = "Sim, chefe... diga o que precisa. Estou ouvindo.",
        pitchBase = 0.85f,
        velocidadeBase = 0.9f
    )

    val EXECUTIVA = VoiceProfile(
        id = "executiva",
        nome = "Executiva",
        fraseDeExemplo = "Sim, chefe. Comando recebido. Executando.",
        pitchBase = 1.0f,
        velocidadeBase = 1.05f
    )

    val todos = listOf(ELEGANTE, AVELUDADA, EXECUTIVA)

    fun porId(id: String): VoiceProfile = todos.firstOrNull { it.id == id } ?: ELEGANTE
}
