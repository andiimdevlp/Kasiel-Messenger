# Fase 3 — mídia, grupos e enquete

Status: **concluída e verificada em emulador** (API 33) em 06/12/2026.

![Mídia](assets/fase3/01-midia.png)
![Enquete](assets/fase3/02-enquete.png)

Esta fase entrega **foto/documento**, **progresso e visualizador**, **criação de grupo**, **enquete com
voto** e a **fila offline durável com WorkManager**.

---

## 1. Mídia

- `MediaRepository`: Photo Picker/OpenDocument → `POST /v1/attachments` → `PUT` pré-assinado →
  `Attachment(key, kind, name, mimeType, size, url)`.
- Upload com **progresso** (0–100%) via `ProgressRequestBody`; a UI mostra o percentual no composer.
- Bolhas de imagem (Coil 3.6.3) e documento (ícone, nome, tamanho).
- Toque na imagem abre **visualizador em tela cheia** (`Dialog` + `ContentScale.Fit`).
- Menu **+**: Foto, Documento e Enquete.

### Mock

| Método | Rota | Uso |
| --- | --- | --- |
| POST | `/v1/attachments` | metadados + `uploadUrl`/`downloadUrl` |
| PUT | `/mock-upload/{key}` | grava bytes em memória |
| GET | `/mock-upload/{key}` | serve a imagem/documento (público) |

---

## 2. Grupos

- Tela **Novo grupo**: nome, lista de contatos com seleção e contador.
- `ConversationsRepository.createGroup()` → `POST /v1/conversations` com
  `{ kind: "group", title, participantIds }`.
- O mock cria a conversa, inclui o usuário atual e devolve os participantes.
- Ao criar, abre o chat do grupo; o header mostra “grupo”.

### Bug corrigido

`CreateConversationRequest.kind` tinha valor default e o `Json` omitia o campo, então o mock criava
`direct`. O campo passou a ser obrigatório na serialização; verificado com `kind: group` no mock e
subtítulo “grupo” na UI.

---

## 3. Enquete

- `PollDto(question, options[id,text,votes])` dentro da mensagem `type=poll`.
- Banco **v3** (migração `2 → 3`) adiciona `pollJson` em `messages` e `outbox`.
- Criação: pergunta + 2 a 4 opções.
- Voto: `POST /v1/conversations/{id}/messages/{messageId}/vote` com `optionId`; o mock deduplica por
  usuário e incrementa a opção.
- Atualização chega por WebSocket (`message.updated`) e também pela resposta do POST.
- Bolha mostra barras proporcionais, contagem por opção e total.

![Enquete](assets/fase3/02-enquete.png)

---

## 4. Fila durável

- `OutboxWorker` (`@HiltWorker`) executa `MessageRepository.processPendingNow()`.
- `KasielApp` inicializa o `WorkManager` com `HiltWorkerFactory` no `onCreate`.
- Envio/retry agenda trabalho único com `NetworkType.CONNECTED` e backoff exponencial.
- O worker recarrega o token do Keystore quando o processo nasce só para o trabalho.

---

## 5. Verificação

| Verificação | Resultado |
| --- | --- |
| build limpo + lint | sucesso, **0 errors** |
| testes | **17/17**, 0 falhas |
| regressão 0–2 antes da fase | 13/13, fluxo completo no emulador |
| upload de imagem | POST 201 → PUT 200 → mensagem 201 |
| documento | `Contrato.pdf · 242,2 KB` |
| visualizador | abre e fecha pelo botão voltar |
| grupo | mock com `kind=group`; header “grupo” |
| enquete | criação 201; voto 200; 1 voto na opção |
| WorkManager offline | app em background + `am kill`; ao voltar a rede, mensagem `SENT` sem duplicar |
| CI no GitHub | run #9 verde (fase 3A); 3B validada no CI |

---

## 6. Bugs encontrados e corrigidos

1. **WorkManager antes do `onCreate`** — crash na inicialização; agora `Provider<WorkManager>` +
   `WorkManager.initialize`.
2. **GET da imagem 401** — o mock exigia Bearer em `/mock-upload/`; URL pré-assinada virou pública.
3. **Grupo criado como `direct`** — `kind` default era omitido na serialização; campo obrigatório.
4. **Enquete 422** — o mock só aceitava `body` ou `attachment`; passou a aceitar `poll`.
5. **Worker sem token após morte do processo** — recarrega o token antes de processar.
6. **Teste de sessão instável no CI** — `runTest` avançava o tempo virtual; trocado por tempo real.

---

## 7. Limitações conhecidas

1. Upload do mock é em memória; reiniciar o servidor perde as imagens.
2. Sem retomada de upload, compressão, áudio ou thumbnail persistente.
3. Grupo não tem edição de participantes, saída ou admin; criação já funciona.
4. Enquete é de escolha única, sem encerrar/editar; votos são do mock em memória.
5. Histórico limitado às últimas 50 mensagens.
6. WorkManager tenta até 5 vezes; depois a mensagem fica `FAILED` e depende do retry manual.

---

## 8. Próxima fase

Fase 4 do [plano](02-plano.md): notificações e ajustes finais.

1. FCM (token, tópicos e deep link para a conversa).
2. Notificações locais/agrupadas e preferências.
3. Áudio, localização e contatos do sistema.
4. Acessibilidade, i18n e revisão de performance.
