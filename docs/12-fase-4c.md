# Fase 4 (parte 3) — preferências, contatos e acessibilidade

Status: **concluída e verificada em emulador** (API 33) em 06/12/2026.

![Contatos](assets/fase4/04-contatos.png)

Esta parte entrega **preferência de notificações persistida**, **importação de contatos do celular
com convite** e ajustes de **acessibilidade/i18n** incrementais.

---

## 1. Preferência de notificações

- `NotificationPreferences` guarda `notifications_enabled` no DataStore (`kasiel_settings`).
- `MainViewModel` expõe o estado e a alteração; o Ajustes ganhou um `Switch` real (Ativadas/Desativadas).
- `NotificationCoordinator` consulta a preferência antes de notificar.
- Verificado no emulador:
  - desativado + mensagem em background → **nenhuma notificação**;
  - ativado + mensagem → notificação “Ana Lima / Preferencia on”.

## 2. Contatos do sistema

- `READ_CONTACTS` declarado e solicitado no fluxo de convite.
- `SystemContactsRepository` consulta `ContactsContract.CommonDataKinds.Phone`, remove duplicados e
  limita a 200.
- Em Contatos há o card **“Convidar para o Kasiel”**; ao tocar:
  - pede a permissão (se necessário);
  - abre um diálogo com nome/telefone dos contatos do celular;
  - “Convidar” abre o compartilhamento com o link `https://kasiel.app` e o telefone.
- No emulador (sem contatos) o diálogo mostrou “0 contato(s)” e o estado vazio corretamente.

## 3. i18n e acessibilidade

- Canal de notificação passou a usar recursos: `values/strings.xml` e `values-en/strings.xml`
  (Mensagens/Messages e descrições).
- Opções de enquete subiram para **48 dp** e usam `semantics(mergeDescendants = true)`.
- Ícones de áudio têm descrições (“Ouvir áudio”, “Pausar áudio”, “Parar gravação”).
- Botões de convite, anexo e envio já tinham descrição; o viewer de imagem mantém dismiss por voltar.

> A i18n completa (todas as telas) e uma auditoria com TalkBack ficam para a 4D; aqui a base de
> recursos e os ajustes de toque/semântica já entraram.

## 4. Testes finais

| Verificação | Resultado |
| --- | --- |
| build limpo | sucesso |
| lint | **0 errors** |
| testes | **18/18**, 0 falhas |
| preferência off | nenhuma notificação |
| preferência on | notificação recebida |
| contatos do celular | diálogo abre e trata lista vazia |
| áudio | gravação/envio/reprodução mantidos |
| resumo agrupado | 2 conversas mantido |
| CI no GitHub | run #17 verde (build + 18 testes) |

## 5. Limitações

1. Contatos do sistema não são cruzados com usuários do Kasiel (convite por link apenas).
2. i18n cobre só as strings novas de notificação; o restante do app segue PT-BR hardcoded.
3. Sem auditoria TalkBack/contraste formal.
4. Sem silenciar conversa específica ou horário de silêncio.
5. Push real continua dependendo de credenciais Firebase.

## 6. Próxima parte (4D / 5)

1. i18n completa e acessibilidade auditada.
2. Silenciar conversa e horário de silêncio.
3. Contatos do sistema cruzados com a API.
4. Início da Fase 5 (publicação, assinatura, Política de Privacidade).
