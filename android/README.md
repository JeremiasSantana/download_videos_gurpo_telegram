# Baixador de Vídeos do Telegram — Versão Android

Rota 1 (escolhida em 2026-12-01): APK local com **Chaquopy + WebView**.
O Python roda dentro do próprio celular — núcleo Telethon + backend
FastAPI em `127.0.0.1:8765` — e a tela é a mesma página da versão web.
Sem servidor, sem conta logada fora do aparelho.

O nome exibido do app é **Baixador videos telegram** (nome definido
pelo Jeremias, exatamente assim) e o arquivo entregue é
`Baixador videos telegram.apk`.

A tela de credenciais da primeira abertura é nativa (Kotlin), mas
segue o **mesmo tema dark da tela interna**: degradê verde-escuro/
preto, painel arredondado, campos em pílula escuros e botão
principal azul Telegram — as mesmas cores do `web/static/style.css`.

## Ícone do app (a marca do Jeremias)

O ícone é a **logo dele** (cobra Python + engrenagem + avião do
Telegram, azul neon). A imagem-fonte vai pro Git codificada em
`logo-fonte.b64` (o conector do GitHub só sobe texto) e o script
`gerar-icones.py` gera os ícones (legado + adaptável) na
compilação — no workflow, num passo antes de compilar; localmente,
dentro do `preparar-fontes.sh`. Os PNGs gerados ficam fora do Git.

## Assinatura (atualizações por cima)

O app usa uma **chave de assinatura fixa** (a chave de debug padrão
do Android), guardada codificada em `debug.keystore.b64` e
restaurada na compilação pelo workflow (ou pelo
`preparar-fontes.sh`). Com a chave sempre igual, **atualizações
futuras instalam por cima**, sem desinstalar e sem perder login
nem vídeos. Atenção: o APK v1 (teste) foi assinado com a chave
temporária do GitHub Actions, então a passagem dele para a v1.1
exige desinstalar uma única vez; da v1.1 em diante, é só por cima.

## Como funciona

- `app/src/main/java/.../MainActivity.kt` — tela do app. Na primeira
  abertura pede `ID_API`/`API_HASH` e salva num arquivo na área
  privada do app. Depois sobe o Python e abre a página numa WebView.
- `app/src/main/python/android_main.py` — ponte: lê as credenciais,
  aponta a sessão do Telethon pra área privada do app e os vídeos
  pra pasta de downloads do app, e sobe o `web.app` (o mesmo backend
  da versão web) com uvicorn puro Python.
- O núcleo (`uteis/`) e a web (`web/`) **não são copiados à mão**:
  eles são copiados da raiz do repo pra `app/src/main/python/`
  antes da compilação — no GitHub Actions, por um passo do
  workflow; localmente, pelo script `preparar-fontes.sh`. (Fazer
  essa cópia numa tarefa do Gradle gerou dependência circular
  com as tarefas do Chaquopy.) Fonte único continua sendo a
  raiz do repo; mexer neles é decisão da conversa Central.

## Onde ficam as coisas no celular

- Sessão do Telegram (`*.session`): área privada do app
  (`files/sessao/`) — nunca sai do aparelho, nunca vai pro Git.
- Vídeos: pasta do app em
  `Android/data/com.jeremias.baixador/files/Download/`
  (acessível pelo gerenciador de arquivos do celular).
- Credenciais: `files/configuracao.env`, na área privada do app.

## Como compilar o APK

Precisa de: JDK 17, Android SDK 34 (platform + build-tools 34.0.0)
e Python 3.12 no PATH da máquina de build (exigência do Chaquopy).

```bash
cd android
./preparar-fontes.sh                  # copia uteis/ + web/ da raiz
gradle wrapper --gradle-version 8.7   # só na primeira vez
./gradlew assembleDebug
# APK em: app/build/outputs/apk/debug/app-debug.apk
```

O caminho normal hoje é o GitHub Actions (workflow
`.github/workflows/android.yml`): cada push em `android/**`,
`uteis/**` ou `web/**` compila e deixa o APK como artefato
`Baixador videos telegram` na página da execução.

Versões fixas: Gradle 8.7, AGP 8.5.2, Kotlin 1.9.24, Chaquopy 16.0.0,
Python 3.12 (64 bits: `arm64-v8a` + `x86_64`).

## Limites honestos desta v1

- Download com o app fechado/minimizado por muito tempo pode ser
  pausado pelo Android (sem serviço em primeiro plano ainda).
- `uvicorn` roda sem os aceleradores nativos (`uvloop`/`httptools`
  não têm roda pra Android) — não faz diferença num servidor local
  de um usuário só.
- Se alguma dependência não tiver roda pro Android no repositório
  do Chaquopy (ponto de atenção: `pydantic`), a build acusa na
  etapa do pip — esse é o primeiro teste real da compilação.
