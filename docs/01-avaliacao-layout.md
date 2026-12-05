# Avaliação do layout — Kasiel Messenger v3

> **Atualização:** o layout **v3.1** já aplica as correções P0/P1 desta avaliação — tokens AA,
> alvos de 48dp, composer único, 3 destinos, dark theme e estados. Ver
> [`04-design-v31.md`](04-design-v31.md) e `design/v3.1/renders/`. Esta página fica como registro do
> diagnóstico do v3.

Fonte avaliada: `design/kasiel_messenger_layout_v3.svg` (20 telas, artboard de 340×720, estilo Huawei Health).
Renders: `design/renders/page1.png` a `page5.png` e `design/renders/screens/S01.png`…`S20.png`.

O arquivo foi lido e todas as telas foram renderizadas e inspecionadas. As medidas citadas vêm do
próprio SVG (não são estimativas): cores, `font-size`, `rx` e alturas de elemento. Os contrastes
foram calculados pela fórmula WCAG 2.x.

---

## 1. Veredito

**Direção visual boa, pronta para inspirar; ainda não pronta para virar código sem decisões.**
A identidade teal é coerente e o desenho tem personalidade — dá para reconhecer o app em qualquer
tela. O problema não é estética: é **acessibilidade, estados e regras de navegação**. Hoje o v3 é um
conjunto de telas "bonitas no melhor caso", sem os casos ruins que um mensageiro passa a maior parte
do tempo exibindo (offline, envio falhando, sem permissão, sem resultado, mensagem longa).

| Dimensão | Nota | Comentário |
| --- | --- | --- |
| Identidade e coerência de marca | 4/5 | Teal + gradiente + cards brancos funcionam; multicolorido dos anexos escapa da paleta |
| Hierarquia e legibilidade | 3/5 | Boa estrutura; metadados pequenos demais e com contraste baixo |
| Consistência entre telas | 3/5 | Cabeçalhos centrados vs. alinhados à esquerda; back presente em umas, ausente em outras |
| Acessibilidade (contraste + toque) | 1,5/5 | Reprovado em AA nos textos secundários, botões teal e status "online" |
| Cobertura de estados | 2/5 | Só o caminho feliz; nenhum erro, offline, carregamento ou permissão |
| Prontidão para implementação | 2,5/5 | Faltam medidas de componente, dark theme e regras de navegação |

**Recomendação:** manter a linguagem visual e refazer a camada de sistema — tokens acessíveis, uma
única superfície de anexos, 3 destinos de navegação, dark theme e a lista de estados da seção 6.
O esforço é de 2 a 3 dias de design, e economiza semanas de retrabalho em Compose.

---

## 2. O que está bom (manter)

1. **Gradiente como assinatura.** `#2BCDBB → #0A8C84` no hero e `#3ADBC7 → #0A9E94` nos botões dá
   unidade ao app sem depender de imagem de marca.
2. **Estrutura repetível.** Cabeçalho, conteúdo, ação primária no rodapé. Em 20 telas isso quase
   sempre se mantém, o que é raro em mockup desse tamanho.
3. **Cartões brancos sobre `#F3F7F8`.** Separação clara de camadas, sombra suave, leitura confortável
   no claro.
4. **Padrões bem resolvidos:**
   - header de grupo com "8 membros · Ana, Pedro, Marina" (S08) — resolve o problema de nomes;
   - seleção numerada na galeria (S12) e "3 itens selecionados · 2,4 MB" — bom feedback;
   - empty state com CTA primário e secundário (S20);
   - chip "Todas / Grupos / Não lidas" na home (S05) — padrão reconhecível.
5. **Escopo respeitado.** O layout não inventa chamadas de voz/vídeo, coerente com o briefing.
6. **Microcopy em português correto e humano.** "Sem conversas por aqui", "Ninguém vê quem votou em
   quê" — bom tom.

---

## 3. Problemas transversais

### 3.1 Contraste reprovado em AA (P0)

Medido, não estimado. AA pede **4,5:1** para texto normal e **3:1** para texto grande/ícones.

| Combinação | Onde aparece | Razão | Situação |
| --- | --- | --- | --- |
| `#7D8791` sobre `#F3F7F8` | 106 usos: subtítulos, timestamps, labels, "online" | **3,39** | reprovado |
| `#7D8791` sobre `#FFFFFF` | cards, listas, formulários | **3,65** | reprovado |
| Branco sobre `#0A9E94` | botões "Criar", "Enviar", "Verificar", send | **3,32** | reprovado |
| Branco sobre `#3ADBC7` | topo do gradiente nos botões | **1,73** | reprovado até para texto grande |
| `#D8F7F3` sobre `#0A9E94` | hora dentro da bolha enviada | **2,92** | reprovado |
| `#D8F7F3` sobre `#3ADBC7` | hora no topo do gradiente da bolha | **1,53** | ilegível |
| `#2DBE7E` sobre `#F3F7F8` | status "online" | **2,22** | reprovado |
| `#07807A` sobre `#E2F7F4` | chips "Foto/GIF/Documento" | **4,30** | quase — reprovado |
| `#4E6664` sobre `#1D2A2B` | ícone da prévia de mídia (S13) | **2,40** | reprovado |

Afeta o texto que mais aparece no app. Em Android, com fonte grande do sistema, o problema piora.

**Correção (tokens na seção 5):**

- secundário → `#5F6B75` (5,06 sobre o fundo, 5,46 sobre branco);
- primário de texto/botão → `#07766F` (5,48 com branco);
- "online" → `#0B7A5A` (4,93);
- gradiente de bolha e botão → `#0A857D → #07766F` (4,50 a 5,48 com branco);
- hora na bolha → `#D7F4EF` (4,72 no fim escuro do gradiente);
- chip → `#066B65` sobre `#DFF6F2` (5,64);
- ícones da prévia escura → `#B7C7C5` (8,45).

> O gradiente pode continuar vivo; ele só precisa começar mais escuro. `#3ADBC7` permanece como
> cor decorativa (ícones grandes, ilustração), nunca atrás de texto branco pequeno.

### 3.2 Alvos de toque abaixo de 48dp (P0)

| Elemento | Medida no SVG | Mínimo | Correção |
| --- | --- | --- | --- |
| Botão voltar (círculo) | 32dp (r=16) | 48dp | círculo visual 32 + área 48 |
| "Criar" no topo | 56×**30** | 48 de altura | 48×48, texto dentro |
| Chips "Foto/GIF/Documento/Contato" | 28 de altura | 48 | 32 visual + 48 de área |
| Enviar do chat | 40–42dp | 48 | 48 |
| Enviar da prévia de mídia | 42dp | 48 | 48 |
| Toggles | 40×24 | 48 de área | switch M3 52×32 + área 48 |
| X dos chips de participante (S14) | ~24dp | 48 | 32 + área 48 |

No Compose isso é `Modifier.minimumInteractiveComponentSize()` + `IconButton`; o desenho pode
continuar compacto, a área não.

### 3.3 Tipografia pequena demais (P1)

No artboard de 340dp, `9,5` e `10` aparecem **25 vezes** (timestamps, "online", badge "admin",
legendas). Em um aparelho de 360dp isso vira ~10sp — abaixo do mínimo confortável.

- timestamps e metadados: **11sp** mínimo (`labelSmall`);
- corpo secundário: **12–13sp**;
- corpo: **14–15sp** (já está bom);
- títulos: 18/22 (bom).

Além disso, a escala não está declarada: 24 tamanhos distintos (9,5 a 34) sem uma escala tipográfica
por trás. Uma escala de 7 passos cobre tudo.

### 3.4 Dark theme ausente (P1)

19 das 20 telas são claras; a única escura é a prévia de mídia. S19 mostra **"Aparência: Claro"**,
prometendo uma opção que não foi desenhada. O Kasiel-Player já entrega claro e escuro (cinza
meia-noite `#171A20`), então a inconsistência é dentro da própria família Kasiel.

**Correção:** definir o mapa escuro (seção 5), desenhar 4 telas-chave (home, chat, perfil,
configurações) e seguir o sistema (`dynamicColor` desligado para preservar a marca).

### 3.5 Estados inexistentes (P1)

Nenhuma tela mostra:

- sem conexão / "conectando…" / mensagens pendentes;
- envio falhou (ícone de erro + "Tentar novamente");
- upload de mídia em progresso e falha;
- carregando (skeleton);
- busca sem resultados;
- permissão de notificação negada (Android 13+);
- permissão de contatos/mídia negada;
- conversa vazia (chat sem mensagens);
- mensagem apagada, editada, encaminhada, respondida;
- "digitando…" na lista e no header;
- bloqueado / denúncia enviada.

Isso é mais da metade do trabalho real de um mensageiro. Sem esses desenhos, cada um vira decisão
improvisada durante o código.

### 3.6 Navegação duplicada e back inconsistente (P1)

- A aba **Grupos** (S05/S20) duplica o filtro **Grupos** da home e a seção **Grupos** da busca (S06).
  Grupo é conversa; três entradas para a mesma coisa.
- S18 (Meu perfil) é subpágina de S19 (Configurações), mas **não tem botão voltar**; S15/S16 têm.
- S05/S15/S18/S20 não desenham a barra de status: o hero começa atrás do notch. Em produção é
  edge-to-edge, precisa de `statusBarsPadding()` e ícones claros — e o desenho tem que mostrar isso.

**Recomendação:** 3 destinos — **Conversas, Contatos, Ajustes** — com filtros "Todas / Não lidas /
Grupos" na home. Grupos passam a ser alcançados pelo filtro, pelo perfil do contato e por "Novo
grupo". Se preferir manter 4 abas, remova o chip "Grupos" e a seção "Grupos" da busca (escolha uma
porta de entrada só).

### 3.7 Três superfícies de anexo concorrentes (P1)

S09 (ícones de emoji/câmera/imagem/local + chips Foto/GIF/Documento/Contato), S11 (7 atalhos) e S12
(galeria) repetem as mesmas ações em três lugares, com rótulos e ícones diferentes. O usuário não
sabe onde procurar.

**Correção:** uma única bottom sheet de anexos (Galeria, Câmera, Documento, Localização, Contato,
Enquete, GIF) e o composer com apenas `+`, emoji e enviar/gravar. A edição de mensagem vira um modo
do composer, não uma tela.

### 3.8 Paleta multicolorida fora da marca (P2)

S11 usa 7 cores (azul `#5AA9FF`, laranja `#D9822B`, rosa `#D6336C`, roxo `#6D52D6`, verde `#1F9D55`)
para atalhos. Os avatares coloridos são aceitáveis (identidade por pessoa), mas os atalhos competem
com o teal e parecem outro app. Usar `primaryContainer`/`surfaceVariant` e reservar cor para
significado (online, erro, não lido).

### 3.9 Ícones com pesos diferentes (P2)

Traços de 1,4 / 2 / 2,2 / 2,4 / 3 no mesmo conjunto. Padronizar 2dp em grid 24, com 1,5 para
ícones grandes decorativos.

---

## 4. Tela a tela

Legenda: **P0** quebra uso ou acessibilidade · **P1** afeta experiência · **P2** polimento.

### S01 · Splash
- **P1** — Três pontos de paginação sem páginas: ou é splash (remover dots e "v1.0") ou é onboarding
  (3 telas com título, subtítulo, "Pular" e "Começar"). Hoje não é nem um nem outro.
- **P2** — "v1.0" na splash é ruído; versão pertence a Ajustes → Sobre.
- **P1** — No Android 12+ o splash do sistema já existe; desenhar um segundo splash gera "splash
  duplo". Usar `SplashScreen` API e manter esta arte só como ícone/transição.
- **Bom:** gradiente e wordmark legíveis.

### S02 · Login por telefone
- **P1** — `+55` fixo e número sem máscara/DDD; falta seletor de país se houver intenção de operar
  fora do Brasil, e falta estado de erro e de carregamento.
- **P1** — Termos em 9sp cinza: ilegível e contraste reprovado. 11sp + links sublinhados.
- **P2** — "Continuar" fixo no rodapé com o conteúdo no topo deixa um vazio grande; ancorar o CTA
  logo abaixo do campo ou usar `imeAction`.
- **P1** — Não define o que acontece com número inválido, bloqueado ou sem SMS.

### S03 · Verificação
- **P0** — Seis caixas independentes convidam a implementar 6 campos; isso quebra colar código,
  autofill e SMS Retriever. Implementar **um** campo com `visualTransformation` em 6 células.
- **P1** — Faltam: erro "código inválido", reenvio desabilitado com contador real, "Reenviar por
  SMS/WhatsApp", acessibilidade do contador.
- **P2** — "Usar código do SMS" é redundante se o SMS Retriever funcionar; se for outro canal,
  rotular a origem.
- **Bom:** espaçamento das caixas e foco visível.

### S04 · Setup de perfil
- **P1** — Foto sem estados (enviando, falhou, remover). O "toque para adicionar" precisa de
  progresso e de opção "remover foto".
- **P2** — Contador `19/139` herdado do WhatsApp; definir limite próprio e explicar no `supportingText`.
- **P2** — Não há "Pular". Se o perfil é obrigatório, tudo bem — mas declarar essa regra.
- **Bom:** contador e hierarquia do formulário.

### S05 · Home · Conversas
- **P1** — Sem barra de status: decidir edge-to-edge e desenhar o header com inset.
- **P1** — Ponto verde no avatar sem legenda (online? não lido?) e dependente só de cor. Usar texto
  "online" no header, não no avatar da lista.
- **P1** — Aba "Grupos" + chip "Grupos" (duplicação, ver 3.6).
- **P1** — Ícone de "Config" é um sol/brilho — parece tema, não ajustes. Usar engrenagem.
- **P1** — Lista não mostra: fixadas, silenciadas, arquivadas, "digitando…", ícone do tipo de mídia,
  status de envio, divisória de "não lidas".
- **P2** — "Dom" vs "14:32" sem regra (hoje: hora; ontem: "Ontem"; semana: dia; antigo: data).
- **P2** — A lista inteira é um card com sombra; em 30 conversas a sombra vira moldura pesada.
  Superfície + divisores resolve.
- **Bom:** badges 2+1 coerentes com "3 novas"; avatares com iniciais.

### S06 · Busca
- **P2** — O campo mostra "anã" (provável erro de digitação de "ana" no mockup).
- **P1** — Faltam: estado "nenhum resultado", carregando, destaque do termo encontrado e busca
  dentro da conversa.
- **P2** — "Buscas recentes" tem X por item, sem "Limpar tudo"; e não há separador entre seções com
  contagem.
- **Bom:** separar Contatos / Mensagens / Grupos é o padrão certo.

### S07 · Chat individual
- **P1** — "Lido 14:37" solto entre as bolhas parece uma mensagem. Recibo deve ser colado à bolha
  (✓✓ + "Lido") ou removido.
- **P1** — Hora em **todas** as bolhas; agrupar mensagens consecutivas e mostrar hora só na última
  do grupo.
- **P1** — Sem ticks de enviado/entregue/lido por mensagem.
- **P1** — Sem ações de mensagem: responder citando, reagir, encaminhar, copiar, apagar, editar
  (S09 tem edição, mas não há como iniciá-la).
- **P1** — Hora em 9,5sp com contraste 1,5–2,9: ilegível (3.1).
- **P2** — Header sem elevação/divisória: ao rolar, o conteúdo passa por baixo sem separação.
- **P2** — Sem botão de áudio (segurar para gravar) — mensageiro sem áudio no MVP é uma escolha,
  mas precisa ser explícita.
- **P2** — Sem indicador de criptografia.
- **Bom:** alinhamento e largura das bolhas; composer de 56dp com anexo e enviar.

### S08 · Chat em grupo
- **P1** — Nome do remetente em 10,5sp `#7D8791` (3,39): subir para 11sp e `#5F6B75`.
- **P1** — Mensagens consecutivas da mesma pessoa repetem o nome; agrupar.
- **P1** — Sem mensagens de sistema ("Ana criou o grupo", "Marina entrou") e sem divisória de data
  além de "HOJE".
- **P2** — Sem avatar por mensagem; em grupos grandes ajuda a escanear.
- **Bom:** subtítulo do header com membros; bolhas de cores diferentes por lado.

### S09 · Composer expandido / edição
- **P0** — **Não existe campo editável.** O bloco cinza é texto estático: não há cursor, teclado,
  contador nem como alterar o texto. É a tela mais quebrada do conjunto.
- **P0** — Dois modos misturados: "Editando mensagem" + "Cancelar/Salvar" (edição de mensagem) e
  "composer expandido" (texto longo) no mesmo sheet. Separar:
  - **Editar mensagem:** texto pré-preenchido, X e ✓ no topo, "Salvar" desabilitado se não mudou.
  - **Composer expandido:** campo multilinha, contador, menções, rascunho.
- **P1** — Duas fileiras de ações (ícones + chips) + S11 = três superfícies (3.7).
- **P1** — "Cancelar/Salvar" ocupam ~110dp de altura; em modo edição, viram X/✓.
- **P1** — Faltam menções (`@`), formatação, salvar rascunho e comportamento com o teclado aberto.
- **Bom:** o sheet com cantos de 30dp e o tom de fundo.

### S10 · Criar enquete
- **P0** — "Criar" 56×30: 30dp de altura, abaixo de 48.
- **P1** — Falta o essencial de uma enquete: tipo (única/múltipla), prazo, limite de opções, quem
  pode adicionar opções, validação de pergunta vazia e de menos de 2 opções.
- **P1** — A **bolha da enquete no chat** não foi desenhada (resultado, barras, votos, encerrada).
  Sem ela, metade da feature não tem layout.
- **P2** — Toggle desligado `#D5DCDF` com knob branco tem contraste baixo; usar switch M3 com outline.
- **Bom:** agrupamento de opções e a nota "A enquete será enviada na conversa atual."

### S11 · Anexos
- **P1** — 7 cores fora da paleta (3.8); unificar em teal/neutro.
- **P2** — "GIF" é texto, não ícone; quebra a grade visual.
- **P2** — Faltam "Mais" (para crescer sem redesenhar) e "Áudio".
- **Bom:** sheet com handle, itens de 56dp, rótulos curtos.

### S12 · Galeria
- **P1** — Placeholders coloridos: não dá para avaliar recorte, contraste do badge sobre foto clara,
  nem a sensação de seleção. Trocar por 9 fotos reais.
- **P1** — Faltam: troca de álbum, tile de câmera, limite de seleção, compressão/qualidade e estado
  de permissão negada.
- **P2** — Badge de seleção 22dp no canto pode sumir sobre foto clara; adicionar scrim.
- **P2** — "Recentes" sem indicação de que é um seletor de álbum.
- **Bom:** numeração, resumo de itens/tamanho e CTA "Enviar (3)".

### S13 · Prévia de mídia
- **P0** — Contraste: ícone `#4E6664` sobre `#1D2A2B` = **2,40**; miniaturas quase invisíveis.
- **P0** — Botões de 40–42dp (X, editar, enviar, ferramentas) abaixo de 48.
- **P1** — Sem foto real: 80% da tela é um retângulo vazio. Não avalia zoom, swipe entre mídias,
  legenda sobre imagem clara/escura, nem recorte.
- **P2** — Faltam "adicionar mais", "enviar como documento" e opção de qualidade.
- **Bom:** barra "1 de 3", campo de legenda e ações de edição/figurinha/documento.

### S14 · Criar grupo
- **P0** — "Criar" 30dp de altura.
- **P1** — X dos chips de participantes é pequeno (~24dp).
- **P2** — Faltam "selecionar todos", busca vazia, limite de participantes e validação de nome.
- **P2** — Sem descrição do grupo (opcional) e sem indicar quem pode adicionar membros.
- **Bom:** checkbox circular consistente e contador "Participantes · 3".

### S15 · Detalhes do grupo
- **P1** — Sem barra de status: o hero fica sob o notch. Insets.
- **P1** — Faltam: mídia/links/documentos do grupo, descrição, permissões (quem edita/adiciona),
  link de convite e silenciar com duração.
- **P1** — Badge "admin" em 9,5sp com contraste baixo.
- **P2** — "Limpar conversa" e "Sair do grupo" em cards separados; agrupar em "Ações" com estilo
  destrutivo consistente.
- **Bom:** três ações rápidas (Adicionar/Buscar/Silenciar), lista de membros com "ver todos".

### S16 · Perfil de contato
- **P1** — Header teal sem status bar/insets.
- **P1** — "Silenciar" sem estado (silenciado), e "Mais" sem definir o menu.
- **P2** — Bloquear/Denunciar em card branco com texto vermelho; usar `errorContainer`.
- **P2** — Faltam grupos em comum e "mídia" incluir áudio/documentos.
- **Bom:** "Conversa desde Mar 2025" e telefone/visto por último.

### S17 · Notificações
- **P1** — Não cobre o que o Android exige desde a API 26: **canais** (mensagens, grupos, menções),
  importância, som/vibração por canal, LED, "testar notificação".
- **P1** — Estado de permissão negada (Android 13+) com CTA para abrir as configurações do sistema.
- **P1** — "Silenciar à noite 22:00–07:00" sem seletor de horário.
- **P2** — Toggles 40×24 com área abaixo de 48.
- **Bom:** separar Mensagens / Grupos / Não perturbe e "Mostrar prévia" (privacidade).

### S18 · Meu perfil
- **P1** — **Sem botão voltar**, apesar de ser subpágina de Ajustes.
- **P1** — Sem status bar/insets no hero.
- **P1** — Faltam: `@username`, bio editável, privacidade detalhada (visto por último, foto, recados),
  dispositivos/sessões, sair e apagar conta.
- **P2** — "128 mensagens" é métrica de vaidade; se não gera ação, remover.
- **Bom:** estatísticas em três colunas, QR Code e "Quem pode me ver".

### S19 · Configurações
- **P1** — "Aparência: Claro" sem dark theme desenhado (3.4).
- **P1** — Faltam: backup, exportar dados, atualizações, termos/privacidade, licenças, sair, apagar
  conta (exigido por política de app e LGPD).
- **P2** — Sem "Ajuda/Sobre" e sem versão clicável (build number).
- **Bom:** card de perfil no topo e agrupamento Geral/Segurança.

### S20 · Home vazia
- **P1** — Sem barra de status/insets.
- **P2** — O subtítulo do header "Sem conversas por aqui" duplica o título do empty state.
- **P2** — "Nova conversa"/"Novo grupo" já existem no ícone de lápis do header e no CTA — três
  caminhos para a mesma ação. Manter o CTA e o lápis, remover a duplicação textual.
- **Bom:** empty state com ícone, mensagem e duas ações hierarquizadas.

---

## 5. Tokens revisados

### Cor — claro

| Papel | Valor | Contraste | Uso |
| --- | --- | --- | --- |
| `primary` | `#07766F` | 5,48 c/ branco | botões, links, ícones ativos |
| `onPrimary` | `#FFFFFF` | — | texto em botão |
| `primaryContainer` | `#DFF6F2` | — | chips, ícones de fundo |
| `onPrimaryContainer` | `#066B65` | 5,64 | texto em chip |
| `gradientStart` | `#0A857D` | 4,50 c/ branco | início do gradiente de bolha/botão |
| `gradientEnd` | `#07766F` | 5,48 c/ branco | fim do gradiente |
| `background` | `#F3F7F8` | — | fundo |
| `surface` | `#FFFFFF` | — | cards, bolhas recebidas |
| `onSurface` | `#1B2127` | 15,05 | texto principal |
| `onSurfaceVariant` | `#5F6B75` | 5,06 | texto secundário |
| `outline` | `#C9D5D8` | — | divisores |
| `success` / online | `#0B7A5A` | 4,93 | online, confirmação |
| `error` | `#B3261E` | 6,54 c/ branco | erro, destrutivo |
| `timestampOnBubble` | `#D7F4EF` | 4,72 | hora na bolha enviada |

### Cor — escuro (proposto)

| Papel | Valor | Contraste |
| --- | --- | --- |
| `background` | `#0F1417` | — |
| `surface` | `#161C20` | — |
| `surfaceVariant` | `#1E262B` | — |
| `primary` | `#3ADBC7` | 10,71 sobre o fundo |
| `onPrimary` | `#00332F` | — |
| `onSurface` | `#E6EEF0` | 15,76 |
| `onSurfaceVariant` | `#9BB0B2` | 8,16 |
| `outline` | `#3A464B` | — |
| bolha enviada | `#0E6F69` com texto `#FFFFFF` | 6,01 |

### Tipografia

| Token | Tamanho/linha | Uso |
| --- | --- | --- |
| `displaySmall` | 28/34 | número de estatística, splash |
| `headlineSmall` | 22/28 | título de tela hero |
| `titleLarge` | 18/24 | nome de contato, cabeçalho |
| `titleMedium` | 16/22 | nome do grupo, seção |
| `bodyLarge` | 15/22 | mensagem |
| `bodyMedium` | 14/20 | corpo |
| `bodySmall` | 13/18 | secundário |
| `labelLarge` | 13/18 | botão |
| `labelMedium` | 12/16 | chip |
| `labelSmall` | **11/14** | hora, metadado (mínimo) |

### Espaçamento, raio e tamanho

- Espaçamento: 4 / 8 / 12 / 16 / 20 / 24 (padding de tela 20; card 16).
- Raio: 12 (chip), 16 (card), 20 (sheet/hero), 24 (botão pill), 18 (bolha).
- Toque: **48dp** em tudo que é acionável.
- Composer: 56dp fechado, 48dp de botão, campo com raio 24.
- Item de lista: 72dp; avatar 48 (lista) / 40 (header) / 24 (mensagem em grupo).
- Top bar: 56 + inset de status.
- Bolha: largura máxima 78% da tela; padding 12×8; hora alinhada à direita na última linha.

### Componentes que faltam especificar

- bolha de imagem/vídeo/áudio/arquivo/localização/enquete/figurinha;
- barra de resposta citada;
- reações;
- divisor de data;
- mensagem de sistema;
- tick de status (enviando/enviado/entregue/lido/falhou);
- banner de conexão;
- skeleton de lista;
- snackbar de erro com ação;
- folha de ações de mensagem (long press);
- seleção múltipla de mensagens.

---

## 6. Telas e estados que faltam

Prioridade alta (MVP):

1. Onboarding de permissões (notificação, contatos) — Android 13+.
2. Chat vazio / conversa nova.
3. Sem conexão + mensagens pendentes.
4. Mensagem falhou + "Tentar novamente".
5. Upload de mídia (progresso e falha).
6. Perfil público de contato sem conversa (hoje S16 assume conversa existente).
7. Adicionar participantes a grupo existente.
8. Mídia/links/documentos do grupo.
9. Bloqueio de app por PIN (S19 promete).
10. Sair / apagar conta (S19).

Prioridade média:

11. Arquivadas, fixadas, silenciadas.
12. Seleção múltipla de mensagens.
13. Busca dentro da conversa.
14. QR Code (S18 promete) e leitura de QR.
15. Sessões/dispositivos conectados.
16. Backup e exportação (LGPD).
17. Tela de erro genérica/offline global.

---

## 7. Checklist de aceite do redesign

- [ ] Todos os pares texto/fundo ≥ 4,5:1 (ou ≥ 3:1 para ≥ 18sp/negrito).
- [ ] Todo elemento acionável com área ≥ 48×48dp.
- [ ] Nenhum texto de interface abaixo de 11sp.
- [ ] Dark theme nas 6 telas principais, com os mesmos tokens semânticos.
- [ ] Estados: vazio, carregando, erro, offline, sem permissão — em cada tela de dados.
- [ ] Um único ponto de entrada para anexos.
- [ ] Navegação com 3 destinos e back presente em toda subpágina.
- [ ] Insets de status bar e navegação desenhados no hero.
- [ ] Escala tipográfica de 7 passos documentada.
- [ ] Todos os componentes da seção 5 com medidas.

---

## 8. Renders

| Página | Arquivo |
| --- | --- |
| 1 — Entrada | `design/renders/page1.png` |
| 2 — Conversas | `design/renders/page2.png` |
| 3 — Composer e mídia | `design/renders/page3.png` |
| 4 — Mídia e grupos | `design/renders/page4.png` |
| 5 — Conta e estados | `design/renders/page5.png` |

Telas ampliadas: `design/renders/screens/S01.png` … `S20.png`.
