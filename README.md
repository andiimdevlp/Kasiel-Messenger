# Kasiel Messenger

Mensageiro Android nativo da família Kasiel. Kotlin + Jetpack Compose + Material 3, tema teal,
offline-first e notificações em tempo real.

[![CI](https://github.com/andiimdevlp/Kasiel-Messenger/actions/workflows/ci.yml/badge.svg)](https://github.com/andiimdevlp/Kasiel-Messenger/actions/workflows/ci.yml)

> **Status:** Fases 0–3 concluídas; Fase 4 partes 1–4 concluídas; Fase 5 em execução com build
> de release assinado (R8/AAB), política de privacidade e **backend Ktor MVP**. O armazenamento de
> anexos usa **disco local por padrão**, com **S3 pronto** para ativação por configuração. O app
> autentica por OTP, conversa em tempo real, envia texto/foto/documento/áudio, cria grupos e
> enquetes, mantém fila offline durável e notifica em segundo plano.

- Repositório: <https://github.com/andiimdevlp/Kasiel-Messenger>
- Design: `design/v3.1/` (sistema) e `design/v3.2/` (fechamento)
- App: `app/` + `core/*` + `feature/*`

![Mídia](docs/assets/fase3/01-midia.png)

---

## Documentos

| Documento | O que tem |
| --- | --- |
| [`docs/13-fase-4d.md`](docs/13-fase-4d.md) | silenciar conversa, acessibilidade e início da Fase 5 |
| [`docs/12-fase-4c.md`](docs/12-fase-4c.md) | preferência de notificações, contatos e acessibilidade |
| [`docs/11-fase-4b.md`](docs/11-fase-4b.md) | áudio e resumo agrupado de notificações |
| [`docs/10-fase-4.md`](docs/10-fase-4.md) | notificações, deep links e base do FCM |
| [`docs/09-fase-3.md`](docs/09-fase-3.md) | mídia, grupos, enquete, migrações v2/v3 e WorkManager |
| [`docs/08-fase-2.md`](docs/08-fase-2.md) | conversas, Room, WebSocket, fila offline e retry |
| [`docs/07-fase-1.md`](docs/07-fase-1.md) | sessão, OTP, Keystore, contatos, perfil e verificações |
| [`docs/06-fase-0.md`](docs/06-fase-0.md) | fundação: módulos, tema, navegação e Hilt |
| [`docs/02-plano.md`](docs/02-plano.md) | escopo, arquitetura, backend, protocolo, roadmap |
| [`docs/03-docker.md`](docs/03-docker.md) | mock REST/WebSocket e build Android em container |
| [`docs/01-avaliacao-layout.md`](docs/01-avaliacao-layout.md) | diagnóstico do layout v3 |
| [`docs/04-design-v31.md`](docs/04-design-v31.md) | tokens, componentes e telas do v3.1 |
| [`docs/05-design-v32.md`](docs/05-design-v32.md) | mídia, seleção, conta e tablet |
| [`docs/17-dois-usuarios.md`](docs/17-dois-usuarios.md) | contas fixas Anderson/Kauã e como testar |
| [`docs/16-storage.md`](docs/16-storage.md) | armazenamento local ativo e S3 pronto para ativar |
| [`docs/15-backend.md`](docs/15-backend.md) | backend Ktor MVP: rotas, testes e execução |
| [`docs/14-fase-5.md`](docs/14-fase-5.md) | publicação, privacidade, backend e checklist da Play |
| [`PRIVACY.md`](PRIVACY.md) | rascunho da política de privacidade |

## Rodar o app

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requer JDK 17+ e Android SDK com platform 37.1 e build-tools 37.0.0.

### Backend / mock

```bash
# backend Ktor MVP (recomendado)
./gradlew -p backend run

# ou o mock Node
docker compose -f docker/compose.yaml up -d api
node docker/api/server.mjs
```

O app de debug aponta para `http://10.0.2.2:8085/`. Login: qualquer telefone e código **428310**.
Para testar entre duas pessoas, use `5562982391269` (Anderson) e `5562920029776` (Kauã) — veja
[`docs/17-dois-usuarios.md`](docs/17-dois-usuarios.md).

### Testes

```bash
./gradlew testDebugUnitTest
```

Cobre rede (MockWebServer), sessão, contatos, filtros, mensagens e contrato de anexos.

## Estrutura

```
Kasiel-Messenger/
├── app/                        # Application, MainActivity, NavHost, chat, Hilt, network
├── core/
│   ├── designsystem/           # tokens, tipografia, formas, avatar, status bar
│   ├── network/                # Retrofit, OkHttp, DTOs, NetworkFactory, KasielSocket
│   ├── database/               # Room: conversas, mensagens e outbox
│   └── data/                   # sessão, contatos, conversas, mensagens e SessionSync
├── feature/
│   ├── auth/                   # telefone + OTP
│   ├── chat/                   # histórico, texto, foto/documento, status e retry
│   ├── conversations/          # Home + ViewModel + teste
│   ├── contacts/               # contatos da API
│   └── settings/               # ajustes, perfil, seletor de tema
├── design/                     # v3.1, v3.2 e renders
├── backend/                    # Ktor MVP (REST + WebSocket + anexos)
├── docker/                     # mock API + builder Android (API 37.1)
├── docs/
└── gradle/                     # wrapper 9.4.1
```

## Decisões fechadas

| Tema | Decisão |
| --- | --- |
| Backend | **Ktor + Postgres + S3**, monolito modular, sem Redis no MVP |
| E2EE | **adiada para a v2**; TLS + criptografia em repouso |
| Distribuição | **Google Play** (público com GMS); FCM é o push |
| SMS | integração **adiada**; OTP do mock em dev |

Abertas: provedor de SMS, contatos, publicação e nome do pacote — ver
[`docs/02-plano.md`](docs/02-plano.md#23-abertas).

## Stack

Kotlin · Compose · Material 3 · MVVM + StateFlow · Hilt · Retrofit/OkHttp · kotlinx.serialization ·
WebSocket · FCM · Room · WorkManager · Navigation Compose · Coil · Photo Picker · Gradle KTS ·
**minSdk 26**.
