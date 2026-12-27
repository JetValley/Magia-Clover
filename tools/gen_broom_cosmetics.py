"""Genera los íconos, modelos y textos (lang) de los pergaminos de cosméticos de escoba (v0.30).
Catálogo = BroomCosmetics.java (misma orden y claves)."""
import json, os
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources/assets/magiaclover")

STYLES = [("rosa", 0xFF8FC4, "Algodón de Azúcar", "Cotton Candy"), ("moto", 0x38E8FF, "Corcel de Maná", "Mana Steed"),
          ("osario", 0xB6F5C0, "Osario", "Ossuary"), ("cristal", 0x9BE3FF, "Escarcha de Cristal", "Crystal Frost"),
          ("realeza", 0xFFD34D, "Realeza Dorada", "Golden Royalty")]
TRAILS = [("corazones", 0xFF5FA2, "Corazones", "Hearts"), ("estrellas", 0xFFE27A, "Estrellas", "Stars"),
          ("almas", 0x57E4FF, "Llama de almas", "Soulfire"), ("arcoiris", 0xFF9AE8, "Arcoíris", "Rainbow"),
          ("notas", 0xB6E36B, "Notas musicales", "Musical Notes"), ("escarcha", 0xCFF3FF, "Escarcha", "Frost")]

GLYPH = {
    "rosa": ["XX.XX", "XXXXX", "XXXXX", ".XXX.", "..X.."], "moto": [".XXX.", "X.X.X", "XXXXX", "X.X.X", ".XXX."],
    "osario": [".XXX.", "XXXXX", "X.X.X", "XXXXX", ".X.X."], "cristal": ["..X..", ".XXX.", "XXXXX", ".XXX.", "..X.."],
    "realeza": ["X.X.X", "XXXXX", "XXXXX", "XXXXX", ".XXX."],
    "corazones": ["XX.XX", "XXXXX", "XXXXX", ".XXX.", "..X.."], "estrellas": ["..X..", "..X..", "XXXXX", ".XXX.", ".X.X."],
    "almas": ["..X..", ".XX..", ".XXX.", "XXXXX", ".XXX."], "arcoiris": [".RRR.", "RYYYR", "RY.YR", "BG.GB", "B...B"],
    "notas": ["..XX.", "..X.X", "..X..", "XXX..", "XXX.."], "escarcha": ["X.X.X", ".XXX.", "XXXXX", ".XXX.", "X.X.X"]}
RB = {"R": (255, 70, 70), "Y": (255, 220, 70), "G": (90, 220, 110), "B": (80, 150, 255)}


def rgb(v):
    return ((v >> 16) & 255, (v >> 8) & 255, v & 255)


def dark(c, f):
    return tuple(max(0, min(255, int(x * f))) for x in c)


def icon(key, color, style):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    col = rgb(color)
    paper = (240, 226, 188)
    shade = (206, 186, 140)
    edge = (250, 214, 90) if style else (200, 208, 222)
    # pergamino enrollado (rectángulo con rollos arriba y abajo)
    for y in range(2, 14):
        for x in range(3, 13):
            px[x, y] = paper + (255,)
    for x in range(3, 13):
        for y in (2, 3, 12, 13):
            px[x, y] = shade + (255,)
        px[x, 2] = edge + (255,)
        px[x, 13] = edge + (255,)
    for y in range(2, 14):
        px[3, y] = dark(paper, 0.82) + (255,)
        px[12, y] = dark(paper, 0.82) + (255,)
    for x in (3, 12):
        px[x, 2] = dark(edge, 0.8) + (255,)
        px[x, 13] = dark(edge, 0.8) + (255,)
    # cinta en la parte baja
    for x in range(3, 13):
        px[x, 10] = dark(col, 0.75) + (255,)
        px[x, 11] = col + (255,)
    # símbolo con contorno oscuro (se lee aunque el color sea claro)
    g = GLYPH[key]
    gx, gy = 5, 4
    filled = {}
    for j, row in enumerate(g):
        for i, ch in enumerate(row):
            if ch != ".":
                filled[(gx + i, gy + j)] = RB[ch] if ch in RB else col
    outline = dark(col, 0.38)
    for (x, y) in list(filled):
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            q = (x + dx, y + dy)
            if q not in filled and 4 <= q[0] <= 11 and 3 <= q[1] <= 9:
                px[q] = outline + (255,)
    for (x, y), c in filled.items():
        px[x, y] = c + (255,)
    return img


def main():
    ent = {}
    es = {}
    en = {}
    for kind, items, pre, ptxt_es, ptxt_en in ((0, STYLES, "escoba_estilo_", "Pergamino de Escoba: ", "Broom Scroll: "),
                                                (1, TRAILS, "escoba_estela_", "Pergamino de Estela: ", "Trail Scroll: ")):
        for key, color, nes, nen in items:
            name = pre + key
            icon(key, color, kind == 0).save(f"{ROOT}/textures/item/{name}.png")
            with open(f"{ROOT}/models/item/{name}.json", "w") as f:
                json.dump({"parent": "minecraft:item/generated", "textures": {"layer0": f"magiaclover:item/{name}"}}, f)
            es[f"item.magiaclover.{name}"] = ptxt_es + nes
            en[f"item.magiaclover.{name}"] = ptxt_en + nen
    es["entity.magiaclover.escobera"] = "Escobera"
    en["entity.magiaclover.escobera"] = "Broomwright"
    es["item.magiaclover.escobera_huevo"] = "Generar Escobera"
    en["item.magiaclover.escobera_huevo"] = "Broomwright Spawn Egg"
    for lang, add in (("es_mx", es), ("es_es", es), ("en_us", en)):
        p = f"{ROOT}/lang/{lang}.json"
        d = json.load(open(p, encoding="utf-8"))
        d.update(add)
        with open(p, "w", encoding="utf-8") as f:
            json.dump(d, f, ensure_ascii=False, indent=2)
            f.write("\n")
    # modelo del huevo
    with open(f"{ROOT}/models/item/escobera_huevo.json", "w") as f:
        json.dump({"parent": "minecraft:item/template_spawn_egg"}, f)


main()
print("ok")
