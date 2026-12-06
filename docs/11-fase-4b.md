# Fase 4 (parte 2) — áudio e resumo de notificações

Status: **concluída e verificada em emulador** (API 33) em 06/12/2026.

![Áudio](assets/fase4/02-audio.png)

Esta parte entrega **mensagens de áudio** (gravar, enviar e ouvir) e o **resumo agrupado de
notificações**. Contatos do sistema, i18n e revisão de acessibilidade ficam para a 4C.

---

## 1. Áudio

- `AudioRecorder` (MediaRecorder, AAC em `.m4a`, 64 kbps) grava no cache.
- Permissão `RECORD_AUDIO` solicitada no composer; se negada, o erro aparece na tela.
- O composer alterna:
  - microfone quando o campo está vazio;
  - ponto vermelho + segundos + botão parar durante a gravação;
  - progresso de upload reaproveitando o mesmo fluxo de mídia.
- `MediaRepository.uploadAudio()` envia o arquivo com `kind=audio` e `durationMs`.
- A bolha mostra play/pause, forma de onda e duração (`0:13`).
- `MediaPlayer` usa `prepareAsync` e libera no `onDispose`; tocar de novo pausa/retoma.

### Verificação real

| Item | Resultado |
| --- | --- |
| gravação | 13 s |
| upload | `POST /v1/attachments` 201 + `PUT` 200 (89 KB) |
| envio | `POST .../messages` 201 |
| bolha | “Áudio · 0:13” |
| play | “Reproduzindo” e botão “Pausar áudio” |

## 2. Resumo de notificações

- Cada conversa mantém sua notificação individual no grupo.
- `NotificationHelper` publica também uma notificação **summary** (`InboxStyle`) com as últimas
  5 linhas e “N conversa(s)”.
- Resultado do teste com Ana e Grupo Família:

```
Kasiel Messenger
[0] Ana Lima: Resumo um
[1] Grupo Família: Resumo dois
2 conversa(s)
```

![Resumo](assets/fase4/03-resumo.png)

## 3. Testes finais

| Verificação | Resultado |
| --- | --- |
| build limpo + lint | sucesso, **0 errors** |
| testes unitários | **18/18**, 0 falhas |
| áudio gravado/enviado/ouvido | OK |
| resumo agrupado | 2 conversas e 2 linhas |
| notificação individual | abriu a conversa |
| deep link | abriu o grupo |
| CI no GitHub | run #15 verde (build + 18 testes) |

## 4. Limitações

1. Sem seek, audio focus, fone/Bluetooth ou gravação em segundo plano.
2. Arquivos de áudio no cache não são limpos automaticamente.
3. Duração é medida pelo tempo de gravação (suficiente para a bolha).
4. Contatos do sistema, i18n e acessibilidade ainda não entraram (4C).
5. Push real continua dependendo de credenciais Firebase (4A).

## 5. Próxima parte (4C)

1. Contatos do sistema com permissão e convite.
2. i18n (`values-en`) e strings externas.
3. Acessibilidade: TalkBack, contraste e alvos de toque.
4. Preferências de notificação por conversa.
