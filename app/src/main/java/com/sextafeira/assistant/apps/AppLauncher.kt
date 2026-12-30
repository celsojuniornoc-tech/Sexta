package com.sextafeira.assistant.apps

import android.content.Context
import android.content.Intent
import java.text.Normalizer
import java.util.Locale

/**
 * Compara o nome falado com o rótulo de cada app instalado que tenha uma
 * tela própria (categoria LAUNCHER). A partir do Android 11, enxergar
 * outros apps instalados exige declarar <queries> no Manifest (ou a
 * permissão ampla QUERY_ALL_PACKAGES, que evitei de propósito) — por isso
 * o Manifest deste projeto já declara uma <queries> específica para apps
 * com launcher, que é exatamente o que faz sentido abrir por voz.
 */
class AppLauncher(private val context: Context) {

    private val packageManager = context.packageManager

    fun abrir(nomeFalado: String): Boolean {
        val alvo = normalizar(nomeFalado)
        if (alvo.isBlank()) return false

        val alvos = listOf(alvo)

        val intentLauncher = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val candidatos = packageManager.queryIntentActivities(intentLauncher, 0)

        val encontrado = candidatos.firstOrNull { resolveInfo ->
            val rotulo = normalizar(resolveInfo.loadLabel(packageManager).toString())
            alvos.any { rotulo == it || rotulo.contains(it) }
        } ?: return false

        val pacote = encontrado.activityInfo.packageName
        val intentAbrir = packageManager.getLaunchIntentForPackage(pacote) ?: return false
        intentAbrir.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intentAbrir)
        return true
    }

    /** Primeiro dos [pacotes] que está instalado E tem tela de launcher
     *  (o único tipo que o Manifest deixa este app enxergar — ver
     *  <queries>), ou null. Usado pelas integrações do Módulo 6 para saber
     *  se um app conhecido (WhatsApp, YouTube Music...) está instalado. */
    fun pacoteInstalado(pacotes: List<String>): String? =
        pacotes.firstOrNull { packageManager.getLaunchIntentForPackage(it) != null }

    fun abrirPacote(pacote: String): Boolean {
        val intent = packageManager.getLaunchIntentForPackage(pacote) ?: return false
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            true
        } catch (e: Exception) {
            false
        }
    }

    /** Remove acentos e baixa a caixa, para "whatsapp" bater com "WhatsApp"
     *  ou qualquer variação que o reconhecimento de voz produzir. */
    private fun normalizar(texto: String): String {
        val semAcento = Normalizer.normalize(texto, Normalizer.Form.NFD)
            .replace(Regex("\\p{M}"), "")
        return semAcento.lowercase(Locale.forLanguageTag("pt-BR")).trim()
    }
}
