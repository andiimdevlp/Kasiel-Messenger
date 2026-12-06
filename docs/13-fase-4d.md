# Fase 4 (parte 4) — silenciar conversa e acessibilidade

Status: **concluída e verificada em emulador** (API 33) em 06/12/2026.

Esta parte entrega **silenciar conversa** de forma persistente, mais ajustes de acessibilidade e o
início da Fase 5 (privacidade/publicação).

---

## 1. Silenciar conversa

- Banco **v4**: `conversations.muted` (migração `3 → 4`).
- O header do chat ganhou um sino:
  - “Silenciar conversa”;
  - “Ativar notificações da conversa” quando já está silenciada.
- `ConversationsRepository.setMuted()` atualiza o Room; a UI reage pelo `StateFlow`.
- `NotificationCoordinator` consulta `muted` antes de notificar.
- Verificado no emulador:
  - silenciada + mensagem em background → **sem notificação**;
  - dessilenciada + mensagem → notificação “Ana Lima / Mute liberado”.

## 2. Acessibilidade

- Opções de enquete em 48 dp com `semantics(mergeDescendants = true)`.
- Controles de áudio com descrições (“Ouvir áudio”, “Pausar áudio”, “Parar gravação”).
- Sino do chat com descrição que muda conforme o estado.
- Botões de anexo, envio e convite com áreas de toque de 48 dp (IconButton/Button).

## 3. i18n

- `values/strings.xml` e `values-en/strings.xml` para o canal de notificação e `app_name`.
- A extração de todas as telas segue pendente (o app continua majoritariamente PT-BR hardcoded).

## 4. Fase 5 iniciada

- [`PRIVACY.md`](../PRIVACY.md): rascunho de política de privacidade (LGPD/Play).
- [`docs/14-fase-5.md`](14-fase-5.md): checklist de publicação, assinatura, Firebase, SMS, backend
  Ktor/Postgres/S3 e critérios de saída.

## 5. Testes finais

| Verificação | Resultado |
| --- | --- |
| build limpo | sucesso |
| lint | **0 errors** |
| testes | **18/18**, 0 falhas |
| silenciar | nenhuma notificação |
| dessilenciar | notificação recebida |
| áudio/notificações/deep links | mantidos |
| CI no GitHub | run #19 verde (build + 18 testes) |

## 6. Limitações

1. i18n completa e auditoria formal com TalkBack ainda pendentes.
2. Silenciar é por conversa, sem horário de silêncio.
3. Lista de conversas ainda não mostra ícone de silenciada.
4. Push real depende de credenciais Firebase.
5. Fase 5 é planejamento; backend e loja ainda não foram executados.

## 7. Próximo

1. Extração completa de strings + `values-en`.
2. Auditoria de acessibilidade (TalkBack/contraste).
3. Ícone de silenciada na lista e horário de silêncio.
4. Executar o checklist da Fase 5 (Firebase, SMS, backend, Play).
