# Kasiel Messenger

Mensageiro Android nativo da família Kasiel. Kotlin + Jetpack Compose + Material 3, tema teal,
offline-first e notificações em tempo real.

> **Status:** Fase 0 concluída. O app compila, instala e navega (3 abas, chat placeholder, tema
> claro/escuro). O design v3.2 está fechado e o ambiente Docker compila o projeto.

- Repositório: <https://github.com/andiimdevlp/Kasiel-Messenger>
- Design: `design/v3.1/` (sistema) e `design/v3.2/` (fechamento)
- App: `app/` + `core/designsystem/` + `feature/*`

![Home claro](docs/assets/fase0/home-light.png)

---

## Documentos

| Documento | O que tem |
| --- | --- |
| [`docs/06-fase-0.md`](docs/06-fase-0.md) | o que foi construído, versões, verificações e pendências |
| [`docs/02-plano.md`](docs/02-plano.md) | escopo, arquitetura, backend, protocolo, roadmap |
| [`docs/03-docker.md`](docs/03-docker.md) | mock REST/WebSocket e build Android em container |
| [`docs/01-avaliacao-layout.md`](docs/01-avaliacao-layout.md) | diagnóstico do layout v3 |
| [`docs/04-design-v31.md`](docs/04-design-v31.md) | tokens, componentes e telas do v3.1 |
| [`docs/05-design-v32.md`](docs/05-design-v32.md) | mídia, seleção, conta e tablet |

## Rodar o app

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requer JDK 17+ e Android SDK com platform 37.1 e build-tools 37.0.0.

### No Docker

```bash
docker compose -f docker/compose.yaml --profile build run --rm android \
  ./gradlew :app:assembleDebug --no-daemon
```

### Testes

```bash
./gradlew :feature:conversations:testDebugUnitTest
```

### Mock API (fase 1)

```bash
docker compose -f docker/compose.yaml up -d api
curl http://localhost:8085/health
```

## Estrutura

```
Kasiel-Messenger/
├── app/                        # Application, MainActivity, NavHost, chat, Hilt
├── core/designsystem/          # tokens, tipografia, formas, avatar, status bar
├── feature/
│   ├── conversations/          # Home + ViewModel + teste
│   ├── contacts/               # contatos (estático)
│   └── settings/               # ajustes + seletor de tema
├── design/                     # v3.1, v3.2 e renders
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

Kotlin · Compose · Material 3 · MVVM + StateFlow · Hilt · Retrofit/OkHttp (fase 1) · WebSocket ·
FCM · Room · WorkManager · Navigation Compose · Coil · Photo Picker · Gradle KTS · **minSdk 26**.
