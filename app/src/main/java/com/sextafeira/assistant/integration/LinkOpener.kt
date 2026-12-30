package com.sextafeira.assistant.integration

import android.app.SearchManager
import android.content.Context
import android.content.Intent
import android.net.Uri

enum class ResultadoLink { NO_APP, NO_NAVEGADOR, FALHOU }

/**
 * Abre links http/https. Prefere o app (link profundo via app link: o
 * Android entrega https://music.youtube.com/... ao YouTube Music, por
 * exemplo); se o app não resolver o link, cai para o navegador. Nenhum
 * outro esquema é aceito.
 */
class LinkOpener(private val context: Context) {

    private fun ehWeb(uri: Uri) = uri.scheme == "http" || uri.scheme == "https"

    private fun intentDe(uri: Uri, pacote: String? = null): Intent =
        Intent(Intent.ACTION_VIEW, uri).apply {
            if (pacote != null) setPackage(pacote)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

    /** Tenta cada pacote de [pacotes] que consiga abrir o link; senão, o
     *  navegador padrão. */
    fun abrir(url: String, pacotes: List<String> = emptyList()): ResultadoLink {
        val uri = Uri.parse(url)
        if (!ehWeb(uri)) return ResultadoLink.FALHOU
        for (pacote in pacotes) {
            val intent = intentDe(uri, pacote)
            if (intent.resolveActivity(context.packageManager) != null) {
                try {
                    context.startActivity(intent)
                    return ResultadoLink.NO_APP
                } catch (e: Exception) {
                    // tenta o próximo
                }
            }
        }
        return try {
            context.startActivity(intentDe(uri))
            ResultadoLink.NO_NAVEGADOR
        } catch (e: Exception) {
            ResultadoLink.FALHOU
        }
    }

    /** Só abre se o app [pacote] resolver o link — nunca cai para o
     *  navegador. Usado pelo WhatsApp, cujo link no navegador é só uma
     *  página de convite. */
    fun abrirSomenteNoApp(url: String, pacote: String): Boolean {
        val uri = Uri.parse(url)
        if (!ehWeb(uri)) return false
        val intent = intentDe(uri, pacote)
        if (intent.resolveActivity(context.packageManager) == null) return false
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun abrirNavegadorPadrao(): Boolean {
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_APP_BROWSER)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    fun pesquisarNaWeb(consulta: String): Boolean {
        val intent = Intent(Intent.ACTION_WEB_SEARCH).apply {
            putExtra(SearchManager.QUERY, consulta)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            abrir("https://www.google.com/search?q=${Uri.encode(consulta)}") != ResultadoLink.FALHOU
        }
    }
}
