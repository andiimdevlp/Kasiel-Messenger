#!/usr/bin/env python3
"""Kasiel Messenger — gerador do layout v3.2.

Fecha as lacunas do v3.1: bolhas de mídia/áudio/arquivo/enquete, mensagens de sistema,
seleção e ações, chat vazio, upload, permissões, aparência, PIN, QR, dados/conta,
tablet e folha de componentes.

Reaproveita tokens e componentes do v3.1 (import por caminho).
Uso: python design/v3.2/generate.py
"""

import importlib.util
import random
import sys
from pathlib import Path

ROOT = Path(__file__).parent
V31 = ROOT.parent / "v3.1" / "generate.py"

spec = importlib.util.spec_from_file_location("kasiel_v31", V31)
b = importlib.util.module_from_spec(spec)
sys.modules["kasiel_v31"] = b
spec.loader.exec_module(b)

LIGHT, DARK = b.LIGHT, b.DARK
FONT = b.FONT
tx, rect, circle, line, path, icon = b.tx, b.rect, b.circle, b.line, b.path, b.icon
rounded, avatar, top_bar, status, indicator = b.rounded, b.avatar, b.top_bar, b.status, b.indicator

b.ICONS["ban"] = ["M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M5.6 5.6l12.8 12.8"]
b.ICONS["backspace"] = ["M9 5h11v14H9l-6-7z", "M13 9l5 6", "M18 9l-5 6"]
b.ICONS["fingerprint"] = [
    "M6 11a6 6 0 0 1 12 0",
    "M9 11a3 3 0 0 1 6 0v3a7 7 0 0 1-1.4 4.2",
    "M12 11v5",
    "M3.5 15a10 10 0 0 1 2-6.8",
    "M20.5 15a10 10 0 0 0-2-6.8",
]

SVG_DIR = ROOT / "svg"
PAGE_DIR = ROOT / "pages"
SVG_DIR.mkdir(parents=True, exist_ok=True)
PAGE_DIR.mkdir(parents=True, exist_ok=True)


# ----------------------------------------------------------------- componentes


def header(ctx, name="Ana Lima", sub="online", letter="A", color="#FF9F6B", online=True, group=False):
    t = ctx["t"]
    g = status(ctx)
    g += rect(8, 48, 324, 56, 0, t["surface"])
    g += line(8, 104, 332, 104, t["outline"], 1)
    g += circle(46, 76, 20, t["surface"], None if t["shadow"] else t["outline"], 0 if t["shadow"] else 1, filt=ctx["sh"])
    g += icon("back", 34, 64, 24, t["onSurface"], 2.2)
    g += avatar(78, 58, 36, letter, color, ctx["dark"], online and not group)
    g += tx(122, 72, name, 16, 700, t["onSurface"])
    g += tx(122, 90, sub, 12, 600 if online else 500, t["success"] if online else t["onSurfaceVariant"])
    g += icon("more", 286, 64, 24, t["onSurface"], 2.4)
    return g


def composer(ctx, y=612, placeholder="Mensagem"):
    t = ctx["t"]
    g = rect(18, y, 304, 56, 28, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += icon("plus", 30, y + 16, 24, t["onSurface"], 2.2)
    g += tx(64, y + 33, placeholder, 14, 400, t["onSurfaceVariant"])
    g += icon("emoji", 210, y + 16, 24, t["onSurfaceVariant"], 2)
    g += circle(288, y + 28, 22, ctx["acc"])
    g += icon("send", 276, y + 16, 24, "#FFFFFF", 2)
    return g


def date_chip(ctx, y, label="Hoje"):
    t = ctx["t"]
    return rect(146, y, 48, 22, 11, t["surface2"]) + tx(170, y + 15, label, 11, 600, t["onSurfaceVariant"], "middle")


def system_msg(ctx, y, text):
    t = ctx["t"]
    w = max(120, min(250, len(text) * 5.6 + 28))
    return (
        rect(170 - w / 2, y, w, 24, 12, t["surface2"])
        + tx(170, y + 16, text, 11, 600, t["onSurfaceVariant"], "middle")
    )


_photo_seed = 0


def photo(x, y, w, h, r=14):
    global _photo_seed
    _photo_seed += 1
    u = f"ph{_photo_seed}"
    g = f'<defs><clipPath id="{u}"><rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}"/></clipPath></defs>'
    g += f'<g clip-path="url(#{u})">'
    g += rect(x, y, w, h, 0, "#CFE3E8")
    g += circle(x + w * 0.74, y + h * 0.26, h * 0.10, "#F7E8B0")
    g += path(f"M {x} {y+h} L {x+w*0.34} {y+h*0.42} L {x+w*0.58} {y+h*0.72} L {x+w*0.76} {y+h*0.52} L {x+w} {y+h} Z", fill="#7FAE9B")
    g += path(f"M {x} {y+h} L {x+w*0.26} {y+h*0.66} L {x+w*0.5} {y+h} Z", fill="#5E8F7C")
    g += path(f"M {x+w*0.55} {y+h} L {x+w*0.7} {y+h*0.78} L {x+w*0.9} {y+h} Z", fill="#A7C9B8")
    g += "</g>"
    return g


def media_bubble(ctx, x, y, w, ph, out=False, time=None, caption=None, progress=None, reaction=None):
    t = ctx["t"]
    cap = 28 if caption else 0
    h = ph + 8 + cap
    g = rounded(x, y, w, h, 18, 18, 6 if out else 18, 6 if not out else 18, t["bubbleIn"])
    g += photo(x + 4, y + 4, w - 8, ph)
    if caption:
        g += tx(x + 12, y + ph + 24, caption, 12.5, 500, t["onSurface"])
    if time:
        g += rect(x + w - 60, y + ph - 24, 50, 19, 9, "#000000", opacity="0.45")
        g += tx(x + w - 16, y + ph - 10, time, 10.5, 600, "#FFFFFF", "end")
    if progress is not None:
        g += rect(x + 4, y + 4, w - 8, ph, 14, "#0B1A1A", opacity="0.45")
        cx, cy, r = x + w / 2, y + ph / 2 + 2, 21
        g += circle(cx, cy, r, "none", "#FFFFFF", 3, opacity="0.4")
        circ = 2 * 3.1416 * r
        g += (
            f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="none" stroke="#FFFFFF" stroke-width="3" '
            f'stroke-dasharray="{circ * progress:.1f} {circ:.1f}" transform="rotate(-90 {cx} {cy})"/>'
        )
        g += tx(cx, cy + 5, f"{int(progress * 100)}%", 12, 700, "#FFFFFF", "middle")
    if reaction:
        emoji, count = reaction
        g += rect(x + 8, y + h - 14, 46, 24, 12, t["surface"], t["outline"], 1)
        g += tx(x + 18, y + h + 3, emoji, 12, 400, t["onSurface"])
        g += tx(x + 44, y + h + 3, str(count), 11, 700, t["onSurfaceVariant"], "end")
    return g


def audio_bubble(ctx, x, y, w, out=False, time="14:41", dur="0:42"):
    t = ctx["t"]
    h = 56
    g = rounded(x, y, w, h, 18, 18, 6 if out else 18, 6 if not out else 18, ctx["acc"] if out else t["bubbleIn"])
    fg = "#FFFFFF" if out else t["primary"]
    g += circle(x + 28, y + 28, 16, "#FFFFFF" if out else t["primary"])
    g += path(f"M {x+23} {y+20} L {x+35} {y+28} L {x+23} {y+36} Z", fill=t["primary"] if out else "#FFFFFF")
    bars = [6, 11, 17, 22, 14, 9, 13, 21, 26, 18, 10, 6, 15, 23, 16, 8]
    for i, hh in enumerate(bars):
        bx = x + 54 + i * 6
        g += rect(bx, y + 28 - hh / 2, 3, hh, 1.5, fg, opacity="0.9")
    g += tx(x + w - 52, y + 24, dur, 11, 600, fg)
    g += tx(x + w - 12, y + 44, time, 10.5, 400, t["timeOut"] if out else t["timeIn"], "end")
    return g


def file_bubble(ctx, x, y, w, out=False, name="Contrato_v2.pdf", meta="PDF · 1,2 MB", time="14:38", progress=None):
    t = ctx["t"]
    h = 76
    g = rounded(x, y, w, h, 18, 18, 6 if out else 18, 6 if not out else 18, ctx["acc"] if out else t["bubbleIn"])
    tile = "#FFFFFF" if out else t["primaryContainer"]
    ic = "#FFFFFF" if out else t["onPrimaryContainer"]
    g += rect(x + 12, y + 16, 44, 44, 14, tile, opacity="0.18" if out else None)
    g += icon("doc", x + 22, y + 26, 24, ic, 2)
    g += tx(x + 66, y + 30, name, 13, 700, "#FFFFFF" if out else t["onSurface"])
    g += tx(x + 66, y + 46, meta, 11, 400, t["timeOut"] if out else t["onSurfaceVariant"])
    g += tx(x + w - 12, y + h - 10, time, 10.5, 400, t["timeOut"] if out else t["timeIn"], "end")
    if progress is not None:
        g += rect(x + 12, y + h - 8, w - 24, 3, 2, "#FFFFFF" if out else t["surface2"], opacity="0.4" if out else None)
        g += rect(x + 12, y + h - 8, (w - 24) * progress, 3, 2, "#FFFFFF" if out else t["primary"])
    return g


def poll_bubble(ctx, x, y, w, question, options, time="14:52", total=12, voted=None):
    t = ctx["t"]
    row = 38
    h = 46 + len(options) * row + 26
    g = rounded(x, y, w, h, 18, 18, 18, 6, t["bubbleIn"])
    g += tx(x + 14, y + 26, question, 13.5, 700, t["onSurface"])
    for i, (label, pct) in enumerate(options):
        oy = y + 40 + i * row
        g += rect(x + 14, oy, w - 28, 28, 10, t["surface2"])
        g += rect(x + 14, oy, (w - 28) * pct / 100, 28, 10, t["primaryContainer"])
        if voted == i:
            g += icon("check", x + 18, oy + 6, 16, t["onPrimaryContainer"], 2.4)
        g += tx(x + (38 if voted == i else 24), oy + 18, label, 11.5, 500, t["onSurface"])
        g += tx(x + w - 22, oy + 18, f"{pct}%", 11, 700, t["primary"], "end")
    g += tx(x + 14, y + h - 12, f"{total} votos", 10.5, 500, t["onSurfaceVariant"])
    g += tx(x + w - 12, y + h - 12, time, 10.5, 400, t["timeIn"], "end")
    return g


def reaction_chip(ctx, x, y, emoji="♥", count=1, color="#D6336C"):
    t = ctx["t"]
    return (
        rect(x, y, 46, 24, 12, t["surface"], t["outline"], 1)
        + tx(x + 10, y + 17, emoji, 12, 400, color)
        + tx(x + 40, y + 17, str(count), 10.5, 700, t["onSurfaceVariant"], "end")
    )


def selected_badge(ctx, x, y):
    t = ctx["t"]
    return circle(x, y, 12, t["primary"], "#FFFFFF", 2) + icon("check", x - 6, y - 6, 12, "#FFFFFF", 2.6)


# ----------------------------------------------------------------- telas


def chat_media(ctx):
    t = ctx["t"]
    g = header(ctx)
    g += rect(8, 104, 324, 496, 0, t["bg"])
    g += date_chip(ctx, 116)
    g += b.bubble(ctx, 26, 148, 196, 44, ["Olha a vista de hoje!"])
    g += media_bubble(ctx, 26, 200, 250, 170, time="14:37", caption="Trilha do Pico · 6h")
    g += reaction_chip(ctx, 40, 356, "❤", 1)
    g += audio_bubble(ctx, 94, 430, 220, out=True, time="14:41", dur="0:42")
    g += file_bubble(ctx, 26, 500, 240, out=False, name="Mapa_da_trilha.pdf", meta="PDF · 860 KB", time="14:43")
    g += composer(ctx)
    g += indicator(ctx)
    return g


def chat_poll(ctx):
    t = ctx["t"]
    g = header(ctx, "Grupo Família", "8 membros · Ana, Pedro", "G", "#9B7BFF", online=False, group=True)
    g += rect(8, 104, 324, 496, 0, t["bg"])
    g += system_msg(ctx, 118, "Ana criou o grupo")
    g += b.bubble(ctx, 26, 152, 214, 44, ["Qual o melhor dia?"])
    g += poll_bubble(ctx, 26, 204, 280, "Melhor dia para a reunião?", [("Segunda, 30/11", 45), ("Terça, 1/12", 35), ("Quarta, 2/12", 20)], time="14:52", total=12, voted=0)
    g += b.bubble(ctx, 144, 442, 170, 44, ["Segunda pra mim!"], out=True, time="14:53")
    g += composer(ctx)
    g += indicator(ctx)
    return g


def chat_selection(ctx):
    t = ctx["t"]
    g = header(ctx)
    g += rect(8, 104, 324, 496, 0, t["bg"])
    g += date_chip(ctx, 116)
    g += b.bubble(ctx, 26, 148, 196, 44, ["Oi, tudo bem?"])
    g += b.bubble(ctx, 26, 198, 250, 52, ["Consegue revisar o contrato?"], time="14:35")
    g += b.bubble(ctx, 68, 262, 246, 96, ["Mando até as 18h."], time="14:36", out=True, ticks=True, reply=("Ana", "Consegue revisar o contrato?"))
    # seleção
    g += rect(60, 254, 262, 112, 18, t["primary"], opacity="0.10")
    g += selected_badge(ctx, 310, 266)
    g += b.bubble(ctx, 26, 372, 190, 52, ["Recebido, obrigada!"], time="14:40")

    # barra de ações no lugar do composer
    g += rect(8, 612, 324, 68, 0, t["surface"])
    g += line(8, 612, 332, 612, t["outline"], 1)
    actions = [("Responder", "reply", 48), ("Encaminhar", "send", 132), ("Copiar", "doc", 216), ("Apagar", "x", 296)]
    for label, ic, cx in actions:
        color = t["error"] if label == "Apagar" else t["onSurface"]
        g += icon(ic, cx - 9, 620, 18, color, 2)
        g += tx(cx, 654, label, 11, 600, color, "middle")
    g += indicator(ctx)
    return g


def chat_empty(ctx):
    t = ctx["t"]
    g = header(ctx, "Ana Lima", "online", "A", "#FF9F6B", online=True)
    g += rect(8, 104, 324, 496, 0, t["bg"])
    g += circle(170, 248, 52, t["primaryContainer"])
    g += icon("chat", 144, 222, 52, t["onPrimaryContainer"], 1.6)
    g += tx(170, 344, "Nenhuma mensagem ainda", 18, 700, t["onSurface"], "middle")
    g += tx(170, 368, "Envie a primeira mensagem para Ana.", 12.5, 400, t["onSurfaceVariant"], "middle")
    for i, s in enumerate(["Oi! Tudo bem?", "Podemos falar amanhã?"]):
        w = len(s) * 6.4 + 32
        g += rect(170 - w / 2, 398 + i * 44, w, 34, 17, t["surface"], t["outline"], 1)
        g += tx(170, 419 + i * 44, s, 12, 500, t["onSurface"], "middle")
    g += composer(ctx)
    g += indicator(ctx)
    return g


def chat_upload(ctx):
    t = ctx["t"]
    g = header(ctx)
    g += rect(8, 104, 324, 496, 0, t["bg"])
    g += date_chip(ctx, 116)
    g += media_bubble(ctx, 94, 148, 220, 160, out=True, progress=0.64)
    g += tx(94, 336, "Enviando… 64%", 11.5, 600, t["onSurfaceVariant"])
    g += tx(314, 336, "Cancelar", 11.5, 700, t["error"], "end")
    g += b.bubble(ctx, 26, 360, 210, 52, ["Que lugar é esse?"], time="14:44")
    g += b.bubble(ctx, 26, 430, 246, 52, ["Trilha do Pico, subi ontem."], time="14:45")
    g += composer(ctx)
    g += indicator(ctx)
    return g


def permissions(ctx):
    t = ctx["t"]
    g = status(ctx)
    g += circle(170, 200, 64, t["primaryContainer"])
    g += icon("bell", 142, 172, 56, t["onPrimaryContainer"], 1.8)
    g += circle(214, 170, 13, t["primary"])
    g += icon("check", 207, 163, 14, "#FFFFFF", 2.6)
    g += tx(170, 316, "Não perca nenhuma mensagem", 20, 700, t["onSurface"], "middle")
    g += tx(170, 346, "Ative as notificações para receber", 13, 400, t["onSurfaceVariant"], "middle")
    g += tx(170, 366, "mensagens com o app fechado.", 13, 400, t["onSurfaceVariant"], "middle")
    g += rect(40, 402, 260, 50, 25, ctx["acc"])
    g += tx(170, 433, "Ativar notificações", 14, 700, "#FFFFFF", "middle")
    g += tx(170, 486, "Agora não", 13, 600, t["onSurfaceVariant"], "middle")
    g += tx(170, 596, "Você pode mudar depois em Ajustes › Notificações.", 10.5, 400, t["onSurfaceVariant"], "middle")
    g += indicator(ctx)
    return g


def appearance(ctx):
    t = ctx["t"]
    g = status(ctx)
    g += top_bar(ctx, "Aparência")
    opts = [
        ("Sistema", "Segue o tema do celular", True, None),
        ("Claro", "Sempre claro", False, LIGHT),
        ("Escuro", "Sempre escuro", False, DARK),
    ]
    for i, (label, sub, selected, preview) in enumerate(opts):
        y = 120 + i * 88
        g += rect(18, y, 304, 76, 20, t["surface"], t["primary"] if selected else (None if t["shadow"] else t["outline"]), 2 if selected else 1, filt=ctx["sh"])
        # miniatura
        if preview:
            pbg = "#E9EFF0" if preview is LIGHT else preview["bg"]
            g += rect(32, y + 12, 52, 52, 10, pbg, t["outline"], 1)
            g += rect(32, y + 12, 52, 14, 10, preview["surface"])
            g += rect(38, y + 32, 28, 6, 3, preview["primaryContainer"])
            g += rect(38, y + 44, 38, 6, 3, preview["surface2"])
        else:
            g += rect(30, y + 14, 24, 46, 7, "#0F1417")
            g += rect(58, y + 10, 24, 46, 7, "#F3F7F8", t["outline"], 1)
            g += rect(62, y + 18, 16, 4, 2, "#DFF6F2")
            g += rect(62, y + 25, 12, 4, 2, "#DCE4E6")
            g += rect(34, y + 22, 16, 4, 2, "#123B38")
            g += rect(34, y + 30, 10, 4, 2, "#1E262B")
            g += circle(56, y + 46, 9, t["surface"], t["primary"], 2)
            g += icon("check", 51, y + 41, 10, t["primary"], 3)
        g += tx(100, y + 30, label, 15, 700, t["onSurface"])
        g += tx(100, y + 49, sub, 11.5, 400, t["onSurfaceVariant"])
        if selected:
            g += circle(292, y + 38, 11, t["primary"])
            g += icon("check", 286, y + 32, 12, "#FFFFFF", 2.6)
        else:
            g += circle(292, y + 38, 10, "none", t["outline"], 1.5)
    # prévia
    g += tx(22, 408, "Prévia", 12, 700, t["onSurfaceVariant"])
    g += rect(18, 420, 304, 148, 20, t["bg"])
    g += rect(26, 428, 288, 132, 16, t["surface"])
    g += tx(40, 456, "Conversas", 15, 700, t["onSurface"])
    g += rect(40, 468, 250, 26, 12, t["surface2"])
    g += tx(52, 486, "Buscar conversas", 11, 400, t["onSurfaceVariant"])
    for i, (name, color) in enumerate([("A", "#FF9F6B"), ("P", "#5AA9FF")]):
        ry = 502 + i * 26
        g += circle(50, ry + 10, 10, color)
        g += tx(50, ry + 14, name, 9, 700, "#FFFFFF", "middle")
        g += rect(66, ry + 4, 70, 6, 3, t["outline"])
        g += rect(66, ry + 15, 110, 5, 2.5, t["surface2"])
    g += tx(170, 600, "A mudança vale para o app inteiro.", 11, 400, t["onSurfaceVariant"], "middle")
    g += indicator(ctx)
    return g


def pin(ctx):
    t = ctx["t"]
    g = status(ctx)
    g += circle(170, 128, 32, t["primary"])
    g += icon("chat", 154, 112, 32, "#FFFFFF", 2)
    g += tx(170, 196, "Bem-vindo de volta", 20, 700, t["onSurface"], "middle")
    g += tx(170, 220, "Digite seu PIN para continuar", 12.5, 400, t["onSurfaceVariant"], "middle")
    for i in range(4):
        filled = i < 2
        g += circle(134 + i * 24, 268, 8, t["primary"] if filled else "none", None if filled else t["outline"], 1.5)
    keys = ["1", "2", "3", "4", "5", "6", "7", "8", "9"]
    for i, k in enumerate(keys):
        cx = 90 + (i % 3) * 80
        cy = 344 + (i // 3) * 76
        g += circle(cx, cy, 28, t["surface2"])
        g += tx(cx, cy + 6, k, 18, 600, t["onSurface"], "middle")
    g += circle(90, 572, 28, t["surface2"])
    g += icon("fingerprint", 76, 558, 28, t["onSurface"], 1.8)
    g += circle(170, 572, 28, t["surface2"])
    g += tx(170, 578, "0", 18, 600, t["onSurface"], "middle")
    g += circle(250, 572, 28, t["surface2"])
    g += icon("backspace", 238, 560, 24, t["onSurface"], 2)
    g += tx(170, 644, "Esqueci meu PIN", 12.5, 600, t["primary"], "middle")
    g += indicator(ctx)
    return g


def qr(ctx):
    t = ctx["t"]
    g = status(ctx)
    g += top_bar(ctx, "Meu QR Code")
    g += rect(40, 126, 260, 316, 24, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += qr_pattern(70, 150, 200)
    g += tx(170, 386, "Lucas Silva", 16, 700, t["onSurface"], "middle")
    g += tx(170, 406, "+55 11 98765-4321", 11.5, 400, t["onSurfaceVariant"], "middle")
    g += rect(40, 462, 260, 48, 24, ctx["acc"])
    g += tx(170, 492, "Compartilhar convite", 13.5, 700, "#FFFFFF", "middle")
    g += rect(40, 522, 260, 48, 24, t["surface"], t["outline"], 1)
    g += icon("camera", 96, 534, 24, t["onSurface"], 2)
    g += tx(186, 552, "Escanear QR", 13.5, 700, t["onSurface"], "middle")
    g += tx(170, 608, "Quem escanear pode te adicionar e abrir uma conversa.", 10.5, 400, t["onSurfaceVariant"], "middle")
    g += indicator(ctx)
    return g


def qr_pattern(x, y, size, modules=25):
    rnd = random.Random(42)
    cell = size / modules
    g = rect(x, y, size, size, 0, "#FFFFFF")
    reserved = set()

    def finder(cx, cy):
        out = rect(x + cx * cell, y + cy * cell, 7 * cell, 7 * cell, 2, "#1B2127")
        out += rect(x + (cx + 1) * cell, y + (cy + 1) * cell, 5 * cell, 5 * cell, 1, "#FFFFFF")
        out += rect(x + (cx + 2) * cell, y + (cy + 2) * cell, 3 * cell, 3 * cell, 1, "#1B2127")
        for dx in range(8):
            for dy in range(8):
                reserved.add((cx + dx, cy + dy))
        return out

    g += finder(0, 0) + finder(modules - 7, 0) + finder(0, modules - 7)
    for mx in range(modules):
        for my in range(modules):
            if (mx, my) in reserved:
                continue
            if mx < 8 and my < 8 or mx >= modules - 8 and my < 8 or mx < 8 and my >= modules - 8:
                continue
            if rnd.random() > 0.52:
                g += rect(x + mx * cell, y + my * cell, cell, cell, 0, "#1B2127")
    return g


def data_account(ctx):
    t = ctx["t"]
    g = status(ctx)
    g += top_bar(ctx, "Dados e conta")

    g += tx(22, 132, "Backup", 12, 700, t["onSurfaceVariant"])
    g += rect(18, 142, 304, 72, 20, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += icon("storage", 32, 158, 20, t["onPrimaryContainer"], 2)
    g += tx(62, 174, "Backup automático", 14, 500, t["onSurface"])
    g += tx(62, 193, "Desativado · último backup há 8 dias", 10.5, 400, t["onSurfaceVariant"])
    g += tx(306, 182, "Ativar", 12, 700, t["primary"], "end")

    g += tx(22, 250, "Seus dados", 12, 700, t["onSurfaceVariant"])
    g += rect(18, 260, 304, 148, 20, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += icon("doc", 32, 276, 20, t["onPrimaryContainer"], 2)
    g += tx(62, 292, "Exportar dados", 14, 500, t["onSurface"])
    g += icon("chevron", 296, 278, 18, t["onSurfaceVariant"], 2)
    g += line(66, 324, 306, 324, t["outline"], 1)
    g += icon("storage", 32, 334, 20, t["onPrimaryContainer"], 2)
    g += tx(62, 350, "Armazenamento usado", 14, 500, t["onSurface"])
    g += tx(306, 350, "1,2 GB", 12, 400, t["onSurfaceVariant"], "end")
    g += line(66, 372, 306, 372, t["outline"], 1)
    g += tx(62, 392, "Fotos 780 MB · arquivos 420 MB", 10.5, 400, t["onSurfaceVariant"])

    g += tx(22, 424, "Zona de perigo", 12, 700, t["error"])
    g += rect(18, 434, 304, 96, 20, t["errorContainer"], t["error"], 1)
    g += icon("alert", 32, 452, 20, t["error"], 2)
    g += tx(62, 468, "Apagar conta", 14, 700, t["error"])
    g += tx(62, 487, "Remove mensagens, mídia e contatos para sempre.", 10, 400, t["error"])
    g += tx(62, 514, "Essa ação não pode ser desfeita.", 10, 600, t["error"])

    g += tx(170, 572, "Sair da conta", 13.5, 700, t["onSurface"], "middle")
    g += tx(170, 618, "Kasiel Messenger trata seus dados conforme a LGPD.", 10, 400, t["onSurfaceVariant"], "middle")
    g += tx(170, 636, "Exportação e exclusão ficam disponíveis em até 30 dias.", 10, 400, t["onSurfaceVariant"], "middle")
    g += indicator(ctx)
    return g


# ----------------------------------------------------------------- tablet


def tablet(ctx):
    t = ctx["t"]
    W, H = 680, 720
    g = rect(0, 0, W, H, 30, "#101416")
    g += rect(10, 10, W - 20, H - 20, 22, t["bg"])
    # status
    g += tx(30, 42, "9:41", 13, 700, t["onSurface"])
    g += rect(300, 18, 80, 24, 12, "#101416")
    g += tx(660, 42, "100%", 10, 500, t["onSurfaceVariant"], "end")

    # painel esquerdo
    g += rect(10, 10, 280, 700, 22, t["surface"])
    g += tx(26, 110, "Conversas", 20, 700, t["onSurface"])
    g += circle(250, 98, 18, t["primaryContainer"])
    g += icon("edit", 240, 88, 20, t["onPrimaryContainer"], 2)
    g += rect(26, 126, 248, 40, 20, t["surface2"])
    g += icon("search", 38, 136, 18, t["onSurfaceVariant"], 2)
    g += tx(62, 152, "Buscar", 12, 400, t["onSurfaceVariant"])
    rows = [
        ("Ana Lima", "Oi, tudo bem?", "14:32", "#FF9F6B", "A", 2),
        ("Pedro Costa", "Enviou 2 fotos", "13:15", "#5AA9FF", "P", 1),
        ("Grupo Família", "Pedro: Bom dia!", "20:08", "#9B7BFF", "G", 0),
        ("Marina", "Tudo certo!", "19:15", "#4CC9A6", "M", 0),
        ("João Souza", "Contrato.pdf", "Ontem", "#E879A4", "J", 0),
    ]
    for i, (name, prev, ts, color, letter, unread) in enumerate(rows):
        y = 180 + i * 74
        if i == 0:
            g += rect(18, y - 4, 264, 72, 16, t["primaryContainer"])
        g += avatar(30, y + 8, 44, letter, color)
        g += tx(88, y + 26, name, 14, 700, t["onSurface"])
        g += tx(88, y + 46, prev, 11.5, 400, t["onSurfaceVariant"])
        g += tx(272, y + 26, ts, 10.5, 400, t["onSurfaceVariant"], "end")
        if unread:
            g += circle(260, y + 48, 9, t["primary"])
            g += tx(260, y + 52, str(unread), 10, 700, "#FFFFFF", "middle")

    # painel direito
    x0 = 290
    g += rect(x0, 10, 380, 700, 22, t["bg"])
    g += rect(x0, 10, 380, 64, 22, t["surface"])
    g += circle(x0 + 34, 42, 18, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += icon("back", x0 + 23, 31, 22, t["onSurface"], 2.2)
    g += avatar(x0 + 64, 24, 36, "A", "#FF9F6B")
    g += tx(x0 + 110, 40, "Ana Lima", 15, 700, t["onSurface"])
    g += tx(x0 + 110, 56, "online", 11, 600, t["success"])
    g += icon("more", x0 + 340, 30, 22, t["onSurface"], 2.4)

    g += rect(452, 96, 56, 22, 11, t["surface2"]) + tx(480, 111, "Hoje", 11, 600, t["onSurfaceVariant"], "middle")
    g += b.bubble(ctx, x0 + 16, 126, 210, 44, ["Oi, tudo bem?"])
    g += b.bubble(ctx, x0 + 130, 180, 240, 52, ["Tudo! Acabei de ver o layout."], time="14:33", out=True)
    g += b.bubble(ctx, x0 + 16, 244, 250, 52, ["Ficou bom? O composer mudou.", ], time="14:34")
    g += b.bubble(ctx, x0 + 130, 308, 234, 76, ["Mudou sim, ficou melhor.", ], time="14:35", out=True, ticks=True)

    g += rect(x0 + 16, 600, 348, 56, 28, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += icon("plus", x0 + 30, 616, 24, t["onSurface"], 2.2)
    g += tx(x0 + 64, 633, "Mensagem", 13, 400, t["onSurfaceVariant"])
    g += circle(x0 + 330, 628, 22, ctx["acc"])
    g += icon("send", x0 + 318, 616, 24, "#FFFFFF", 2)
    g += rect(560, 700, 60, 4, 2, t["indicator"], opacity="0.35")
    return g


# ----------------------------------------------------------------- páginas

SCREENS = {
    "32-01-midia": ("Chat com mídia", chat_media, LIGHT, False),
    "32-02-enquete": ("Chat com enquete", chat_poll, LIGHT, False),
    "32-03-selecao": ("Mensagem selecionada", chat_selection, LIGHT, False),
    "32-04-vazio": ("Chat vazio", chat_empty, LIGHT, False),
    "32-05-upload": ("Upload em progresso", chat_upload, LIGHT, False),
    "32-06-permissoes": ("Permissão de notificação", permissions, LIGHT, False),
    "32-07-aparencia": ("Aparência", appearance, LIGHT, False),
    "32-08-pin": ("Desbloqueio por PIN", pin, LIGHT, False),
    "32-09-qr": ("Meu QR Code", qr, LIGHT, False),
    "32-10-dados": ("Dados e conta", data_account, LIGHT, False),
}

PAGES = [
    ("Página 4 — mensagens", "mídia, enquete, seleção e chat vazio", ["32-01-midia", "32-02-enquete", "32-03-selecao", "32-04-vazio"]),
    ("Página 5 — envio e conta", "upload, permissão, aparência e PIN", ["32-05-upload", "32-06-permissoes", "32-07-aparencia", "32-08-pin"]),
]


def render(key):
    _, fn, theme, dark = SCREENS[key]
    return b.shell(theme, fn, dark)


def write_screen(key, body):
    doc = (
        '<?xml version="1.0" encoding="UTF-8"?>'
        '<svg xmlns="http://www.w3.org/2000/svg" width="340" height="720" viewBox="0 0 340 720">'
        f"{body}</svg>"
    )
    (SVG_DIR / f"{key}.svg").write_text(doc, encoding="utf-8")


def write_page(index, title, subtitle, keys):
    width, height = 880, 560
    parts = [rect(0, 0, width, height, 0, "#FFFFFF")]
    parts.append(tx(40, 52, "KASIEL MESSENGER · v3.2", 22, 700, "#1B2127"))
    parts.append(tx(40, 78, f"{title} · {subtitle}", 13, 400, "#5F6B75"))
    for i, key in enumerate(keys):
        x = 40 + i * 210
        body = render(key)
        parts.append(f'<g transform="translate({x} 120) scale(0.5)">{body}</g>')
        parts.append(tx(x + 85, 512, SCREENS[key][0], 13, 700, "#1B2127", "middle"))
    doc = (
        '<?xml version="1.0" encoding="UTF-8"?>'
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}" font-family="{FONT}">'
        + "".join(parts)
        + "</svg>"
    )
    (PAGE_DIR / f"page{index}.svg").write_text(doc, encoding="utf-8")


def write_tablet_page():
    width, height = 880, 560
    body = tablet({"t": LIGHT, "dark": False, "acc": "url(#tacc)", "hero": "url(#thero)", "sh": "url(#tsh)"})
    defs = (
        '<defs><linearGradient id="tacc" x1="0" y1="0" x2="1" y2="1">'
        f'<stop offset="0" stop-color="{LIGHT["acc1"]}"/><stop offset="1" stop-color="{LIGHT["acc2"]}"/></linearGradient>'
        '<linearGradient id="thero" x1="0" y1="0" x2="0.35" y2="1">'
        f'<stop offset="0" stop-color="{LIGHT["hero1"]}"/><stop offset="1" stop-color="{LIGHT["hero2"]}"/></linearGradient>'
        '<filter id="tsh" x="-40%" y="-40%" width="180%" height="180%">'
        '<feDropShadow dx="0" dy="2" stdDeviation="4" flood-color="#000" flood-opacity="0.10"/></filter></defs>'
    )
    parts = [
        rect(0, 0, width, height, 0, "#FFFFFF"),
        tx(40, 52, "KASIEL MESSENGER · v3.2", 22, 700, "#1B2127"),
        tx(40, 78, "Página 6 · identidade e tablet · duas colunas e QR", 13, 400, "#5F6B75"),
        f'<g transform="translate(40 120) scale(0.5)">{b.shell(LIGHT, SCREENS["32-09-qr"][1], False)}</g>',
        f'<g transform="translate(250 120) scale(0.5)">{b.shell(LIGHT, SCREENS["32-10-dados"][1], False)}</g>',
        f'<g transform="translate(460 120) scale(0.5)">{defs}{body}</g>',
        tx(125, 512, "Meu QR Code", 13, 700, "#1B2127", "middle"),
        tx(335, 512, "Dados e conta", 13, 700, "#1B2127", "middle"),
        tx(630, 512, "Tablet · duas colunas", 13, 700, "#1B2127", "middle"),
    ]
    doc = (
        '<?xml version="1.0" encoding="UTF-8"?>'
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}" font-family="{FONT}">'
        + "".join(parts)
        + "</svg>"
    )
    (PAGE_DIR / "page6.svg").write_text(doc, encoding="utf-8")
    # tablet individual
    doc2 = (
        '<?xml version="1.0" encoding="UTF-8"?>'
        f'<svg xmlns="http://www.w3.org/2000/svg" width="680" height="720" viewBox="0 0 680 720" font-family="{FONT}">'
        + defs + body + "</svg>"
    )
    (SVG_DIR / "32-11-tablet.svg").write_text(doc2, encoding="utf-8")


def video_bubble(ctx, x, y, w, ph, time="0:18"):
    g = media_bubble(ctx, x, y, w, ph, time=time)
    cx, cy = x + w / 2, y + ph / 2 - 4
    g += circle(cx, cy, 22, "#000000", opacity="0.45")
    g += path(f"M {cx-6} {cy-12} L {cx+11} {cy} L {cx-6} {cy+12} Z", fill="#FFFFFF")
    return g


def location_bubble(ctx, x, y, w=200):
    t = ctx["t"]
    h = 122
    g = rounded(x, y, w, h, 18, 18, 18, 6, t["bubbleIn"])
    g += rect(x + 4, y + 4, w - 8, 72, 14, "#DDEBE3")
    g += path(f"M {x+6} {y+62} L {x+w-6} {y+34}", "#FFFFFF", 4)
    g += path(f"M {x+44} {y+8} L {x+72} {y+72}", "#FFFFFF", 3)
    g += circle(x + w / 2, y + 40, 10, t["primary"], "#FFFFFF", 3)
    g += tx(x + 12, y + 96, "Parque Ibirapuera", 12, 700, t["onSurface"])
    g += tx(x + 12, y + 113, "Ver no mapa", 11, 600, t["primary"])
    return g


def contact_card(ctx, x, y, w=200):
    t = ctx["t"]
    h = 88
    g = rounded(x, y, w, h, 18, 18, 18, 6, t["bubbleIn"])
    g += avatar(x + 12, y + 14, 44, "A", "#FF9F6B")
    g += tx(x + 68, y + 32, "Ana Lima", 13, 700, t["onSurface"])
    g += tx(x + 68, y + 50, "+55 11 98765-1234", 10, 400, t["onSurfaceVariant"])
    g += rect(x + 68, y + 58, 88, 24, 12, t["primaryContainer"])
    g += tx(x + 112, y + 74, "Mensagem", 10, 700, t["onPrimaryContainer"], "middle")
    return g


def sticker(ctx, x, y, size=112):
    t = ctx["t"]
    g = circle(x + size / 2, y + size / 2, size / 2, "#F7D774")
    g += circle(x + size * 0.36, y + size * 0.4, 4, "#1B2127")
    g += circle(x + size * 0.64, y + size * 0.4, 4, "#1B2127")
    g += path(f"M {x+size*0.3} {y+size*0.58} Q {x+size*0.5} {y+size*0.8} {x+size*0.7} {y+size*0.58}", "#1B2127", 4)
    return g


def forwarded_bubble(ctx, x, y, w=210):
    t = ctx["t"]
    h = 68
    g = rounded(x, y, w, h, 18, 18, 18, 6, t["bubbleIn"])
    g += icon("send", x + 14, y + 12, 13, t["onSurfaceVariant"], 2)
    g += tx(x + 32, y + 24, "Encaminhada", 10.5, 600, t["onSurfaceVariant"])
    g += tx(x + 14, y + 48, "Bom dia a todos!", 14, 400, t["onSurface"])
    g += tx(x + w - 12, y + h - 8, "14:20", 10, 400, t["timeIn"], "end")
    return g


def deleted_bubble(ctx, x, y, w=180):
    t = ctx["t"]
    h = 48
    g = rounded(x, y, w, h, 18, 18, 18, 6, t["surface2"])
    g += icon("ban", x + 12, y + 14, 18, t["onSurfaceVariant"], 2)
    g += tx(x + 38, y + 30, "Mensagem apagada", 12.5, 400, t["onSurfaceVariant"])
    return g


def large_bubble(ctx, x, y, w=220):
    t = ctx["t"]
    h = 112
    g = rounded(x, y, w, h, 18, 18, 18, 6, t["bubbleIn"])
    g += tx(x + 14, y + 32, "Fonte do sistema", 18, 400, t["onSurface"])
    g += tx(x + 14, y + 56, "em 150%: o texto", 18, 400, t["onSurface"])
    g += tx(x + 14, y + 80, "reflui sozinho.", 18, 400, t["onSurface"])
    g += tx(x + w - 14, y + h - 10, "14:48", 13, 400, t["timeIn"], "end")
    return g


def write_components_page():
    width, height = 880, 720
    parts = [rect(0, 0, width, height, 0, "#FFFFFF")]
    parts.append(tx(40, 52, "KASIEL MESSENGER · v3.2", 22, 700, "#1B2127"))
    parts.append(tx(40, 78, "Página 7 · componentes sem tela própria · vídeo, localização, contato, figurinha, encaminhada, apagada e fonte 150%", 12, 400, "#5F6B75"))

    cells = [
        ("Vídeo", lambda x, y: video_bubble({"t": LIGHT, "dark": False, "acc": "url(#cacc)", "sh": None}, x, y, 200, 112), 12),
        ("Localização", lambda x, y: location_bubble({"t": LIGHT, "dark": False, "acc": "url(#cacc)", "sh": None}, x, y), 12),
        ("Contato", lambda x, y: contact_card({"t": LIGHT, "dark": False, "acc": "url(#cacc)", "sh": None}, x, y), 30),
        ("Figurinha", lambda x, y: sticker({"t": LIGHT}, x, y), 20),
        ("Encaminhada", lambda x, y: forwarded_bubble({"t": LIGHT, "dark": False, "acc": "url(#cacc)", "sh": None}, x, y), 40),
        ("Apagada", lambda x, y: deleted_bubble({"t": LIGHT, "dark": False, "acc": "url(#cacc)", "sh": None}, x, y), 50),
        ("Fonte do sistema 150%", lambda x, y: large_bubble({"t": LIGHT, "dark": False, "acc": "url(#cacc)", "sh": None}, x, y), 16),
    ]
    defs = (
        '<defs><linearGradient id="cacc" x1="0" y1="0" x2="1" y2="1">'
        f'<stop offset="0" stop-color="{LIGHT["acc1"]}"/><stop offset="1" stop-color="{LIGHT["acc2"]}"/></linearGradient></defs>'
    )
    for i, (label, draw, dy) in enumerate(cells):
        col, row = i % 3, i // 3
        x = 40 + col * 270
        y = 120 + row * 190
        parts.append(rect(x, y, 240, 150, 18, "#F7FAFA", "#E3EAEC", 1))
        parts.append(f'<g transform="translate({x + 10} {y + 12 + dy})">{draw(0, 0)}</g>')
        parts.append(tx(x + 120, y + 172, label, 12, 700, "#1B2127", "middle"))
    parts.append(defs)
    doc = (
        '<?xml version="1.0" encoding="UTF-8"?>'
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}" font-family="{FONT}">'
        + "".join(parts)
        + "</svg>"
    )
    (PAGE_DIR / "page7.svg").write_text(doc, encoding="utf-8")


def main():
    for key in SCREENS:
        write_screen(key, render(key))
    for i, (title, subtitle, keys) in enumerate(PAGES, 4):
        write_page(i, title, subtitle, keys)
    write_tablet_page()
    write_components_page()
    print(f"{len(SCREENS)} telas + tablet + componentes, 4 páginas em {ROOT}")


if __name__ == "__main__":
    main()
