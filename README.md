# Kasiel Messenger

Mensageiro Android nativo da família Kasiel. Kotlin + Jetpack Compose + Material 3, tema teal do
layout v3, offline-first e notificações em tempo real.

> **Status: planejamento.** Este repositório ainda não tem código de app. O que existe aqui é a
> avaliação do layout, o plano de arquitetura e o ambiente de desenvolvimento com Docker (mock API
> funcionando).

- Repositório: <https://github.com/andiimdevlp/Kasiel-Messenger>
- Layout avaliado: `design/kasiel_messenger_layout_v3.svg` (20 telas)
- Renders: `design/renders/`

---

## Documentos

| Documento | O que tem |
| --- | --- |
| [`docs/01-avaliacao-layout.md`](docs/01-avaliacao-layout.md) | Avaliação tela a tela, contrastes medidos, tokens corrigidos, o que falta desenhar |
| [`docs/02-plano.md`](docs/02-plano.md) | Escopo, arquitetura, stack validada, protocolo, offline, segurança, roadmap |
| [`docs/03-docker.md`](docs/03-docker.md) | Como subir o mock, compilar no container, conectar o app |

## Ambiente rápido

```bash
docker compose -f docker/compose.yaml up -d api
curl http://localhost:8085/health
```

Mock REST + WebSocket, sem dependências, OTP fixo `428310` — apenas desenvolvimento.
Detalhes em [`docs/03-docker.md`](docs/03-docker.md).

## Decisões pendentes

Antes da primeira linha de código do app:

1. backend próprio (Ktor) ou terceiro;
2. E2EE no lançamento;
3. push em aparelhos Huawei sem Google Play;
4. provedor de SMS;
5. limites de grupo e de mídia;
6. distribuição: Play Store ou APK/GitHub Releases.

Lista completa e recomendação em [`docs/02-plano.md`](docs/02-plano.md#2-decisões-pendentes-bloqueiam-código).

## Estrutura

```
Kasiel-Messenger/
├── design/
│   ├── kasiel_messenger_layout_v3.svg
│   └── renders/                  # páginas e telas ampliadas
├── docker/
│   ├── android/Dockerfile        # JDK 17 + Android SDK
│   ├── api/                      # mock REST + WebSocket (zero dependências)
│   └── compose.yaml
├── docs/
│   ├── 01-avaliacao-layout.md
│   ├── 02-plano.md
│   └── 03-docker.md
└── README.md
```

## Stack

Kotlin · Compose · Material 3 · MVVM + StateFlow · Hilt · Retrofit/OkHttp · WebSocket · FCM · Room ·
WorkManager · Navigation Compose · Coil · Photo Picker · Gradle KTS · **minSdk 26**.

## Preview

![Home — layout v3](design/renders/page2.png)
