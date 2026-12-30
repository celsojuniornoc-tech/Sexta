# Revisão geral (Módulo 7) — módulos 1 a 6

Revisão feita **lendo o código** e rodando verificações estáticas. Não
houve compilação, APK nem teste em aparelho: nada aqui prova que o app
compila ou funciona.

## Verificações que passaram

- Delimitadores `{}`, `()`, `[]` balanceados em todos os `.kt`.
- Nenhum nome de classe duplicado; `package` bate com a pasta.
- Todo `@string/`, `R.id.`, `R.layout.`, `R.string.` e `@xml/` usado existe.
- Manifest é XML bem formado; componentes registrados batem com o código
  (exceção intencional: `VolumeTriggerReceiver`, registrado em tempo de
  execução).
- Os dois `when` sobre `CommandOutcome` cobrem as 5 variantes.
- Imports internos apontam para classes que existem.
- Nenhuma senha, token ou chave no projeto; `.gitignore` bloqueia
  `*.jks`, `*.keystore`, `keystore.properties`, `*.apk`.
- Simulação em Python das expressões regulares do Módulo 6 com os
  exemplos do módulo (valida a interpretação do texto, não o app).

## Problemas encontrados e corrigidos

1. Código morto: `BasicCommandExecutor` removido (e comentários que o citavam).
2. Ordem de comandos: "abrir" genérico engolia "abrir tela inicial" e
   "recentes". Agora o roteador de apps é sempre o último.
3. Condição de corrida nas janelas de escuta (comando, confirmação,
   ditado): `var` comum trocado por `AtomicBoolean`. Importa porque a
   janela de confirmação decide se uma ligação acontece.
4. Ícone do app inexistente (quebraria o build): criado.
5. `AndroidSpeechSynthesizer` referenciava a si mesmo no inicializador
   (risco de compilação): corrigido.
6. Microfone abria enquanto a assistente ainda falava a pergunta e podia
   captar a própria voz: perguntas de confirmação e ditado agora esperam
   a fala terminar (`speakAndWait`).
7. Reconhecedor recarregava o modelo Vosk inteiro a cada janela: modelo
   carregado uma vez, pré-carregado ao iniciar o serviço.
8. Callbacks do Vosk com nomes iguais aos parâmetros: renomeados.
9. Uma expressão do Kotlin que não compilaria (`else { } ?: return`) e
   o "que" que sobrava em "dizendo que...": corrigidos.
10. Lista de contatos corrompida derrubaria o serviço: agora vira lista vazia.
11. Tabela de apelidos duplicada entre `AppLauncher` e a integração de
    apps: a do `AppLauncher` removida (os apps conhecidos são achados
    pelo pacote).
12. Versão do app atualizada; `activity-ktx` declarado explicitamente;
    permissão "exibir sobre outros apps" declarada.

## Riscos que só o aparelho resolve

- Eco: após "Sim, chefe." o reconhecedor pode captar a própria voz. Há uma
  mitigação (ignora "sim chefe"), mas não é prova.
- Abrir telas (apps, discador, despertador) a partir do segundo plano
  pode ser bloqueado pelo Android/HyperOS sem "exibir sobre outros apps".
- HyperOS tende a encerrar serviços em segundo plano.
- API do Vosk/ONNX e coordenadas Maven não confirmadas; wake word é
  esqueleto sem modelo.
- Ditado: o reconhecedor entrega só a primeira frase (até a pausa).

## O que não existe

- Aprendizado/evolução por uso e interpretação de linguagem natural:
  nenhum módulo recebido pedia isso de forma implementável; os comandos
  são por regras.
- Compilação, APK e testes no aparelho.
