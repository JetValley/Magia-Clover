import os, random, math, json
from PIL import Image

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/magiaclover/textures/entity/mage")
os.makedirs(OUT, exist_ok=True)

def hx(s):
    s = s.lstrip('#'); return (int(s[0:2],16), int(s[2:4],16), int(s[4:6],16), 255)
def mix(a, b, t):
    return tuple(int(a[i]*(1-t)+b[i]*t) for i in range(4))
def shade(c, f):
    return (max(0,min(255,int(c[0]*f))), max(0,min(255,int(c[1]*f))), max(0,min(255,int(c[2]*f))), c[3])

BOOKS = {
 'plantas':     dict(base='#2f7d3a', dark='#1d5226', light='#58bd63', trim='#e8c14a', acc='#ff8fb8', acc2='#ffffff', glow='#7dff9a', hat='#2a6e35'),
 'cuervos':     dict(base='#241a3a', dark='#130d22', light='#43306b', trim='#8a4fe0', acc='#7a7590', acc2='#c9a8ff', glow='#b678ff', hat='#1b1330'),
 'godspeed':    dict(base='#e6f1fb', dark='#b4cfe8', light='#ffffff', trim='#4fd3ff', acc='#ffe14a', acc2='#2aa6d8', glow='#7be8ff', hat='#d8e8f6'),
 'rey_maldito': dict(base='#1a141f', dark='#0c090f', light='#34283d', trim='#d62828', acc='#e8dcc0', acc2='#8a1010', glow='#ff4a4a', hat='#140f19'),
 'baraja':      dict(base='#b71c2b', dark='#7d1220', light='#e0414f', trim='#ffc83c', acc='#1a1a1f', acc2='#ffffff', glow='#ffd85a', hat='#a31828'),
 # Mercader Arcano (no es un grimorio): verde azulado profundo con oro
 # Escobera (taller de escobas): rosa fuerte con crema y oro
 'escobera':    dict(base='#d6568f', dark='#8f2f60', light='#f08ab8', trim='#ffd86a', acc='#fff3d6', acc2='#ffffff', glow='#ff9ad6', hat='#b8427a'),
 'mercader':    dict(base='#1f6e78', dark='#124750', light='#3fa3ad', trim='#ffc83c', acc='#ffe9a0', acc2='#9be8ff', glow='#8ff0ff', hat='#17565f'),
}
GENERIC = {'base': (200,200,200,254), 'dark': (125,125,125,254), 'light': (240,240,240,254), 'trim': (215,215,215,253),
           'acc': (210,210,210,252), 'acc2': (235,235,235,252), 'glow': (255,255,255,251), 'hat': (185,185,185,254)}
def pal(book):
    return dict(GENERIC) if book == 'generic' else {k: hx(v) for k, v in BOOKS[book].items()}

SKINS = ['#f1c9a5', '#e0ac82', '#c68a62', '#8d5a3b', '#f5d6bd', '#a9744f']
HAIR = ['#3b2a1c', '#6b4a2b', '#1c1c20', '#8c8c94', '#d8d8de', '#7a3b22']

def box(img, ox, oy, w, h, d, fn):
    """fn(face, x, y, fw, fh) -> color or None. Caras: top,bottom,right,front,left,back (diseño estándar de Minecraft)."""
    faces = {
        'top': (ox + d, oy, w, d), 'bottom': (ox + d + w, oy, w, d),
        'right': (ox, oy + d, d, h), 'front': (ox + d, oy + d, w, h),
        'left': (ox + d + w, oy + d, d, h), 'back': (ox + 2*d + w, oy + d, w, h)}
    for name, (fx, fy, fw, fh) in faces.items():
        for y in range(fh):
            for x in range(fw):
                c = fn(name, x, y, fw, fh)
                if c is not None:
                    img.putpixel((fx + x, fy + y), c)

def make_skin(book, tier, seed):
    P = pal(book)
    rng = random.Random(seed)
    skin = hx(SKINS[rng.randrange(len(SKINS))])
    hair = hx(HAIR[rng.randrange(len(HAIR))] if tier < 2 else HAIR[3 + rng.randrange(2)])
    beard = tier >= 1 and (tier >= 2 or rng.random() < 0.5)
    beard_c = hair if tier < 2 else hx('#e8e8ee')
    long_beard = tier >= 2
    img = Image.new('RGBA', (64, 64), (0, 0, 0, 0))
    base, dark, light, trim, acc, acc2 = P['base'], P['dark'], P['light'], P['trim'], P['acc'], P['acc2']
    glow = P['glow']

    def robe(face, x, y, fw, fh, split=False, region=None):
        c = base
        if book == 'baraja' and face in ('front', 'back') and fw >= 4:
            # mitad roja, mitad negra; rombos dorados
            half = x < fw // 2
            c = base if half else acc
            if tier >= 1 and (x + y) % 6 == 0:
                c = mix(c, trim, 0.35)
        n = ((x * 7 + y * 13 + fw) % 5) / 40.0
        c = shade(c, 1.0 - n + (0.05 if y % 4 == 0 else 0))
        return c

    # ---- cabeza (0,0) y capa de cabeza (32,0)
    def head(face, x, y, fw, fh):
        if face == 'top':
            return hair
        if face == 'bottom':
            return shade(skin, .8)
        if face in ('right', 'left'):
            if y < 3:
                return hair
            if y >= 5 and beard and x > 2 if face == 'right' else (y >= 5 and beard and x < 5):
                return beard_c
            return shade(skin, .92)
        if face == 'back':
            return hair if y < 6 else shade(skin, .9)
        # front
        if y < 2:
            return hair
        if y == 2 and (x == 0 or x == 7):
            return hair
        c = skin
        if y == 4 and x in (1, 2, 5, 6):
            c = hx('#ffffff') if x in (1, 6) else (glow if tier == 3 else hx('#3a5a9a') if tier < 3 else glow)
            if x in (2, 5):
                c = glow if tier == 3 else hx('#2a3d6a')
        if y == 3 and x in (1, 2, 5, 6):
            c = shade(hair, .9) if tier < 2 else hx('#d0d0d8')
        if y == 5 and x in (3, 4):
            c = shade(skin, .88)
        if beard and y >= 5:
            if y == 5 and 3 <= x <= 4:
                pass
            elif y == 6 and 3 <= x <= 4:
                c = shade(skin, .75)   # boca
            else:
                if x in (0, 7) and y == 5:
                    c = beard_c
                elif y >= 6 or x in (0, 1, 6, 7):
                    c = beard_c
                if y == 5 and 2 <= x <= 5 and x not in (3, 4):
                    c = beard_c
        elif y == 6 and 3 <= x <= 4:
            c = shade(skin, .74)
        return c
    box(img, 0, 0, 8, 8, 8, head)

    # ---- torso (16,16) + túnica sobre torso (16,32)
    def torso(face, x, y, fw, fh, layer=False):
        c = robe(face, x, y, fw, fh)
        if face in ('top',):
            return shade(base, 0.8)
        if face == 'bottom':
            return dark
        # borde del cuello
        if y == 0 and face in ('front', 'back') and fw == 8:
            c = trim if tier >= 1 else shade(base, .85)
        # cinto
        if y in (8, 9) and fw in (8, 4):
            c = mix(dark, trim, 0.55 if tier >= 1 else 0.0) if tier >= 1 else hx('#6b4a2b')
            if tier >= 1 and face == 'front' and x in (3, 4):
                c = glow if tier == 3 else trim
        # dobladillo
        if y >= 11:
            c = trim if tier >= 1 else dark
        # barba larga que cae sobre el pecho
        if face == 'front' and fw == 8 and long_beard and y <= 5 and 2 <= x <= 5:
            if y <= 3 or (y == 4 and 3 <= x <= 4) or (y == 5 and 3 <= x <= 4 and False):
                c = beard_c
        # símbolo del libro al frente / espalda
        if face in ('front', 'back') and fw == 8 and tier >= 1 and 2 <= y <= 7 and not (long_beard and face == 'front' and y <= 4):
            cx, cy = 3.5, 5.0
            dx, dy = x - cx, y - cy
            if book == 'plantas' and (abs(dx) + abs(dy) <= 1.6 or (abs(dx) <= .6 and dy > 1)):
                c = acc if abs(dx) + abs(dy) <= 1.2 else trim
            elif book == 'cuervos' and ((abs(dx) <= 1.2 and abs(dy) <= .6) or (dx < -1.2 and dx > -2.7 and abs(dy + dx + 1.5) < .6)):
                c = acc2
            elif book == 'godspeed' and (abs(dx - .4 * dy) <= .7 and abs(dy) <= 2.2):
                c = acc
            elif book == 'rey_maldito' and (abs(dx) <= .6 and abs(dy) <= 2.2 or abs(dy) <= .6 and abs(dx) <= 2.2):
                c = acc if (abs(dx) + abs(dy) <= 2.5) else c
            elif book == 'baraja' and abs(dx) + abs(dy) <= 1.8:
                c = trim
            elif book == 'generic' and abs(dx) + abs(dy) <= 1.8:
                c = acc if abs(dx) + abs(dy) <= 1.0 else trim
            elif book in ('mercader', 'escobera') and (abs(dx) + abs(dy) <= 2.0):
                c = acc if abs(dx) + abs(dy) <= 1.0 else trim
        if tier == 3 and face in ('front', 'back') and fw == 8 and y in (3, 12 - 2) and x % 2 == 0 and (y != 3 or not long_beard):
            c = mix(c, glow, 0.7)
        return c
    box(img, 16, 16, 8, 12, 4, lambda *a: torso(*a))
    box(img, 16, 32, 8, 12, 4, lambda *a: torso(*a))

    # ---- piernas: túnica larga + botas
    def leg(face, x, y, fw, fh):
        if face == 'top':
            return dark
        if face == 'bottom':
            return hx('#2a1d14')
        c = robe(face, x, y, fw, fh)
        if y >= 10:
            c = hx('#2a1d14')
        elif y >= 9:
            c = trim if tier >= 1 else dark
        return c
    box(img, 0, 16, 4, 12, 4, leg)
    box(img, 16, 48, 4, 12, 4, leg)
    box(img, 0, 32, 4, 12, 4, lambda f, x, y, fw, fh: None if y >= 10 else leg(f, x, y, fw, fh))
    box(img, 0, 48, 4, 12, 4, lambda f, x, y, fw, fh: None if y >= 10 else leg(f, x, y, fw, fh))

    # ---- brazos: manga + mano
    def arm_base(face, x, y, fw, fh):
        if face == 'top':
            return base
        if face == 'bottom':
            return skin
        if y >= 9:
            return shade(skin, .95 if face == 'front' else .85)
        return robe(face, x, y, fw, fh)
    def sleeve(face, x, y, fw, fh):
        if face in ('top', 'bottom'):
            return base if face == 'top' else None
        if y >= 9:
            return None
        c = robe(face, x, y, fw, fh)
        if y >= 7:
            c = trim if tier >= 1 else dark
        if tier >= 2 and y == 2 and face in ('front', 'back'):
            c = trim
        return c
    box(img, 40, 16, 4, 12, 4, arm_base)
    box(img, 32, 48, 4, 12, 4, arm_base)
    box(img, 40, 32, 4, 12, 4, sleeve)
    box(img, 48, 48, 4, 12, 4, sleeve)
    return img

def make_gear(book, tier, seed):
    P = pal(book)
    base, dark, light, trim, acc, acc2, hat, glow = (P[k] for k in ('base', 'dark', 'light', 'trim', 'acc', 'acc2', 'hat', 'glow'))
    img = Image.new('RGBA', (128, 64), (0, 0, 0, 0))
    glowimg = Image.new('RGBA', (128, 64), (0, 0, 0, 0))
    rng = random.Random(seed)

    def fabric(c, x, y, k=1.0):
        n = ((x * 5 + y * 11) % 7) / 50.0
        return shade(c, k * (1.0 - n))

    star_pts = {(rng.randrange(2, 12), rng.randrange(2, 12)) for _ in range(5 + 3 * tier)}

    # ala del sombrero (14x1x14)
    def brim(face, x, y, fw, fh):
        if face == 'top':
            c = fabric(hat, x, y, 1.0)
            if book == 'baraja' and ((x // 2 + y // 2) % 2 == 0):
                c = fabric(acc, x, y, 1.0)
            if tier >= 1 and (x in (0, fw - 1) or y in (0, fh - 1)):
                c = trim
            if tier >= 2 and (x, y) in star_pts:
                c = acc2
            return c
        if face == 'bottom':
            return shade(hat, .6)
        c = trim if tier >= 1 else shade(hat, .8)
        return c
    box(img, 0, 0, 14, 1, 14, brim)

    def cone(level):
        def f(face, x, y, fw, fh):
            if face == 'bottom':
                return shade(hat, .55)
            if face == 'top':
                return fabric(hat, x, y, 1.12)
            c = fabric(hat, x, y, 1.0 - 0.05 * level)
            if book == 'baraja' and face in ('front', 'back') and x >= fw // 2:
                c = fabric(acc, x, y, 1.0)
            # banda inferior
            if level == 0 and y >= fh - 1:
                c = trim if tier >= 1 else dark
            if tier >= 1 and level == 0 and y == fh - 2:
                c = shade(trim, .75)
            # estrellas / motivos
            if tier >= 2 and (x * 3 + y * 5 + level) % 7 == 0 and y < fh - 1:
                c = mix(c, acc2, .75)
            if book == 'plantas' and face == 'front' and level == 1 and x == 1 and y == 1 and tier >= 1:
                c = acc
            if book == 'cuervos' and level == 2 and face in ('front', 'right') and (x + y) % 3 == 0 and tier >= 1:
                c = shade(light, 1.0)
            return c
        return f
    box(img, 0, 16, 9, 3, 9, cone(0))
    box(img, 0, 28, 6, 3, 6, cone(1))
    box(img, 0, 37, 4, 3, 4, cone(2))
    box(img, 0, 44, 2, 3, 2, cone(3))

    # capa (9x17x1) en (64,0); cara exterior = back
    def cape(face, x, y, fw, fh):
        if face == 'front':
            return fabric(shade(dark, .9), x, y)
        if face in ('top', 'bottom'):
            return dark
        if face in ('left', 'right'):
            return shade(base, .7)
        c = fabric(base, x, y)
        if book == 'baraja':
            c = fabric(base if x < fw // 2 else acc, x, y)
        if y < 1:
            c = trim if tier >= 1 else dark
        if tier >= 1 and (y >= fh - 2):
            c = trim
        if tier >= 1 and (x == 0 or x == fw - 1):
            c = shade(trim, .8)
        cx, cy = 4, 7
        dx, dy = x - cx, y - cy
        if tier >= 1:
            if book == 'plantas' and (abs(dx) + abs(dy) <= 2 or (dx == 0 and dy > 2 and dy < 6)):
                c = acc if abs(dx) + abs(dy) <= 1 else trim
            elif book == 'cuervos' and ((abs(dx - dy // 2) <= 1 and abs(dy) <= 4) or (abs(dx + dy // 2) <= 1 and abs(dy) <= 4 and dy > 0)):
                c = acc2 if tier >= 2 else acc
            elif book == 'godspeed' and abs(dx - (dy // 2)) <= 1 and abs(dy) <= 4:
                c = acc
            elif book == 'rey_maldito' and ((dx == 0 and abs(dy) <= 5) or (dy == 0 and abs(dx) <= 3) or (abs(dx) == 3 and abs(dy) == 3)):
                c = acc if tier >= 2 else trim
            elif book == 'baraja' and abs(dx) + abs(dy) <= 3 and (abs(dx) + abs(dy)) % 2 == 1:
                c = trim
            elif book == 'generic' and abs(dx) + abs(dy) <= 3 and (abs(dx) + abs(dy)) % 2 == 1:
                c = acc
            elif book in ('mercader', 'escobera') and abs(dx) + abs(dy) <= 3 and (abs(dx) + abs(dy)) % 2 == 1:
                c = trim if abs(dx) + abs(dy) == 3 else acc
        if tier >= 3 and (x, y) in star_pts and y > 1:
            c = mix(c, glow, .8)
        return c
    box(img, 64, 0, 9, 17, 1, cape)

    # hombreras (5x2x5)
    def pad(face, x, y, fw, fh):
        c = fabric(trim if tier >= 2 else dark, x, y, 1.0 if face == 'top' else .85)
        if face == 'top' and tier >= 3 and x in (2,) and y in (2,):
            c = glow
        return c
    box(img, 64, 20, 5, 2, 5, pad)
    box(img, 64, 28, 5, 2, 5, pad)

    # gema del sombrero (3x2x1)
    def gem(face, x, y, fw, fh):
        return glow if face == 'front' else shade(glow, .7)
    box(img, 64, 36, 3, 2, 1, gem)
    box(glowimg, 64, 36, 3, 2, 1, gem)
    # brillo en bordes/estrellas para el archimago
    if tier == 3:
        for (x, y) in star_pts:
            if 0 <= x < 12 and 0 <= y < 12:
                pass
    return img, glowimg

random.seed(7)
MERCH = os.path.join(OUT, "..", "mercader")
os.makedirs(MERCH, exist_ok=True)
make_skin('mercader', 2, 77).save(f"{MERCH}/skin.png")
mg, mgl = make_gear('mercader', 2, 77)
mg.save(f"{MERCH}/gear.png")
mgl.save(f"{MERCH}/glow.png")
for bi, book in enumerate([b for b in BOOKS if b not in ('mercader', 'escobera')] + ['generic']):
    for tier in range(4):
        seed = bi * 10 + tier
        make_skin(book, tier, seed).save(f"{OUT}/skin_{book}_{tier}.png")
        g, gl = make_gear(book, tier, seed)
        g.save(f"{OUT}/gear_{book}_{tier}.png")
        gl.save(f"{OUT}/glow_{book}_{tier}.png")
# la Escobera se genera al final para no alterar el azar de las demás texturas
random.seed(91)
BW = os.path.join(OUT, "..", "escobera")
os.makedirs(BW, exist_ok=True)
make_skin('escobera', 1, 91).save(f"{BW}/skin.png")
bg, bgl = make_gear('escobera', 1, 91)
bg.save(f"{BW}/gear.png")
bgl.save(f"{BW}/glow.png")
print("ok", len(os.listdir(OUT)))
