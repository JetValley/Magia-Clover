"""Círculo mágico del libro de Marea (distinto al de Agua): emblema de gran ola en el centro, corona de olas en rizo,
escamas de dragón, remolino de cinco brazos, estrella de hojas de agua y anillos con glifos (olas, gotas y estrellas).
Genera textures/fx/circle_marea_{disc,disc2,star,ring1,ring2,emblem}.png (1024x1024).
Uso: python3 tools/gen_marea_circle.py
"""
import math
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

T = 'src/main/resources/assets/magiaclover/textures/'
SS = 2048          # lienzo de trabajo (se reduce a la mitad)
C = SS / 2
R = C * 0.98       # radio del círculo (el juego escala con 0.98)

NAVY = (4, 20, 64)
DEEP = (8, 46, 128)
BLUE = (28, 110, 224)
SKY = (70, 180, 250)
CYAN = (110, 232, 255)
FOAM = (236, 252, 255)
GOLD = (255, 216, 112)
GOLD_D = (205, 150, 58)


def rgba(col, a=255):
    return (col[0], col[1], col[2], int(a))


def new():
    im = Image.new('RGBA', (SS, SS), (0, 0, 0, 0))
    return im, ImageDraw.Draw(im)


def save(im, name):
    im.resize((1024, 1024), Image.LANCZOS).save(T + 'fx/circle_marea_%s.png' % name)
    print('ok', name)


def P(r, a):
    """punto polar con r relativo al radio del círculo"""
    return (C + R * r * math.cos(a), C + R * r * math.sin(a))


def ring(d, r, w, col, a=255):
    rr = R * r
    d.ellipse((C - rr, C - rr, C + rr, C + rr), outline=rgba(col, a), width=max(1, int(w)))


def disc(d, r, col, a=255):
    rr = R * r
    d.ellipse((C - rr, C - rr, C + rr, C + rr), fill=rgba(col, a))


def radial_fill(im, r_out, c_in, c_out, a_in=255, a_out=255):
    """disco con degradado radial"""
    n = SS
    yy, xx = np.mgrid[0:n, 0:n]
    rr = np.sqrt((xx - C) ** 2 + (yy - C) ** 2) / (R * r_out)
    t = np.clip(rr, 0, 1)[..., None]
    col = np.array(c_in)[None, None, :] * (1 - t) + np.array(c_out)[None, None, :] * t
    al = (a_in * (1 - t[..., 0]) + a_out * t[..., 0])
    al = np.where(rr <= 1.0, al, 0)
    arr = np.dstack([col, al]).astype(np.uint8)
    layer = Image.fromarray(arr, 'RGBA')
    im.alpha_composite(layer)


def glow(im, radius, strength=1.0):
    """halo suave: mezcla una copia borrosa por debajo"""
    blur = im.filter(ImageFilter.GaussianBlur(radius))
    if strength != 1.0:
        a = blur.split()[3].point(lambda v: min(255, int(v * strength)))
        blur.putalpha(a)
    out = Image.new('RGBA', im.size, (0, 0, 0, 0))
    out.alpha_composite(blur)
    out.alpha_composite(im)
    return out


def bez(p0, p1, p2, p3, n=28):
    pts = []
    for i in range(n + 1):
        t = i / n
        q = 1 - t
        pts.append((q ** 3 * p0[0] + 3 * q * q * t * p1[0] + 3 * q * t * t * p2[0] + t ** 3 * p3[0],
                    q ** 3 * p0[1] + 3 * q * q * t * p1[1] + 3 * q * t * t * p2[1] + t ** 3 * p3[1]))
    return pts


def xf(pts, cx, cy, ang, sc):
    """transforma puntos locales (x derecha, y arriba) a lienzo"""
    ca, sa = math.cos(ang), math.sin(ang)
    out = []
    for x, y in pts:
        x *= sc
        y *= -sc
        out.append((cx + x * ca - y * sa, cy + x * sa + y * ca))
    return out


# ================================================================== glifos pequeños
def glyph_curl(d, cx, cy, ang, sc, col, w):
    """rizo de ola en espiral"""
    pts = []
    for i in range(0, 41):
        t = i / 40
        phi = t * 2.4 * math.pi
        rho = (1.0 - 0.75 * t)
        pts.append((0.55 * rho * math.cos(phi + math.pi) , 0.55 * rho * math.sin(phi + math.pi) ))
    base = [(-1.0, -0.62), (-0.55, -0.55)]
    local = base + [(x + 0.05, y + 0.05) for x, y in pts]
    d.line(xf(local, cx, cy, ang, sc), fill=rgba(col), width=w, joint='curve')


def glyph_drop(d, cx, cy, ang, sc, col, fill=True):
    pts = []
    for i in range(0, 25):
        t = i / 24
        a = t * math.pi * 2
        r = 0.55 * (1 - math.sin(a) * 0.0)
        x = r * math.cos(a)
        y = r * math.sin(a) - 0.15
        pts.append((x, y))
    body = [(0, 1.05)] + [(0.55 * math.cos(a), -0.15 + 0.55 * math.sin(a)) for a in np.linspace(-0.35, math.pi + 0.35, 20)]
    body = [(0, 1.05)] + [(0.55 * math.cos(a), -0.15 - 0.55 * math.sin(a)) for a in np.linspace(math.pi + 0.35, math.pi * 2 - 0.35, 20)]
    poly = xf(body, cx, cy, ang, sc)
    d.polygon(poly, fill=rgba(col) if fill else None, outline=rgba(FOAM))


def glyph_spark(d, cx, cy, ang, sc, col):
    pts = []
    for i in range(8):
        a = i * math.pi / 4
        r = 1.0 if i % 2 == 0 else 0.3
        pts.append((r * math.cos(a), r * math.sin(a)))
    d.polygon(xf(pts, cx, cy, ang, sc), fill=rgba(col))


def glyph_rune(d, cx, cy, ang, sc, col, w, seed):
    rnd = np.random.RandomState(seed)
    strokes = rnd.randint(2, 4)
    pts = [(0, -1), (0, 1)]
    d.line(xf(pts, cx, cy, ang, sc), fill=rgba(col), width=w)
    for _ in range(strokes):
        y0 = rnd.uniform(-0.8, 0.6)
        x1 = rnd.choice([-0.7, 0.7])
        y1 = y0 + rnd.uniform(0.2, 0.7)
        d.line(xf([(0, y0), (x1, y1)], cx, cy, ang, sc), fill=rgba(col), width=w)


# ================================================================== EMBLEMA: la gran ola
def emblem():
    im, d = new()
    sc = R * 0.262
    cx, cy = C - sc * 0.13, C + sc * 0.04
    # cielo del medallón: degradado radial de azul noche a azul profundo
    radial_fill(im, 0.335, (6, 30, 88), (3, 16, 56), 255, 255)
    d = ImageDraw.Draw(im)

    # contorno de la ola (x derecha, y arriba; el rulo se curva hacia la derecha)
    back = bez((-1.05, -0.50), (-0.66, -0.48), (-0.54, 0.02), (-0.30, 0.36))
    back += bez((-0.30, 0.36), (-0.14, 0.62), (-0.04, 0.84), (0.16, 0.96))[1:]
    back += bez((0.16, 0.96), (0.42, 1.10), (0.78, 0.98), (0.92, 0.66))[1:]
    back += bez((0.92, 0.66), (1.00, 0.46), (0.97, 0.22), (0.84, 0.12))[1:]
    barrel = bez((0.84, 0.12), (0.88, 0.32), (0.74, 0.46), (0.56, 0.42))
    barrel += bez((0.56, 0.42), (0.34, 0.38), (0.20, 0.18), (0.22, -0.08))[1:]
    face = bez((0.22, -0.08), (0.25, -0.34), (0.48, -0.48), (1.05, -0.50))[1:]
    body = back + barrel[1:] + face + [(1.05, -1.1), (-1.05, -1.1)]

    layer = Image.new('RGBA', (SS, SS), (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    ld.polygon(xf(body, cx, cy, 0, sc), fill=rgba(DEEP))
    # bandas que siguen el lomo: de claro (borde) a oscuro (interior)
    for k, col in [(5, BLUE), (4, BLUE), (3, SKY), (2, SKY), (1, CYAN)]:
        off = 0.085 * k
        shifted = [(x + off * 0.32, y - off) for x, y in back]
        shape = back + shifted[::-1]
        ld.polygon(xf(shape, cx, cy, 0, sc), fill=rgba(col, 230))
    # las bandas claras deben ir de oscuro (lejos) a claro (cerca): se redibujan en orden inverso encima
    for k, col in [(1, CYAN), (0.5, FOAM)]:
        off = 0.085 * k
        shifted = [(x + off * 0.32, y - off) for x, y in back]
        ld.polygon(xf(back + shifted[::-1], cx, cy, 0, sc), fill=rgba(col, 235))
    # interior del rulo (el hueco de la ola) oscuro con brillo
    hollow = bez((0.84, 0.12), (0.88, 0.32), (0.74, 0.46), (0.56, 0.42))
    hollow += bez((0.56, 0.42), (0.34, 0.38), (0.20, 0.18), (0.22, -0.08))[1:]
    hollow += bez((0.22, -0.08), (0.34, -0.02), (0.60, 0.0), (0.84, 0.12))[1:]
    ld.polygon(xf(hollow, cx, cy, 0, sc), fill=rgba(NAVY, 250))
    hl = bez((0.74, 0.22), (0.66, 0.32), (0.5, 0.31), (0.40, 0.24), 16)
    ld.line(xf(hl, cx, cy, 0, sc), fill=rgba(SKY, 170), width=int(sc * 0.03), joint='curve')
    # cara frontal: pliegues
    for k in range(5):
        dy = -0.60 - k * 0.09
        pts = [(x, dy + 0.045 * math.sin(x * 6 + k * 1.3)) for x in np.linspace(-1.05, 1.05, 50)]
        ld.line(xf(pts, cx, cy, 0, sc), fill=rgba(SKY, 190 - k * 25), width=int(sc * 0.032), joint='curve')
    # recorte por el medallón (r 0.30)
    mask = Image.new('L', (SS, SS), 0)
    ImageDraw.Draw(mask).ellipse((C - R * 0.30, C - R * 0.30, C + R * 0.30, C + R * 0.30), fill=255)
    cut = Image.new('RGBA', (SS, SS), (0, 0, 0, 0))
    cut.paste(layer, (0, 0), mask)
    im.alpha_composite(cut)
    art = Image.new('RGBA', (SS, SS), (0, 0, 0, 0))
    d = ImageDraw.Draw(art)

    # espuma: línea del labio y racimo de burbujas a lo largo de la cresta
    d.line(xf(back[14:], cx, cy, 0, sc), fill=rgba(FOAM), width=int(sc * 0.055), joint='curve')
    d.line(xf(barrel, cx, cy, 0, sc), fill=rgba(FOAM), width=int(sc * 0.04), joint='curve')
    lip = back[30:]
    for n, (x, y) in enumerate(lip[::2]):
        rr = sc * (0.05 + 0.02 * ((n * 7) % 3))
        ex, ey = xf([(x + 0.015, y + 0.01)], cx, cy, 0, sc)[0]
        d.ellipse((ex - rr, ey - rr, ex + rr, ey + rr), fill=rgba(FOAM))
    # dedos de espuma que cuelgan de la punta del rulo
    claws = [((0.95, 0.40), (1.10, 0.34), (1.08, 0.16)), ((0.97, 0.22), (1.10, 0.10), (1.02, -0.08)),
             ((0.86, 0.14), (0.96, 0.00), (0.86, -0.14)), ((0.70, 0.70), (0.90, 0.80), (1.00, 0.56))]
    for a, b, c2 in claws:
        pts = bez(a, b, c2, (c2[0] - 0.02, c2[1] - 0.04), 14)
        d.line(xf(pts, cx, cy, 0, sc), fill=rgba(FOAM), width=int(sc * 0.06), joint='curve')
        ex, ey = xf([c2], cx, cy, 0, sc)[0]
        rr = sc * 0.06
        d.ellipse((ex - rr, ey - rr, ex + rr, ey + rr), fill=rgba(FOAM))
    for (x, y, r) in [(0.42, 0.16, 0.03), (0.52, 0.22, 0.02), (0.60, 0.12, 0.025)]:
        ex, ey = xf([(x, y)], cx, cy, 0, sc)[0]
        rr = sc * r
        d.ellipse((ex - rr, ey - rr, ex + rr, ey + rr), outline=rgba(CYAN), width=3)
    # oleaje delante
    for k, (y0, wv) in enumerate([(-0.80, 0.05), (-0.93, 0.04)]):
        pts = [(x, y0 + wv * math.sin(x * 8 + k * 2)) for x in np.linspace(-1.05, 1.05, 70)]
        d.line(xf(pts, cx, cy, 0, sc), fill=rgba(CYAN, 235), width=int(sc * 0.034), joint='curve')
    cut2 = Image.new('RGBA', (SS, SS), (0, 0, 0, 0))
    cut2.paste(art, (0, 0), mask)
    im.alpha_composite(cut2)
    d = ImageDraw.Draw(im)
    # salpicaduras que saltan por encima de la cresta (pueden salirse del aro)
    for (x, y, r) in [(0.30, 1.16, 0.07), (0.56, 1.20, 0.045), (0.05, 1.14, 0.04), (0.80, 1.10, 0.04), (-0.14, 1.04, 0.035), (1.02, 0.92, 0.04), (0.42, 1.32, 0.03)]:
        ex, ey = xf([(x, y)], cx, cy, 0, sc)[0]
        rr = sc * r
        d.ellipse((ex - rr, ey - rr, ex + rr, ey + rr), fill=rgba(FOAM, 240))
    # aros del medallón
    ring(d, 0.30, 5, GOLD)
    ring(d, 0.285, 2, CYAN, 160)
    im = glow(im, 20, 0.7)
    save(im, 'emblem')


# ================================================================== DISCO: corona de olas en rizo + escamas
def disc_layer():
    im, _ = new()
    radial_fill(im, 0.985, (3, 16, 52), (9, 44, 118), 245, 240)
    d = ImageDraw.Draw(im)
    # aro exterior dorado con marcas
    ring(d, 0.985, 9, GOLD)
    ring(d, 0.962, 3, GOLD_D)
    for i in range(144):
        a = i * 2 * math.pi / 144
        r0 = 0.962
        r1 = 0.945 if i % 4 else 0.93
        d.line([P(r0, a), P(r1, a)], fill=rgba(GOLD if i % 4 == 0 else GOLD_D, 230), width=3 if i % 4 else 5)
    # banda de olas en rizo (16)
    ring(d, 0.80, 4, CYAN, 170)
    N = 16
    for k in range(N):
        th0 = k * 2 * math.pi / N
        rb = 0.925
        span = 2 * math.pi / N
        # curva local: (x a lo largo de la banda [0..1], y hacia el centro)
        base = [(0.0, 0.0), (0.18, 0.0)]
        crest = bez((0.18, 0.0), (0.38, 0.0), (0.42, 0.078), (0.62, 0.078), 20)
        curl = []
        for i in range(0, 37):
            t = i / 36
            phi = -0.2 + t * 2.7 * math.pi
            rho = 0.058 * (1 - 0.72 * t)
            curl.append((0.62 + 0.03 + rho * math.cos(phi - math.pi / 2), 0.078 - 0.0 + rho * math.sin(phi - math.pi / 2) + 0.0))
        tail = bez((0.62, 0.078), (0.60, 0.04), (0.78, 0.0), (1.0, 0.0), 12)
        pts = base + crest[1:] + curl + []
        def topolar(pp):
            out = []
            for x, y in pp:
                a = th0 + x * span
                r = rb - y * 1.05
                out.append(P(r, a))
            return out
        # relleno del cuerpo de la ola
        body = base[:1] + crest + [(0.62, 0.0)]
        d.polygon(topolar([(0.0, 0.0)] + crest + [(0.92, 0.0), (1.0, 0.0), (1.0, -0.04), (0.0, -0.04)][1:]), fill=rgba(BLUE, 160))
        d.line(topolar(pts), fill=rgba(FOAM, 255), width=7, joint='curve')
        d.line(topolar(tail), fill=rgba(CYAN, 200), width=5, joint='curve')
        ex, ey = topolar([curl[-1]])[0]
        d.ellipse((ex - 7, ey - 7, ex + 7, ey + 7), fill=rgba(GOLD))
        # espuma: puntos
        for s in (0.30, 0.48):
            sx, sy = topolar([(s, 0.11)])[0]
            d.ellipse((sx - 5, sy - 5, sx + 5, sy + 5), fill=rgba(FOAM, 220))
    # banda de escamas de dragón (tres filas)
    ring(d, 0.80, 4, GOLD_D, 220)
    ring(d, 0.635, 4, GOLD, 230)
    for row, (r, n) in enumerate([(0.765, 60), (0.715, 52), (0.668, 44)]):
        for i in range(n):
            a = (i + 0.5 * (row % 2)) * 2 * math.pi / n
            x, y = P(r, a)
            rr = R * r * 2 * math.pi / n * 0.66
            d.arc((x - rr, y - rr, x + rr, y + rr), math.degrees(a) - 180, math.degrees(a), fill=rgba(SKY, 190), width=4)
            d.arc((x - rr * 0.6, y - rr * 0.6, x + rr * 0.6, y + rr * 0.6), math.degrees(a) - 180, math.degrees(a), fill=rgba(GOLD, 120), width=3)
    # interior: rizos concéntricos y graduación
    for j, r in enumerate([0.58, 0.50, 0.42]):
        pts = []
        for i in range(0, 361):
            a = i * math.pi / 180
            rr = r + 0.012 * math.sin(a * (9 + 3 * j) + j)
            pts.append(P(rr, a))
        d.line(pts, fill=rgba(SKY, 120 - j * 20), width=3)
    for i in range(72):
        a = i * 2 * math.pi / 72
        r1 = 0.60 if i % 6 else 0.585
        d.line([P(0.635, a), P(r1, a)], fill=rgba(CYAN, 190), width=3)
    # rosa de los vientos tenue
    for i in range(16):
        a = i * math.pi / 8
        d.line([P(0.18, a), P(0.56 if i % 2 == 0 else 0.40, a)], fill=rgba(CYAN, 70 if i % 2 else 110), width=2)
    save(glow(im, 6, 0.5), 'disc')


# ================================================================== DISCO 2: remolino de cinco brazos
def disc2_layer():
    im, _ = new()
    radial_fill(im, 0.62, (10, 60, 150), (16, 86, 190), 70, 200)
    d = ImageDraw.Draw(im)
    ring(d, 0.62, 7, GOLD)
    ring(d, 0.595, 3, CYAN, 190)
    ARMS = 5
    for k in range(ARMS):
        base = k * 2 * math.pi / ARMS
        left, right = [], []
        for i in range(0, 61):
            t = i / 60
            r = 0.10 + 0.50 * t
            a = base + 3.1 * t ** 0.8
            w = 0.22 * math.sin(math.pi * min(1, t * 1.05)) ** 0.75 * (1 - 0.15 * t)
            left.append(P(r, a + w * 0.5))
            right.append(P(r, a - w * 0.5))
        poly = left + right[::-1]
        d.polygon(poly, fill=rgba(SKY, 120), outline=rgba(CYAN, 230))
        # cresta de espuma en el borde delantero
        d.line(left, fill=rgba(FOAM, 240), width=6, joint='curve')
        # venas internas
        for off in (-0.18, 0.18):
            pts = []
            for i in range(8, 53):
                t = i / 60
                r = 0.10 + 0.50 * t
                a = base + 3.1 * t ** 0.8 + off * 0.22 * math.sin(math.pi * t)
                pts.append(P(r, a))
            d.line(pts, fill=rgba(FOAM, 120), width=3, joint='curve')
        # gota al final del brazo
        ex, ey = left[-1]
        d.ellipse((ex - 14, ey - 14, ex + 14, ey + 14), fill=rgba(GOLD))
    # anillo central dorado
    ring(d, 0.135, 8, GOLD)
    ring(d, 0.10, 3, CYAN, 220)
    disc(d, 0.085, NAVY, 230)
    save(glow(im, 8, 0.6), 'disc2')


# ================================================================== ESTRELLA: hojas de agua y rosa de olas
def star_layer():
    im, _ = new()
    d = ImageDraw.Draw(im)
    # rayos dorados finos
    for i in range(48):
        a = i * 2 * math.pi / 48
        L = 0.94 if i % 3 == 0 else 0.84
        d.line([P(0.33, a), P(L, a)], fill=rgba(GOLD, 120 if i % 3 else 190), width=3)
    def leaf(a, r0, r1, wmax, fill, edge, inner=None):
        pts_l, pts_r = [], []
        for i in range(0, 41):
            t = i / 40
            r = r0 + (r1 - r0) * t
            w = wmax * (math.sin(math.pi * t ** 0.75) ** 0.9)
            pts_l.append(P(r, a + w))
            pts_r.append(P(r, a - w))
        d.polygon(pts_l + pts_r[::-1], fill=rgba(fill[0], fill[1]), outline=rgba(edge, 255))
        if inner:
            pts = [P(r0 + (r1 - r0) * (0.1 + 0.7 * i / 20), a) for i in range(21)]
            d.line(pts, fill=rgba(inner, 230), width=5)
    for i in range(8):                       # hojas largas
        leaf(i * math.pi / 4, 0.30, 0.93, 0.13, (CYAN, 150), FOAM, FOAM)
    for i in range(8):                       # hojas medianas intercaladas
        leaf(i * math.pi / 4 + math.pi / 8, 0.30, 0.68, 0.10, (SKY, 160), CYAN, FOAM)
    for i in range(16):                      # hojitas cortas
        leaf(i * math.pi / 8 + math.pi / 16, 0.30, 0.50, 0.06, (BLUE, 170), SKY)
    # puntas de los cuatro puntos cardinales: colmillos dorados
    for i in range(4):
        a = i * math.pi / 2
        d.polygon([P(0.93, a), P(0.985, a + 0.0), P(0.93, a + 0.045), P(0.86, a)][:3] + [P(0.93, a - 0.045)], fill=rgba(GOLD), outline=rgba(FOAM))
    # medallón central (el emblema va encima)
    disc(d, 0.335, DEEP, 235)
    ring(d, 0.335, 9, GOLD)
    ring(d, 0.318, 3, CYAN, 190)
    save(glow(im, 7, 0.55), 'star')


# ================================================================== ANILLO 1: trenza de olas entre dos aros
def ring1_layer():
    im, _ = new()
    d = ImageDraw.Draw(im)
    ring(d, 0.985, 10, FOAM)
    ring(d, 0.96, 4, GOLD)
    ring(d, 0.895, 4, GOLD)
    ring(d, 0.88, 3, CYAN, 190)
    N = 48
    for ph, col, w in ((0.0, CYAN, 6), (math.pi, FOAM, 5)):
        pts = []
        for i in range(0, 2881):
            a = i * 2 * math.pi / 2880
            r = 0.928 + 0.026 * math.sin(a * N + ph)
            pts.append(P(r, a))
        d.line(pts, fill=rgba(col), width=w, joint='curve')
    for i in range(N):
        a = (i + 0.5) * 2 * math.pi / N
        x, y = P(0.928, a)
        d.polygon([(x - 8, y), (x, y - 8), (x + 8, y), (x, y + 8)], fill=rgba(GOLD))
    save(glow(im, 6, 0.6), 'ring1')


# ================================================================== ANILLO 2: glifos
def ring2_layer():
    im, _ = new()
    d = ImageDraw.Draw(im)
    ring(d, 0.985, 5, CYAN)
    ring(d, 0.90, 4, CYAN, 220)
    # borde interior en segmentos
    for i in range(72):
        a0 = i * 2 * math.pi / 72
        a1 = a0 + 2 * math.pi / 72 * 0.6
        pts = [P(0.875, a0 + (a1 - a0) * j / 6) for j in range(7)]
        d.line(pts, fill=rgba(GOLD, 220), width=4)
    # 36 glifos alternos
    N = 36
    for i in range(N):
        a = i * 2 * math.pi / N
        x, y = P(0.942, a)
        ang = a + math.pi / 2
        sc = R * 0.030
        m = i % 3
        if m == 0:
            glyph_curl(d, x, y, ang, sc, FOAM, 6)
        elif m == 1:
            glyph_drop(d, x, y, ang, sc, SKY)
        else:
            glyph_spark(d, x, y, ang, sc * 0.9, GOLD)
    # runas entre glifos
    for i in range(N * 2):
        a = (i + 0.5) * 2 * math.pi / (N * 2)
        if i % 2 == 0:
            continue
        x, y = P(0.942, a)
        glyph_rune(d, x, y, a + math.pi / 2, R * 0.016, CYAN, 3, i)
    # cuatro puntas cardinales (como la aguja de una brújula de mareas)
    for i in range(4):
        a = i * math.pi / 2
        tip = P(0.99, a)
        b1 = P(0.895, a + 0.055)
        b2 = P(0.895, a - 0.055)
        d.polygon([tip, b1, P(0.93, a), b2], fill=rgba(GOLD), outline=rgba(FOAM))
        x, y = P(0.93, a)
        d.ellipse((x - 9, y - 9, x + 9, y + 9), fill=rgba(DEEP), outline=rgba(FOAM), width=3)
    save(glow(im, 6, 0.6), 'ring2')


if __name__ == '__main__':
    emblem()
    disc_layer()
    disc2_layer()
    star_layer()
    ring1_layer()
    ring2_layer()
