# Fase 3 (parte 1) — mídia e fila durável

Status: **concluída e verificada em emulador** (API 33) em 06/12/2026.

![Mídia](assets/fase3/01-midia.png)

Esta parte entrega **foto e documento no chat** e a **fila offline com WorkManager**. A criação de
grupos e a enquete ficam para a parte 2 (3B), descritas no fim.

---

## 1. Mídia

### No app

- `:core:data` ganhou `MediaRepository`:
  1. lê `Uri` do Photo Picker/OpenDocument;
  2. `POST /v1/attachments` para obter a URL pré-assinada;
  3. `PUT` dos bytes com o `Content-Type`;
  4. devolve `Attachment(key, kind, name, mimeType, size, url)`.
- O chat tem menu **+** com **Foto** (Photo Picker) e **Documento** (OpenDocument).
- Bolhas:
  - imagem via Coil 3.6.3, 220×150, cantos arredondados;
  - documento com ícone, nome e tamanho;
  - status “enviando…”, horário e “falhou · tentar” continuam iguais.
- O corpo da mensagem aceita texto junto do anexo (legenda).

### No mock

| Método | Rota | Uso |
| --- | --- | --- |
| POST | `/v1/attachments` | metadados + `uploadUrl`/`downloadUrl` |
| PUT | `/mock-upload/{key}` | grava bytes em memória |
| GET | `/mock-upload/{key}` | serve a imagem/documento |
| POST | `/v1/conversations/{id}/messages` | aceita `attachment` |

As rotas `/mock-upload/` são **públicas** (URL pré-assinada não leva Bearer).

### Banco v2

Migração `1 → 2` adiciona `type` e `attachmentJson` em `messages` e `outbox`; o JSON do anexo é
serializado com `kotlinx.serialization` e sobrevive a reinício/offline.

---

## 2. Fila durável (WorkManager)

- `OutboxWorker` (`@HiltWorker`) executa `MessageRepository.processPendingNow()`.
- `KasielApp` implementa `Configuration.Provider`, injeta `HiltWorkerFactory` e chama
  `WorkManager.initialize` no `onCreate` antes do `SessionSync`.
- Cada envio/retry enfileira um `OneTimeWorkRequest` único (`kasiel-outbox`) com
  `NetworkType.CONNECTED` e backoff exponencial.
- O worker recarrega o token do Keystore se o processo tiver acabado de nascer, então funciona
  **sem a UI aberta**.

---

## 3. Regressão 0–2 antes da fase

| Verificação | Resultado |
| --- | --- |
| build limpo + lint | sucesso, **0 errors / 5 warnings** |
| testes | **13/13**, 0 falhas |
| login, contatos, perfil | OK |
| conversas, histórico, envio | OK |
| WS de entrada | OK |
| offline + retry | OK, sem duplicata |
| grupo (conversa existente) | OK |
| logout e novo login | OK |

---

## 4. Verificação desta parte

| Verificação | Resultado |
| --- | --- |
| `testDebugUnitTest` | **15 testes**, 0 falhas (2 novos de anexo) |
| upload de imagem | POST 201 → PUT 200 → mensagem 201 |
| render da imagem | Coil exibiu a imagem no balão |
| documento | balão `Contrato.pdf · 242,2 KB` |
| WorkManager online | `OutboxWorker` SUCCESS |
| WorkManager offline | envio com avião, app em background e `am kill`; ao voltar a rede, mensagem chegou `seq=9 SENT` |
| sem duplicata | uma única mensagem “WM offline 2” na UI |
| CI no GitHub | run #9 verde (build + 15 testes) |

![WorkManager implícito no fluxo](assets/fase3/01-midia.png)

---

## 5. Bugs encontrados e corrigidos

1. **Crash de inicialização do WorkManager** — o Hilt criava o `WorkManager` durante a injeção do
   `Application`, antes do `onCreate`. Agora é `Provider<WorkManager>` e a inicialização explícita
   acontece no `onCreate`.
2. **GET da imagem retornava 401** — o mock aplicava Bearer em `/mock-upload/`; URLs pré-assinadas
   passaram a ser públicas.
3. **Smart cast do anexo** entre módulos; resolvido com val local.
4. **Moldura verde grande** na imagem; padding do balão caiu para 4 dp em mídia.
5. **Worker sem token após morte do processo**; o repositório recarrega o token antes de processar.

---

## 6. Limitações desta parte

1. Upload do mock é **em memória**: reiniciar o servidor perde as imagens já enviadas.
2. Sem progresso, retomada, compressão ou thumbnail; os bytes vão inteiros para a memória.
3. Sem visualizador em tela cheia/galeria.
4. **Criação de grupos e enquete ainda não existem**; conversas de grupo já abrem e enviam.
5. WorkManager tenta até 5 vezes dentro do repositório; depois disso a mensagem fica `FAILED` e
   depende do retry manual.
6. Histórico continua limitado às últimas 50 mensagens.

---

## 7. Próxima parte (3B)

1. Criar grupo: escolher contatos, nome e participantes.
2. Enquete: criação, opções, voto e resultado.
3. Upload com progresso e retomada; thumbnail e visualizador.
4. Marcar presença/typing na UI.
