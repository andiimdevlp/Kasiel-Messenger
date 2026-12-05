# Kasiel Messenger

Mensageiro Android nativo da família Kasiel. Kotlin + Jetpack Compose + Material 3, tema teal,
offline-first e notificações em tempo real.

> **Status:** planejamento e design concluídos; código do app ainda não iniciado.
> O design **v3.2** fecha as lacunas do v3.1 (mídia, seleção, estados, conta e tablet).
> O ambiente Docker com mock REST/WebSocket já funciona.

- Repositório: <https://github.com/andiimdevlp/Kasiel-Messenger>
- Design v3 (original): `design/kasiel_messenger_layout_v3.svg`
- Design v3.1 (sistema): `design/v3.1/`
- Design v3.2 (fechamento): `design/v3.2/`

---

## Documentos

| Documento | O que tem |
| --- | --- |
| [`docs/01-avaliacao-layout.md`](docs/01-avaliacao-layout.md) | diagnóstico do v3, contraste medido, problemas por tela |
| [`docs/02-plano.md`](docs/02-plano.md) | escopo, arquitetura, backend, protocolo, segurança, roadmap |
| [`docs/03-docker.md`](docs/03-docker.md) | mock REST/WebSocket e build Android em container |
| [`docs/04-design-v31.md`](docs/04-design-v31.md) | tokens, componentes e telas do v3.1 |
| [`docs/05-design-v32.md`](docs/05-design-v32.md) | mídia, seleção, permissões, conta, tablet e componentes do v3.2 |

## Design v3.2

10 telas novas + tablet + folha de componentes, coerentes com o v3.1 (mesmos tokens).

```bash
python design/v3.2/generate.py
cd design/v3.2 && ./render.ps1
```

| | |
| --- | --- |
| ![Chat com mídia](design/v3.2/renders/32-01-midia.png) | ![Enquete](design/v3.2/renders/32-02-enquete.png) |
| ![Permissão](design/v3.2/renders/32-06-permissoes.png) | ![Tablet](design/v3.2/renders/32-11-tablet.png) |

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
│   ├── v3.1/                    # sistema: tokens, 12 telas, dark, estados
│   └── v3.2/                    # fechamento: 10 telas, tablet, componentes
├── docker/
│   ├── android/Dockerfile       # JDK 17 + Android SDK
│   ├── api/                     # mock REST + WebSocket (zero dependências)
│   └── compose.yaml
├── docs/
│   ├── 01-avaliacao-layout.md
│   ├── 02-plano.md
│   ├── 03-docker.md
│   ├── 04-design-v31.md
│   └── 05-design-v32.md
└── README.md
```

## Stack

Kotlin · Compose · Material 3 · MVVM + StateFlow · Hilt · Retrofit/OkHttp · WebSocket · FCM · Room ·
WorkManager · Navigation Compose · Coil · Photo Picker · Gradle KTS · **minSdk 26**.
