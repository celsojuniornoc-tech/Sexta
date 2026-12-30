# Checklist de testes reais — Módulo 4 (Poco F3)

Nada abaixo foi executado por mim — nenhum desses recursos existe fora de
um aparelho Android de verdade, então isto é um roteiro para você rodar,
não um relatório de testes já feitos.

## Preparação

- [ ] Habilitar "Acesso a notificações" para a Sexta-Feira em
      Configurações → Apps → Acesso especial de apps → Acesso a
      notificações.
- [ ] Habilitar o serviço de acessibilidade da Sexta-Feira em
      Configurações → Acessibilidade.
- [ ] Ter um app de música instalado e com permissão de tocar em segundo
      plano (Spotify, YouTube Music etc.).
- [ ] Confirmar qual é o app de despertador padrão do aparelho.

## Comandos de mídia

- [ ] Com música tocando: "Sexta-Feira, próxima música" — confirma que pula a faixa.
- [ ] "Sexta-Feira, música anterior" — confirma que volta a faixa.
- [ ] "Sexta-Feira, pause a música" — confirma que pausa.
- [ ] "Sexta-Feira, continue tocando" — confirma que retoma.
- [ ] "Sexta-Feira, aumente o volume" / "diminua o volume" — confirma que
      o volume de mídia muda e o indicador do sistema aparece.
- [ ] **Sem** nenhuma música tocando: repetir os comandos acima e
      confirmar que a assistente avisa que não encontrou sessão ativa —
      não deve travar nem fingir que funcionou.
- [ ] Com "Acesso a notificações" **desligado**: repetir e confirmar que
      o aviso é especificamente sobre essa permissão, não um erro genérico.

## Outros comandos

- [ ] "Sexta-Feira, abrir [nome de um app instalado]" — confirma que
      abre o app certo.
- [ ] Pedir para abrir um app que não existe — confirma o aviso de "não
      encontrei".
- [ ] "Sexta-Feira, que horas são" — confirma o horário certo.
- [ ] "Sexta-Feira, criar alarme para as 7 horas" — confirma que o app de
      despertador abre pedindo confirmação, sem criar nada sozinho.
- [ ] "Sexta-Feira, abrir configurações" — confirma que abre a tela de
      Ajustes do sistema.
- [ ] "Sexta-Feira, voltar" / "tela inicial" / "aplicativos recentes" —
      com o serviço de acessibilidade **habilitado**.
- [ ] Repetir os três comandos acima com o serviço de acessibilidade
      **desabilitado** — confirma que avisa para habilitar, em vez de
      falhar silenciosamente.

## Geral

- [ ] Repetir os testes acima com a tela apagada e com o app em segundo
      plano (quem executa é o SextaFeiraService, não uma Activity em
      primeiro plano — deveria continuar funcionando).
- [ ] Observar o consumo de bateria ao longo de um dia de uso normal.
