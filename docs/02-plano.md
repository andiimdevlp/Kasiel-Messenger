# Kasiel Messenger — plano de produto e arquitetura

Repositório: <https://github.com/andiimdevlp/Kasiel-Messenger>
Stack definida: Kotlin · Jetpack Compose · Material 3 · MVVM · Hilt · Retrofit/OkHttp · WebSocket ·
FCM · Room · Coroutines/Flow · WorkManager · Navigation Compose · Coil · Photo Picker · Gradle KTS ·
minSdk 26.

Este documento cobre o que o briefing não fecha: backend, contrato de mensagens, offline, segurança,
notificações, testes, CI e fases. A avaliação visual está em
[`01-avaliacao-layout.md`](01-avaliacao-layout.md).

---

## 1. Escopo

### MVP (v1.0)

- login por telefone + OTP (mock em desenvolvimento);
- perfil (nome, foto, bio);
- conversa 1:1 e grupo, texto;
- mídia: foto, documento, localização, contato;
- recibos de entrega/leitura, "digitando", presença;
- enquete simples;
- busca;
- notificações com resposta inline;
- offline com fila de envio;
- tema claro e escuro;
- bloqueio por PIN.

### Fora do MVP (decidido)

- chamadas de voz/vídeo (o layout já respeita);
- E2EE (adiada para a v2 — seção 8);
- backup em nuvem;
- multi-conta;
- bots/canais;
- web/desktop.

### Depois

- figurinhas, áudio, GIF;
- E2EE;
- exportação de dados e backup;
- temas por conversa e wallpaper;
- tablets/foldables (layout adaptativo).

---

## 2. Decisões

### 2.1 Fechadas

| # | Decisão | Escolha | Consequência |
| --- | --- | --- | --- |
| D1 | **Backend** | **Ktor + Postgres + S3**, monolito modular, sem Redis no MVP | um único serviço para operar; contrato compartilhado com o app |
| D2 | **E2EE** | **Adiada para a v2**; TLS + criptografia em repouso | schema já prevê `ciphertext`; push pode ter prévia |
| D3 | **SMS** | **Integração adiada**; OTP do mock (`428310`) em desenvolvimento | login real fica bloqueado até o provedor ser escolhido |
| D4 | **Distribuição** | **Google Play** (público com GMS) | FCM é o push padrão; HMS sai do escopo |
| D5 | **Grupo** | 256 participantes | suficiente para o público do app |
| D6 | **Mídia** | 25 MB por arquivo, S3/MinIO | sem retenção automática no MVP |
| D7 | **Dispositivos** | 1 celular no MVP | schema com `deviceId` para crescer depois |

### 2.2 Backend: por que Ktor

Para "fácil manutenção", o critério não é a linguagem: é **quantas peças você opera**.

- **Uma linguagem, um time.** App e servidor em Kotlin. DTOs e regras de contrato podem viver em um
  módulo `:contract` compartilhado (ou gerados de um OpenAPI), eliminando a classe de bug em que o
  app espera um campo e o servidor manda outro.
- **Um deploy.** Um container `api` (Ktor) + Postgres gerenciado + bucket S3. Sem Redis, sem fila,
  sem microserviço no MVP. Presença e digitando cabem no WebSocket; quando doer, entra Redis.
- **Um lugar para migrar.** Flyway versiona o schema; o Dockerfile é o mesmo do ambiente local.
- **Backup e patch de banco** ficam com o provedor (Neon, Supabase, RDS ou similar), que é a parte
  chata de operar.
- **Custo operacional estimado no MVP:** ~2 h/mês (deploy, backup, alerta), contra ~8 h/mês de uma
  stack com Redis + workers + storage próprio.

Estrutura recomendada (monolito modular, não microserviços):

```
backend/
├── api/          rotas REST, WebSocket, validação
├── domain/       entidades, casos de uso, regras de ordenação/recibo
├── infra/        Postgres (Exposed), S3, SMS provider, FCM
└── contract/     DTOs e eventos compartilhados com o app
```

Alternativa legítima: **Supabase** (Postgres + Auth + Storage + Realtime) reduz o ops a quase zero,
mas o realtime é "mudança de tabela", não um protocolo de chat com `seq`/recibo; você acabaria
escrevendo a mesma lógica de qualquer forma, com lock-in maior. Firebase tem o mesmo problema e
cobra por leitura. Ktor é a escolha de menor manutenção **para este protocolo**.

O que **não** fazer agora: microserviços, Kafka, Redis, Kubernetes, GraphQL. Nada disso resolve um
problema que o MVP tenha.

### 2.3 Abertas

| # | Decisão | Quando precisa ser fechada |
| --- | --- | --- |
| D3 | provedor de SMS (Twilio, Zenvia, MessageBird, SNS) | antes do primeiro usuário real; hoje o mock cobre |
| D8 | contatos (agenda com opt-in x só usuários do app) | fase 2 |
| D9 | publicação: Play Store x APK/GitHub Releases | fase 5 |
| D10 | nome do pacote (`com.kasiel.messenger` está livre?) | antes do primeiro commit de código |


---

## 3. Validação da stack

A stack está correta para o objetivo. Pontos de atenção concretos:

### Kotlin + Compose + Material 3

- Kotlin 2.x com o plugin `org.jetbrains.kotlin.plugin.compose` (o compiler plugin agora acompanha o
  Kotlin; não usar mais `composeOptions.kotlinCompilerExtensionVersion`).
- Compose BOM para alinhar versões; `material3` estável.
- **Não usar dynamic color** por padrão: o verde do wallpaper destruiria a identidade teal. Oferecer
  como opção em Ajustes, desligada.
- Tema próprio: `ColorScheme` claro/escuro + `Typography` com Inter (OFL) empacotada. A HarmonyOS
  Sans do mockup exige verificar a licença antes de embutir no APK; o caminho seguro é Inter.

### minSdk 26 (Android 8.0)

Escolha boa e suficiente. Consequências que precisam estar no código:

| Tema | Efeito em API 26 |
| --- | --- |
| `java.time` | precisa de **core library desugaring** (`isCoreLibraryDesugaringEnabled = true`) |
| Notificações | canais obrigatórios desde 26 — criar IDs definitivos agora |
| Ícone adaptativo | obrigatório para consistência; `mipmap-anydpi-v26` |
| Splash | `androidx.core:core-splashscreen` para o backport |
| Photo Picker | `PickVisualMedia` funciona abaixo de 33 com fallback automático (sem permissão de storage no 33+) |
| `POST_NOTIFICATIONS` | só existe a partir de 33; pedir condicionalmente |
| Mídia | `READ_MEDIA_IMAGES` (33+) x `READ_EXTERNAL_STORAGE` (≤32) |
| Back | predictive back a partir de 33; não bloquear `OnBackPressedDispatcher` |
| FCM | exige Google Play Services — ver D4 |

### Hilt

- `@HiltAndroidApp`, KSP (não kapt).
- WorkManager: `HiltWorkerFactory` + `Configuration.Provider` na `Application` e **remover** o
  `WorkManagerInitializer` padrão do manifest, senão o worker não recebe dependências.
- `@HiltViewModel` + `hiltViewModel()` na navegação.
- Escopos: `@Singleton` para OkHttp/Room/DataStore; `@ViewModelScoped` para casos de uso de tela.

### Room

- KSP, `exportSchema = true`, schema versionado em `schemas/`.
- Migrations testadas (`MigrationTestHelper`); `fallbackToDestructiveMigration` só em debug.
- Índices obrigatórios: `messages(conversationId, seq)`, `messages(clientMessageId)` único,
  `conversations(updatedAt)`, `outbox(status, createdAt)`.
- Fonte única de verdade: telas leem `Flow` do Room, nunca direto da rede.
- Paginação de mensagens: `PagingSource` + `RemoteMediator`, ou cursor manual. Para chat, cursor
  manual costuma ser mais simples e evita "pulo" ao prepend; escolher um e documentar.

### Retrofit + OkHttp

- **Um** `OkHttpClient` compartilhado entre REST e WebSocket (pool, DNS, TLS, interceptors).
- `Authenticator` para refresh de token com *single-flight* (evitar 10 refreshes simultâneos).
- Timeouts: connect 10s, read 30s, write 30s; upload de mídia com timeout maior.
- Logging só em debug (`HttpLoggingInterceptor`), com redaction de `Authorization`.
- `MockWebServer` nos testes de contrato.

### WebSocket

OkHttp dá o transporte, não a resiliência. Implementar:

- heartbeat ping a cada 30s e timeout de 10s;
- reconexão com backoff exponencial 1s → 60s + jitter;
- reconexão ao voltar do background (`ProcessLifecycleOwner`) e ao recuperar rede
  (`ConnectivityManager.NetworkCallback`);
- retomada por cursor (`sync?cursor=`), não por "última mensagem na tela";
- sem envio de mensagem pelo WS no MVP: **envio por REST** (idempotente, fácil de repetir) e WS só
  para receber/presença/digitando. Isso simplifica a fila offline.
- `callbackFlow` + `SupervisorJob`; fechar socket em `onStop` se o app não for de chat.

### FCM

- Mensagem **data-only** + notificação montada no cliente (`MessagingStyle`) para controlar
  agrupamento, resposta inline e privacidade da prévia.
- Serviço: `FirebaseMessagingService.onMessageReceived` + `onNewToken` (registrar no backend).
- Canais (API 26+): `messages` (alta importância), `messages_silent` (baixa), `groups`; nunca mudar
  a importância de um canal já criado.
- Resposta inline: `RemoteInput` + `PendingIntent` imutável; a resposta entra na outbox.
- Não confiar no payload para E2EE futuro; push será só "tem mensagem nova", com conteúdo cifrado
  ou omitido.

### WorkManager

- `OutboxWorker` (envio/retry), `MediaUploadWorker` (progresso), `SyncWorker` (fallback periódico de
  15 min), `TokenRefreshWorker`.
- Constraints: `NetworkType.CONNECTED`; backoff exponencial; unique work por conversa/mensagem.
- Não usar WorkManager para tempo real — ele é o plano B.

### Navigation Compose

- Rotas type-safe (`@Serializable`), grafo aninhado por feature.
- Deep link `kasiel://chat/{conversationId}` (push e links externos).
- Back stack previsível: home → chat → perfil; chat não deve empilhar conversas.
- Predictive back: não interceptar sem necessidade.

### Coil 3

- `coil-compose` + `coil-network-okhttp` (reusa o client).
- Cache de memória 25%, disco 2%; thumbnails no servidor; `crossfade` curto.
- Placeholder/blurhash para mídia ainda não baixada.

### Photo Picker

- `PickMultipleVisualMedia` com `maxItems`; sem permissão de storage no 33+.
- Fallback em API ≤ 32 já é tratado pelo contrato.
- HEIC: converter/decodificar; EXIF: remover antes do upload.

---

## 4. Arquitetura

### Módulos

Começar com 8 e crescer só se doer:

```
:app
:core:designsystem     tema, tokens, componentes
:core:model            modelos de domínio (sem Android)
:core:database         Room, entities, DAOs, migrations
:core:network          Retrofit, DTOs, WS client, auth interceptor
:core:data             repositórios, sync, outbox
:feature:auth          login, OTP, perfil inicial
:feature:chat          lista, conversa, composer, mídia
:feature:settings      ajustes, perfil, grupos, notificações
```

Regra de dependência: `feature → core`; `core:data → database/network/model`; nada de feature
dependendo de feature. `:app` só monta navegação e DI.

### MVVM + UDF

```
UI (Compose) ──eventos──▶ ViewModel ──▶ UseCase/Repository ──▶ Room
     ▲                        │                                  │
     └──── StateFlow<UiState> ◀┘◀──────── Flow (fonte única) ◀────┘
```

- `UiState` imutável por tela; `StateFlow` exposto com `stateIn(WhileSubscribed(5_000))`.
- Eventos one-shot (snackbar, navegação) em `Channel`/`SharedFlow`, nunca no estado.
- Erros modelados: `sealed interface AppError` (Network, Auth, NotFound, RateLimit, Server, Unknown).
- Sem `LiveData`, sem `GlobalScope`, sem `runBlocking` em produção.
- ViewModel não conhece Android Context; repositório não conhece Compose.

### Estrutura de pacote

```
com.kasiel.messenger
├── app/            Application, MainActivity, navigation
├── core/
│   ├── designsystem/
│   ├── model/
│   ├── database/
│   ├── network/
│   └── data/
└── feature/
    ├── auth/
    ├── chat/
    └── settings/
```

---

## 5. Modelo de dados

### Room (cliente)

```kotlin
@Entity(tableName = "conversations")
data class ConversationEntity(
    @PrimaryKey val id: String,
    val kind: String,              // direct | group
    val title: String?,            // null em direct
    val avatarUrl: String?,
    val lastMessageAt: Long,
    val lastMessagePreview: String?,
    val unreadCount: Int,
    val mutedUntil: Long?,
    val pinned: Boolean,
    val archived: Boolean,
    val lastSeq: Long,
)

@Entity(
    tableName = "messages",
    indices = [
        Index("conversationId", "seq"),
        Index(value = ["clientMessageId"], unique = true),
    ],
)
data class MessageEntity(
    @PrimaryKey val id: String,          // servidor; local usa clientMessageId
    val clientMessageId: String,
    val conversationId: String,
    val senderId: String,
    val type: String,                    // text | image | file | location | contact | poll | system
    val body: String?,
    val attachmentJson: String?,
    val replyToId: String?,
    val seq: Long?,                      // null enquanto pendente
    val status: String,                  // PENDING | SENT | DELIVERED | READ | FAILED
    val createdAt: Long,
    val editedAt: Long?,
    val deletedAt: Long?,
    val localPath: String?,              // mídia ainda não enviada
)

@Entity(tableName = "outbox")
data class OutboxEntity(
    @PrimaryKey val id: String,
    val op: String,                      // SEND_MESSAGE | EDIT | DELETE | READ | UPLOAD
    val payloadJson: String,
    val status: String,                  // QUEUED | RUNNING | FAILED
    val attempts: Int,
    val nextAttemptAt: Long,
    val createdAt: Long,
)

@Entity(tableName = "users")
data class UserEntity(
    @PrimaryKey val id: String,
    val phone: String,
    val name: String,
    val bio: String?,
    val avatarUrl: String?,
    val lastSeenAt: Long?,
    val isBlocked: Boolean,
)
```

Mídia fora do banco: arquivo em `filesDir/media/<hash>`, caminho na entidade. Nunca `BLOB`.

### Contrato REST (mínimo)

| Método | Rota | Função |
| --- | --- | --- |
| POST | `/v1/auth/otp` | envia código; devolve `challengeId`, `expiresAt` |
| POST | `/v1/auth/verify` | valida; devolve `accessToken`, `refreshToken`, `user` |
| POST | `/v1/auth/refresh` | rotaciona tokens |
| GET | `/v1/me` | perfil |
| PATCH | `/v1/me` | nome, bio, foto |
| GET | `/v1/conversations` | lista com cursor |
| POST | `/v1/conversations` | cria 1:1 ou grupo |
| GET | `/v1/conversations/{id}/messages?before=&after=&limit=` | histórico |
| POST | `/v1/conversations/{id}/messages` | envia (idempotente por `clientMessageId`) |
| PATCH | `/v1/messages/{id}` | edita |
| DELETE | `/v1/messages/{id}` | apaga para todos |
| POST | `/v1/conversations/{id}/read` | recibo de leitura até `seq` |
| POST | `/v1/attachments` | URL pré-assinada de upload |
| GET | `/v1/sync?cursor=` | delta de conversas/mensagens |
| GET/POST | `/v1/polls` | enquete e voto |

Erros: `application/problem+json` (`type`, `title`, `status`, `detail`, `code`), `code` estável para
o app mapear mensagem.

### WebSocket

`wss://…/v1/ws?token=…` (ou primeiro frame de auth). Envelope:

```json
{ "v": 1, "type": "message.new", "eventId": "evt_01", "ts": 1765000000000, "data": { } }
```

Eventos servidor → cliente: `message.new`, `message.updated`, `message.deleted`, `receipt.read`,
`typing`, `presence`, `conversation.updated`, `poll.updated`.

Cliente → servidor (mínimo): `typing`, `ping`. Envio de mensagem é REST.

Regras:

- `eventId` para deduplicar entre reconexões;
- `seq` monotônico por conversa para ordenar;
- gap → `GET /messages?after=lastSeq`;
- typing com TTL de 5s e throttle de 3s;
- presença só para contatos que o usuário permite.

---

## 6. Pipeline de envio (offline first)

```
usuário toca enviar
  └─▶ ChatRepository.send(text)
        ├─ grava Message(status=PENDING, clientMessageId=UUID) no Room
        ├─ grava Outbox(SEND_MESSAGE)
        └─ UI já mostra a bolha (local echo)

OutboxWorker / gatilho online
  ├─ POST /messages {clientMessageId, ...}
  ├─ 200 → grava id/seq do servidor, status=SENT, remove outbox
  ├─ 409 → já existe (idempotência): trata como sucesso
  ├─ 4xx → status=FAILED, erro exibido, sem retry automático
  └─ 5xx/timeout → backoff 1s,2s,4s… máx 5 tentativas; depois FAILED com "Tentar novamente"

WS message.new (outros dispositivos)
  └─ upsert por id; se clientMessageId já existe, concilia em vez de duplicar
```

Detalhes que evitam bugs clássicos:

- **Idempotência**: `clientMessageId` único no servidor; retry nunca duplica.
- **Ordem**: ordenar por `seq`; pendentes por `createdAt` no fim.
- **Conciliação**: eco do próprio servidor não cria segunda bolha.
- **Relógio**: usar hora do servidor para `createdAt`; hora local só para otimismo.
- **Falha de mídia**: mensagem com texto + anexo só é SENT quando o upload conclui; senão PENDING
  com progresso.
- **Logout**: limpar Room, mídia local, tokens e cancelar workers.

---

## 7. Sincronização

- `GET /sync?cursor=` devolve `changes` (conversas e mensagens) + `nextCursor` opaco.
- Sync ao abrir o app, ao reconectar, ao voltar do background e a cada 15 min (WorkManager).
- Cursor por usuário; nunca por dispositivo (simplifica multi-dispositivo futuro).
- Conflito: servidor vence em mensagens; cliente vence em rascunhos (locais).
- Deleção: tombstone (`deletedAt`) para não ressuscitar em sync.

---

## 8. Segurança e privacidade

### Autenticação

- OTP por SMS; sem senha.
- **D3: a integração com o provedor de SMS está adiada.** Em desenvolvimento, o app fala com o mock
  e usa o código fixo `428310`. O código do app nasce atrás de uma interface `OtpSender`, para trocar
  o mock por Twilio/Zenvia sem tocar na tela.
- Quando o provedor entrar, o único trabalho é implementar `OtpSender` no backend, configurar o
  template da mensagem e o hash do SMS Retriever. Nada muda no app.
- Access token JWT curto (15 min) + refresh rotativo (30 dias) com detecção de reuso.
- Armazenamento: `DataStore` com valor cifrado por chave do **Android Keystore** (AES-GCM).
  `EncryptedSharedPreferences` está depreciado — não usar em código novo.
- Logout remoto invalida refresh tokens no servidor.

### E2EE (D2 — adiada para a v2)

A decisão está tomada: **o MVP não terá E2EE**. Isso permite busca no servidor, prévia na
notificação e recuperação de histórico sem uma cerimônia de chaves. O schema já nasce com
`ciphertext` e `contentType` opcionais para não exigir migração destrutiva na v2.

| Opção | Esforço | Quando faz sentido |
| --- | --- | --- |
| TLS + criptografia em repouso (escolhida no MVP) | baixo | lançamento, busca e push com prévia |
| Signal Protocol (libsignal) | alto | v2, 1:1; grupos por sender keys |
| MLS (RFC 9420) | muito alto | v3, se grupos forem o centro do produto |

Não anunciar E2EE antes de implementar. No material de marketing, "criptografado em trânsito e em
repouso" — não "ponta a ponta".

### Outros

- PIN de bloqueio: hash Argon2/PBKDF2 no Keystore, timeout configurável, biometria opcional.
- `FLAG_SECURE` opcional para bloquear screenshot (Ajustes → Privacidade).
- Backup Android: `android:allowBackup="false"` + `dataExtractionRules` excluindo tokens e mídia.
- Network security config: só HTTPS, sem cleartext (exceto debug para o mock local).
- Logs: nunca logar telefone, token, conteúdo de mensagem; `Timber` + redaction.
- LGPD: base legal, retenção, exportação, exclusão de conta em até 30 dias, DPO, termos e política.
- Permissões: sem `READ_SMS`/`RECEIVE_SMS` (política da Play) — usar SMS Retriever/User Consent.

---

## 9. Notificações

- Canal `messages` (importância alta, som/vibração), `messages_silent` (baixa, para conversas
  silenciadas), `groups`.
- `MessagingStyle` com `Person`, histórico curto, `setGroup` por conversa e summary geral.
- Resposta inline (`RemoteInput`) → outbox; marcar como lida ao responder.
- Prévia configurável (S17): nome + texto, só nome, ou "Nova mensagem".
- Agrupar por conversa; badge de não lidas; dismiss ao abrir o chat.
- Android 13+: pedir `POST_NOTIFICATIONS` no momento certo (depois do primeiro contato), com tela
  explicativa e CTA para configurações se negado.
- Não notificar a própria mensagem nem conversa aberta.
- FCM atrasado em OEMs (Xiaomi, Samsung): documentar limitações e testar em aparelho real; fallback
  é o WS em foreground + sync periódico. Público tem GMS, então **HMS/Huawei está fora do escopo**.

---

## 10. Testes e qualidade

| Camada | Ferramenta | O que cobre |
| --- | --- | --- |
| Unit | JUnit5 + MockK + Turbine | ViewModel, repositório, outbox, backoff |
| Contrato | MockWebServer | serialização, erros, refresh de token |
| Banco | Room `MigrationTestHelper` | migrações e índices |
| UI | Compose test + Robolectric | fluxos de login, envio, falha |
| Visual | Roborazzi (ou Paparazzi) | tema claro/escuro, estados, regressão |
| Performance | Macrobenchmark + Baseline Profile | startup, scroll do chat |
| Manual | matriz de aparelhos | API 26, 29, 33, 35; OEMs |

Qualidade estática: ktlint + detekt + Android Lint no CI; `-Werror` para warnings do compilador.

---

## 11. Repositório, versionamento e CI

### Repositório

O remoto responde vazio (nenhum branch) e a página pública retorna 404: é **privado e ainda sem
commits**. Estrutura inicial proposta:

```
Kasiel-Messenger/
├── .github/workflows/ci.yml
├── .github/workflows/release.yml
├── app/                        # módulo Android (quando o código nascer)
├── core/
├── feature/
├── design/                     # SVG, renders, tokens
├── docs/
├── docker/                     # ambiente de desenvolvimento
├── gradle/libs.versions.toml
├── build.gradle.kts
└── settings.gradle.kts
```

Branches: `main` protegida (PR + CI verde); `release/x.y` para estabilização (o Kasiel-Player usa
`Release` — manter o mesmo nome se quiser consistência de família). Commits convencionais
(`feat:`, `fix:`, `chore:`), tags `vX.Y.Z`.

### Versionamento

- `versionName` semântico: `1.0.0`.
- `versionCode` = `MAJOR*10000 + MINOR*100 + PATCH` (10000, 10100, …).
- Release assinada com keystore fora do repositório (secrets do Actions), SHA-256 publicado junto.

### CI (GitHub Actions)

- `ci.yml` (PR/push): JDK 17, cache Gradle, `assembleDebug`, `testDebugUnitTest`, `lintDebug`,
  detekt/ktlint. Roda em container ou direto (mais rápido); o Docker fica para paridade local.
- `release.yml` (tag `v*`): `bundleRelease` + `assembleRelease`, assinatura, artefato e GitHub
  Release com checksums; opcional upload para Play internal track.
- Repo privado: atenção ao limite de minutos; cache agressivo de Gradle e `concurrency` cancelando
  builds antigos.

---

## 12. Roadmap

| Fase | Duração | Entrega | Critério de aceite |
| --- | --- | --- | --- |
| 0 — Fundação ✅ | concluída | repo, Docker, CI, v3.1 aplicado (tema/tokens/navegação), design system | app abre, navega, tema claro/escuro, CI verde |
| 1 — Login e perfil ✅ | concluída | OTP contra o mock, sessão cifrada, perfil, contatos | login com `428310`, sessão persistida; troca de provedor isolada |
| 2 — Chat 1:1 ✅ | concluída | home, conversa, texto, tempo real, offline, recibos | enviar/receber em modo avião, sem duplicar |
| 3 — Mídia e grupos | 2 semanas | foto/doc/localização, grupos, enquete | upload com progresso, grupo com 3+ membros |
| 4 — Push e polimento | 1,5 semana | FCM, inline reply, busca, PIN, ajustes | notificação com app fechado, resposta inline |
| 5 — Release | 1 semana | acessibilidade, performance, baseline profile, APK assinado | checklist da seção 7 do layout + testes em API 26/35 |
| 6 — SMS real | 0,5 semana | `OtpSender` no backend + SMS Retriever | login com número real; depende de D3 |

Total estimado: **8–9 semanas** para uma pessoa até o release (sem a fase 6); 5–6 com duas.

A fase 6 pode rodar em paralelo assim que o provedor for escolhido — é a única peça que impede
usuários reais de entrar, e ela não bloqueia o desenvolvimento do app.

---

## 13. Riscos

| Risco | Impacto | Mitigação |
| --- | --- | --- |
| SMS real adiado (D3) | ninguém entra no app | mock em dev; fase 6 isolada atrás de `OtpSender`; não divulgar antes |
| Backend atrasar (D1) | bloqueia fase 2 | Ktor definido; mock cobre o app até lá |
| Doze/OEMs agressivos (Xiaomi, Samsung) | mensagens atrasadas | FCM prioridade alta + sync + orientação ao usuário |
| E2EE superdimensionada | atrasa release | adiada para v2 com schema pronto |
| Mídia sem CDN | lentidão e custo | S3/MinIO + thumbnails + cache |
| Política da Play (SMS/contatos) | rejeição | SMS Retriever, sem READ_SMS; justificar contatos |
| APK grande | adoção | R8, sem libs pesadas, baseline profile; meta < 15 MB |
| LGPD | multa/reputação | exclusão, exportação, retenção, termos |

---

## 14. Decisões que ainda dependem do dono do produto

1. Provedor de SMS e quando ligar a fase 6 (D3).
2. Contatos: agenda com opt-in ou só usuários do app (D8).
3. Publicação na Play Store ou APK/GitHub Releases (D9).
4. Nome do pacote: `com.kasiel.messenger` está livre? (D10)
5. Grupo máximo e limite de mídia continuam 256 / 25 MB — confirmar se muda.
