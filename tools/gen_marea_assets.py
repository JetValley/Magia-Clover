"""Genera los assets del Libro 7 (Marea): portadas e iconos (el círculo mágico está en gen_marea_circle.py)."""
import math, sys
import numpy as np
from PIL import Image, ImageDraw
sys.path.insert(0, 'tools')
T = 'src/main/resources/assets/magiaclover/textures/'

# ---------------- portadas (tono cian-blanco, más luminoso que Agua)
import importlib.util, colorsys

def hue_shift(src, dst, target_h, sat_mul, val_mul):
    im = Image.open(T + src).convert('RGBA')
    a = np.array(im).astype(np.float32) / 255.0
    rgb = a[..., :3]
    mx = rgb.max(-1); mn = rgb.min(-1); d = mx - mn
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    m = d > 1e-6
    hr = np.where(mx == r, ((g - b) / np.where(m, d, 1)) % 6, 0)
    hg = np.where(mx == g, (b - r) / np.where(m, d, 1) + 2, 0)
    hb = np.where(mx == b, (r - g) / np.where(m, d, 1) + 4, 0)
    h = np.where(mx == r, hr, np.where(mx == g, hg, hb)) / 6.0
    s = np.where(mx > 1e-6, d / np.where(mx > 1e-6, mx, 1), 0)
    v = mx
    h2 = (target_h + ((h - 0.585 + 0.5) % 1.0 - 0.5) * 0.5) % 1.0
    s2 = np.clip(s * sat_mul, 0, 1); v2 = np.clip(v * val_mul + 0.04, 0, 1)
    i = np.floor(h2 * 6).astype(int) % 6
    f = h2 * 6 - np.floor(h2 * 6)
    p = v2 * (1 - s2); q = v2 * (1 - f * s2); t = v2 * (1 - (1 - f) * s2)
    out = np.zeros_like(rgb)
    for k, (rr, gg, bb) in enumerate([(v2, t, p), (q, v2, p), (p, v2, t), (p, q, v2), (t, p, v2), (v2, p, q)]):
        sel = i == k
        out[..., 0] = np.where(sel, rr, out[..., 0]); out[..., 1] = np.where(sel, gg, out[..., 1]); out[..., 2] = np.where(sel, bb, out[..., 2])
    res = np.concatenate([out, a[..., 3:]], -1)
    Image.fromarray((res * 255).astype(np.uint8)).save(T + dst)

for s, d in [('item/cover_agua3.png', 'item/cover_marea3.png'), ('item/cover_agua4.png', 'item/cover_marea4.png'),
             ('item/back_agua.png', 'item/back_marea.png'),
             ('entity/grimorio_agua_3.png', 'entity/grimorio_marea_3.png'), ('entity/grimorio_agua_4.png', 'entity/grimorio_marea_4.png')]:
    hue_shift(s, d, 0.5, 0.78, 1.18)

# ---------------- iconos
def icon(name, fn):
    S = 8
    im = Image.new('RGBA', (16 * S, 16 * S), (0, 0, 0, 0))
    dr = ImageDraw.Draw(im)
    dr.rounded_rectangle((1 * S, 1 * S, 15 * S - 1, 15 * S - 1), radius=3 * S, fill=(4, 44, 80, 255), outline=(255, 226, 140, 255), width=S // 2)
    fn(dr, S)
    im.resize((16, 16), Image.LANCZOS).save(T + 'gui/spell/' + name + '.png')

C1 = (70, 230, 255, 255); C2 = (225, 252, 255, 255); C3 = (20, 130, 230, 255); G = (255, 226, 140, 255)

def aliento(d, S):
    d.polygon([(1*S, 7*S), (9*S, 5*S), (15*S, 7*S), (9*S, 11*S)], fill=C1)
    d.polygon([(3*S, 7.5*S), (9*S, 6.3*S), (13*S, 7.4*S), (9*S, 9.6*S)], fill=C2)
    d.polygon([(2*S, 3*S), (5*S, 6*S), (3*S, 6.5*S)], fill=G)
    d.ellipse((2*S, 9.5*S, 4*S, 11.5*S), fill=C2)

def esfera(d, S):
    d.ellipse((2*S, 2*S, 14*S, 14*S), fill=C3, outline=C2, width=S // 2)
    d.ellipse((4*S, 4*S, 8*S, 8*S), fill=C2)
    d.arc((4*S, 4*S, 12*S, 12*S), 20, 100, fill=C1, width=S // 2)
    d.ellipse((9*S, 9*S, 11*S, 11*S), fill=C1)

def corona(d, S):
    d.polygon([(3*S, 9*S), (3*S, 5*S), (6*S, 7.5*S), (8*S, 3.5*S), (10*S, 7.5*S), (13*S, 5*S), (13*S, 9*S)], fill=G)
    d.rectangle((3*S, 9*S, 13*S, 10.5*S), fill=G)
    for x in (3.5, 8, 12.5):
        d.ellipse(((x-1)*S, 11.5*S, (x+1)*S, 13.5*S), fill=C1)

def maremoto(d, S):
    d.polygon([(1*S, 13*S), (1*S, 9*S), (5*S, 4*S), (9*S, 3*S), (12*S, 5*S), (9*S, 6*S), (8*S, 9*S), (15*S, 13*S)], fill=C3)
    d.arc((2*S, 3*S, 12*S, 13*S), 180, 300, fill=C2, width=S)
    d.polygon([(9*S, 3*S), (12*S, 5*S), (10*S, 5.5*S)], fill=C2)
    d.line([(1*S, 13.5*S), (15*S, 13.5*S)], fill=C1, width=S // 2)

def escamas(d, S):
    for row in range(3):
        for col in range(3):
            x = 3*S + col*3.3*S + (1.6*S if row % 2 else 0)
            y = 3*S + row*3.2*S
            d.pieslice((x - 2*S, y - 2*S, x + 2*S, y + 2*S), 0, 180, fill=C1 if (row + col) % 2 else C3, outline=C2)
    d.polygon([(8*S, 1.6*S), (9*S, 3*S), (7*S, 3*S)], fill=G)

def alas(d, S):
    for s in (-1, 1):
        for i, (dx, dy, ln) in enumerate([(1.2, 2.5, 6.5), (1.8, 5.5, 6), (2.2, 8, 5), (2.2, 10.5, 3.8)]):
            x0 = 8*S + s*0.8*S; y0 = 8.5*S
            d.line([(x0, y0), (8*S + s*(dx + ln)*S, dy*S + 0.5*S)], fill=C1 if i % 2 == 0 else C2, width=int(1.3*S))
    d.ellipse((7*S, 6*S, 9*S, 11*S), fill=G)

def dragon(d, S):
    pts = [(1*S, 13*S), (4*S, 9*S), (7*S, 11*S), (9*S, 6*S), (12*S, 8*S), (13.5*S, 4*S)]
    d.line(pts, fill=C1, width=int(S * 1.8))
    d.line(pts, fill=C2, width=int(S * 0.6))
    d.polygon([(11*S, 2*S), (15*S, 2.5*S), (13.5*S, 6.5*S)], fill=G)
    d.ellipse((12.6*S, 3.3*S, 13.7*S, 4.4*S), fill=(255, 255, 255, 255))
    d.arc((1*S, 1*S, 15*S, 13*S), 200, 340, fill=(255, 150, 120, 255), width=S // 2)
    d.arc((2*S, 2*S, 14*S, 12*S), 200, 340, fill=(255, 240, 120, 255), width=S // 2)

for n, f in [('marea_aliento', aliento), ('marea_esfera', esfera), ('marea_corona', corona), ('marea_maremoto', maremoto),
             ('marea_escamas', escamas), ('marea_alas', alas), ('marea_dragon', dragon)]:
    icon(n, f)

# El círculo mágico de Marea (ola/tsunami central) se genera ahora con tools/gen_marea_circle.py
print('marea assets ok')
