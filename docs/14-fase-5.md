# Fase 5 — publicação e operação (kickoff)

Status: **iniciada** em 06/12/2026. Esta fase é de preparação de lançamento; o app já cobre as fases
0–4.

A política de privacidade rascunho está em [`PRIVACY.md`](../PRIVACY.md).

---

## 1. O que falta para publicar

### Produto

| Item | Situação |
| --- | --- |
| Nome do pacote definitivo | decidir (`app.kasiel.messenger`) |
| Assinatura de release | criar keystore e guardar no cofre |
| FCM real | projeto Firebase + `kasiel.fcm*` no CI/segredos |
| SMS real | escolher provedor e implementar `OtpSender` |
| Backend Ktor + Postgres + S3 | implementar e apontar `API_BASE_URL` |
| E2EE | v2 (schema já preparado) |

### Google Play

- [ ] Conta de desenvolvedor e taxa única.
- [ ] Ficha da loja: ícone 512, feature graphic, screenshots de telefone/tablet.
- [ ] Descrição curta/longa em PT-BR e EN.
- [ ] Classificação de conteúdo e público-alvo.
- [ ] **Data safety**: declarar telefone, mensagens, mídia, contatos e token de push.
- [ ] Política de privacidade publicada em URL estável (`https://kasiel.app/privacidade`).
- [ ] Teste interno fechado com 12+ testadores por 14 dias (regra para contas novas).
- [ ] Revisão de permissões: notificações, microfone, contatos.
- [ ] `assetlinks.json` para o link `https://kasiel.app/chat/{id}`.

## 2. Release Android

1. `versionCode`/`versionName` no `app/build.gradle.kts`.
2. Criar keystore:
   ```bash
   keytool -genkeypair -v -keystore kasiel-release.jks -alias kasiel \
     -keyalg RSA -keysize 4096 -validity 10000
   ```
3. Configurar `keystore.properties` (fora do Git) e `signingConfigs` de release.
4. `./gradlew :app:bundleRelease` e enviar o `.aab`.
5. Guardar o keystore e as senhas em local seguro; sem ele não há atualização futura.

## 3. Backend

- Ktor modular: auth, users, conversations, messages, attachments, push, moderation.
- Postgres com migrações (Flyway/Exposed) e índices por `conversation_id, seq`.
- S3 compatível com URLs pré-assinadas e expiração curta.
- WebSocket com `seq`, reconexão e idempotência (`clientMessageId`).
- Sem Redis no MVP; rate limit em memória/Postgres.
- Observabilidade: logs estruturados, métricas e alerta de erro 5xx.

## 4. Segurança e privacidade

- Revisar `PRIVACY.md` com jurídico.
- Definir retenção e exclusão de conta (hoje só há logout).
- Rotacionar chaves e tokens; limitar escopo do push.
- E2EE v2: X25519 + AES-GCM por dispositivo, com backup de chaves.
- Auditoria de dependências e `./gradlew dependencyUpdates`.

## 5. Critérios de saída

1. APK/AAB assinado e instalável em dispositivo físico.
2. Push real recebido com app morto.
3. Login por SMS real.
4. Política publicada e Data safety aprovado.
5. Teste fechado sem bloqueios P0/P1.
6. Backup/restauração do banco testados.

## 6. Próximos passos imediatos

1. Fechar a 4D (i18n completa e auditoria de acessibilidade).
2. Criar o projeto Firebase e validar push real.
3. Definir provedor de SMS.
4. Subir o backend Ktor mínimo e trocar a URL do app.

---

## 7. Execução local (06/12/2026)

| Item | Resultado |
| --- | --- |
| Keystore | gerado em `~/.kasiel/kasiel-release.jks` (fora do repositório) |
| Configuração | `keystore.properties` local, coberto pelo `.gitignore` |
| R8 | `isMinifyEnabled=true` + `isShrinkResources=true` |
| APK de release | **2,51 MB**, assinado V2 |
| AAB de release | **5,71 MB** |
| Versão | `versionCode 2`, `versionName 0.2.0` |
| Smoke | APK de release instalado e abriu a tela de login |
| CI | passou a rodar `:app:assembleRelease` (sem keystore) |
| CI no GitHub | run #21 verde (debug + release + 18 testes) |

![Release](assets/fase5/01-release.png)

> O keystore atual é **de teste local**. Para publicar, gere um keystore de produção, guarde-o em
> cofre e configure os mesmos campos em `keystore.properties` no ambiente de release.
