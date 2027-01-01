"""Genera los assets del Libro 6 (Agua): portadas por cambio de tono de las de Baraja, iconos de hechizos y la Perla de Marea."""
import colorsys, math
import numpy as np
from PIL import Image, ImageDraw

T = 'src/main/resources/assets/magiaclover/textures/'

def hue_shift(src, dst, target_h=0.585, sat_mul=1.0, val_mul=1.0):
    im = Image.open(T + src).convert('RGBA')
    a = np.array(im).astype(np.float32) / 255.0
    rgb = a[..., :3]
    mx = rgb.max(-1); mn = rgb.min(-1); d = mx - mn
    h = np.zeros_like(mx)
    r, g, b = rgb[..., 0], rgb[..., 1], rgb[..., 2]
    m = d > 1e-6
    hr = np.where(mx == r, ((g - b) / np.where(m, d, 1)) % 6, 0)
    hg = np.where(mx == g, (b - r) / np.where(m, d, 1) + 2, 0)
    hb = np.where(mx == b, (r - g) / np.where(m, d, 1) + 4, 0)
    h = np.where(mx == r, hr, np.where(mx == g, hg, hb)) / 6.0
    s = np.where(mx > 1e-6, d / np.where(mx > 1e-6, mx, 1), 0)
    v = mx
    # conserva la variación de tono relativa al rojo (~0.0) y la mueve al azul
    h2 = (target_h + ((h + 0.5) % 1.0 - 0.5) * 0.35) % 1.0
    s2 = np.clip(s * sat_mul, 0, 1)
    v2 = np.clip(v * val_mul, 0, 1)
    i = np.floor(h2 * 6).astype(int) % 6
    f = h2 * 6 - np.floor(h2 * 6)
    p = v2 * (1 - s2); q = v2 * (1 - f * s2); t = v2 * (1 - (1 - f) * s2)
    out = np.zeros_like(rgb)
    for k, (rr, gg, bb) in enumerate([(v2, t, p), (q, v2, p), (p, v2, t), (p, q, v2), (t, p, v2), (v2, p, q)]):
        sel = i == k
        out[..., 0] = np.where(sel, rr, out[..., 0]); out[..., 1] = np.where(sel, gg, out[..., 1]); out[..., 2] = np.where(sel, bb, out[..., 2])
    res = np.concatenate([out, a[..., 3:]], -1)
    Image.fromarray((res * 255).astype(np.uint8)).save(T + dst)

for s, d in [('item/cover_baraja3.png', 'item/cover_agua3.png'), ('item/cover_baraja4.png', 'item/cover_agua4.png'),
             ('item/back_baraja.png', 'item/back_agua.png'),
             ('entity/grimorio_baraja_3.png', 'entity/grimorio_agua_3.png'), ('entity/grimorio_baraja_4.png', 'entity/grimorio_agua_4.png')]:
    hue_shift(s, d)

# ---- iconos 16x16 (se dibujan a 64 y se reducen con caja para bordes suaves)
def icon(name, fn):
    S = 8
    im = Image.new('RGBA', (16 * S, 16 * S), (0, 0, 0, 0))
    dr = ImageDraw.Draw(im)
    bg = [(8, 30, 70, 255), (20, 70, 150, 255)]
    dr.rounded_rectangle((1 * S, 1 * S, 15 * S - 1, 15 * S - 1), radius=3 * S, fill=bg[0], outline=(120, 200, 255, 255), width=S // 2)
    fn(dr, S)
    im.resize((16, 16), Image.LANCZOS).save(T + 'gui/spell/' + name + '.png')

C1 = (90, 190, 255, 255); C2 = (210, 245, 255, 255); C3 = (30, 110, 220, 255)

def lanza(d, S):
    d.polygon([(3*S, 11*S), (12*S, 4*S), (13*S, 5*S), (5*S, 12*S)], fill=C1)
    d.polygon([(11*S, 3*S), (14*S, 3*S), (13*S, 6*S)], fill=C2)
    for x, y in [(4, 7), (6, 5), (8, 13)]:
        d.ellipse((x*S, y*S, (x+1.5)*S, (y+1.5)*S), fill=C2)

def esfera(d, S):
    d.ellipse((3*S, 3*S, 13*S, 13*S), fill=C3, outline=C2, width=S//2)
    d.ellipse((5*S, 5*S, 7.5*S, 7.5*S), fill=C2)
    d.ellipse((8*S, 9*S, 10*S, 11*S), fill=C1)

def ola(d, S):
    pts = [(2*S, 13*S)]
    for i in range(0, 14):
        x = 2 + i
        y = 11 - 6 * math.sin(i / 13 * math.pi) ** 1.3
        pts.append((x*S, y*S))
    pts += [(14*S, 13*S)]
    d.polygon(pts, fill=C1)
    d.ellipse((8*S, 3.5*S, 12*S, 7*S), fill=C2)
    d.line([(2*S, 12.5*S), (14*S, 12.5*S)], fill=C2, width=S//2)

def escudo(d, S):
    d.pieslice((2*S, 3*S, 14*S, 15*S), 180, 360, fill=C3, outline=C2, width=S//2)
    d.line([(2*S, 9*S), (14*S, 9*S)], fill=C2, width=S//2)
    d.polygon([(8*S, 10*S), (10*S, 13*S), (6*S, 13*S)], fill=C1)
    d.ellipse((7*S, 5*S, 9*S, 7*S), fill=C2)

def remolino(d, S):
    cx = cy = 8 * S
    pts = []
    for i in range(0, 90):
        a = i * 0.22
        r = (0.4 + i * 0.045) * S * 1.6
        pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
    d.line(pts, fill=C2, width=int(S * 1.1))
    d.line(pts[20:], fill=C1, width=int(S * 0.6))

def espejismo(d, S):
    d.ellipse((2*S, 5*S, 8*S, 13*S), fill=(60, 140, 230, 160), outline=C2, width=S//3)
    d.ellipse((8*S, 3*S, 14*S, 11*S), fill=C1, outline=C2, width=S//2)
    for y in (6, 8, 10):
        d.line([(9.5*S, y*S), (12.5*S, y*S)], fill=C2, width=S//3)

def abismo(d, S):
    for i, x in enumerate((4, 8, 12)):
        d.ellipse(((x-1.5)*S, (11-i*2.2)*S, (x+1.5)*S, (14-i*2.2)*S), outline=C2, width=S//2)
    d.arc((3*S, 3*S, 13*S, 9*S), 200, 340, fill=C1, width=S//2)

def dragon(d, S):
    pts = [(2*S, 12*S), (5*S, 9*S), (7*S, 11*S), (9*S, 7*S), (11*S, 8*S), (13*S, 4*S)]
    d.line(pts, fill=C1, width=int(S * 1.6))
    d.polygon([(11*S, 2*S), (15*S, 3*S), (13*S, 7*S)], fill=C2)
    d.ellipse((12.5*S, 3.5*S, 13.6*S, 4.6*S), fill=(255, 255, 140, 255))
    d.line([(11.5*S, 2*S), (10.5*S, 0.6*S)], fill=C2, width=S//2)

for n, f in [('agua_lanza', lanza), ('agua_esfera', esfera), ('agua_ola', ola), ('agua_escudo', escudo),
             ('agua_remolino', remolino), ('agua_espejismo', espejismo), ('respiracion_abismo', abismo), ('dragon_tormenta', dragon)]:
    icon(n, f)

# ---- Perla de Marea (reliquia)
S = 8
im = Image.new('RGBA', (16 * S, 16 * S), (0, 0, 0, 0))
d = ImageDraw.Draw(im)
d.ellipse((2*S, 2*S, 14*S, 14*S), fill=(20, 70, 170, 255), outline=(150, 220, 255, 255), width=S//2)
d.ellipse((3.2*S, 3.2*S, 12.8*S, 12.8*S), fill=(40, 130, 230, 255))
d.ellipse((4.5*S, 4.5*S, 8*S, 8*S), fill=(200, 240, 255, 255))
d.arc((4*S, 4*S, 12*S, 12*S), 20, 120, fill=(235, 250, 255, 255), width=S//2)
d.ellipse((9.5*S, 9.5*S, 11.5*S, 11.5*S), fill=(120, 200, 255, 255))
im.resize((16, 16), Image.LANCZOS).save(T + 'item/perla_marea.png')
print('ok')


# ---- círculo mágico de agua (original: olas, gotas y burbujas; sin cartas)
def circle_layers():
    R = 1024; c = R / 2
    def new(): 
        im = Image.new('RGBA', (R, R), (0, 0, 0, 0)); return im, ImageDraw.Draw(im)
    def save(im, n): im.resize((512, 512), Image.LANCZOS).save(T + 'fx/circle_agua_%s.png' % n)
    LIGHT = (170, 235, 255, 255); MID = (70, 170, 255, 255); DARK = (10, 40, 110, 215)
    def pol(r, a): return (c + r * math.cos(a), c + r * math.sin(a))
    # disc: fondo con anillos concéntricos ondulados
    im, d = new()
    d.ellipse((c - 500, c - 500, c + 500, c + 500), fill=DARK)
    for k, r in enumerate([470, 400, 330, 260]):
        pts = [pol(r + 10 * math.sin(a * (12 + 4 * k)), a) for a in [i * 0.01 for i in range(0, 629)]]
        d.line(pts + pts[:1], fill=(60, 150, 240, 190), width=5)
    save(im, 'disc')
    # disc2: rosetón interior de 8 pétalos de ola
    im, d = new()
    d.ellipse((c - 300, c - 300, c + 300, c + 300), fill=(20, 70, 170, 215))
    for p in range(8):
        a0 = p * math.pi / 4
        pts = []
        for t in range(0, 101):
            u = t / 100
            rr = 280 * math.sin(u * math.pi) ** 0.8
            aa = a0 + 0.35 * math.sin(u * math.pi * 2) * (1 - u)
            pts.append(pol(rr * u ** 0.3 + 10, aa))
        d.line(pts, fill=MID, width=8)
    d.ellipse((c - 60, c - 60, c + 60, c + 60), fill=LIGHT)
    d.ellipse((c - 35, c - 35, c + 35, c + 35), fill=(40, 120, 230, 255))
    save(im, 'disc2')
    # star: flor de gotas redondeadas con una gran gota central y ondas (nada de cristales)
    im, d = new()
    def drop(cx, cy, ang, length, width):
        # gota: punta en la dirección ang, base redonda
        pts = []
        for i in range(0, 121):
            t = i / 120 * 2 * math.pi
            u = (1 - math.cos(t)) / 2          # 0 en la punta, 1 en la base
            lx = length * (0.5 - 0.5 * math.cos(t))
            wy = width * math.sin(t) * (0.35 + 0.65 * (1 - abs(math.cos(t / 2))) ) if False else width * math.sin(t) * math.sin(t / 2) ** 0.6
            x = lx; y = wy
            pts.append((cx + x * math.cos(ang) - y * math.sin(ang), cy + x * math.sin(ang) + y * math.cos(ang)))
        return pts
    # 8 pétalos-gota con la punta hacia el centro y la panza hacia fuera, más 8 pequeñas
    for i in range(8):
        a = i * math.pi / 4
        p0 = pol(130, a)
        pts = drop(p0[0], p0[1], a, 340, 110)
        d.polygon(pts, fill=(60, 150, 240, 205), outline=LIGHT)
        hl = drop(*pol(210, a), a, 120, 30)
        d.polygon(hl, fill=(225, 248, 255, 230))
    for i in range(8):
        a = i * math.pi / 4 + math.pi / 8
        p0 = pol(210, a)
        d.polygon(drop(p0[0], p0[1], a, 230, 55), fill=(110, 200, 255, 215), outline=LIGHT)
    # ondas concéntricas centrales
    for r, w in ((170, 7), (128, 5)):
        d.ellipse((c - r, c - r, c + r, c + r), outline=LIGHT, width=w)
    # gran gota central (punta hacia arriba)
    cd = drop(c, c + 105, -math.pi / 2, 210, 78)
    d.polygon(cd, fill=(30, 110, 225, 255), outline=(230, 250, 255, 255))
    d.polygon(drop(c - 22, c + 55, -math.pi / 2, 90, 16), fill=(235, 250, 255, 255))
    save(im, 'star')
    # ring1: aro exterior con olas en festón
    im, d = new()
    d.ellipse((c - 505, c - 505, c + 505, c + 505), outline=LIGHT, width=10)
    d.ellipse((c - 470, c - 470, c + 470, c + 470), outline=MID, width=5)
    n = 36
    for i in range(n):
        a0 = i * 2 * math.pi / n; a1 = (i + 1) * 2 * math.pi / n
        pts = [pol(470 - 38 * math.sin((a - a0) / (a1 - a0) * math.pi), a) for a in [a0 + (a1 - a0) * t / 20 for t in range(21)]]
        d.line(pts, fill=LIGHT, width=6)
    save(im, 'ring1')
    # ring2: aro de burbujas y gotas
    im, d = new()
    d.ellipse((c - 430, c - 430, c + 430, c + 430), outline=MID, width=6)
    for i in range(24):
        a = i * 2 * math.pi / 24
        x, y = pol(430, a)
        rr = 26 if i % 2 == 0 else 14
        d.ellipse((x - rr, y - rr, x + rr, y + rr), outline=LIGHT, width=6)
        if i % 2 == 0:
            d.ellipse((x - rr * 0.35 - rr * 0.3, y - rr * 0.35 - rr * 0.3, x - rr * 0.1, y - rr * 0.1), fill=(235, 250, 255, 255))
        else:
            x2, y2 = pol(395, a)
            d.ellipse((x2 - 7, y2 - 7, x2 + 7, y2 + 7), fill=LIGHT)
    save(im, 'ring2')

circle_layers()
