#!/usr/bin/env python3
"""Kasiel Messenger — gerador do layout v3.1.

Produz SVGs (telas individuais e folhas de contato) aplicando as correções da avaliação v3:
contraste AA, alvos de 48dp, composer único, 3 destinos, dark theme e estados de sistema.

Uso:
    python design/v3.1/generate.py
    # depois renderize os SVGs com Chrome/Edge headless (ver README do diretório)
"""

import html
import math
import os
from pathlib import Path

OUT = Path(__file__).parent
SVG_DIR = OUT / "svg"
PAGE_DIR = OUT / "pages"
SVG_DIR.mkdir(parents=True, exist_ok=True)
PAGE_DIR.mkdir(parents=True, exist_ok=True)

FONT = "Inter, 'Segoe UI', Arial, sans-serif"

# ----------------------------------------------------------------- tokens

LIGHT = {
    "bg": "#F3F7F8",
    "surface": "#FFFFFF",
    "surface2": "#EEF3F4",
    "onSurface": "#1B2127",
    "onSurfaceVariant": "#5F6B75",
    "primary": "#07766F",
    "onPrimary": "#FFFFFF",
    "primaryContainer": "#DFF6F2",
    "onPrimaryContainer": "#066B65",
    "outline": "#DCE4E6",
    "success": "#0B7A5A",
    "error": "#B3261E",
    "errorContainer": "#FBE9E7",
    "hero1": "#0A857D",
    "hero2": "#07766F",
    "acc1": "#0A857D",
    "acc2": "#07766F",
    "onHero": "#FFFFFF",
    "onHeroMuted": "#F1FCFA",
    "bubbleIn": "#FFFFFF",
    "bubbleInText": "#1B2127",
    "bubbleOutText": "#FFFFFF",
    "timeIn": "#5F6B75",
    "timeOut": "#D7F4EF",
    "navActiveBg": "#DFF6F2",
    "navActiveFg": "#066B65",
    "statusFg": "#1B2127",
    "edge": "rgba(0,0,0,0.05)",
    "indicator": "#1B2127",
    "badgeBg": "#07766F",
    "badgeFg": "#FFFFFF",
    "bannerBg": "#FFF4D6",
    "bannerBorder": "#E5C77E",
    "bannerText": "#5C3D00",
    "bannerSub": "#6B4A00",
    "shadow": True,
}

DARK = {
    "bg": "#0F1417",
    "surface": "#161C20",
    "surface2": "#1E262B",
    "onSurface": "#E6EEF0",
    "onSurfaceVariant": "#9BB0B2",
    "primary": "#3ADBC7",
    "onPrimary": "#00332F",
    "primaryContainer": "#123B38",
    "onPrimaryContainer": "#7FE7DB",
    "outline": "#2A3439",
    "success": "#4FD1A5",
    "error": "#F2B8B5",
    "errorContainer": "#3A1D1D",
    "hero1": "#0E6F69",
    "hero2": "#094B47",
    "acc1": "#0F7A73",
    "acc2": "#0A5752",
    "onHero": "#FFFFFF",
    "onHeroMuted": "#CFEDE9",
    "bubbleIn": "#1E262B",
    "bubbleInText": "#E6EEF0",
    "bubbleOutText": "#FFFFFF",
    "timeIn": "#9BB0B2",
    "timeOut": "#D7F4EF",
    "navActiveBg": "#123B38",
    "navActiveFg": "#7FE7DB",
    "statusFg": "#E6EEF0",
    "edge": "rgba(255,255,255,0.07)",
    "indicator": "#E6EEF0",
    "badgeBg": "#3ADBC7",
    "badgeFg": "#00332F",
    "bannerBg": "#2A2114",
    "bannerBorder": "#5C4A1F",
    "bannerText": "#F0D9A8",
    "bannerSub": "#D8C08A",
    "shadow": False,
}

# ----------------------------------------------------------------- helpers


def esc(s):
    return html.escape(str(s), quote=True)


def tx(x, y, s, size=14, weight=400, fill="#1B2127", anchor="start", opacity=None):
    o = f' opacity="{opacity}"' if opacity is not None else ""
    return (
        f'<text x="{x}" y="{y}" font-size="{size}" font-weight="{weight}" '
        f'fill="{fill}" text-anchor="{anchor}"{o}>{esc(s)}</text>'
    )


def rect(x, y, w, h, r=0, fill="#fff", stroke=None, sw=1, opacity=None, filt=None, extra=""):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    o = f' opacity="{opacity}"' if opacity is not None else ""
    f = f' filter="{filt}"' if filt else ""
    return (
        f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{r}" '
        f'fill="{fill}"{s}{o}{f}{extra}/>'
    )


def circle(cx, cy, r, fill, stroke=None, sw=1, opacity=None, filt=None):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    o = f' opacity="{opacity}"' if opacity is not None else ""
    f = f' filter="{filt}"' if filt else ""
    return f'<circle cx="{cx}" cy="{cy}" r="{r}" fill="{fill}"{s}{o}{f}/>'


def line(x1, y1, x2, y2, stroke, sw=1, cap="round", opacity=None):
    o = f' opacity="{opacity}"' if opacity is not None else ""
    return (
        f'<line x1="{x1}" y1="{y1}" x2="{x2}" y2="{y2}" stroke="{stroke}" '
        f'stroke-width="{sw}" stroke-linecap="{cap}"{o}/>'
    )


def path(d, stroke=None, sw=2, fill="none", cap="round", join="round"):
    s = f' stroke="{stroke}" stroke-width="{sw}"' if stroke else ""
    return f'<path d="{d}" fill="{fill}"{s} stroke-linecap="{cap}" stroke-linejoin="{join}"/>'


def rounded(x, y, w, h, rtl, rtr, rbr, rbl, fill, filt=None):
    d = (
        f"M {x + rtl} {y} H {x + w - rtr} "
        f"A {rtr} {rtr} 0 0 1 {x + w} {y + rtr} "
        f"V {y + h - rbr} A {rbr} {rbr} 0 0 1 {x + w - rbr} {y + h} "
        f"H {x + rbl} A {rbl} {rbl} 0 0 1 {x} {y + h - rbl} "
        f"V {y + rtl} A {rtl} {rtl} 0 0 1 {x + rtl} {y} Z"
    )
    f = f' filter="{filt}"' if filt else ""
    return f'<path d="{d}" fill="{fill}"{f}/>'


ICONS = {
    "back": ["M15 5l-7 7 7 7"],
    "search": ["M10.5 3.5a7 7 0 1 0 0 14 7 7 0 0 0 0-14z", "M15.8 15.8l4.7 4.7"],
    "search_off": ["M10.5 3.5a7 7 0 1 0 0 14 7 7 0 0 0 0-14z", "M15.8 15.8l4.7 4.7", "M3 3l18 18"],
    "edit": ["M4 20h4L19 9l-4-4L4 16z", "M13.5 6.5l4 4"],
    "more": ["M5 12h.01", "M12 12h.01", "M19 12h.01"],
    "plus": ["M12 5v14", "M5 12h14"],
    "emoji": ["M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M8.5 14Q12 17.5 15.5 14", "M9 9.6h.01", "M15 9.6h.01"],
    "mic": ["M9 5a3 3 0 0 1 6 0v6a3 3 0 0 1-6 0z", "M5 11a7 7 0 0 0 14 0", "M12 18v3", "M8.5 21h7"],
    "send": ["M3.5 11.2L20.5 3.5l-7.7 17-2.3-7.2z", "M10.5 13.5L20.5 3.5"],
    "image": ["M4 4h16a1 1 0 0 1 1 1v14a1 1 0 0 1-1 1H4a1 1 0 0 1-1-1V5a1 1 0 0 1 1-1z", "M8.5 10a1.5 1.5 0 1 0 0-3 1.5 1.5 0 0 0 0 3z", "M21 16l-5-5-9 9"],
    "camera": ["M3 7h3l1.5-2h9L18 7h3v13H3z", "M12 17a4 4 0 1 0 0-8 4 4 0 0 0 0 8z"],
    "doc": ["M14 3H7a2 2 0 0 0-2 2v14a2 2 0 0 0 2 2h10a2 2 0 0 0 2-2V8z", "M14 3v5h5", "M9 13h6", "M9 17h6"],
    "pin": ["M12 21s-6.5-5.8-6.5-11a6.5 6.5 0 0 1 13 0c0 5.2-6.5 11-6.5 11z", "M12 12.5a2.2 2.2 0 1 0 0-4.4 2.2 2.2 0 0 0 0 4.4z"],
    "user": ["M12 12a4 4 0 1 0 0-8 4 4 0 0 0 0 8z", "M4 21c0-4.4 3.6-7 8-7s8 2.6 8 7"],
    "users": ["M9 11a3.5 3.5 0 1 0 0-7 3.5 3.5 0 0 0 0 7z", "M2.5 20c0-3.6 2.9-6 6.5-6s6.5 2.4 6.5 6", "M16 4.5a3.5 3.5 0 0 1 0 6.8", "M18 14.3c2 .9 3.5 3 3.5 5.7"],
    "poll": ["M5 20V11", "M12 20V5", "M19 20v-6"],
    "sliders": ["M4 8h16", "M4 16h16", "M9 8a2 2 0 1 0 0-4 2 2 0 0 0 0 4z", "M15 16a2 2 0 1 0 0-4 2 2 0 0 0 0 4z"],
    "chat": ["M4 5h16v11H9l-5 4z"],
    "bell": ["M6 16V11a6 6 0 0 1 12 0v5l2 2H4z", "M10 20.5a2 2 0 0 0 4 0"],
    "lock": ["M5 11h14v10H5z", "M8 11V8a4 4 0 0 1 8 0v3"],
    "shield": ["M12 3l8 3v5.5c0 5-3.4 8.4-8 9.5-4.6-1.1-8-4.5-8-9.5V6z"],
    "globe": ["M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M3 12h18", "M12 3c2.6 2.8 2.6 15.2 0 18", "M12 3c-2.6 2.8-2.6 15.2 0 18"],
    "storage": ["M4 6c0-1.7 3.6-3 8-3s8 1.3 8 3-3.6 3-8 3-8-1.3-8-3z", "M4 6v12c0 1.7 3.6 3 8 3s8-1.3 8-3V6"],
    "check": ["M5 13l4 4L19 7"],
    "double_check": ["M2 13l4 4L16 7", "M9 17l3 3L22 10"],
    "clock": ["M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 7v5l3 2"],
    "x": ["M6 6l12 12", "M18 6L6 18"],
    "chevron": ["M9 6l6 6-6 6"],
    "wifi_off": ["M2 2l20 20", "M2 8.5a15 15 0 0 1 6.5-3.4", "M15.5 5.2A15 15 0 0 1 22 8.5", "M5 12a10 10 0 0 1 3.2-2.1", "M15.8 10a10 10 0 0 1 3.2 2", "M8.5 15.5a5 5 0 0 1 5.2-.9"],
    "alert": ["M12 21a9 9 0 1 0 0-18 9 9 0 0 0 0 18z", "M12 7.5v5", "M12 16h.01"],
    "logout": ["M9 21H5a2 2 0 0 1-2-2V5a2 2 0 0 1 2-2h4", "M16 17l5-5-5-5", "M21 12H9"],
    "muted": ["M6 16V11a6 6 0 0 1 9.5-4.8", "M18 11v5l2 2H6", "M10 20.5a2 2 0 0 0 4 0", "M3 3l18 18"],
    "gif": ["M4 5h16v14H4z", "M8 15v-5h2", "M9 12.5h1.2", "M13 10v5", "M16 15v-5h2.5", "M16 12.5h2"],
    "qr": ["M4 4h6v6H4z", "M14 4h6v6h-6z", "M4 14h6v6H4z", "M14 14h2v2h-2z", "M18 18h2v2h-2z", "M14 18h2v2h-2z", "M18 14h2v2h-2z"],
    "at": ["M12 21a9 9 0 1 1 9-9", "M12 16a4 4 0 1 0 0-8 4 4 0 0 0 0 8z", "M16 12v2.5a2 2 0 0 0 4 0V12"],
    "reply": ["M9 17l-5-5 5-5", "M4 12h9a7 7 0 0 1 7 7v1"],
}


def icon(name, x, y, size=24, color="#1B2127", sw=2.0):
    scale = size / 24.0
    body = "".join(f'<path d="{d}"/>' for d in ICONS[name])
    return (
        f'<g transform="translate({x} {y}) scale({scale})" fill="none" stroke="{color}" '
        f'stroke-width="{sw}" stroke-linecap="round" stroke-linejoin="round">{body}</g>'
    )


# ----------------------------------------------------------------- shell

_uid = 0


def next_uid():
    global _uid
    _uid += 1
    return _uid


def shell(t, draw, dark=False):
    u = next_uid()
    clip, acc, hero, sh = f"clip{u}", f"acc{u}", f"hero{u}", f"sh{u}"
    ctx = {
        "t": t,
        "dark": dark,
        "acc": f"url(#{acc})",
        "hero": f"url(#{hero})",
        "sh": f"url(#{sh})" if t["shadow"] else None,
    }
    defs = (
        f'<defs><clipPath id="{clip}"><rect x="8" y="8" width="324" height="704" rx="36"/></clipPath>'
        f'<linearGradient id="{acc}" x1="0" y1="0" x2="1" y2="1">'
        f'<stop offset="0" stop-color="{t["acc1"]}"/><stop offset="1" stop-color="{t["acc2"]}"/></linearGradient>'
        f'<linearGradient id="{hero}" x1="0" y1="0" x2="0.35" y2="1">'
        f'<stop offset="0" stop-color="{t["hero1"]}"/><stop offset="1" stop-color="{t["hero2"]}"/></linearGradient>'
        f'<filter id="{sh}" x="-40%" y="-40%" width="180%" height="180%">'
        f'<feDropShadow dx="0" dy="2" stdDeviation="4" flood-color="#000" flood-opacity="0.10"/></filter></defs>'
    )
    content = draw(ctx)
    bezel = rect(0, 0, 340, 720, 44, "#101416")
    screen = rect(8, 8, 324, 704, 36, t["bg"])
    edge = rect(8, 8, 324, 704, 36, "none", t["edge"], 1)
    return (
        f'<g font-family="{FONT}">{defs}{bezel}{screen}'
        f'<g clip-path="url(#{clip})">{content}</g>{edge}</g>'
    )


def status(ctx):
    t = ctx["t"]
    c = t["statusFg"]
    bars = "".join(
        rect(258 + i * 4, 40 - h, 2.4, h, 1, c) for i, h in enumerate([4, 6, 8, 10])
    )
    wifi = (
        path("M276 34a10 10 0 0 1 12 0", c, 1.8)
        + path("M279 37.5a6 6 0 0 1 6 0", c, 1.8)
        + circle(282, 40.5, 1.1, c)
    )
    battery = (
        rect(292, 30, 20, 11, 3, "none", c, 1.4)
        + rect(294.5, 32.5, 13, 6, 1.5, c)
        + rect(313.5, 33.5, 2, 4, 1, c)
    )
    island = rect(120, 18, 100, 26, 13, "#101416")
    return island + tx(26, 40, "9:41", 13, 700, c) + bars + wifi + battery


def indicator(ctx):
    t = ctx["t"]
    return rect(140, 698, 60, 4, 2, t["indicator"], opacity="0.35")


# ----------------------------------------------------------------- components


def avatar(x, y, size, letter, color, dark=False, online=False):
    g = circle(x + size / 2, y + size / 2, size / 2, color)
    g += tx(x + size / 2, y + size / 2 + size * 0.18, letter, size * 0.42, 700, "#FFFFFF", "middle")
    if online:
        g += circle(x + size - 3, y + size - 3, 5.5, "#0B7A5A" if not dark else "#4FD1A5", "#FFFFFF" if not dark else "#0F1417", 2)
    return g


def badge(ctx, cx, cy, n):
    t = ctx["t"]
    return circle(cx, cy, 10, t["badgeBg"]) + tx(cx, cy + 4, str(n), 11, 700, t["badgeFg"], "middle")


def chip(ctx, x, y, w, label, selected=False):
    t = ctx["t"]
    if selected:
        return rect(x, y, w, 34, 17, t["primary"]) + tx(x + w / 2, y + 22, label, 12.5, 700, t["onPrimary"], "middle")
    return (
        rect(x, y, w, 34, 17, t["surface"], t["outline"], 1)
        + tx(x + w / 2, y + 22, label, 12.5, 600, t["onSurface"], "middle")
    )


def search_bar(ctx, x, y, w, placeholder, dark=False, query=None, active=False):
    t = ctx["t"]
    fill = t["surface2"] if active else t["surface"]
    stroke = None if active else t["outline"]
    g = rect(x, y, w, 44, 22, fill, stroke, 1, filt=None if active else ctx["sh"])
    g += icon("search", x + 14, y + 13, 18, t["onSurfaceVariant"], 2)
    if query:
        g += tx(x + 40, y + 28, query, 13.5, 500, t["onSurface"])
    else:
        g += tx(x + 40, y + 28, placeholder, 13, 400, t["onSurfaceVariant"])
    return g


def nav(ctx, active):
    t = ctx["t"]
    g = rect(18, 620, 304, 64, 32, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    items = [("Conversas", "chat", 68), ("Contatos", "users", 170), ("Ajustes", "sliders", 272)]
    for label, ic, cx in items:
        is_active = label == active
        if is_active:
            g += rect(cx - 48, 626, 96, 52, 26, t["navActiveBg"])
        color = t["navActiveFg"] if is_active else t["onSurfaceVariant"]
        g += icon(ic, cx - 10, 632, 20, color, 2)
        g += tx(cx, 668, label, 11, 700 if is_active else 500, color, "middle")
    return g


def top_bar(ctx, title, back=True):
    t = ctx["t"]
    g = rect(8, 48, 324, 56, 0, t["surface"])
    g += line(8, 104, 332, 104, t["outline"], 1)
    if back:
        g += circle(46, 76, 20, t["surface"], None, 0, filt=ctx["sh"])
        if not t["shadow"]:
            g += circle(46, 76, 20, t["surface"], t["outline"], 1)
        g += icon("back", 34, 64, 24, t["onSurface"], 2.2)
    g += tx(170, 81, title, 17, 700, t["onSurface"], "middle")
    return g


def bubble(ctx, x, y, w, h, lines, time=None, out=False, tail="none", ticks=False, reply=None, failed=False):
    t = ctx["t"]
    r = 18
    rt = 6 if tail == "top" else r
    rb = 6 if tail == "bottom" else r
    rtl, rtr, rbr, rbl = r, r, r, r
    if out:
        rbr = 6 if tail == "bottom" else r
    else:
        rbl = 6 if tail == "bottom" else r
    fill = ctx["acc"] if out else t["bubbleIn"]
    if failed:
        fill = t["errorContainer"]
    g = rounded(x, y, w, h, rtl, rtr, rbr, rbl, fill)
    if failed:
        # contorno de erro por cima
        g += f'<path d="M {x+rtl} {y} H {x+w-rtr} A {rtr} {rtr} 0 0 1 {x+w} {y+rtr} V {y+h-rbr} A {rbr} {rbr} 0 0 1 {x+w-rbr} {y+h} H {x+rbl} A {rbl} {rbl} 0 0 1 {x} {y+h-rbl} V {y+rtl} A {rtl} {rtl} 0 0 1 {x+rtl} {y} Z" fill="none" stroke="{t["error"]}" stroke-width="1.5"/>'
    body_fill = t["bubbleOutText"] if out else t["bubbleInText"]
    if ctx["dark"] and out:
        body_fill = "#FFFFFF"
    if failed:
        body_fill = t["onSurface"]
    cy = y + 26
    if reply:
        qfill = "#000000" if out else t["surface2"]
        g += rect(x + 10, y + 9, w - 20, 32, 8, qfill, None, 0, opacity="0.18" if out else None)
        g += rect(x + 10, y + 9, 3, 32, 1.5, "#FFFFFF" if out else t["primary"])
        g += tx(x + 19, y + 23, reply[0], 10.5, 700, body_fill, opacity="0.9" if out else None)
        g += tx(x + 19, y + 36, reply[1], 10.5, 400, body_fill, opacity="0.8" if out else None)
        cy = y + 62
    for i, ln in enumerate(lines):
        g += tx(x + 14, cy + i * 20, ln, 14.5, 400, body_fill)
    if time:
        ty = y + h - 12
        g += tx(x + w - 12, ty, time, 11, 400, t["timeOut"] if out else t["timeIn"], "end")
        if ticks:
            g += icon("double_check", x + w - 58, ty - 11, 15, t["timeOut"] if out else t["success"], 2)
    if failed:
        g += icon("alert", x + 12, y + h - 26, 15, t["error"], 2)
        g += tx(x + 32, y + h - 14, "Falha ao enviar", 11, 600, t["error"])
        g += tx(x + w - 12, y + h - 14, "Tentar novamente", 11, 700, t["error"], "end")
    return g


def list_row(ctx, y, name, preview, time_s, color, letter, unread=0, muted=False, pinned=False, preview_icon=None, online=False):
    t = ctx["t"]
    g = avatar(34, y + 11, 48, letter, color, ctx["dark"], online)
    g += tx(98, y + 29, name, 15, 700, t["onSurface"])
    g += tx(306, y + 29, time_s, 11, 400, t["onSurfaceVariant"], "end")
    px = 98
    if preview_icon:
        g += icon(preview_icon, px, y + 38, 15, t["onSurfaceVariant"], 2)
        px += 20
    g += tx(px, y + 51, preview, 12.5, 400, t["onSurfaceVariant"])
    if unread:
        g += badge(ctx, 296, y + 52, unread)
    if muted:
        g += icon("muted", 256, y + 13, 14, t["onSurfaceVariant"], 2)
    if pinned:
        g += icon("pin", 238, y + 13, 14, t["onSurfaceVariant"], 2)
    return g


# ----------------------------------------------------------------- telas


def home(ctx):
    t = ctx["t"]
    g = rect(8, 8, 324, 168, 0, ctx["hero"])
    g += status(ctx)
    g += tx(26, 104, "Conversas", 24, 700, t["onHero"])
    g += tx(26, 126, "Olá, Lucas · 3 novas", 12, 500, t["onHeroMuted"])
    g += circle(250, 94, 20, "#FFFFFF", None, 0, opacity="0.18")
    g += icon("search", 238, 82, 24, "#FFFFFF", 2)
    g += circle(296, 94, 20, "#FFFFFF", None, 0, opacity="0.18")
    g += icon("edit", 284, 82, 24, "#FFFFFF", 2)
    g += search_bar(ctx, 26, 150, 288, "Buscar conversas")
    g += chip(ctx, 26, 208, 72, "Todas", True)
    g += chip(ctx, 106, 208, 92, "Não lidas")
    g += chip(ctx, 206, 208, 78, "Grupos")

    rows = [
        ("Ana Lima", "Oi, tudo bem?", "14:32", "#FF9F6B", "A", 2, False, False, None),
        ("Pedro Costa", "Enviou 2 fotos", "13:15", "#5AA9FF", "P", 1, False, False, "image"),
        ("Grupo Família", "Pedro: Bom dia! Como foi?", "20:08", "#9B7BFF", "G", 0, True, False, None),
        ("Marina", "Tudo certo!", "19:15", "#4CC9A6", "M", 0, False, False, None),
        ("João Souza", "Contrato.pdf", "Ontem", "#E879A4", "J", 0, False, False, "doc"),
    ]
    card = rect(18, 254, 304, 350, 20, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += card
    for i, (name, prev, ts, color, letter, unread, muted, pinned, media, *rest) in enumerate(rows):
        y = 254 + i * 70
        online = bool(rest[0]) if rest else False
        g += list_row(ctx, y, name, prev, ts, color, letter, unread, muted, pinned, media, online)
        if i < len(rows) - 1:
            g += line(98, y + 70, 306, y + 70, t["outline"], 1)

    g += nav(ctx, "Conversas")
    g += indicator(ctx)
    return g


def chat(ctx):
    t = ctx["t"]
    g = status(ctx)
    g += rect(8, 48, 324, 56, 0, t["surface"])
    g += line(8, 104, 332, 104, t["outline"], 1)
    g += circle(46, 76, 20, t["surface"], None if t["shadow"] else t["outline"], 0 if t["shadow"] else 1, filt=ctx["sh"])
    g += icon("back", 34, 64, 24, t["onSurface"], 2.2)
    g += avatar(78, 58, 36, "A", "#FF9F6B", ctx["dark"], True)
    g += tx(122, 72, "Ana Lima", 16, 700, t["onSurface"])
    g += tx(122, 90, "online", 12, 600, t["success"])
    g += icon("more", 286, 64, 24, t["onSurface"], 2.4)

    g += rect(8, 104, 324, 496, 0, t["bg"])
    # divisor de data
    g += rect(146, 116, 48, 22, 11, t["surface2"])
    g += tx(170, 131, "Hoje", 11, 600, t["onSurfaceVariant"], "middle")

    g += bubble(ctx, 26, 148, 170, 44, ["Oi, tudo bem?"])
    g += bubble(ctx, 26, 198, 252, 52, ["Consegue revisar o contrato?"], time="14:35", tail="bottom")
    g += bubble(ctx, 140, 256, 174, 44, ["Tudo ótimo! E você?"], out=True)
    g += bubble(
        ctx, 68, 306, 246, 96,
        ["Mando até as 18h."],
        time="14:36", out=True, tail="bottom", ticks=True,
        reply=("Ana", "Consegue revisar o contrato?"),
    )
    g += icon("double_check", 230, 409, 15, t["success"], 2)
    g += tx(251, 420, "Lido 14:37", 11, 500, t["onSurfaceVariant"])
    g += bubble(ctx, 26, 436, 196, 52, ["Recebido, obrigada!"], time="14:40", tail="bottom")
    # digitando
    g += rect(26, 500, 58, 34, 17, t["surface"])
    for i, op in enumerate([1, 0.6, 0.3]):
        g += circle(43 + i * 13, 517, 3.2, t["onSurfaceVariant"], opacity=str(op))

    g += rect(18, 612, 304, 56, 28, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += icon("plus", 30, 628, 24, t["onSurface"], 2.2)
    g += tx(64, 645, "Mensagem", 14, 400, t["onSurfaceVariant"])
    g += icon("emoji", 210, 628, 24, t["onSurfaceVariant"], 2)
    g += circle(288, 640, 22, ctx["acc"])
    g += icon("send", 276, 628, 24, "#FFFFFF", 2)
    g += indicator(ctx)
    return g


def attach_sheet(ctx):
    t = ctx["t"]
    # fundo: chat desfocado (simplificado) + scrim
    g = status(ctx)
    g += rect(8, 48, 324, 56, 0, t["surface"])
    g += circle(46, 76, 20, t["surface"], None if t["shadow"] else t["outline"], 0 if t["shadow"] else 1, filt=ctx["sh"])
    g += icon("back", 34, 64, 24, t["onSurface"], 2.2)
    g += avatar(78, 58, 36, "A", "#FF9F6B", ctx["dark"], True)
    g += tx(122, 72, "Ana Lima", 16, 700, t["onSurface"])
    g += tx(122, 90, "online", 12, 600, t["success"])
    g += icon("more", 286, 64, 24, t["onSurface"], 2.4)
    g += bubble(ctx, 26, 140, 180, 44, ["Oi, tudo bem?"])
    g += bubble(ctx, 160, 196, 154, 44, ["Tudo! E você?"], out=True)
    g += bubble(ctx, 26, 252, 230, 52, ["Vou te mandar o arquivo."], time="14:42")
    g += rect(8, 8, 324, 704, 36, "#0B1A1A", opacity="0.45")

    # sheet
    g += rounded(8, 400, 324, 312, 28, 28, 0, 0, t["surface"])
    g += rect(150, 414, 40, 4, 2, t["outline"])
    g += tx(26, 452, "Enviar", 17, 700, t["onSurface"])
    items = [
        ("Galeria", "image"), ("Câmera", "camera"), ("Documento", "doc"), ("Localização", "pin"),
        ("Contato", "user"), ("Enquete", "poll"), ("GIF", "gif"), ("Mais", "more"),
    ]
    for i, (label, ic) in enumerate(items):
        col = i % 4
        row = i // 4
        cx = 62 + col * 76
        ty = 470 + row * 92
        g += rect(cx - 28, ty, 56, 56, 18, t["primaryContainer"])
        if ic == "gif":
            g += tx(cx, ty + 35, "GIF", 13, 700, t["onPrimaryContainer"], "middle")
        else:
            g += icon(ic, cx - 12, ty + 16, 24, t["onPrimaryContainer"], 2)
        g += tx(cx, ty + 76, label, 11.5, 600, t["onSurface"], "middle")
    g += indicator(ctx)
    return g


def search_empty(ctx):
    t = ctx["t"]
    g = status(ctx)
    g += rect(8, 48, 324, 56, 0, t["surface"])
    g += line(8, 104, 332, 104, t["outline"], 1)
    g += circle(46, 76, 20, t["surface"], None if t["shadow"] else t["outline"], 0 if t["shadow"] else 1, filt=ctx["sh"])
    g += icon("back", 34, 64, 24, t["onSurface"], 2.2)
    g += rect(76, 56, 176, 40, 20, t["surface2"])
    g += icon("search", 88, 64, 20, t["onSurfaceVariant"], 2)
    g += tx(114, 81, "contrato", 13.5, 500, t["onSurface"])
    g += icon("x", 226, 66, 18, t["onSurfaceVariant"], 2)
    g += tx(322, 81, "Cancelar", 13, 600, t["primary"], "end")

    g += circle(170, 252, 54, t["primaryContainer"])
    g += icon("search_off", 148, 230, 44, t["onPrimaryContainer"], 1.6)
    g += tx(170, 352, "Nenhum resultado", 18, 700, t["onSurface"], "middle")
    g += tx(170, 378, "Não encontramos mensagens, contatos", 13, 400, t["onSurfaceVariant"], "middle")
    g += tx(170, 398, "ou grupos para “contrato”.", 13, 400, t["onSurfaceVariant"], "middle")
    g += rect(80, 428, 180, 44, 22, t["surface2"])
    g += tx(170, 455, "Limpar busca", 13.5, 700, t["onSurface"], "middle")
    g += indicator(ctx)
    return g


def home_offline(ctx):
    t = ctx["t"]
    g = rect(8, 8, 324, 168, 0, ctx["hero"])
    g += status(ctx)
    g += tx(26, 104, "Conversas", 24, 700, t["onHero"])
    g += tx(26, 126, "Olá, Lucas · 3 novas", 12, 500, t["onHeroMuted"])
    g += circle(250, 94, 20, "#FFFFFF", None, 0, opacity="0.18")
    g += icon("search", 238, 82, 24, "#FFFFFF", 2)
    g += circle(296, 94, 20, "#FFFFFF", None, 0, opacity="0.18")
    g += icon("edit", 284, 82, 24, "#FFFFFF", 2)
    g += search_bar(ctx, 26, 150, 288, "Buscar conversas")

    # banner offline
    g += rect(18, 208, 304, 54, 16, t["bannerBg"], t["bannerBorder"], 1)
    g += icon("wifi_off", 34, 224, 20, t["bannerText"], 2)
    g += tx(62, 228, "Sem conexão", 13, 700, t["bannerText"])
    g += tx(62, 246, "2 na fila · enviamos ao reconectar", 10.5, 500, t["bannerSub"])
    g += tx(306, 238, "Tentar", 11.5, 700, t["bannerText"], "end")

    rows = [
        ("Ana Lima", "Oi, tudo bem?", "14:32", "#FF9F6B", "A", 2, False, False, None),
        ("Pedro Costa", "Enviou 2 fotos", "13:15", "#5AA9FF", "P", 1, False, False, "image"),
        ("Grupo Família", "Pedro: Bom dia! Como foi?", "20:08", "#9B7BFF", "G", 0, True, False, None),
        ("Marina", "Tudo certo!", "19:15", "#4CC9A6", "M", 0, False, False, None),
    ]
    card_h = 70 * len(rows)
    g += rect(18, 278, 304, card_h, 20, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    for i, (name, prev, ts, color, letter, unread, muted, pinned, media, *rest) in enumerate(rows):
        y = 278 + i * 70
        online = bool(rest[0]) if rest else False
        g += list_row(ctx, y, name, prev, ts, color, letter, unread, muted, pinned, media, online)
        if i < len(rows) - 1:
            g += line(98, y + 70, 306, y + 70, t["outline"], 1)

    g += nav(ctx, "Conversas")
    g += indicator(ctx)
    return g


def chat_failure(ctx):
    t = ctx["t"]
    g = status(ctx)
    g += rect(8, 48, 324, 56, 0, t["surface"])
    g += line(8, 104, 332, 104, t["outline"], 1)
    g += circle(46, 76, 20, t["surface"], None if t["shadow"] else t["outline"], 0 if t["shadow"] else 1, filt=ctx["sh"])
    g += icon("back", 34, 64, 24, t["onSurface"], 2.2)
    g += avatar(78, 58, 36, "A", "#FF9F6B", ctx["dark"], False)
    g += tx(122, 72, "Ana Lima", 16, 700, t["onSurface"])
    g += tx(122, 90, "visto há 2 h", 12, 500, t["onSurfaceVariant"])
    g += icon("more", 286, 64, 24, t["onSurface"], 2.4)

    # banner de conexão
    g += rect(8, 104, 324, 52, 0, t["bannerBg"])
    g += icon("wifi_off", 26, 121, 20, t["bannerText"], 2)
    g += tx(54, 127, "Sem conexão", 12.5, 700, t["bannerText"])
    g += tx(54, 144, "Tentaremos de novo automaticamente", 10.5, 500, t["bannerSub"])

    g += rect(8, 156, 324, 444, 0, t["bg"])
    g += rect(146, 168, 48, 22, 11, t["surface2"])
    g += tx(170, 183, "Hoje", 11, 600, t["onSurfaceVariant"], "middle")
    g += bubble(ctx, 26, 200, 170, 44, ["Oi, tudo bem?"])
    g += bubble(ctx, 124, 250, 190, 52, ["Tudo ótimo! E você?"], out=True, time="14:33")
    g += bubble(ctx, 94, 310, 220, 74, ["Mando até as 18h."], out=True, failed=True, tail="bottom")
    g += bubble(ctx, 26, 396, 190, 52, ["Sem pressa, obrigada!"], time="14:41")

    g += rect(18, 612, 304, 56, 28, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += icon("plus", 30, 628, 24, t["onSurface"], 2.2)
    g += tx(64, 645, "Mensagem", 14, 400, t["onSurfaceVariant"])
    g += icon("emoji", 210, 628, 24, t["onSurfaceVariant"], 2)
    g += circle(288, 640, 22, ctx["acc"])
    g += icon("send", 276, 628, 24, "#FFFFFF", 2)
    g += indicator(ctx)
    return g


def setting_row(ctx, x, y, w, label, ic, value=None, danger=False, chevron=True):
    t = ctx["t"]
    color = t["error"] if danger else t["onSurface"]
    g = icon(ic, x + 16, y + 18, 20, t["error"] if danger else t["onPrimaryContainer"], 2)
    g += tx(x + 48, y + 31, label, 14, 500, color)
    if value:
        g += tx(x + w - 34, y + 31, value, 12.5, 400, t["onSurfaceVariant"], "end")
    if chevron:
        g += icon("chevron", x + w - 26, y + 20, 18, t["onSurfaceVariant"], 2)
    return g


def settings(ctx):
    t = ctx["t"]
    g = status(ctx)
    g += top_bar(ctx, "Ajustes")
    # cartão de perfil
    g += rect(18, 116, 304, 72, 20, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += avatar(32, 128, 48, "L", "#FF9F6B")
    g += tx(94, 146, "Lucas Silva", 15, 700, t["onSurface"])
    g += tx(94, 166, "Olá, estou disponível", 12, 400, t["onSurfaceVariant"])
    g += icon("chevron", 296, 142, 18, t["onSurfaceVariant"], 2)

    g += tx(22, 214, "Geral", 12, 700, t["onSurfaceVariant"])
    g += rect(18, 224, 304, 192, 20, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += setting_row(ctx, 18, 224, 304, "Notificações", "bell")
    g += line(66, 288, 306, 288, t["outline"], 1)
    g += setting_row(ctx, 18, 288, 304, "Aparência", "sliders", value="Sistema")
    g += line(66, 352, 306, 352, t["outline"], 1)
    g += setting_row(ctx, 18, 352, 304, "Armazenamento", "storage", value="1,2 GB")

    g += tx(22, 446, "Segurança", 12, 700, t["onSurfaceVariant"])
    g += rect(18, 456, 304, 128, 20, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += setting_row(ctx, 18, 456, 304, "Bloqueio por PIN", "lock", value="Ativo")
    g += line(66, 520, 306, 520, t["outline"], 1)
    g += setting_row(ctx, 18, 520, 304, "Contatos bloqueados", "shield", value="2")

    g += tx(170, 624, "Sair da conta", 13.5, 700, t["error"], "middle")
    g += tx(170, 662, "Kasiel Messenger · 1.0.0 (1)", 11, 400, t["onSurfaceVariant"], "middle")
    g += indicator(ctx)
    return g


def profile(ctx):
    t = ctx["t"]
    g = status(ctx)
    g += top_bar(ctx, "Perfil")
    g += avatar(140, 112, 60, "L", "#FF9F6B")
    g += tx(170, 196, "Lucas Silva", 20, 700, t["onSurface"], "middle")
    g += tx(170, 216, "@lucas · Designer", 12, 400, t["onSurfaceVariant"], "middle")

    g += rect(18, 232, 304, 64, 20, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    stats = [("128", "mensagens", 68), ("12", "conversas", 170), ("3", "grupos", 272)]
    for i, (v, l, cx) in enumerate(stats):
        g += tx(cx, 258, v, 18, 700, t["onSurface"], "middle")
        g += tx(cx, 277, l, 10.5, 400, t["onSurfaceVariant"], "middle")
        if i:
            g += line(cx - 51, 244, cx - 51, 284, t["outline"], 1)

    g += tx(22, 320, "Conta", 12, 700, t["onSurfaceVariant"])
    g += rect(18, 330, 304, 186, 20, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += setting_row(ctx, 18, 330, 304, "Nome e bio", "edit")
    g += line(66, 392, 306, 392, t["outline"], 1)
    g += setting_row(ctx, 18, 392, 304, "Número de telefone", "user", value="+55 11 98765")
    g += line(66, 454, 306, 454, t["outline"], 1)
    g += setting_row(ctx, 18, 454, 304, "QR Code", "qr")

    g += tx(22, 540, "Privacidade", 12, 700, t["onSurfaceVariant"])
    g += rect(18, 550, 304, 124, 20, t["surface"], None if t["shadow"] else t["outline"], 1, filt=ctx["sh"])
    g += setting_row(ctx, 18, 550, 304, "Quem pode me ver", "shield")
    g += line(66, 612, 306, 612, t["outline"], 1)
    g += setting_row(ctx, 18, 612, 304, "Sessões e dispositivos", "globe")
    g += indicator(ctx)
    return g


# ----------------------------------------------------------------- páginas

SCREENS = {
    "31-01-home": ("Home · claro", home, LIGHT, False),
    "31-02-chat": ("Chat · claro", chat, LIGHT, False),
    "31-03-anexos": ("Anexos unificados", attach_sheet, LIGHT, False),
    "31-04-busca": ("Busca sem resultado", search_empty, LIGHT, False),
    "31-05-offline": ("Home · offline", home_offline, LIGHT, False),
    "31-06-falha": ("Chat · envio falhou", chat_failure, LIGHT, False),
    "31-07-ajustes": ("Ajustes", settings, LIGHT, False),
    "31-08-perfil": ("Perfil", profile, LIGHT, False),
    "31-09-home-dark": ("Home · escuro", home, DARK, True),
    "31-10-chat-dark": ("Chat · escuro", chat, DARK, True),
    "31-11-ajustes-dark": ("Ajustes · escuro", settings, DARK, True),
    "31-12-anexos-dark": ("Anexos · escuro", attach_sheet, DARK, True),
}

PAGES = [
    ("Página 1 — claro", "Home, chat, anexos e busca", ["31-01-home", "31-02-chat", "31-03-anexos", "31-04-busca"]),
    ("Página 2 — estados e conta", "offline, falha de envio, ajustes e perfil", ["31-05-offline", "31-06-falha", "31-07-ajustes", "31-08-perfil"]),
    ("Página 3 — escuro", "mesmos componentes, tokens escuros", ["31-09-home-dark", "31-10-chat-dark", "31-11-ajustes-dark", "31-12-anexos-dark"]),
]


def render_screen(key):
    _, fn, theme, dark = SCREENS[key]
    return shell(theme, fn, dark)


def write_screen_svg(key, body):
    doc = (
        '<?xml version="1.0" encoding="UTF-8"?>'
        '<svg xmlns="http://www.w3.org/2000/svg" width="340" height="720" viewBox="0 0 340 720">'
        f"{body}</svg>"
    )
    (SVG_DIR / f"{key}.svg").write_text(doc, encoding="utf-8")


def write_page_svg(index, title, subtitle, keys):
    width, height = 880, 560
    parts = [rect(0, 0, width, height, 0, "#FFFFFF")]
    parts.append(tx(40, 52, "KASIEL MESSENGER · v3.1", 22, 700, "#1B2127"))
    parts.append(tx(40, 78, f"{title} · {subtitle}", 13, 400, "#5F6B75"))
    for i, key in enumerate(keys):
        x = 40 + i * 210
        body = render_screen(key)
        parts.append(f'<g transform="translate({x} 120) scale(0.5)">{body}</g>')
        parts.append(tx(x + 85, 512, SCREENS[key][0], 13, 700, "#1B2127", "middle"))
    doc = (
        '<?xml version="1.0" encoding="UTF-8"?>'
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}" font-family="{FONT}">'
        + "".join(parts)
        + "</svg>"
    )
    (PAGE_DIR / f"page{index}.svg").write_text(doc, encoding="utf-8")


def gen_tokens_page():
    """Folha de tokens com os contrastes calculados."""
    def lum(h):
        h = h.lstrip("#")
        r, g, b = (int(h[i:i + 2], 16) / 255 for i in (0, 2, 4))
        f = lambda c: c / 12.92 if c <= 0.03928 else ((c + 0.055) / 1.055) ** 2.4
        return 0.2126 * f(r) + 0.7152 * f(g) + 0.0722 * f(b)

    def ratio(a, b):
        la, lb = lum(a), lum(b)
        hi, lo = max(la, lb), min(la, lb)
        return (hi + 0.05) / (lo + 0.05)

    rows = [
        ("Texto principal", "#1B2127", "#F3F7F8"),
        ("Texto secundário", "#5F6B75", "#F3F7F8"),
        ("Primário / botão", "#FFFFFF", "#07766F"),
        ("Hora na bolha", "#D7F4EF", "#07766F"),
        ("Online", "#0B7A5A", "#F3F7F8"),
        ("Chip", "#066B65", "#DFF6F2"),
        ("Erro", "#B3261E", "#FFFFFF"),
    ]
    dark_rows = [
        ("Texto principal", "#E6EEF0", "#0F1417"),
        ("Texto secundário", "#9BB0B2", "#0F1417"),
        ("Primário", "#3ADBC7", "#0F1417"),
        ("Hora na bolha", "#D7F4EF", "#0E6F69"),
    ]
    width, height = 880, 560
    parts = [rect(0, 0, width, height, 0, "#FFFFFF")]
    parts.append(tx(40, 52, "TOKENS v3.1 · CONTRASTE MEDIDO", 20, 700, "#1B2127"))
    parts.append(tx(40, 78, "WCAG 2.x · AA exige 4,5:1 para texto normal · amostra é o texto sobre o fundo", 12, 400, "#5F6B75"))

    def panel(x0, heading, items):
        out = [tx(x0, 124, heading, 12, 700, "#07766F")]
        for i, (label, fg, bg) in enumerate(items):
            y = 140 + i * 52
            out.append(rect(x0, y, 44, 44, 12, bg))
            out.append(tx(x0 + 22, y + 29, "Aa", 16, 700, fg, "middle"))
            out.append(tx(x0 + 58, y + 22, label, 12.5, 600, "#1B2127"))
            out.append(tx(x0 + 58, y + 37, f"{fg} sobre {bg}", 10, 400, "#5F6B75"))
            r = ratio(fg, bg)
            ok = r >= 4.5
            out.append(tx(x0 + 350, y + 26, f"{r:.2f}:1", 13, 700, "#0B7A5A" if ok else "#B3261E", "end"))
            out.append(tx(x0 + 350, y + 39, "AA" if ok else "falha", 9.5, 700, "#0B7A5A" if ok else "#B3261E", "end"))
        return out

    parts += panel(40, "CLARO", rows)
    parts += panel(460, "ESCURO", dark_rows)
    parts.append(tx(40, 524, "Toque mínimo 48dp · texto mínimo 11sp · raio 16–24 · espaçamento 4/8/12/16/20/24", 11, 500, "#5F6B75"))

    doc = (
        '<?xml version="1.0" encoding="UTF-8"?>'
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{width}" height="{height}" viewBox="0 0 {width} {height}" font-family="{FONT}">'
        + "".join(parts)
        + "</svg>"
    )
    (PAGE_DIR / "tokens.svg").write_text(doc, encoding="utf-8")


def main():
    for key in SCREENS:
        write_screen_svg(key, render_screen(key))
    for i, (title, subtitle, keys) in enumerate(PAGES, 1):
        write_page_svg(i, title, subtitle, keys)
    gen_tokens_page()
    print(f"{len(SCREENS)} telas, {len(PAGES)} páginas e a folha de tokens em {OUT}")


if __name__ == "__main__":
    main()
