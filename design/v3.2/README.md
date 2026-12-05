# Design v3.2 — fonte

Fecha as lacunas do v3.1 (mídia, seleção, estados, permissões, conta, tablet). Reaproveita tokens,
`shell`, bolhas e ícones do v3.1 por import de caminho — **uma cor muda nos dois**.

## Gerar

```bash
python generate.py
cd .. && cd v3.2 && ./render.ps1
```

Saída:

- `svg/` — 10 telas de telefone + `32-11-tablet.svg` (680×720);
- `pages/` — página 4 (mensagens), 5 (envio/conta), 6 (QR/dados/tablet), 7 (componentes);
- `renders/` — PNGs em 2×.

## Dependência

`generate.py` carrega `../v3.1/generate.py` via `importlib`. Não renomeie a pasta `v3.1` sem ajustar
o caminho. O v3.1 continua sendo a fonte dos tokens `LIGHT`/`DARK` e dos componentes base.

## Regras

1. Não editar SVG à mão.
2. Componente novo começa em `generate.py`, com nome e comentário.
3. Mantém 48dp de toque, 11sp mínimo e contraste AA.
4. Toda tela nova precisa entrar em `SCREENS` e em uma página.
