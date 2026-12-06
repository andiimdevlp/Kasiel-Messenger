# Fase 5 — backend Ktor (MVP)

Status: **MVP funcional e validado com o app** em 06/12/2026.

O app deixou de depender só do mock Node: o backend em Ktor implementa o mesmo contrato e foi
exercitado pelo APK de debug (login, conversas, WebSocket, envio e recebimento).

---

## 1. Stack

- Kotlin 2.3.21 + Ktor 3.6.2 (Netty).
- kotlinx.serialization, WebSockets, ContentNegotiation, StatusPages, CallLogging.
- Estado **em memória** nesta etapa (Postgres/S3 ficam para o próximo passo).
- Tokens de desenvolvimento `mock.<userId>`; OTP fixo `428310`.

## 2. Endpoints

| Grupo | Rotas |
| --- | --- |
| Auth | `POST /v1/auth/otp`, `POST /v1/auth/verify` |
| Perfil | `GET /v1/me`, `PATCH /v1/me`, `GET /v1/contacts` |
| Conversas | `GET/POST /v1/conversations` |
| Mensagens | `GET/POST /v1/conversations/{id}/messages`, `POST .../read`, `POST .../vote`, `POST .../typing` |
| Anexos | `POST /v1/attachments`, `PUT/GET /mock-upload/{key...}` |
| Push | `POST /v1/push/token` |
| Tempo real | `GET /v1/ws?token=mock.<id>` (`message.new`, `message.updated`, `receipt.read`, `typing`) |
| Saúde | `GET /health` |

## 3. Rodar

```bash
./gradlew -p backend run          # porta 8085
./gradlew -p backend test         # 3 testes de integração
./gradlew -p backend installDist  # distribuição em build/install
```

O app de debug aponta para `http://10.0.2.2:8085/`; basta parar o mock Node e subir o Ktor.

Docker (imagem multi-stage em `backend/Dockerfile`):

```bash
docker build -t kasiel-backend backend
docker run --rm -p 8085:8085 kasiel-backend
```

> A imagem não foi construída nesta máquina porque o Docker estava indisponível; o `installDist`
> foi validado localmente.

> **Armazenamento:** o backend usa disco local por padrão; o S3 está pronto atrás da mesma
> interface. Veja [`16-storage.md`](16-storage.md).

## 4. Testes e verificação

| Verificação | Resultado |
| --- | --- |
| `backend test` | **3/3**, 0 falhas |
| login contra Ktor | OTP 201 → verify 200 |
| conversas | `GET /v1/conversations` 200 |
| WebSocket | `101 Switching Protocols` |
| envio | `POST .../messages` 201 + bolha na UI |
| recebimento | mensagem da Ana cheguei por WS |
| anexo | POST + PUT + GET cobertos nos testes |
| enquete | voto coberto nos testes |
| CI no GitHub | run #23 verde (backend 3 + Android 18) |

## 5. Limitações

1. Persistência em JSON local (`data/state.json`) + uploads em disco; ainda não é Postgres.
2. Sem Postgres, S3, JWT real, refresh token ou rate limit.
3. OTP fixo; nenhum SMS real.
4. Sem presença/typing persistidos e sem recibos por dispositivo.
5. Sem Docker Compose integrado e sem observabilidade de produção.
6. `mock-upload` sem expiração/assinatura real.

## 6. Próximos passos

1. Postgres + Exposed/Flyway e S3 pré-assinado.
2. JWT/refresh e OTP por SMS real.
3. Testes de WebSocket e reconexão no backend.
4. Docker Compose com backend + banco + storage.
5. Apontar release para o backend de produção.
