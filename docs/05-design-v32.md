# Design v3.2 — fechamento

Fecha as 13 pendências apontadas no [v3.1](04-design-v31.md): bolhas de mídia, áudio, arquivo,
enquete, localização, contato, figurinha, mensagens de sistema/encaminhada/apagada, seleção e ações,
chat vazio, upload, permissões, aparência, PIN, QR, dados/conta e tablet.

Arquivos:

- gerador: [`generate.py`](../design/v3.2/generate.py) — reaproveita tokens e componentes do v3.1
- telas: `design/v3.2/svg/` (10 telas + tablet)
- páginas: `design/v3.2/pages/` (4, 5, 6, 7)
- renders: `design/v3.2/renders/`

---

## 1. Lacuna → solução

| Lacuna do v3.1 | Onde foi resolvida |
| --- | --- |
| Bolhas de imagem/vídeo/áudio/arquivo/localização/contato/enquete/figurinha | `32-01-midia`, `32-02-enquete` e `page7` |
| Mensagens de sistema e divisórias de data | `32-02-enquete` ("Ana criou o grupo") |
| Áudio (waveform e duração) | `32-01-midia` |
| Seleção múltipla e ações | `32-03-selecao` (barra Responder/Encaminhar/Copiar/Apagar) |
| Onboarding de permissões | `32-06-permissoes` |
| Chat vazio | `32-04-vazio` |
| Upload com progresso e cancelamento | `32-05-upload` |
| Aparência (Sistema/Claro/Escuro) | `32-07-aparencia` |
| Bloqueio por PIN | `32-08-pin` |
| QR Code (compartilhar e escanear) | `32-09-qr` |
| Backup, exportação e apagar conta | `32-10-dados` |
| Tablet/foldable de duas colunas | `32-11-tablet` |
| Fonte ampliada (reflow) | `page7` (componente "Fonte do sistema 150%") |

---

## 2. Componentes novos

| Componente | Especificação |
| --- | --- |
| **Imagem** | card 250×206; foto com raio 14; legenda 12,5; hora em pill de scrim sobre a foto; reação sobreposta |
| **Vídeo** | mesma base + play 44 com scrim; duração `0:18` no canto |
| **Áudio** | 220×56; play 32; 16 barras; duração e hora; enviado em gradiente, recebido em superfície |
| **Arquivo** | 240×76; tile de 44; nome 13/700; `PDF · 860 KB` 11; progresso na base quando enviando |
| **Enquete** | 280×186; pergunta 13,5/700; 3 opções de 28dp com barra proporcional; voto marcado; `12 votos` + hora |
| **Localização** | 200×122; mini-mapa 72; pin; nome do lugar; "Ver no mapa" |
| **Contato** | 200×88; avatar 44; nome/telefone; botão "Mensagem" (32 visual, 48 de área) |
| **Figurinha** | 112×112, sem bolha; fundo transparente no app |
| **Encaminhada** | rótulo 10,5 com ícone no topo da bolha |
| **Apagada** | 180×48; `surface2`; ícone de banido; "Mensagem apagada" em 12,5 |
| **Sistema** | pílula central 24dp; 11/600; `surface2` |
| **Seleção** | tint de 10% + borda de 2dp + check de 24 no canto; barra de 4 ações embaixo |
| **Upload** | scrim 45%; anel de progresso 42; percentual central; "Enviando… 64%" e "Cancelar" abaixo |
| **Fonte 150%** | texto 18, três linhas, bolha 220×112; demonstra reflow sem cortar |

Regras mantidas: **48dp** de toque, **11sp** mínimo, contraste AA, raio 18 nas bolhas, canto de 6 no
lado do remetente, margem de 16–20.

---

## 3. Telas

| # | Tela | Arquivo |
| --- | --- | --- |
| 1 | Chat com mídia | `design/v3.2/renders/32-01-midia.png` |
| 2 | Chat com enquete | `design/v3.2/renders/32-02-enquete.png` |
| 3 | Mensagem selecionada | `design/v3.2/renders/32-03-selecao.png` |
| 4 | Chat vazio | `design/v3.2/renders/32-04-vazio.png` |
| 5 | Upload em progresso | `design/v3.2/renders/32-05-upload.png` |
| 6 | Permissão de notificação | `design/v3.2/renders/32-06-permissoes.png` |
| 7 | Aparência | `design/v3.2/renders/32-07-aparencia.png` |
| 8 | Desbloqueio por PIN | `design/v3.2/renders/32-08-pin.png` |
| 9 | Meu QR Code | `design/v3.2/renders/32-09-qr.png` |
| 10 | Dados e conta | `design/v3.2/renders/32-10-dados.png` |
| 11 | Tablet · duas colunas | `design/v3.2/renders/32-11-tablet.png` |
| — | Componentes | `design/v3.2/renders/page7.png` |

---

## 4. Decisões de interação

- **Permissão**: tela própria antes do diálogo do sistema, com "Agora não". Se negada, Ajustes mostra
  o estado e um CTA para as configurações.
- **Seleção**: modo contextual com barra inferior de 4 ações; "Apagar" em `error`.
- **Upload**: progresso no próprio anexo, cancelamento explícito; falha vira mensagem em estado de
  erro com "Tentar novamente" (já no v3.1).
- **Aparência**: padrão é **Sistema**; a troca vale para o app inteiro e não usa dynamic color.
- **PIN**: 4 dígitos, biometria opcional na tecla de impressão digital, recuperação por "Esqueci meu
  PIN" (reautenticação por OTP).
- **QR**: um código para adicionar contato e abrir conversa; "Escanear" usa a câmera e pede permissão
  só no momento do uso.
- **Apagar conta**: confirmação em duas etapas, exportação disponível antes; 30 dias para exclusão
  conforme LGPD.
- **Tablet**: lista de 280 + conversa; em foldable fechado volta para o layout de telefone.

---

## 5. O que ficou fora (para a v1.1)

1. Administração de grupo (promover, remover, editar regras).
2. Silenciar com duração e exceções por conversa.
3. Busca dentro da conversa.
4. Fluxo completo de encaminhar (escolher destino) e de reações (seletor).
5. Responder citando com prévia em miniatura.
6. Filtros de mídia (fotos, links, docs) no perfil do grupo.
7. RTL, i18n e fontes maiores que 150%.
8. Semântica de TalkBack por componente (a especificação existe; falta o desenho de foco).
9. Estados de download de mídia e de mensagem apagada para todos.
10. Tablet em modo paisagem e suporte a caneta.

Esses itens não bloqueiam o início do código: todos são evoluções de componentes já especificados.

---

## 6. Como regenerar

```bash
python design/v3.2/generate.py
cd design/v3.2 && ./render.ps1
```

O v3.2 importa os tokens e componentes do v3.1 por caminho. Mudar uma cor no `LIGHT`/`DARK` do v3.1 e
rodar os dois geradores mantém as quatro páginas coerentes.
