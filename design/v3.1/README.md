# Design v3.1 — fonte

Gerado por código para manter consistência: mudar um token em `LIGHT`/`DARK` no topo de
`generate.py` regenera todas as 12 telas.

## Gerar

```bash
python generate.py
```

Isso escreve:

- `svg/` — 12 telas em 340×720;
- `pages/` — 3 folhas de contato (claro, estados, escuro) + `tokens.svg`;
- nada de PNG (o render é passo separado).

## Renderizar

Windows (PowerShell):

```powershell
./render.ps1
```

Ou manualmente, com Chrome/Edge:

```bash
chrome --headless=new --hide-scrollbars --force-device-scale-factor=2 \
  --window-size=880,560 --screenshot=renders/page1.png pages/page1.svg

chrome --headless=new --hide-scrollbars --force-device-scale-factor=2 \
  --window-size=340,720 --screenshot=renders/31-01-home.png svg/31-01-home.svg
```

## Arquivos

| Arquivo | Conteúdo |
| --- | --- |
| `generate.py` | tokens, componentes e as 12 telas |
| `pages/page1.svg` | Home, Chat, Anexos, Busca |
| `pages/page2.svg` | Offline, Falha, Ajustes, Perfil |
| `pages/page3.svg` | Home/Chat/Ajustes/Anexos escuros |
| `pages/tokens.svg` | amostras de cor com contraste calculado |

## Regras

1. Não editar SVG à mão — editar `generate.py`.
2. Nenhum texto abaixo de 11sp; nenhum alvo abaixo de 48dp.
3. Cor de texto sempre de um par testado (ver `docs/04-design-v31.md`).
4. Componente novo entra como função em `generate.py` e é usado em pelo menos duas telas.
