# Design v3.1 — o que mudou em relação ao v3

O v3.1 é o mesmo produto com a **camada de sistema refeita**: contraste AA, alvos de 48dp,
composer único, três destinos, dark theme e os estados que faltavam. A identidade teal, os cartões e
os gradientes continuam.

Arquivos:

- gerador: [`generate.py`](../design/v3.1/generate.py)
- telas em SVG: `design/v3.1/svg/`
- folhas e renders: `design/v3.1/pages/` e `design/v3.1/renders/`
- prévias: `design/v3.1/renders/page1.png` (claro), `page2.png` (estados), `page3.png` (escuro), `tokens.png`

---

## 1. O que foi corrigido

| Problema do v3 | Correção no v3.1 |
| --- | --- |
| Texto secundário em 3,39:1 | `#5F6B75` → **5,06:1** no fundo e 5,46:1 no cartão |
| Branco sobre teal em 3,32:1 | botões e bolhas em `#07766F` → **5,48:1** |
| Hora na bolha em 1,53–2,92:1 | `#D7F4EF` sobre o fim do gradiente → **4,72:1** |
| "online" em 2,22:1 | `#0B7A5A` → **4,93:1** |
| Voltar de 32dp | círculo visual 40dp dentro de área de 48dp |
| "Criar" de 30dp de altura | ações com 48dp de área |
| Chips de 28dp | 34dp visuais, 48dp de área |
| Composer sem campo editável | campo real, `+` e enviar; edição é modo do composer |
| Três superfícies de anexo | uma sheet com 8 ações |
| Aba "Grupos" duplicada | 3 abas + filtro "Grupos" |
| S18 sem voltar | Perfil com voltar e "Sessões e dispositivos" |
| Sem dark theme | 4 telas escuras com tokens próprios |
| Sem estados | offline, envio falho e busca vazia desenhados |
| Header atrás do notch | barra de status desenhada; inset de 24dp |
| Hora repetida em toda bolha | hora só na última do grupo; ticks por mensagem |

---

## 2. Tokens finais

### Claro

| Papel | Valor | Contraste |
| --- | --- | --- |
| Fundo | `#F3F7F8` | — |
| Superfície | `#FFFFFF` | — |
| Texto principal | `#1B2127` | 15,05:1 |
| Texto secundário | `#5F6B75` | 5,06:1 |
| Primário | `#07766F` | 5,48:1 com branco |
| Container | `#DFF6F2` | — |
| Texto no container | `#066B65` | 5,64:1 |
| Gradiente | `#0A857D → #07766F` | 4,50–5,48:1 |
| Hora na bolha | `#D7F4EF` | 4,72:1 |
| Online | `#0B7A5A` | 4,93:1 |
| Erro | `#B3261E` | 6,54:1 |
| Divisor | `#DCE4E6` | — |

### Escuro

| Papel | Valor |
| --- | --- |
| Fundo | `#0F1417` |
| Superfície | `#161C20` |
| Superfície 2 | `#1E262B` |
| Texto | `#E6EEF0` (15,76:1) |
| Secundário | `#9BB0B2` (8,16:1) |
| Primário | `#3ADBC7` (10,71:1) |
| Bolha enviada | `#0E6F69` com branco (6,01:1) |
| Hero | `#0E6F69 → #094B47` |

### Tipografia

| Token | Tamanho | Uso |
| --- | --- | --- |
| Título de tela | 24/700 | hero |
| Título de seção | 18/700 | empty state, sheet |
| Nome | 15–16/700 | lista, header |
| Corpo | 14,5/400 | mensagem |
| Secundário | 12,5/400 | preview |
| Metadado | 11/400–600 | hora, label |
| Mínimo | **11sp** | nada abaixo disso |

### Medidas

- Toque: **48dp** em tudo (visual pode ser 32–40).
- Composer: 56dp; campo com raio 28.
- Item de lista: 70dp; avatar 48.
- Bolha: raio 18, canto de "rabinho" 6, padding 14×.
- Top bar: 56dp + 24dp de status.
- Nav: 64dp, pill ativa de 96×52.
- Espaçamento: 4/8/12/16/20/24; margem de tela 18–26.

---

## 3. Navegação

```
Conversas ─┬─ Chat 1:1
           ├─ Chat em grupo
           ├─ Anexos (sheet)
           └─ Busca
Contatos ──┬─ Perfil de contato
           └─ Novo grupo
Ajustes ───┬─ Perfil
           ├─ Notificações
           ├─ Aparência
           ├─ Armazenamento
           └─ Segurança
```

- Grupos deixam de ser aba: viram **filtro** na home e ação em Contatos.
- Toda subpágina tem voltar; Perfil não é exceção.
- Filtros "Todas / Não lidas / Grupos" cabem em uma linha com 48dp de área.

---

## 4. Componentes especificados

### Lista de conversa
- Avatar 48 (grupo usa inicial + cor).
- Nome 15/700; preview 12,5 com ícone de tipo (foto, documento).
- Hora 11 à direita; badge de não lidas 20dp; sino cortado = silenciada; alfinete = fixada.
- Regra de hora: hoje → `14:32`; ontem → `Ontem`; últimos 7 dias → dia; resto → data.
- Divisores inset a 98dp; cartão com raio 20.

### Bolha
- Recebida: superfície branca, texto escuro.
- Enviada: gradiente, texto branco, hora `#D7F4EF` e ticks.
- Agrupamento: hora só na última do grupo; canto inferior de 6dp na última.
- Resposta citada: barra de 3dp + nome + trecho, dentro da bolha.
- Falha: container de erro, contorno, "Falha ao enviar" + "Tentar novamente".
- "Lido" aparece como linha separada, à direita, com tick duplo.

### Composer
- `+` (48) · campo (raio 28) · emoji (48) · enviar/gravar (48).
- Anexos só na sheet; nada de chips duplicados.
- Modo edição: X e ✓ no topo, "Salvar" desabilitado sem alteração.

### Anexos
- Sheet com 8 itens (Galeria, Câmera, Documento, Localização, Contato, Enquete, GIF, Mais).
- Ícones monocromáticos em `primaryContainer`; 56dp por tile, rótulo 11,5.

### Notificações (v3.1 → implementação)
- Canais: `messages`, `messages_silent`, `groups`.
- Prévia configurável, resposta inline, agrupamento por conversa.
- Tela de ajustes com estado de permissão negada.

---

## 5. Telas

| # | Tela | Arquivo |
| --- | --- | --- |
| 1 | Home claro | `design/v3.1/renders/31-01-home.png` |
| 2 | Chat claro | `design/v3.1/renders/31-02-chat.png` |
| 3 | Anexos unificados | `design/v3.1/renders/31-03-anexos.png` |
| 4 | Busca sem resultado | `design/v3.1/renders/31-04-busca.png` |
| 5 | Home offline | `design/v3.1/renders/31-05-offline.png` |
| 6 | Chat com falha | `design/v3.1/renders/31-06-falha.png` |
| 7 | Ajustes | `design/v3.1/renders/31-07-ajustes.png` |
| 8 | Perfil | `design/v3.1/renders/31-08-perfil.png` |
| 9 | Home escuro | `design/v3.1/renders/31-09-home-dark.png` |
| 10 | Chat escuro | `design/v3.1/renders/31-10-chat-dark.png` |
| 11 | Ajustes escuro | `design/v3.1/renders/31-11-ajustes-dark.png` |
| 12 | Anexos escuro | `design/v3.1/renders/31-12-anexos-dark.png` |

---

## 6. O que ainda não está desenhado

> **Fechado no v3.2** — ver [`05-design-v32.md`](05-design-v32.md). A lista abaixo fica como registro
> do que faltava no v3.1.

Continuam fora do v3.1 (e precisam de decisão antes do código):

1. **Bolhas de mídia**: foto, vídeo, áudio, localização, contato, enquete, figurinha.
2. **Mensagens de sistema** ("Ana criou o grupo") e divisórias de data além de "Hoje".
3. **Áudio**: segurar para gravar, waveform, player.
4. **Seleção múltipla** de mensagens e folha de ações (responder, encaminhar, apagar).
5. **Onboarding de permissões** (notificação 13+, contatos).
6. **Chat vazio** e "novas mensagens".
7. **Upload de mídia** com progresso e falha.
8. **Aparência**: tela com Sistema/Claro/Escuro e prévia.
9. **QR Code**: leitura e compartilhamento.
10. **Bloqueio por PIN**: criação e desbloqueio.
11. **Backup, exportação e apagar conta**.
12. **Tablet/foldable** e layout adaptativo.
13. **Semântica de acessibilidade** (content descriptions, ordem de foco, font scale 200%).

---

## 7. Como regenerar

```bash
python design/v3.1/generate.py

# render (Chrome/Edge headless)
chrome --headless=new --hide-scrollbars --window-size=880,560 \
  --screenshot=design/v3.1/renders/page1.png design/v3.1/pages/page1.svg
```

O gerador é a fonte de verdade: mudar um token em `LIGHT`/`DARK` no topo do arquivo regenera as 12
telas. Não editar os SVGs à mão.
