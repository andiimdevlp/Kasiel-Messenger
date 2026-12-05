# Kasiel Messenger

Mensageiro Android nativo da família Kasiel. Kotlin + Jetpack Compose + Material 3, tema teal,
offline-first e notificações em tempo real.

> **Status:** planejamento e design concluídos; código do app ainda não iniciado.
> O design **v3.1** corrige os problemas do v3 e está em `design/v3.1/`. O ambiente Docker com mock
> REST/WebSocket já funciona.

- Repositório: <https://github.com/andiimdevlp/Kasiel-Messenger>
- Design v3 (original): `design/kasiel_messenger_layout_v3.svg`
- Design v3.1 (aplicado): `design/v3.1/`

---

## Documentos

| Documento | O que tem |
| --- | --- |
| [`docs/01-avaliacao-layout.md`](docs/01-avaliacao-layout.md) | diagnóstico do v3, contraste medido, problemas por tela |
| [`docs/02-plano.md`](docs/02-plano.md) | escopo, arquitetura, backend, protocolo, segurança, roadmap |
| [`docs/03-docker.md`](docs/03-docker.md) | mock REST/WebSocket e build Android em container |
| [`docs/04-design-v31.md`](docs/04-design-v31.md) | o que mudou no v3.1, tokens, componentes e telas |

## Design v3.1

12 telas, claro e escuro, com estados de erro. Gerado por código (não à mão):

```bash
python design/v3.1/generate.py
```

Resultado em `design/v3.1/svg/`, `design/v3.1/pages/` e `design/v3.1/renders/`.

| | |
| --- | --- |
| ![Home claro](design/v3.1/renders/31-01-home.png) | ![Chat claro](design/v3.1/renders/31-02-chat.png) |
| ![Home escuro](design/v3.1/renders/31-09-home-dark.png) | ![Chat escuro](design/v3.1/renders/31-10-chat-dark.png) |

## Ambiente rápido

```bash
docker compose -f docker/compose.yaml up -d api
curl http://localhost:8085/health
```

Mock REST + WebSocket, sem dependências, OTP fixo `428310` — apenas desenvolvimento.
Detalhes em [`docs/03-docker.md`](docs/03-docker.md).

## Decisões fechadas

| Tema | Decisão |
| --- | --- |
| Backend | **Ktor + Postgres + S3**, monolito modular, sem Redis no MVP |
| E2EE | **adiada para a v2**; TLS + criptografia em repouso, schema preparado |
| Distribuição | **Google Play** (público com GMS); FCM é o push |
| SMS | integração **adiada**; OTP do mock em dev, isolado atrás de `OtpSender` |

Abertas: provedor de SMS, contatos, publicação e nome do pacote — ver
[`docs/02-plano.md`](docs/02-plano.md#23-abertas).

## Estrutura

```
Kasiel-Messenger/
├── design/
│   ├── kasiel_messenger_layout_v3.svg
│   └── v3.1/
│       ├── generate.py           # fonte de verdade do design
│       ├── svg/                  # 12 telas
│       ├── pages/                # folhas de contato + tokens
│       └── renders/              # PNGs
├── docker/
│   ├── android/Dockerfile        # JDK 17 + Android SDK
│   ├── api/                      # mock REST + WebSocket (zero dependências)
│   └── compose.yaml
├── docs/
│   ├── 01-avaliacao-layout.md
│   ├── 02-plano.md
│   ├── 03-docker.md
│   └── 04-design-v31.md
└── README.md
```

## Stack

Kotlin · Compose · Material 3 · MVVM + StateFlow · Hilt · Retrofit/OkHttp · WebSocket · FCM · Room ·
WorkManager · Navigation Compose · Coil · Photo Picker · Gradle KTS · **minSdk 26**.
