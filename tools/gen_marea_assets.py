"""Genera los assets del Libro 7 (Marea): portadas, iconos, círculo mágico de dragón y objetos."""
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

# ---------------- círculo mágico de dragón (escamas, alas, corona)
R = 1024; c = R / 2
LIGHT = (205, 252, 255, 255); MID = (60, 225, 255, 255); DARK = (4, 32, 96, 215); GOLD = (255, 226, 140, 255); BLUE = (30, 140, 240, 215)

def new():
    im = Image.new('RGBA', (R, R), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)

def save(im, n):
    im.resize((512, 512), Image.LANCZOS).save(T + 'fx/circle_marea_%s.png' % n)

def pol(r, a): return (c + r * math.cos(a), c + r * math.sin(a))

# disc: fondo con escamas de dragón en anillos
im, d = new()
d.ellipse((c - 500, c - 500, c + 500, c + 500), fill=DARK)
for ring, (r, n) in enumerate([(455, 44), (380, 36), (305, 28), (230, 20)]):
    for i in range(n):
        a = (i + 0.5 * (ring % 2)) * 2 * math.pi / n
        x, y = pol(r, a)
        rr = 2 * math.pi * r / n * 0.62
        d.arc((x - rr, y - rr, x + rr, y + rr), math.degrees(a) - 90 - 90, math.degrees(a) - 90 + 90 + 0, fill=(80, 190, 255, 190), width=5)
d.ellipse((c - 500, c - 500, c + 500, c + 500), outline=GOLD, width=6)
save(im, 'disc')

# disc2: loto de 16 pétalos con núcleo dorado
im, d = new()
d.ellipse((c - 330, c - 330, c + 330, c + 330), fill=(12, 70, 170, 215))
for layer, (n, L, W, col) in enumerate([(16, 320, 70, MID), (16, 250, 55, LIGHT)]):
    for i in range(n):
        a = (i + 0.5 * layer) * 2 * math.pi / n
        pts = []
        for t in range(0, 41):
            u = t / 40
            w = W * math.sin(u * math.pi) ** 0.9
            pts.append((u * L, w))
        poly = [(c + x * math.cos(a) - y * math.sin(a), c + x * math.sin(a) + y * math.cos(a)) for x, y in pts]
        poly += [(c + x * math.cos(a) + y * math.sin(a), c + x * math.sin(a) - y * math.cos(a)) for x, y in reversed(pts)]
        d.polygon(poly, outline=col, fill=(40, 150, 240, 120) if layer == 0 else (180, 240, 255, 110))
d.ellipse((c - 70, c - 70, c + 70, c + 70), fill=GOLD)
d.ellipse((c - 45, c - 45, c + 45, c + 45), fill=(20, 120, 220, 255))
save(im, 'disc2')

# star: dos alas de plumas a los lados y corona de cinco puntas arriba
im, d = new()
def feather(a, L, W, col, edge):
    pts = []
    for t in range(0, 31):
        u = t / 30
        pts.append((u * L, W * math.sin(u * math.pi) ** 0.8 * (1 - 0.3 * u)))
    poly = [(c + x * math.cos(a) - y * math.sin(a), c + x * math.sin(a) + y * math.cos(a)) for x, y in pts]
    poly += [(c + x * math.cos(a) + y * math.sin(a), c + x * math.sin(a) - y * math.cos(a)) for x, y in reversed(pts)]
    d.polygon(poly, fill=col, outline=edge)
for side in (-1, 1):
    for i in range(7):
        base = (0 if side == 1 else math.pi) - side * (i - 3) * 0.3
        feather(base, 470 - abs(i - 2.2) * 50, 62, (60, 190, 255, 195), LIGHT)
for i in range(8):
    feather(i * math.pi / 4 + math.pi / 8, 250, 34, (170, 235, 255, 215), LIGHT)
d.ellipse((c - 170, c - 170, c + 170, c + 170), fill=(10, 60, 150, 240), outline=GOLD, width=8)
crown = [(c - 110, c + 40), (c - 110, c - 60), (c - 55, c - 5), (c, c - 100), (c + 55, c - 5), (c + 110, c - 60), (c + 110, c + 40)]
d.polygon(crown, fill=GOLD, outline=(255, 250, 220, 255))
for x in (c - 110, c, c + 110):
    d.ellipse((x - 16, (c - 100 if x == c else c - 60) - 16, x + 16, (c - 100 if x == c else c - 60) + 16), fill=LIGHT)
d.rectangle((c - 110, c + 40, c + 110, c + 70), fill=(255, 190, 90, 255))
for x in (c - 70, c, c + 70):
    d.ellipse((x - 12, c + 44, x + 12, c + 66), fill=MID)
save(im, 'star')

# ring1: festón de escamas doradas y blancas
im, d = new()
d.ellipse((c - 505, c - 505, c + 505, c + 505), outline=LIGHT, width=10)
d.ellipse((c - 466, c - 466, c + 466, c + 466), outline=GOLD, width=5)
n = 48
for i in range(n):
    a0 = i * 2 * math.pi / n; a1 = (i + 1) * 2 * math.pi / n
    pts = [pol(466 - 40 * math.sin((a - a0) / (a1 - a0) * math.pi), a) for a in [a0 + (a1 - a0) * t / 20 for t in range(21)]]
    d.line(pts, fill=MID if i % 2 else LIGHT, width=6)
save(im, 'ring1')

# ring2: gotas orbitando y pequeñas coronas
im, d = new()
d.ellipse((c - 425, c - 425, c + 425, c + 425), outline=MID, width=6)
for i in range(24):
    a = i * 2 * math.pi / 24
    x, y = pol(425, a)
    if i % 3 == 0:
        d.polygon([(x - 22, y + 12), (x - 22, y - 16), (x - 8, y - 2), (x, y - 24), (x + 8, y - 2), (x + 22, y - 16), (x + 22, y + 12)], fill=GOLD)
    else:
        rr = 20 if i % 2 == 0 else 12
        d.ellipse((x - rr, y - rr, x + rr, y + rr), outline=LIGHT, width=6)
        d.ellipse((x - rr * 0.6, y - rr * 0.6, x - rr * 0.1, y - rr * 0.1), fill=(235, 250, 255, 255))
save(im, 'ring2')
print('marea assets ok')
