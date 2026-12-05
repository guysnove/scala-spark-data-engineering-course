"""Slides as HTML, rendered by a headless browser to 1920x1080 PNGs. Rebuilt 2026-12-04 to match the layout of
Chapters 1-25 (measured from their frames): Inter, warm off-white background, blue section label, dark title,
footer with chapter, part counter and progress bar. Every revealable element carries data-id; a step shows a set of ids."""
import html, json

BLUE = "#2F5BE8"; INK = "#191B21"; GRAY = "#64646C"; BG = "#F5F4ED"
COLORS = {  # stroke, fill, title
    "blue":   ("#2F5BE8", "#E9EDF8", "#2F5BE8"), "green": ("#1E8A5A", "#E5F0EA", "#1E8A5A"),
    "orange": ("#D26A20", "#F8EDE6", "#D26A20"), "purple": ("#7B52D9", "#EFEAFA", "#7B52D9"),
    "red":    ("#C8303F", "#F8E7E8", "#C8303F"), "gray":   ("#62646F", "#EBECEF", "#62646F"),
    "teal":   ("#167C8C", "#E3F1F3", "#167C8C")}
E = html.escape

CSS = f"""
*{{box-sizing:border-box;margin:0;padding:0}}
html,body{{width:1920px;height:1080px;overflow:hidden;background:{BG};font-family:Inter,sans-serif;color:{INK};-webkit-font-smoothing:antialiased}}
.label{{position:absolute;left:140px;top:94px;font-size:26px;font-weight:600;color:{BLUE};letter-spacing:.2px;text-transform:uppercase}}
.title{{position:absolute;left:140px;top:150px;width:1640px;font-size:58px;font-weight:700;letter-spacing:-.6px;line-height:1.15;white-space:nowrap}}
.foot{{position:absolute;left:140px;top:1014px;font-size:24px;color:{GRAY}}}
.foot .dot{{margin:0 12px}}
.part{{position:absolute;right:140px;top:1014px;font-size:24px;color:{GRAY}}}
.bar{{position:absolute;left:1420px;top:1050px;width:360px;height:6px;border-radius:3px;background:#D4D0C8}}
.bar i{{display:block;height:6px;border-radius:3px;background:{BLUE}}}
.body{{position:absolute;left:140px;top:260px;width:1640px;height:700px}}
[data-id]{{transition:none}}
.hid{{opacity:0}}
/* bullets */
.bl{{display:flex;flex-direction:column;gap:22px}}
.bl .row{{display:flex;align-items:center;min-height:66px;background:#fff;border:2px solid #E2E0D8;border-radius:18px;padding:8px 30px 8px 38px}}
.bl .num{{flex:none;width:40px;height:40px;border-radius:20px;background:{BLUE};color:#fff;font-size:20px;font-weight:600;display:flex;align-items:center;justify-content:center;margin-right:72px}}
.bl .bar2{{flex:none;width:6px;height:38px;border-radius:3px;background:{BLUE};margin-right:28px}}
.bl .txt{{font-size:34px;font-weight:600;line-height:1.25}}
/* table */
.tb{{display:flex;flex-direction:column;gap:8px}}
.tb .hd,.tb .tr{{display:grid;align-items:center;column-gap:24px;padding:0 24px;border-radius:12px}}
.tb .hd{{background:#1A1F29;color:#fff;min-height:70px;font-size:30px;font-weight:700}}
.tb .tr{{background:#fff;border:2px solid #E2E0D8;min-height:80px;padding-top:6px;padding-bottom:6px}}
.tb .c{{font-size:34px;line-height:1.2;overflow-wrap:anywhere}}
.tb .c0{{color:{BLUE};font-weight:600;font-size:36px}}
/* cards */
.cd{{display:grid;gap:30px}}
.cd .card{{border:3px solid;border-radius:18px;padding:28px 34px;display:flex;flex-direction:column;align-items:center;text-align:center;gap:28px}}
.cd .h{{font-size:44px;font-weight:700;line-height:1.15}}
.cd .b{{font-size:36px;line-height:1.35;color:{INK}}}
/* compare */
.cmp{{display:grid;grid-template-columns:1fr 1fr;gap:30px}}
.cmp .side{{border:3px solid;border-radius:18px;padding:30px 36px}}
.cmp .h{{font-size:42px;font-weight:700;margin-bottom:24px;text-align:center}}
.cmp ul{{list-style:none}}
.cmp li{{font-size:32px;line-height:1.3;margin:14px 0;padding-left:30px;position:relative}}
.cmp li:before{{content:"";position:absolute;left:4px;top:15px;width:10px;height:10px;border-radius:5px;background:currentColor;opacity:.5}}
/* statement */
.st{{position:absolute;left:230px;top:340px;width:1460px;text-align:center}}
.st .main{{font-size:64px;font-weight:700;line-height:1.4}}
.st .sub{{margin-top:50px;font-size:38px;line-height:1.42;color:#5F6170}}
/* flow */
.fl{{position:absolute;left:140px;top:260px;width:1640px;height:700px}}
.fl .node{{position:absolute;border:3px solid;border-radius:16px;display:flex;flex-direction:column;align-items:center;justify-content:center;text-align:center;padding:8px 14px;gap:8px}}
.fl .nl{{font-weight:700;line-height:1.1}}
.fl .ns{{font-size:24px;line-height:1.2;color:{INK}}}
.fl svg{{position:absolute;left:0;top:0;width:1640px;height:700px;overflow:visible}}
/* terminal */
.term{{position:absolute;left:120px;top:250px;width:1680px;bottom:134px;background:#0C0F16;border-radius:22px;overflow:hidden}}
.term .tbar{{height:66px;display:flex;align-items:center;justify-content:center;color:#999CAD;font-size:25px;font-weight:600;position:relative}}
.term .dots{{position:absolute;left:20px;top:22px;display:flex;gap:14px}}
.term .dots i{{width:22px;height:22px;border-radius:11px;display:block}}
.term pre{{margin:6px 30px 0 30px;font-family:"JetBrains Mono",monospace;font-variant-ligatures:none;font-feature-settings:"liga" 0,"calt" 0;color:#E8EBF2;white-space:pre-wrap;overflow-wrap:anywhere}}
.term .cmd{{color:#A0CDB1}}
/* quiz */
.qz .pill{{position:absolute;left:0;right:0;top:170px;margin:auto;width:max-content;background:#D9702A;color:#fff;font-size:26px;font-weight:700;padding:13px 26px;border-radius:30px}}
.qz .q{{position:absolute;left:180px;right:180px;top:300px;height:150px;display:flex;align-items:center;justify-content:center;text-align:center;font-size:62px;font-weight:700;line-height:1.2}}
.qz .opts{{position:absolute;left:140px;top:480px;width:1640px;display:grid;grid-template-columns:1fr 1fr;gap:22px 30px}}
.qz .opt{{display:flex;align-items:center;gap:24px;min-height:105px;background:#fff;border:2px solid #E2E0D8;border-radius:22px;padding:8px 24px}}
.qz .let{{flex:none;width:54px;height:54px;border-radius:27px;background:{BLUE};color:#fff;font-size:30px;font-weight:700;display:flex;align-items:center;justify-content:center}}
.qz .ot{{font-size:36px;font-weight:600;line-height:1.2}}
.qz .opt.ok{{background:#DEEDE8;border:3px solid #1E8A5A}} .qz .opt.ok .let{{background:#1E8A5A}}
.qz .ex{{position:absolute;left:180px;right:180px;top:820px;text-align:center;font-size:36px;line-height:1.3}}
/* title scene */
.ti{{position:absolute;left:140px;top:300px;width:1640px}}
.ti .big{{font-size:44px;font-weight:600;color:{BLUE}}}
.ti .name{{margin-top:22px;font-size:76px;font-weight:700;line-height:1.12;letter-spacing:-1px}}
.ti .sub{{margin-top:44px;font-size:32px;line-height:1.45;color:#5F6170;max-width:1560px}}
/* vscode frame */
.vs{{position:absolute;left:0;top:0;width:1920px;height:1080px}}
.vs img{{position:absolute;left:0;top:0;width:1920px;height:1080px}}
.vs .badge{{position:absolute;right:160px;top:6px;background:#1E8A5A;color:#fff;font-size:24px;font-weight:700;padding:5px 16px;border-radius:16px}}
.vs .box{{position:absolute;border:3px solid #E07A2A;border-radius:6px}}
.vs .tag{{position:absolute;background:#E07A2A;color:#fff;font-size:28px;font-weight:700;padding:5px 18px;border-radius:22px;white-space:nowrap}}
"""

FIT_JS = """
for (const el of document.querySelectorAll('[data-fit]')) {           // shrink text until it fits its box
  const [maxLines, min, oneLineMin] = el.dataset.fit.split(',').map(Number);
  const start = parseFloat(getComputedStyle(el).fontSize);
  const over = (lines) => el.scrollWidth > el.clientWidth + 1 || el.scrollHeight > (parseFloat(getComputedStyle(el).lineHeight) || parseFloat(el.style.fontSize) * 1.2) * lines + 2;
  let fs = start;
  if (oneLineMin) {                                                   // prefer one line (tables), down to oneLineMin
    while (fs > oneLineMin && over(1)) { fs -= 1; el.style.fontSize = fs + 'px'; }
    if (!over(1)) continue;
    fs = start; el.style.fontSize = fs + 'px';
  }
  while (fs > min && over(maxLines)) { fs -= 1; el.style.fontSize = fs + 'px'; }
}
const t = document.querySelector('.title'); if (t) { let fs = 58; while (t.scrollWidth > 1640 && fs > 36) { fs -= 1; t.style.fontSize = fs + 'px'; } }
"""

def page(inner, sc, meta):
    lab = f'<div class="label">{E(sc.get("section", ""))}</div>' if sc.get("section") else ""
    tit = f'<div class="title">{E(sc["title"])}</div>' if sc.get("title") and sc["type"] not in ("title", "quiz") else ""
    foot = (f'<div class="foot">Chapter {meta["num"]}<span class="dot">·</span>{E(meta["title"])}</div>'
            f'<div class="part">Part {meta["part"]} of {meta["parts"]}</div><div class="bar"><i style="width:{360 * meta["part"] / meta["parts"]:.0f}px"></i></div>')
    return f'<!doctype html><html><head><meta charset="utf-8"><style>{CSS}</style></head><body>{lab}{tit}{inner}{foot}</body></html>'

def _bullets(sc):
    items = sc["items"]; n = len(items)
    rows = []
    for i, t in enumerate(items, 1):
        mark = f'<div class="num">{i}</div>' if sc.get("numbered", True) else '<div class="bar2"></div>'
        rows.append(f'<div class="row" data-id="i{i}">{mark}<div class="txt" data-fit="2,22">{E(t)}</div></div>')
    gap = 22 if n <= 8 else 12
    return f'<div class="body"><div class="bl" style="gap:{gap}px">{"".join(rows)}</div></div>'

def _table(sc):
    w = sc.get("widths") or [1] * len(sc["cols"]); g = " ".join(f"{x}fr" for x in w)
    n = len(sc["rows"]); rh = max(56, min(80, int((700 - 78 - 8 * n) / max(n, 1))))
    hd = "".join(f'<div class="c" data-fit="1,20">{E(c)}</div>' for c in sc["cols"])
    out = [f'<div class="hd" style="grid-template-columns:{g}">{hd}</div>']
    for i, r in enumerate(sc["rows"], 1):
        cells = "".join(f'<div class="c{" c0" if j == 0 else ""}" data-fit="2,18,24">{E(str(c))}</div>' for j, c in enumerate(r))
        out.append(f'<div class="tr" data-id="r{i}" style="grid-template-columns:{g};min-height:{rh}px">{cells}</div>')
    return f'<div class="body"><div class="tb">{"".join(out)}</div></div>'

def _cards(sc):
    cols = sc.get("cols", 2); cards = sc["cards"]; rows = (len(cards) + cols - 1) // cols
    h = (700 - 30 * (rows - 1)) // rows
    out = []
    for i, c in enumerate(cards, 1):
        s, f, t = COLORS[c.get("color", "blue")]
        out.append(f'<div class="card" data-id="c{i}" style="border-color:{s};background:{f};height:{min(h, 330 if rows == 1 else h)}px">'
                   f'<div class="h" data-fit="2,26" style="color:{t}">{E(c["head"])}</div><div class="b" data-fit="5,20">{E(c["body"])}</div></div>')
    return f'<div class="body"><div class="cd" style="grid-template-columns:repeat({cols},1fr)">{"".join(out)}</div></div>'

def _compare(sc):
    out = []
    for k, key in (("L", "left"), ("R", "right")):
        side = sc[key]; s, f, t = COLORS[side.get("color", "blue")]
        lis = "".join(f'<li data-fit="3,20">{E(x)}</li>' for x in side["items"])
        out.append(f'<div class="side" data-id="{k}" style="border-color:{s};background:{f}"><div class="h" style="color:{t}">{E(side["head"])}</div><ul>{lis}</ul></div>')
    return f'<div class="body"><div class="cmp">{"".join(out)}</div></div>'

def _statement(sc):
    sub = f'<div class="sub" data-id="sub">{E(sc["sub"])}</div>' if sc.get("sub") else ""
    size = 70 if len(sc["text"]) < 150 else 54 if len(sc["text"]) < 230 else 46
    top = 330 if sc.get("sub") else 400
    return f'<div class="st" style="top:{top}px"><div class="main" data-id="s" style="font-size:{size}px">{E(sc["text"])}</div>{sub}</div>'

def _flow(sc):
    cols, rows = sc["grid"]; bw, bh = sc.get("box_w", 270), sc.get("box_h", 140)
    cw = 1640 / cols; rh = 700 / max(rows, 1)
    pos = {}
    nodes = []
    for n in sc["nodes"]:
        cx = cw * (n["pos"][0] + .5); cy = rh * (n["pos"][1] + .5) if rows > 1 else 300
        pos[n["id"]] = (cx, cy)
        s, f, t = COLORS[n.get("color", "blue")]
        fs = 44 if len(n["label"]) <= 10 else 34 if len(n["label"]) <= 16 else 28
        sub = f'<div class="ns" data-fit="3,16">{E(n.get("sub", ""))}</div>' if n.get("sub") else ""
        nodes.append(f'<div class="node" data-id="{n["id"]}" style="left:{cx - bw / 2:.0f}px;top:{cy - bh / 2:.0f}px;width:{bw}px;height:{bh}px;border-color:{s};background:{f}">'
                     f'<div class="nl" data-fit="1,18" style="color:{t};font-size:{fs}px;max-width:{bw - 20}px">{E(n["label"])}</div>{sub}</div>')
    svg = ['<svg><defs><marker id="ah" markerWidth="7" markerHeight="7" refX="5" refY="3.5" orient="auto" markerUnits="strokeWidth"><path d="M0,0 L7,3.5 L0,7 z" fill="#646470"/></marker></defs>']
    for i, (a, b, _) in enumerate(sc["edges"], 1):
        (x1, y1), (x2, y2) = pos[a], pos[b]
        if abs(y1 - y2) < 1:   # horizontal
            sx = 1 if x2 > x1 else -1; x1 += sx * (bw / 2 + 10); x2 -= sx * (bw / 2 + 14)
        elif abs(x1 - x2) < 1:
            sy = 1 if y2 > y1 else -1; y1 += sy * (bh / 2 + 10); y2 -= sy * (bh / 2 + 14)
        else:                   # diagonal: leave from the side facing the target
            dx, dy = x2 - x1, y2 - y1
            if abs(dx) / bw > abs(dy) / bh: x1 += (1 if dx > 0 else -1) * (bw / 2 + 8); x2 -= (1 if dx > 0 else -1) * (bw / 2 + 14)
            else: y1 += (1 if dy > 0 else -1) * (bh / 2 + 8); y2 -= (1 if dy > 0 else -1) * (bh / 2 + 14)
        svg.append(f'<line data-id="e{i}" x1="{x1:.0f}" y1="{y1:.0f}" x2="{x2:.0f}" y2="{y2:.0f}" stroke="#646470" stroke-width="4" marker-end="url(#ah)"/>')
    svg.append("</svg>")
    return f'<div class="fl">{"".join(svg)}{"".join(nodes)}</div>'

def _term(sc):
    lines = sc["out"].split("\n")
    n = len(lines) + 1; width = sc.get("width", 96)
    fs = max(15, min(26, int(1680 * 0.95 / (width * 0.6)), int(620 / (n * 1.3))))
    body = f'<span class="cmd">$ {E(sc["cmd"])}</span>\n' + E(sc["out"])
    dots = '<div class="dots"><i style="background:#FF5F56"></i><i style="background:#FFBC2D"></i><i style="background:#27CA41"></i></div>'
    return (f'<div class="term" data-id="l1"><div class="tbar">{dots}{E(sc.get("label", ""))}</div>'
            f'<pre style="font-size:{fs}px;line-height:{fs * 1.3:.0f}px">{body}</pre></div>')

def _quiz(sc):
    opts = []
    for i, o in enumerate(sc["opts"]):
        L = "ABCD"[i]
        opts.append(f'<div class="opt{" ok" if i == sc["ans"] else ""}" data-id="{"ans" if i == sc["ans"] else "o" + L}"><div class="let">{L}</div><div class="ot" data-fit="2,22">{E(o)}</div></div>')
    return (f'<div class="qz"><div class="pill">QUIZ · QUESTION {sc["n"]} OF {sc["total"]}</div><div class="q" data-fit="2,34">{E(sc["q"])}</div>'
            f'<div class="opts">{"".join(opts)}</div><div class="ex" data-id="ex">{E(sc["expl"])}</div></div>')

def _title(sc):
    return (f'<div class="ti"><div class="big" data-id="t">{E(sc["title"])}</div><div class="name" data-id="t">{E(sc["text"])}</div>'
            f'<div class="sub" data-id="t">{E(sc.get("sub", ""))}</div></div>')

def _vs(sc):
    from base64 import b64encode
    img = b64encode(open(sc["img"], "rb").read()).decode()
    parts = [f'<div class="vs"><img src="data:image/png;base64,{img}"><div class="badge">Real VS Code {E(sc.get("vscode", "1.117"))}</div>']
    for k, (x, y, w, h, label) in sc["boxes"].items():
        parts.append(f'<div class="box" data-id="{k}" style="left:{x}px;top:{y}px;width:{w}px;height:{h}px"></div>')
        parts.append(f'<div class="tag" data-id="{k}" style="left:{x + 10}px;top:{max(4, y - 44)}px">{E(label)}</div>')
    return "".join(parts) + "</div>"

BUILD = {"bullets": _bullets, "table": _table, "cards": _cards, "compare": _compare, "statement": _statement,
         "flow": _flow, "term": _term, "quiz": _quiz, "title": _title, "vs": _vs}

def scene_html(sc, meta):
    inner = BUILD[sc["type"]](sc)
    if sc["type"] == "vs": return f'<!doctype html><html><head><meta charset="utf-8"><style>{CSS}</style></head><body>{inner}</body></html>'
    return page(inner, sc, meta)
