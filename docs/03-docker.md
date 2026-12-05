# Ambiente de desenvolvimento com Docker

Objetivo: **um comando para subir o backend de desenvolvimento** e **um container para compilar o
app**, sem instalar Android SDK na máquina e sem depender de um backend real na fase 1.

O que já está funcionando e testado:

| Peça | Arquivo | Estado |
| --- | --- | --- |
| Mock API REST + WebSocket | `docker/api/server.mjs` | validado (OTP, conversas, envio idempotente, typing, push) |
| Imagem da API | `docker/api/Dockerfile` | buildada e rodando (healthcheck OK) |
| Imagem de build Android | `docker/android/Dockerfile` | buildada e verificada (JDK 17.0.21, platform 35, build-tools 35.0.0, 1,48 GB) |
| Orquestração | `docker/compose.yaml` | `config` validado |
| Teste de fumaça do WS | `docker/api/test-ws.mjs` | passa contra processo local e container |

---

## 1. Subir o backend de desenvolvimento

```bash
docker compose -f docker/compose.yaml up -d api
curl http://localhost:8085/health
```

> A porta do host é **8085** (e não 8080) porque 8080 já estava ocupada nesta máquina pelo relay do
> WSL. Para trocar, edite `ports` no `compose.yaml`.

Saída esperada: `{"status":"ok","service":"kasiel-mock-api"}`.

O mock tem estado em memória e reinicia zerado a cada `restart`. Ele **não** é produção: OTP fixo
`428310`, token `mock.<userId>`, upload não persistido.

### Fluxo de teste manual

```bash
# 1. pede código
curl -s -X POST localhost:8085/v1/auth/otp \
  -H 'content-type: application/json' \
  -d '{"phone":"+55 11 98765-4321"}'

# 2. valida (use o debugCode devolvido)
curl -s -X POST localhost:8085/v1/auth/verify \
  -H 'content-type: application/json' \
  -d '{"challengeId":"<id>","code":"428310"}'

# 3. lista conversas
curl -s localhost:8085/v1/conversations -H 'authorization: Bearer mock.u_lucas'

# 4. envia mensagem (idempotente por clientMessageId)
curl -s -X POST localhost:8085/v1/conversations/c_ana/messages \
  -H 'authorization: Bearer mock.u_lucas' \
  -H 'content-type: application/json' \
  -d '{"clientMessageId":"'$(uuidgen)'","type":"text","body":"Olá"}'
```

WebSocket: `ws://localhost:8085/v1/ws?token=mock.u_lucas`.

Teste automatizado do protocolo:

```bash
node docker/api/test-ws.mjs
# contra container:
BASE=http://localhost:8085 node docker/api/test-ws.mjs
```

Cobre: handshake, `hello`, `typing`, `message.new` para o outro participante, ausência de eco para
o remetente.

### Usuários semeados

| id | nome | telefone | token |
| --- | --- | --- | --- |
| `u_lucas` | Lucas Silva | +55 11 98765-4321 | `mock.u_lucas` |
| `u_ana` | Ana Lima | +55 11 98765-1234 | `mock.u_ana` |
| `u_pedro` | Pedro Costa | +55 11 99999-0001 | `mock.u_pedro` |
| `u_marina` | Marina | +55 11 99999-0002 | `mock.u_marina` |

Conversas: `c_ana` (1:1) e `c_familia` (grupo).

---

## 2. Compilar o app no container

O container monta a raiz do repositório em `/workspace` e guarda o Gradle em volume nomeado.

```bash
# shell interativo
docker compose -f docker/compose.yaml --profile build run --rm android

# dentro do container
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Ou direto:

```bash
docker compose -f docker/compose.yaml --profile build run --rm android \
  ./gradlew :app:assembleDebug --no-daemon
```

Observações:

- A **primeira** build baixa SDK + dependências (~1,5 GB) e leva vários minutos; as seguintes usam
  o volume `gradle-cache`.
- O módulo `:app` ainda não existe — o comando falha até o projeto Android ser criado. Até lá o
  perfil serve para validar a imagem: `docker compose ... run --rm android` abre o bash e
  `sdkmanager --list_installed` mostra platform 35 e build-tools 35.0.0.
- Versões do SDK são `build-args` (`ANDROID_API`, `BUILD_TOOLS`, `CMDLINE_TOOLS`) — quando o projeto
  subir para API 36, muda-se um número no compose.
- No Linux, arquivos criados pelo container ficam com dono `root` no bind mount. Duas saídas:
  rodar com `--user "$(id -u):$(id -g)"` ou aceitar e corrigir com `chown`. No Windows não há esse
  problema.
- A imagem não tem emulador. Para rodar o app, instale o APK em um aparelho físico ou use o
  emulador do host.

---

## 3. Como o app fala com o mock

| Cenário | URL base |
| --- | --- |
| Emulador Android, API no host | `http://10.0.2.2:8085` |
| Aparelho físico na mesma rede | `http://<IP-da-máquina>:8085` |
| Aparelho via USB | `adb reverse tcp:8085 tcp:8085` → `http://127.0.0.1:8085` |

Configurar em `BuildConfig`/`buildConfigField`, com `debug` apontando para o mock e `release` para
o backend real. Para HTTP em debug, é preciso `android:usesCleartextTraffic` **só no manifest de
debug** (ou `network_security_config` com domínio liberado); release continua só HTTPS.

Exemplo de `network_security_config` de debug:

```xml
<network-security-config>
    <domain-config cleartextTrafficPermitted="true">
        <domain includeSubdomains="true">10.0.2.2</domain>
        <domain includeSubdomains="true">127.0.0.1</domain>
        <domain includeSubdomains="true">localhost</domain>
    </domain-config>
</network-security-config>
```

---

## 4. O que o mock cobre (e o que não cobre)

Cobre o suficiente para o app nascer:

- OTP → tokens → perfil;
- lista de conversas com não lidas;
- histórico paginado (`before`/`after`);
- envio idempotente com `seq` e `createdAt`;
- recibo de leitura e `typing`;
- push de `message.new` por WebSocket, filtrado por participante;
- `sync?cursor=` para delta;
- stub de upload pré-assinado.

Não cobre: autenticação real, persistência, grupos com permissões, enquetes, presença completa,
rate limit, TLS, E2EE. Para a fase 2, o mock é substituído pelo backend (D1 do plano).

---

## 5. Próximos serviços no Compose

Quando o backend real entrar, o `compose.yaml` cresce sem mudar o fluxo:

```yaml
  postgres:
    image: postgres:16-alpine
    environment:
      POSTGRES_DB: kasiel
      POSTGRES_USER: kasiel
      POSTGRES_PASSWORD: kasiel
    ports: ["5432:5432"]
    volumes: [pgdata:/var/lib/postgresql/data]

  minio:
    image: minio/minio
    command: server /data --console-address ":9001"
    environment:
      MINIO_ROOT_USER: kasiel
      MINIO_ROOT_PASSWORD: kasiel123
    ports: ["9000:9000", "9001:9001"]
    volumes: [miniodata:/data]

volumes:
  pgdata:
  miniodata:
```

Redis entra quando houver presença/fila; Mailhog, se houver login por e-mail.

---

## 6. Problemas comuns

| Sintoma | Causa | Correção |
| --- | --- | --- |
| `port is already allocated` | 8085 ocupado | mude o mapeamento para `8086:8080` e ajuste a URL |
| app não conecta no emulador | usou `localhost` | use `10.0.2.2` |
| `CLEARTEXT communication not permitted` | falta config de debug | ver seção 3 |
| build Android lenta | primeira execução | normal; cache no volume |
| `sdkmanager: command not found` | imagem não buildada | `docker compose build android` |
| arquivos com dono root (Linux) | container roda como root | `--user` ou `chown` |
| WebSocket fecha em 30s | heartbeat | o mock manda ping; cliente deve responder pong |

---

## 7. Por que não usar Docker no CI do app

O CI do GitHub roda o build Android direto no runner (mais rápido e com cache nativo do
`actions/setup-java` + `gradle/actions/setup-gradle`). O Docker é para **paridade local** e para
quem não quer instalar SDK. Os dois usam as mesmas versões de JDK (17) e SDK, então o resultado é o
mesmo.
