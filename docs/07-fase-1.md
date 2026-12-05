# Fase 1 — sessão, OTP, perfil e contatos

Status: **concluída e verificada em emulador** (API 33) em 05/12/2026.

O app agora autentica contra o mock, guarda a sessão cifrada, restaura ao abrir, busca contatos na
API, edita o perfil e sai da conta sem deixar o fluxo de OTP “preso” no código anterior.

![Login](assets/fase1/01-login.png)
![Contatos](assets/fase1/04-contacts.png)

---

## 1. Módulos novos

| Módulo | Conteúdo |
| --- | --- |
| `:core:network` | Retrofit 3.0.0, OkHttp 5.5.1, kotlinx.serialization 1.13.0, DTOs, `NetworkFactory`, teste com MockWebServer |
| `:core:data` | `TokenStore` (AES/GCM + Android Keystore + DataStore), `AuthRepository`, `ContactsRepository`, `SessionState`, erros amigáveis, Hilt |
| `:feature:auth` | login por telefone, tela de código, validação, estados de erro e dica do código de teste |

No `:app` entraram o `NetworkModule` (interceptor de `Authorization`, timeouts, logging sem token),
`BuildConfig.API_BASE_URL` por build type e o `AndroidManifest` de debug com cleartext liberado.

---

## 2. Fluxo de sessão

```
abertura
  └─ SessionState.Loading
       ├─ TokenStore.load() vazio ─────────────▶ SignedOut → AuthRoute
       └─ token existe ─▶ GET /v1/me
                            ├─ 200 ───────────▶ SignedIn(user)
                            └─ 401/403 ───────▶ limpa token → SignedOut
                            └─ rede ──────────▶ SignedOut (token preservado)

login
  └─ POST /v1/auth/otp ──▶ challengeId ──▶ tela de código
       └─ POST /v1/auth/verify (428310)
            ├─ 200 ─▶ salva tokens cifrados ─▶ SignedIn
            └─ 401/404/410 ─▶ mensagem amigável

logout
  └─ TokenStore.clear() ─▶ SignedOut
       └─ AuthViewModel.reset() ─▶ volta para o passo de telefone (sem código antigo)
```

Persistência verificada: após force-stop e reabertura, o app chamou `GET /v1/me` e entrou direto na
home, sem passar pelo login.

---

## 3. API usada

| Método | Rota | Uso |
| --- | --- | --- |
| POST | `/v1/auth/otp` | pedir código; o mock devolve `428310` em `debugCode` |
| POST | `/v1/auth/verify` | trocar código por `accessToken` + `refreshToken` + usuário |
| GET | `/v1/me` | restaurar sessão e atualizar perfil |
| PATCH | `/v1/me` | salvar nome e bio |
| GET | `/v1/contacts` | lista de contatos (rota nova no mock) |

O mock aceita qualquer telefone e resolve para `u_lucas`; o código é sempre `428310`. Em produção
essa rota será substituída pelo `OtpSender` real, sem mudar o app.

---

## 4. Verificação

| Verificação | Resultado |
| --- | --- |
| `:core:network:testDebugUnitTest` | 3 testes (verify, contacts, erro 401) com MockWebServer |
| `:core:data:testDebugUnitTest` | 4 testes (login, logout, telefone inválido, contatos) |
| `:feature:conversations:testDebugUnitTest` | 3 testes de filtro |
| `:app:assembleDebug` | sucesso |
| Login no emulador | `POST /otp` 201 → `POST /verify` 200 |
| Contatos | `GET /v1/contacts` 200, 4 pessoas e 1 online |
| Perfil | `PATCH /v1/me` 200 e “Perfil atualizado” |
| Logout | volta ao telefone com estado limpo |
| Reabertura | `GET /v1/me` 200 e home direto |
| Sessão cifrada | token ilegível no DataStore; decifra só com a chave do Keystore |
| CI no GitHub | run #4 verde (build + todos os testes) |

---

## 5. Segurança

- AES/GCM com chave de 256 bits no **Android Keystore**; o DataStore guarda `iv + ciphertext` em
  Base64, nunca o token em claro.
- O interceptor lê o token de memória (`@Volatile`) e o `HttpLoggingInterceptor` tem
  `redactHeader("Authorization")`.
- `usesCleartextTraffic` só no manifest de **debug**; release aponta para HTTPS.
- Em 401/403 o token é apagado; em falha de rede o token é preservado para a próxima abertura.

---

## 6. Limitações conhecidas

1. **Refresh token** é guardado, mas ainda não há fluxo de refresh (o mock não expõe `/refresh`).
   Quando o access token expirar, o app cai para `SignedOut`.
2. O mock aceita qualquer telefone; não há provedor de SMS real (decisão D3).
3. Contatos sem paginação e sem cache local; toda abertura da aba chama a API.
4. Foto de perfil e upload de mídia ficam para a fase 3.
5. `AuthRepository` usa um `CoroutineScope` próprio para restaurar a sessão no início; é singleton
   de aplicação, mas o ideal na fase 2 é mover o bootstrap para um `SessionManager` com escopo
   injetado.
6. Strings de UI continuam no código (i18n entra junto com o primeiro fluxo completo).

---

## 7. Próxima fase

Fase 2 do [plano](02-plano.md): conversas reais e chat 1:1.

1. `ConversationsRepository` em `:core:data` usando `/v1/conversations`.
2. `:core:database` com Room (conversas, mensagens, outbox).
3. WebSocket OkHttp com reconexão e `seq`.
4. Envio otimista com fila offline e idempotência (`clientMessageId`).
5. Testes de contrato para envio, recebimento e retry.
