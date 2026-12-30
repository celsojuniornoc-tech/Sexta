package com.sextafeira.assistant.integration

import android.app.KeyguardManager
import android.content.Context
import com.sextafeira.assistant.apps.AppLauncher
import com.sextafeira.assistant.commands.CommandOutcome
import com.sextafeira.assistant.contacts.ContatosRepository

/**
 * Contrato de uma integração com um app (Módulo 6). Para suportar um app
 * novo: criar uma classe que implementa esta interface e acrescentá-la na
 * lista de IntegrationRouter — nada mais no projeto precisa mudar.
 *
 * Uma integração devolve null quando o pedido NÃO é dela (o roteador tenta
 * a próxima). Quando é dela, deve escolher a melhor forma de execução, nesta
 * ordem: link profundo/intent oficial → abrir o app → avisar o limite real.
 * Nunca fingir que fez algo que o app não permite, e nunca contornar
 * proteção do Android.
 */
interface AppIntegration {
    val id: String
    suspend fun tratar(pedido: Pedido, ctx: ContextoIntegracao): CommandOutcome?
}

/** O que o usuário disse, com acesso ao texto original e ao normalizado. */
class Pedido(val original: String) {
    val norm: String = Texto.normalizar(original)
    private val alinhado = original.length == norm.length

    fun contem(vararg trechos: String): Boolean = trechos.any { norm.contains(it) }

    /** Trecho do texto depois do primeiro dos [marcadores] encontrados. */
    fun depoisDe(vararg marcadores: String): String? {
        for (m in marcadores) {
            val i = norm.indexOf(m)
            if (i >= 0) return fatia(i + m.length, norm.length).trim()
        }
        return null
    }

    /** Grupo [g] de [regex] (aplicada ao texto normalizado), devolvido com
     *  os acentos do original sempre que possível. */
    fun grupo(regex: Regex, g: Int = 1): String? {
        val m = regex.find(norm) ?: return null
        val r = m.groups[g] ?: return null
        return fatia(r.range.first, r.range.last + 1).trim()
    }

    fun fatia(ini: Int, fim: Int): String =
        (if (alinhado) original else norm).substring(ini, fim)
}

/** O que as integrações precisam do Android, num lugar só. */
class ContextoIntegracao(val context: Context) {
    val apps = AppLauncher(context)
    val links = LinkOpener(context)
    val contatos = ContatosRepository(context)

    /** true se há bloqueio de tela ativo e o aparelho está trancado. */
    fun dispositivoBloqueado(): Boolean {
        val km = context.getSystemService(Context.KEYGUARD_SERVICE) as KeyguardManager
        return km.isDeviceLocked
    }
}
