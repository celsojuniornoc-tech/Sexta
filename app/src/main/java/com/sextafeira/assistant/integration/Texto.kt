package com.sextafeira.assistant.integration

import java.text.Normalizer
import java.util.Locale

/** Utilitários de texto compartilhados pelas integrações. */
object Texto {

    private val marcas = Regex("\\p{M}")

    /**
     * Minúsculas e sem acento. Para um texto já em forma composta (o caso
     * normal), não muda o tamanho — o que permite [Pedido] fatiar o texto
     * ORIGINAL (com acento) usando posições achadas no normalizado.
     */
    fun normalizar(texto: String): String =
        Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(marcas, "")
            .lowercase(Locale.forLanguageTag("pt-BR"))

    /** "minha rainha" → "sua rainha" (a assistente fala COM o usuário). */
    fun paraSegundaPessoa(apelido: String): String {
        val limpo = apelido.trim()
        return when {
            limpo.startsWith("minha ", ignoreCase = true) -> "sua " + limpo.substring(6)
            limpo.startsWith("meu ", ignoreCase = true) -> "seu " + limpo.substring(4)
            else -> limpo
        }
    }

    /**
     * Converte um endereço falado ("google ponto com barra maps") em URL.
     * Só aceita http/https — nunca outro esquema (intent:, javascript:,
     * file:...). Devolve null se o resultado não parecer um endereço.
     */
    fun urlFalada(falado: String): String? {
        var t = normalizar(falado).trim()
        t = t.replace(Regex("\\s+ponto\\s+"), ".")
            .replace(Regex("\\s+barra\\s+"), "/")
            .replace(Regex("\\s+(?:traco|hifen)\\s+"), "-")
            .replace(Regex("\\s+sublinhado\\s+"), "_")
            .replace(" ", "")
        if (!t.startsWith("http://") && !t.startsWith("https://")) t = "https://$t"
        val valido = Regex("^https?://[a-z0-9-]+(\\.[a-z0-9-]+)+(:\\d+)?(/\\S*)?$")
        return if (valido.matches(t)) t else null
    }
}
