# Testes finais integrados — Poco F3

**Estado atual: NENHUM teste foi executado.** Não existe APK compilado nem
acesso ao aparelho no ambiente onde o código foi escrito. Este documento é
o roteiro e o relatório em branco: marque cada linha como `APROVADO`,
`REPROVADO` ou `LIMITAÇÃO` depois de testar de verdade, e anote a data.

Complementa (não substitui) `TESTES_MODULO_4.md`, `TESTES_MODULO_5.md` e
`TESTES_MODULO_6.md` (integração com apps: WhatsApp, YouTube Music,
Facebook, Instagram, navegador).

## Pré-requisitos (sem isto, vários testes falham por motivo de configuração)

- [ ] APK instalado e aberto uma vez; permissões de microfone,
      notificações e ligação concedidas.
- [ ] "Acesso a notificações" habilitado (controle de mídia).
- [ ] Serviço de acessibilidade habilitado (voltar/início/recentes).
- [ ] "Exibir sobre outros apps" habilitado (abrir telas a partir do
      segundo plano).
- [ ] Bateria da Sexta-Feira em "Sem restrições" + Autostart ligado +
      app travado nos recentes (ver README).
- [ ] Modelo `.onnx` de wake word e modelo Vosk PT-BR no lugar (ver
      README) — **sem eles, as linhas 1 e 4 não passam**.

## Resultados

| # | Teste | Resultado | Data | Observações |
|---|---|---|---|---|
| 1 | Palavra-chave "Sexta-Feira" com tela ligada | NÃO EXECUTADO | | |
| 2 | Palavra-chave com tela apagada | NÃO EXECUTADO | | |
| 3 | Palavra-chave com tela bloqueada | NÃO EXECUTADO | | |
| 4 | Ativação alternativa (4x volume +) com tela apagada | NÃO EXECUTADO | | |
| 5 | Volume volta ao nível original após os 4 toques | NÃO EXECUTADO | | |
| 6 | Funciona com o app em segundo plano | NÃO EXECUTADO | | |
| 7 | Comando direto ("Sexta-Feira, que horas são") | NÃO EXECUTADO | | |
| 8 | Modo conversação (só a palavra, pausa, comando) | NÃO EXECUTADO | | |
| 9 | Timeout sem comando volta à espera, sem falar | NÃO EXECUTADO | | |
| 10 | "Sim, chefe." não repete na mesma ativação | NÃO EXECUTADO | | |
| 11 | Perfis de voz: ouvir os 3, salvar, usar no serviço | NÃO EXECUTADO | | |
| 12 | Velocidade e volume da voz mudam a fala real | NÃO EXECUTADO | | |
| 13 | Mídia no YouTube Music: próxima/anterior/pausar/continuar | NÃO EXECUTADO | | |
| 14 | Volume +/- por voz | NÃO EXECUTADO | | |
| 15 | Sem mídia tocando: aviso correto | NÃO EXECUTADO | | |
| 16 | "Abrir WhatsApp" abre o app | NÃO EXECUTADO | | |
| 17 | "Abrir YouTube Music" abre o app (achado pelo pacote, não pelo rótulo) | NÃO EXECUTADO | | |
| 18 | Abrir app, discador e despertador com tela apagada/segundo plano | NÃO EXECUTADO | | |
| 19 | Criar alarme (abre o despertador pedindo confirmação) | NÃO EXECUTADO | | |
| 20 | Abrir configurações / Wi-Fi / Bluetooth | NÃO EXECUTADO | | |
| 21 | Voltar / tela inicial / recentes (com acessibilidade) | NÃO EXECUTADO | | |
| 22 | Minha Agenda: cadastrar e remover apelido | NÃO EXECUTADO | | |
| 23 | Ligação: confirmação "sim" liga | NÃO EXECUTADO | | |
| 24 | Ligação: "não", silêncio e resposta ambígua NÃO ligam | NÃO EXECUTADO | | |
| 25 | Ligação sem permissão CALL_PHONE: abre o discador | NÃO EXECUTADO | | |
| 26 | Ligação com tela bloqueada: Android pede desbloqueio | NÃO EXECUTADO | | |
| 27 | "Ligar para emergência" só abre o discador | NÃO EXECUTADO | | |
| 28 | Reiniciar o aparelho: serviço sobe sozinho | NÃO EXECUTADO | | |
| 29 | Após reiniciar: ativação e comandos funcionam | NÃO EXECUTADO | | |
| 30 | Serviço sobrevive a ser fechado/limpo dos recentes | NÃO EXECUTADO | | |
| 31 | Consumo de bateria em 24 h (anotar % por hora) | NÃO EXECUTADO | | |
| 32 | Estabilidade: 24 h ligado sem travar nem morrer | NÃO EXECUTADO | | |

## Limitações conhecidas (do código, não de teste)

- Wake word: `OpenWakeWordEngine` é um esqueleto; sem o `.onnx` treinado
  ele não detecta nada.
- Vosk: assinatura da API e coordenadas Maven não foram confirmadas.
- Sem aprendizado nem interpretação de linguagem natural: os comandos são
  casamento de palavras-chave.
