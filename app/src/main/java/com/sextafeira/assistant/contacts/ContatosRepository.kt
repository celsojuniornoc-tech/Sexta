package com.sextafeira.assistant.contacts

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.Normalizer
import java.util.Locale

/**
 * Lista pequena, mantida à mão pelo próprio usuário — SharedPreferences
 * com um JSON simples resolve sem precisar de um banco (Room), mesmo
 * estilo do VoicePreferences no Módulo 3. Nome do contato e número vêm
 * de um ACTION_PICK que o próprio usuário fez (ver MinhaAgendaActivity),
 * não de uma leitura geral da agenda do aparelho.
 */
class ContatosRepository(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences("agenda_sexta_feira", Context.MODE_PRIVATE)

    fun listar(): List<Apelido> {
        val bruto = prefs.getString(CHAVE_LISTA, null) ?: return emptyList()
        // Dado corrompido (ou de uma versão antiga) não pode derrubar o
        // serviço em segundo plano: trata como lista vazia.
        return try {
            val array = JSONArray(bruto)
            (0 until array.length()).map { i ->
                val obj = array.getJSONObject(i)
                Apelido(
                    apelido = obj.getString("apelido"),
                    nomeContato = obj.getString("nomeContato"),
                    numero = obj.getString("numero")
                )
            }
        } catch (e: org.json.JSONException) {
            emptyList()
        }
    }

    fun salvar(novo: Apelido) {
        val atual = listar().filterNot { normalizar(it.apelido) == normalizar(novo.apelido) }
        gravar(atual + novo)
    }

    fun remover(apelido: String) {
        gravar(listar().filterNot { normalizar(it.apelido) == normalizar(apelido) })
    }

    /** Casamento exato OU o apelido falado contendo o apelido cadastrado
     *  (para tolerar algo como "minha rainha, por favor" chegando junto). */
    fun buscarPorApelido(apelidoFalado: String): Apelido? {
        val alvo = normalizar(apelidoFalado)
        if (alvo.isBlank()) return null
        return listar().firstOrNull { normalizar(it.apelido) == alvo || alvo.contains(normalizar(it.apelido)) }
    }

    /** Procura pelo NOME do contato (como veio da agenda), ignorando
     *  "minha/meu/a/o" na frente — para casos como "minha mãe" quando o
     *  apelido cadastrado foi outro. Só enxerga os contatos que o próprio
     *  usuário já cadastrou em Minha Agenda; não lê a agenda do telefone. */
    fun buscarPorNome(nomeFalado: String): Apelido? {
        val alvo = normalizar(nomeFalado).replace(Regex("^(?:minha|meu|a|o)\\s+"), "").trim()
        if (alvo.length < 3) return null
        return listar().firstOrNull { normalizar(it.nomeContato).contains(alvo) }
    }

    private fun gravar(lista: List<Apelido>) {
        val array = JSONArray()
        lista.forEach {
            array.put(
                JSONObject().apply {
                    put("apelido", it.apelido)
                    put("nomeContato", it.nomeContato)
                    put("numero", it.numero)
                }
            )
        }
        prefs.edit().putString(CHAVE_LISTA, array.toString()).apply()
    }

    private fun normalizar(texto: String): String {
        val semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
        return semAcento.lowercase(Locale.forLanguageTag("pt-BR")).trim()
    }

    companion object {
        private const val CHAVE_LISTA = "lista_apelidos"
    }
}
