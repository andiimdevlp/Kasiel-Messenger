# Fase 4 (parte 1) — notificações, deep links e FCM

Status: **concluída e verificada em emulador** (API 33) em 06/12/2026.

![Notificação](assets/fase4/01-notificacao.png)

Esta parte entrega **notificações de mensagem**, **links diretos para a conversa** e a **base do FCM**.
Áudio, contatos do sistema e i18n ficam para a parte 2 (4B).

---

## 1. Notificações

- Canal `kasiel_messages` (importância alta), criado no `Application` e antes de notificar.
- `POST_NOTIFICATIONS` declarado e solicitado uma vez na `MainActivity` (Android 13+).
- `NotificationCoordinator` escuta o WebSocket:
  - ignora mensagens do próprio usuário;
  - só notifica com o app **em segundo plano** (`ProcessLifecycleOwner`);
  - usa o título da conversa (Room) e o corpo, ou “Foto/Documento/Enquete/Áudio”.
- Notificação com `BigTextStyle`, categoria `MESSAGE`, agrupamento e `PendingIntent` imutável.
- ID por conversa substitui a notificação anterior em vez de acumular.

## 2. Deep links

- Esquema próprio: `kasiel://chat/{conversationId}`.
- Link universal: `https://kasiel.app/chat/{conversationId}`.
- `MainActivity` (singleTop) publica o link no `DeepLinkBus`; o `NavHost` navega quando a sessão
  estiver pronta, inclusive se o app estava fechado ou deslogado.
- O toque na notificação usa esse mesmo caminho.

## 3. FCM

- `KasielMessagingService` (`@AndroidEntryPoint`) registra `onNewToken` em
  `POST /v1/push/token` e converte `onMessageReceived` em notificação.
- `PushTokenRepository` recarrega o token de sessão antes de chamar a API.
- Firebase é inicializado manualmente em `KasielApp` **se** as propriedades estiverem configuradas:
  `kasiel.fcmAppId`, `kasiel.fcmApiKey`, `kasiel.fcmProjectId`, `kasiel.fcmSenderId`
  (via `gradle.properties`/`-P`). Sem elas, o app compila e roda sem FCM.
- O mock guarda os tokens em memória para inspeção.

> Para push real ainda é necessário um projeto Firebase e as credenciais; não há
> `google-services.json` no repositório. O fluxo de token/notificação já está pronto para receber
> essa configuração.

## 4. Verificação

| Verificação | Resultado |
| --- | --- |
| build limpo + lint | sucesso, **0 errors** |
| testes | **18/18**, 0 falhas |
| permissão | `POST_NOTIFICATIONS` concedida |
| notificação em background | título “Ana Lima”, corpo “Notificacao fase 4” |
| toque na notificação | abriu a conversa da Ana |
| deep link `kasiel://chat/c_familia` | abriu “Grupo Família” |
| FCM | compila e registra token quando configurado; sem credenciais não há push real |
| CI no GitHub | run #13 verde (build + 18 testes) |

## 5. Limitações

1. Push real depende de projeto Firebase/credenciais; o FCM está em modo “scaffold”.
2. Sem tela de preferências de notificação (silenciar conversa, som por tipo).
3. Links `https://kasiel.app` ainda não têm `assetlinks.json`; a verificação fica para o deploy.
4. Notificação agrupada por conversa, sem resumo “N mensagens” de várias conversas.
5. Áudio, contatos do sistema e i18n ainda não entraram.

## 6. Próxima parte (4B)

1. Áudio: gravar, enviar, ouvir e baixar.
2. Contatos do sistema com permissão e convite.
3. i18n (strings externas, `values-en`) e revisão de acessibilidade.
4. Preferências de notificação e resumo agrupado.
