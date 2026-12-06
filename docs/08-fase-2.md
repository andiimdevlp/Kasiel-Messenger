# Fase 2 — conversas, mensagens e fila offline

Status: **concluída e verificada em emulador** (API 33) em 06/12/2026.

As conversas saem de `/v1/conversations` e ficam em Room. O chat carrega histórico, envia de forma
otimista, recebe por WebSocket e, sem rede, guarda a mensagem numa fila até reconectar.

![Home](assets/fase2/01-home.png)
![Chat](assets/fase2/02-chat.png)

---

## 1. Módulos e camadas

| Módulo | Conteúdo |
| --- | --- |
| `:core:database` | Room 2.7.2, entidades `conversations`, `messages`, `outbox`, DAOs e schema exportado |
| `:core:data` | `ConversationsRepository`, `MessageRepository`, `SessionSync`; API + Room como fonte única |
| `:feature:chat` | `ChatViewModel` + bolhas, histórico, status de envio e retry |
| `:app` | `KasielSocket` no `NetworkModule`; `SessionSync.start()` no `Application` |

### Banco

```
conversations(id, kind, title, lastMessagePreview, lastMessageAt, lastSeq, unreadCount)
messages(id, clientMessageId, conversationId, senderId, senderName, body, seq, status, createdAt)
outbox(clientMessageId, conversationId, body, createdAt, attempts, nextAttemptAt)
```

Índices em `messages(conversationId, createdAt)` e `clientMessageId` único. `seq` do servidor ordena;
`createdAt` cobre as pendentes.

---

## 2. Fluxo de envio

```
usuário envia
  └─ insert Message(status=SENDING, clientMessageId=UUID)
  └─ insert Outbox(clientMessageId, body)
  └─ UI mostra a bolha na hora
       └─ processOutbox()
            ├─ POST /v1/conversations/{id}/messages {clientMessageId}
            ├─ 2xx: apaga a local, grava a do servidor (id, seq, createdAt), remove outbox
            └─ falha: attempts++, backoff 1s/2s/4s/8s e re-tenta
                 └─ 5ª falha: status=FAILED e “falhou · tentar”
```

O retry manual (`retry`) volta para `SENDING` e reprocessa o mesmo `clientMessageId`, então o
servidor responde idempotente e não duplica.

Recebimento:

```
WebSocket message.new
  └─ se clientMessageId existe localmente, remove a local antes do upsert
  └─ upsert em messages
  └─ atualiza preview/lastSeq/unread da conversa
```

---

## 3. Tempo real

- `KasielSocket` em `:core:network` usa o mesmo `OkHttpClient` do REST, com ping de 30 s.
- URL: `ws://10.0.2.2:8085/v1/ws?token=mock.<id>` em debug.
- Reconexão exponencial de 1 s até 30 s; ao conectar, atualiza conversas e processa a fila.
- Eventos tratados: `message.new`; os demais (`typing`, `receipt.read`) são ignorados nesta fase.
- `SessionSync` conecta ao entrar, desconecta e limpa o banco ao sair.

---

## 4. Verificação

| Verificação | Resultado |
| --- | --- |
| `:app:assembleDebug` | sucesso |
| `testDebugUnitTest` | 13 testes (6 de rede, 4 de sessão/dados, 3 de filtros) |
| Conversas | `GET /v1/conversations` 200 e lista renderizada |
| Histórico | `GET /v1/conversations/c_ana/messages?after=0&limit=50` 200 |
| Leitura | `POST /v1/conversations/c_ana/read` 200 |
| Envio | `POST` 201; bolha sai de “enviando…” para horário |
| WS de entrada | mensagem enviada como Ana apareceu sem nenhum GET |
| Offline | modo avião: 5 tentativas, bolha “falhou · tentar” |
| Retry | rede de volta + toque: `POST` 201 e mensagem enviada |
| Sem duplicata | uma única bolha após o retry (idempotência por clientMessageId) |
| CI no GitHub | run #6 verde (build + 13 testes) |

![Offline](assets/fase2/05-offline-falhou.png)
![Reenviado](assets/fase2/06-reenviado.png)

---

## 5. Bugs encontrados e corrigidos

1. **Backoff sem acordar o processador** — a mensagem ficava “enviando…” para sempre, porque
   `nextAttemptAt` era gravado mas ninguém reagendava o processamento. Agora cada falha agenda um
   `delay(backoff)` e chama `processOutbox()`.
2. **Refreshes duplicados** — `SessionSync`, ViewModel e o evento `Connected` chamavam
   `/conversations` ao mesmo tempo. O `SessionSync` deixou de refrescar; ficaram o ViewModel (abertura)
   e o `Connected` (reconexão).
3. **Cor do avatar divergente** — o chat usava o nome e a lista usava o id. Agora ambos usam o id.

---

## 6. Limitações conhecidas

1. **WorkManager ainda não entrou**: a fila é processada em processo. Se o app morrer offline, a
   mensagem volta a ser tentada na próxima abertura/conexão, mas não há garantia de envio em segundo
   plano. Fase 3.
2. Sem paginação infinita: busca as últimas 50 mensagens (`limit=50`).
3. `typing`, presença e recibos de leitura ainda não aparecem na UI.
4. O mock é em memória: reiniciar o servidor zera `seq` e histórico; testes de reconciliação usam
   estado limpo.
5. Sem conflito/edição/apagada; só texto nesta fase.
6. `MessageRepository` ainda usa um `CoroutineScope` próprio para a fila; vai para um escopo injetado
   quando o WorkManager entrar.

---

## 7. Próxima fase

Fase 3 do [plano](02-plano.md): mídia, grupos e enquete.

1. Upload pré-assinado com progresso e retomada.
2. Bolhas de imagem/documento/áudio e galeria.
3. Grupos com participantes e mensagens de sistema.
4. Enquete.
5. WorkManager para a fila e sync em segundo plano.
