# Checklist de testes reais — Módulo 5 (Poco F3)

Nada abaixo foi executado por mim — é um roteiro para rodar no aparelho,
não um relatório de testes já feitos.

## Preparação

- [ ] Abrir "Minha Agenda", tocar em "Adicionar apelido", escolher um
      contato de teste (de preferência o seu próprio número, ou de
      alguém avisado) e salvar um apelido (ex.: "minha rainha").
- [ ] Conceder a permissão de ligação quando o Android pedir (ou negar de
      propósito, para testar o fallback — ver abaixo).

## Fluxo de confirmação

- [ ] "Sexta-Feira, ligue para minha rainha" (ou o apelido cadastrado) —
      confirma que ela pergunta "Chefe, deseja que eu ligue para sua
      rainha?" (note a troca minha→sua) e espera a resposta.
- [ ] Responder "sim" — confirma que fala "Perfeitamente, chefe.
      Iniciando a ligação." e a ligação começa (ou o discador abre, se a
      permissão não foi concedida).
- [ ] Repetir o comando e responder "não" — confirma que cancela sem
      ligar.
- [ ] Repetir o comando e não responder nada — confirma que, depois do
      tempo limite, também cancela (nunca liga por timeout).
- [ ] Repetir o comando e responder algo ambíguo/sem sentido — confirma
      que trata como "não".
- [ ] Pedir para ligar para um apelido que não existe — confirma o aviso
      de "não tenho ninguém cadastrado como...".

## Permissão e tela bloqueada

- [ ] Com a permissão de ligação **negada**: confirmar no "sim" que abre
      o discador com o número pronto, em vez de ligar direto.
- [ ] Com a tela **bloqueada** no momento da confirmação: confirmar que o
      Android pede desbloqueio/autenticação antes de completar a
      ligação — e que isso não falha silenciosamente nem é contornado
      pelo app.

## Emergência

- [ ] "Sexta-Feira, ligar para emergência" — confirma que abre o
      discador comum (sem número), nunca tenta ligar sozinha para um
      número de emergência.

## Geral

- [ ] Repetir os testes acima com a tela apagada e o app em segundo
      plano.
- [ ] Remover um apelido (toque e segure na lista da Minha Agenda) e
      confirmar que o comando de voz para de reconhecê-lo depois disso.
