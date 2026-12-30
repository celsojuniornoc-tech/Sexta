package com.sextafeira.assistant.calls

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.core.content.ContextCompat

sealed class ResultadoLigacao {
    object LigacaoIniciada : ResultadoLigacao()
    object DiscadorAberto : ResultadoLigacao()
    object Falhou : ResultadoLigacao()
}

/**
 * ACTION_CALL liga direto, sem o usuário precisar tocar em mais nada — é
 * o que faz sentido depois que a pessoa JÁ confirmou por voz, mas exige a
 * permissão perigosa CALL_PHONE (pedida em tempo de execução por
 * MinhaAgendaActivity). Sem ela, caio para ACTION_DIAL: abre o discador
 * com o número pronto, sem completar a ligação sozinho — o usuário só
 * toca para confirmar.
 *
 * Nenhum dos dois caminhos tenta contornar a tela de bloqueio: se o
 * aparelho estiver bloqueado, é o próprio Android que vai exigir
 * desbloqueio/autenticação antes da tela de ligação aparecer — não
 * adicionei nenhuma flag de dismissKeyguard/showWhenLocked aqui, de
 * propósito, porque isso seria exatamente o tipo de contorno que o
 * Módulo 5 pediu para não fazer. Não verifiquei esse comportamento no
 * Poco F3/HyperOS real — é o Android quem decide, não este código.
 */
class CallManager(private val context: Context) {

    fun ligarPara(numero: String): ResultadoLigacao {
        if (numero.isBlank()) return ResultadoLigacao.Falhou

        val temPermissao = ContextCompat.checkSelfPermission(
            context, Manifest.permission.CALL_PHONE
        ) == PackageManager.PERMISSION_GRANTED

        val acao = if (temPermissao) Intent.ACTION_CALL else Intent.ACTION_DIAL
        val intent = Intent(acao, Uri.parse("tel:${Uri.encode(numero)}"))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        return try {
            context.startActivity(intent)
            if (temPermissao) ResultadoLigacao.LigacaoIniciada else ResultadoLigacao.DiscadorAberto
        } catch (e: Exception) {
            ResultadoLigacao.Falhou
        }
    }

    /**
     * Nunca tenta ligar para um número de emergência diretamente — o
     * próprio Android bloqueia ACTION_CALL para números de emergência
     * vindo de apps comuns, exatamente para impedir chamadas de
     * emergência falsas ou acidentais por apps de terceiros; tentar
     * contornar isso seria simular um discador privilegiado, que o
     * Módulo 5 pediu explicitamente para não fazer. Em vez disso, abre o
     * discador comum sem número — a pessoa fica a um toque de discar o
     * número local, e o próprio Android já oferece "ligação de
     * emergência" direto na tela de bloqueio, independente deste app.
     */
    fun abrirDiscadorParaEmergencia(): ResultadoLigacao {
        val intent = Intent(Intent.ACTION_DIAL).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        return try {
            context.startActivity(intent)
            ResultadoLigacao.DiscadorAberto
        } catch (e: Exception) {
            ResultadoLigacao.Falhou
        }
    }
}
