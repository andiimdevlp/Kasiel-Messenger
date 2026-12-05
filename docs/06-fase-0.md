# Fase 0 — fundação do app

Status: **concluída e verificada em emulador** (API 33) em 05/12/2026.

O objetivo era sair do design para um app que abre, navega e troca de tema, com o ambiente Docker
como base. Está feito: 4 módulos, Hilt, navegação de 3 abas, tema com os tokens do v3.1 e dark mode
funcional.

![Home claro](assets/fase0/home-light.png)
![Ajustes escuro](assets/fase0/settings-dark.png)

---

## 1. Versões usadas

| Peça | Versão |
| --- | --- |
| Gradle | 9.4.1 |
| AGP | 9.2.1 (Kotlin embutido) |
| Compose compiler plugin | 2.3.21 |
| Compose BOM | 2026.11.01 |
| compileSdk | 37.1 |
| targetSdk | 36 |
| minSdk | 26 |
| Hilt | 2.61 |
| KSP | 2.3.15 |
| Navigation Compose | 2.10.2 |
| JDK | 17 no projeto; 21 na máquina/CI |

`compileSdk 37.1` gera aviso do AGP 9.2.1 (testado até 37.0). O aviso está suprimido em
`gradle.properties`; ao subir o AGP, remover a supressão.

O KSP 2.3.15 com AGP 9.2.1 quebra o cache incremental quando o classpath muda
(`Number of loaded files in snapshots differs`). Por isso `ksp.incremental=false` está fixado no
`gradle.properties`: o build fica alguns segundos mais lento, mas é reprodutível.

---

## 2. Estrutura

```
app/                        Application, MainActivity, NavHost, ChatScreen, Hilt
core/designsystem/          tokens, tipografia, formas, avatar, status bar
feature/conversations/      Home + ViewModel (@HiltViewModel) + teste unitário
feature/contacts/           lista de contatos
feature/settings/           ajustes + seletor de tema
```

Dependências: `feature → core`; `app → features + core`. Nenhuma feature depende de outra.

### Tokens

`Color.kt` implementa os papéis do v3.1: `primary #07766F`, `onSurfaceVariant #5F6B75`,
`background #F3F7F8`, dark `#0F1417`, além das cores extras (`heroStart/End`, `online`,
`timestampOnBubble`) via `KasielTheme.extra`. **Não há cor solta nas telas.**

### Navegação

- 3 abas: Conversas, Contatos, Ajustes.
- Rota de chat `chat/{id}/{name}` escondendo a barra inferior.
- Voltar funciona; estado das abas é preservado (`saveState`/`restoreState`).

### Tema

- Claro/escuro com o mesmo esquema semântico; **sem dynamic color**.
- Seletor Sistema/Claro/Escuro em Ajustes, aplicado em tempo real.
- Ícones da status bar ajustados por tela (`StatusBarIcons`): claros sobre o hero teal, escuros
  sobre fundo claro. Esse foi um bug encontrado no emulador e corrigido.
- Barra de navegação do sistema segue o tema.

---

## 3. O que foi verificado

| Verificação | Resultado |
| --- | --- |
| `:app:assembleDebug` | sucesso |
| `:feature:conversations:testDebugUnitTest` | 3 testes de filtro |
| Instalação em emulador API 33 | sucesso |
| Abrir o app | home renderiza com dados de exemplo |
| Navegar entre abas | Conversas, Contatos, Ajustes |
| Abrir conversa e voltar | rota `chat` com header e composer |
| Trocar para Escuro | tema aplica em todas as telas |
| Status bar sobre hero | ícones claros; sem “sumiço” |
| APK debug | ~13,8 MB (sem R8) |
| Build dentro do Docker (platform 37.1) | sucesso em 5m15s na primeira vez |

![Chat claro](assets/fase0/chat-light.png)
![Home escuro](assets/fase0/home-dark.png)

---

## 4. Como rodar

### No host

```bash
./gradlew :app:assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Requer JDK 17+ e Android SDK com platform 37.1 e build-tools 37.0.0.

### No Docker (base do projeto)

```bash
docker compose -f docker/compose.yaml --profile build run --rm android \
  ./gradlew :app:assembleDebug --no-daemon
```

A imagem `kasiel/messenger-android:dev` já foi atualizada para platform 37.1 e build-tools 37.0.0.
Na primeira execução o Gradle baixa as dependências dentro do volume `gradle-cache`.

### Testes

```bash
./gradlew :feature:conversations:testDebugUnitTest
```

---

## 5. O que ficou pendente de propósito

- **Inter** ainda não está empacotada; o tema usa `FontFamily.SansSerif` (Roboto). Entra na fase 1
  junto com a licença OFL.
- Strings de UI estão em português no código; a extração para `strings.xml`/i18n entra junto com o
  primeiro fluxo real.
- Contatos e Ajustes são estáticos; sem ViewModel/repositório ainda.
- Sem Room, Retrofit, WebSocket ou FCM — entram na fase 2, atrás de interfaces.
- Sem testes instrumentados nem screenshot tests.
- Ícone é um vetor provisório; falta o asset final de marca.
- O `ChatScreen` é um placeholder: header, empty state e composer não enviam nada.

---

## 6. Próxima fase

Fase 1 do [plano](02-plano.md): sessão de desenvolvimento com OTP do mock, perfil e contatos reais
(ainda sem backend definitivo), incluindo:

1. `:core:network` com Retrofit/OkHttp apontando para o mock (`10.0.2.2:8085`).
2. `:core:data` com repositórios e estado de sessão.
3. Tela de login com OTP `428310` e armazenamento seguro do token.
4. Perfil (nome, bio, foto) e contatos vindos da API.
5. Testes de ViewModel e contrato com MockWebServer.
