#!/usr/bin/env python3
"""Genera texturas, modelos, blockstates, loot, recetas, tags y worldgen del Bosque Arcano (v0.28)."""
import json, os, random
from PIL import Image

ROOT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "..", "src/main/resources")
A = os.path.join(ROOT, "assets/magiaclover")
D = os.path.join(ROOT, "data/magiaclover")
M = os.path.join(ROOT, "data/minecraft")
VAN = "/tmp/vanilla/data/minecraft/worldgen"
MOD = "magiaclover"

def w(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        if isinstance(obj, str):
            f.write(obj)
        else:
            json.dump(obj, f, ensure_ascii=False, indent=1)
            f.write("\n")

def hx(s, a=255):
    s = s.lstrip('#'); return (int(s[0:2], 16), int(s[2:4], 16), int(s[4:6], 16), a)

def shade(c, f):
    return tuple(max(0, min(255, int(c[i] * f))) for i in range(3)) + (c[3],)

# ------------------------------------------------------------------ texturas
TEX = os.path.join(A, "textures/block")
os.makedirs(TEX, exist_ok=True)
rng = random.Random(28)

def save(img, name):
    img.save(os.path.join(TEX, name + ".png"))

def log_side(stripped):
    img = Image.new("RGBA", (16, 16))
    base = [hx('#2e2144'), hx('#3a2a55'), hx('#463166'), hx('#523a77')] if not stripped else [hx('#7a5fb0'), hx('#8a6cc4'), hx('#6f55a4'), hx('#9576d0')]
    cols = [rng.randrange(4) for _ in range(16)]
    for x in range(16):
        for y in range(16):
            c = base[(cols[x] + (1 if rng.random() < 0.18 else 0)) % 4]
            if x % 4 == 0:
                c = shade(c, 0.78)
            if (x * 5 + y * 3) % 11 == 0 and rng.random() < 0.5:
                c = shade(c, 1.18)
            img.putpixel((x, y), c)
    # nudos y vetas que brillan
    for _ in range(3 if not stripped else 2):
        kx, ky = rng.randrange(2, 14), rng.randrange(2, 13)
        for dy in range(3):
            img.putpixel((kx, ky + dy), hx('#7be8ff') if rng.random() < 0.6 else hx('#e070ff'))
        img.putpixel((kx + 1, ky + 1), shade(hx('#e070ff'), 0.7))
    return img

def log_top(stripped):
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            if d > 6.2 and not stripped:
                c = hx('#3a2a55') if (x + y) % 3 else hx('#2e2144')
            else:
                ring = int(d * 1.2) % 2
                c = hx('#b9a0e6') if ring == 0 else hx('#9a80cf')
                if d < 1.5:
                    c = hx('#e0d0ff')
                if rng.random() < 0.07:
                    c = shade(c, 0.9)
            img.putpixel((x, y), c)
    return img

def planks():
    img = Image.new("RGBA", (16, 16))
    for y in range(16):
        for x in range(16):
            row = y // 4
            c = [hx('#8d6fc4'), hx('#9a7bd1'), hx('#8466bb'), hx('#9276c9')][row]
            if y % 4 == 3:
                c = hx('#5f4796')
            elif (x + row * 5) % 8 == 0 and y % 4 != 3:
                c = shade(c, 0.85)
            if rng.random() < 0.08:
                c = shade(c, 1.12)
            img.putpixel((x, y), c)
    for (x, y) in [(2, 1), (13, 1), (6, 5), (14, 5), (3, 9), (10, 13)]:
        img.putpixel((x, y), hx('#47337a'))
    return img

def leaves():
    img = Image.new("RGBA", (16, 16))
    pal = [hx('#6a3fc0'), hx('#7d4fd6'), hx('#8f63e6'), hx('#5a31a8')]
    for x in range(16):
        for y in range(16):
            c = pal[rng.randrange(4)]
            if rng.random() < 0.17:
                c = (0, 0, 0, 0)
            img.putpixel((x, y), c)
    for _ in range(9):
        x, y = rng.randrange(16), rng.randrange(16)
        if img.getpixel((x, y))[3]:
            img.putpixel((x, y), hx('#e070ff') if rng.random() < 0.6 else hx('#9ff3ff'))
    return img

def sapling():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(8, 16):
        img.putpixel((8, y), hx('#3f8f7a')); img.putpixel((7, y), hx('#2f7566'))
    leafs = [(5, 6), (6, 6), (4, 7), (5, 7), (6, 7), (9, 5), (10, 5), (9, 6), (10, 6), (11, 6), (6, 3), (7, 3), (8, 3), (6, 4), (7, 4), (8, 4), (9, 4), (7, 2), (7, 5), (8, 5), (7, 6), (8, 6)]
    for (x, y) in leafs:
        img.putpixel((x, y), [hx('#7d4fd6'), hx('#8f63e6'), hx('#6a3fc0')][rng.randrange(3)])
    img.putpixel((7, 3), hx('#e070ff')); img.putpixel((10, 6), hx('#9ff3ff'))
    return img

def flower():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(7, 16):
        img.putpixel((8, y), hx('#3f8f7a'))
    for (x, y) in [(6, 12), (7, 11), (9, 10), (10, 9)]:
        img.putpixel((x, y), hx('#4faa8f'))
    petals = [(8, 2), (8, 3), (8, 4), (8, 6), (8, 7), (5, 5), (6, 5), (7, 5), (9, 5), (10, 5), (11, 5), (6, 3), (10, 3), (6, 7), (10, 7), (7, 4), (9, 4), (7, 6), (9, 6), (5, 4), (11, 4), (5, 6), (11, 6)]
    for (x, y) in petals:
        img.putpixel((x, y), hx('#c9f7ff') if (x + y) % 2 else hx('#a6e9ff'))
    for (x, y) in [(8, 5), (7, 5), (9, 5), (8, 4), (8, 6)]:
        img.putpixel((x, y), hx('#ffe08a'))
    img.putpixel((8, 5), hx('#fff3c0'))
    for (x, y) in [(5, 3), (11, 3), (8, 1)]:
        img.putpixel((x, y), hx('#e070ff'))
    return img

def mushroom():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(9, 16):
        for x in (7, 8):
            img.putpixel((x, y), hx('#e8e0ff') if x == 7 else hx('#cfc4f5'))
    cap = [(4, 8), (5, 7), (6, 6), (7, 6), (8, 6), (9, 6), (10, 7), (11, 8), (5, 8), (6, 7), (7, 7), (8, 7), (9, 7), (10, 8), (6, 8), (7, 8), (8, 8), (9, 8), (5, 6)]
    for (x, y) in cap:
        img.putpixel((x, y), hx('#6a8cff') if y < 8 else hx('#4d6be0'))
    for (x, y) in [(6, 7), (9, 7), (8, 6), (5, 8)]:
        img.putpixel((x, y), hx('#d8ecff'))
    # un hongo pequeño al lado
    for y in range(12, 16):
        img.putpixel((12, y), hx('#e8e0ff'))
    for (x, y) in [(11, 11), (12, 11), (13, 11), (12, 10), (11, 12), (13, 12)]:
        img.putpixel((x, y), hx('#6a8cff'))
    img.putpixel((12, 10), hx('#d8ecff'))
    return img

def crystal():
    img = Image.new("RGBA", (16, 16))
    for x in range(16):
        for y in range(16):
            t = (x + y) / 30.0
            c = (int(150 + 60 * t), int(100 + 70 * (1 - t)), 255, 215)
            if (x * 3 + y * 5) % 9 == 0:
                c = (235, 215, 255, 235)
            if x in (0, 15) or y in (0, 15):
                c = (110, 70, 210, 235)
            img.putpixel((x, y), c)
    return img

save(log_side(False), "tronco_arcano")
save(log_top(False), "tronco_arcano_top")
save(log_side(True), "tronco_arcano_desbastado")
save(log_top(True), "tronco_arcano_desbastado_top")
save(planks(), "tablones_arcanos")
save(leaves(), "hojas_arcanas")
save(sapling(), "retono_arcano")
save(flower(), "flor_de_mana")
save(mushroom(), "hongo_luminico")
save(crystal(), "cristal_de_mana")

# ------------------------------------------------------------------ modelos y blockstates
BM = os.path.join(A, "models/block")
IM = os.path.join(A, "models/item")
BS = os.path.join(A, "blockstates")

def block_tex(n): return f"{MOD}:block/{n}"

# troncos
for name in ("tronco_arcano", "tronco_arcano_desbastado"):
    w(f"{BM}/{name}.json", {"parent": "minecraft:block/cube_column", "textures": {"end": block_tex(name + "_top"), "side": block_tex(name)}})
    w(f"{BM}/{name}_horizontal.json", {"parent": "minecraft:block/cube_column_horizontal", "textures": {"end": block_tex(name + "_top"), "side": block_tex(name)}})
    w(f"{BS}/{name}.json", {"variants": {
        "axis=y": {"model": f"{MOD}:block/{name}"},
        "axis=z": {"model": f"{MOD}:block/{name}_horizontal", "x": 90},
        "axis=x": {"model": f"{MOD}:block/{name}_horizontal", "x": 90, "y": 90}}})
    w(f"{IM}/{name}.json", {"parent": f"{MOD}:block/{name}"})

# tablones, escalera, losa
w(f"{BM}/tablones_arcanos.json", {"parent": "minecraft:block/cube_all", "textures": {"all": block_tex("tablones_arcanos")}})
w(f"{BS}/tablones_arcanos.json", {"variants": {"": {"model": f"{MOD}:block/tablones_arcanos"}}})
w(f"{IM}/tablones_arcanos.json", {"parent": f"{MOD}:block/tablones_arcanos"})
pt = {"bottom": block_tex("tablones_arcanos"), "top": block_tex("tablones_arcanos"), "side": block_tex("tablones_arcanos")}
for suffix, parent in (("", "stairs"), ("_inner", "inner_stairs"), ("_outer", "outer_stairs")):
    w(f"{BM}/escalera_arcana{suffix}.json", {"parent": f"minecraft:block/{parent}", "textures": pt})
w(f"{BM}/losa_arcana.json", {"parent": "minecraft:block/slab", "textures": pt})
w(f"{BM}/losa_arcana_top.json", {"parent": "minecraft:block/slab_top", "textures": pt})
w(f"{IM}/escalera_arcana.json", {"parent": f"{MOD}:block/escalera_arcana"})
w(f"{IM}/losa_arcana.json", {"parent": f"{MOD}:block/losa_arcana"})
w(f"{BS}/losa_arcana.json", {"variants": {
    "type=bottom": {"model": f"{MOD}:block/losa_arcana"},
    "type=top": {"model": f"{MOD}:block/losa_arcana_top"},
    "type=double": {"model": f"{MOD}:block/tablones_arcanos"}}})
variants = {}
for facing, base in (("east", 0), ("south", 90), ("west", 180), ("north", 270)):
    for half in ("bottom", "top"):
        for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
            model = "escalera_arcana" + ("" if shape == "straight" else "_inner" if shape.startswith("inner") else "_outer")
            if half == "bottom":
                vy = (base + 270) % 360 if shape.endswith("left") else base
            else:
                vy = (base + 90) % 360 if shape.endswith("right") else base
            entry = {"model": f"{MOD}:block/{model}"}
            if half == "top":
                entry["x"] = 180
            if vy:
                entry["y"] = vy
            entry["uvlock"] = True
            variants[f"facing={facing},half={half},shape={shape}"] = entry
w(f"{BS}/escalera_arcana.json", {"variants": variants})

# hojas
w(f"{BM}/hojas_arcanas.json", {"parent": "minecraft:block/cube_all", "render_type": "minecraft:cutout_mipped", "textures": {"all": block_tex("hojas_arcanas")}})
w(f"{BS}/hojas_arcanas.json", {"variants": {"": {"model": f"{MOD}:block/hojas_arcanas"}}})
w(f"{IM}/hojas_arcanas.json", {"parent": f"{MOD}:block/hojas_arcanas"})

# plantas en cruz
for name in ("retono_arcano", "flor_de_mana", "hongo_luminico"):
    w(f"{BM}/{name}.json", {"parent": "minecraft:block/cross", "render_type": "minecraft:cutout", "textures": {"cross": block_tex(name)}})
    w(f"{BS}/{name}.json", {"variants": {"": {"model": f"{MOD}:block/{name}"}}})
    w(f"{IM}/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": block_tex(name)}})
# retoño: el estado "stage" no cambia el modelo
w(f"{BS}/retono_arcano.json", {"variants": {"stage=0": {"model": f"{MOD}:block/retono_arcano"}, "stage=1": {"model": f"{MOD}:block/retono_arcano"}}})

# cristal de maná: tres cristales inclinados, translúcido
def el(frm, to, rot=None):
    e = {"from": frm, "to": to, "faces": {f: {"uv": [0, 0, 16, 16], "texture": "#0"} for f in ("north", "south", "east", "west", "up", "down")}}
    if rot:
        e["rotation"] = rot
    return e
w(f"{BM}/cristal_de_mana.json", {
    "render_type": "minecraft:translucent",
    "textures": {"0": block_tex("cristal_de_mana"), "particle": block_tex("cristal_de_mana")},
    "elements": [
        el([6, 0, 6], [10, 9, 10]), el([6.8, 9, 6.8], [9.2, 13, 9.2]), el([7.4, 13, 7.4], [8.6, 15, 8.6]),
        el([2.5, 0, 8], [5.5, 6, 11], {"origin": [4, 0, 9.5], "axis": "z", "angle": 22.5}),
        el([3.4, 6, 8.9], [4.6, 8.4, 10.1], {"origin": [4, 0, 9.5], "axis": "z", "angle": 22.5}),
        el([10.5, 0, 4], [13.5, 7, 7], {"origin": [12, 0, 5.5], "axis": "z", "angle": -22.5}),
        el([11.4, 7, 4.9], [12.6, 9.6, 6.1], {"origin": [12, 0, 5.5], "axis": "z", "angle": -22.5}),
        el([8, 0, 11], [10.5, 5, 13.5], {"origin": [9.25, 0, 12.25], "axis": "x", "angle": 22.5}),
    ]})
w(f"{BS}/cristal_de_mana.json", {"variants": {"": {"model": f"{MOD}:block/cristal_de_mana"}}})
w(f"{IM}/cristal_de_mana.json", {"parent": f"{MOD}:block/cristal_de_mana"})

# ------------------------------------------------------------------ loot tables
LT = os.path.join(D, "loot_tables/blocks")
def self_drop(name):
    w(f"{LT}/{name}.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:{name}"}], "conditions": [{"condition": "minecraft:survives_explosion"}]}]})
for n in ("tronco_arcano", "tronco_arcano_desbastado", "tablones_arcanos", "escalera_arcana", "retono_arcano", "flor_de_mana", "hongo_luminico"):
    self_drop(n)
w(f"{LT}/losa_arcana.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:losa_arcana", "functions": [
    {"function": "minecraft:set_count", "count": 2, "add": False, "conditions": [{"condition": "minecraft:block_state_property", "block": f"{MOD}:losa_arcana", "properties": {"type": "double"}}]},
    {"function": "minecraft:explosion_decay"}]}]}]})
shears_or_silk = {"condition": "minecraft:any_of", "terms": [
    {"condition": "minecraft:match_tool", "predicate": {"items": ["minecraft:shears"]}},
    {"condition": "minecraft:match_tool", "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}]}
w(f"{LT}/hojas_arcanas.json", {"type": "minecraft:block", "pools": [
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:hojas_arcanas"}], "conditions": [shears_or_silk]},
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": f"{MOD}:retono_arcano"}], "conditions": [
        {"condition": "minecraft:inverted", "term": shears_or_silk},
        {"condition": "minecraft:survives_explosion"},
        {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.05, 0.0625, 0.083333336, 0.1]}]},
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:stick", "functions": [
        {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 1, "max": 2}}, {"function": "minecraft:explosion_decay"}]}], "conditions": [
        {"condition": "minecraft:inverted", "term": shears_or_silk},
        {"condition": "minecraft:table_bonus", "enchantment": "minecraft:fortune", "chances": [0.02, 0.022222223, 0.025, 0.033333335, 0.1]}]},
    {"rolls": 1, "entries": [{"type": "minecraft:item", "name": "minecraft:amethyst_shard"}], "conditions": [
        {"condition": "minecraft:inverted", "term": shears_or_silk},
        {"condition": "minecraft:random_chance", "chance": 0.01}]}]})
w(f"{LT}/cristal_de_mana.json", {"type": "minecraft:block", "pools": [{"rolls": 1, "entries": [{"type": "minecraft:alternatives", "children": [
    {"type": "minecraft:item", "name": f"{MOD}:cristal_de_mana", "conditions": [{"condition": "minecraft:match_tool", "predicate": {"enchantments": [{"enchantment": "minecraft:silk_touch", "levels": {"min": 1}}]}}]},
    {"type": "minecraft:item", "name": "minecraft:amethyst_shard", "functions": [
        {"function": "minecraft:set_count", "count": {"type": "minecraft:uniform", "min": 2, "max": 4}},
        {"function": "minecraft:apply_bonus", "enchantment": "minecraft:fortune", "formula": "minecraft:uniform_bonus_count", "parameters": {"bonusMultiplier": 1}}]}]}]}]})

# ------------------------------------------------------------------ recetas
RC = os.path.join(D, "recipes")
w(f"{RC}/tablones_arcanos.json", {"type": "minecraft:crafting_shapeless", "group": "planks", "ingredients": [{"tag": f"{MOD}:troncos_arcanos"}], "result": {"item": f"{MOD}:tablones_arcanos", "count": 4}})
w(f"{RC}/escalera_arcana.json", {"type": "minecraft:crafting_shaped", "pattern": ["#  ", "## ", "###"], "key": {"#": {"item": f"{MOD}:tablones_arcanos"}}, "result": {"item": f"{MOD}:escalera_arcana", "count": 4}})
w(f"{RC}/losa_arcana.json", {"type": "minecraft:crafting_shaped", "pattern": ["###"], "key": {"#": {"item": f"{MOD}:tablones_arcanos"}}, "result": {"item": f"{MOD}:losa_arcana", "count": 6}})

# ------------------------------------------------------------------ tags
def tag(kind, ns, name, values, base=None):
    w(f"{ROOT}/data/{ns}/tags/{kind}/{name}.json", {"replace": False, "values": values})
logs = [f"{MOD}:tronco_arcano", f"{MOD}:tronco_arcano_desbastado"]
for kind in ("blocks", "items"):
    tag(kind, MOD, "troncos_arcanos", logs)
    tag(kind, "minecraft", "logs", [f"#{MOD}:troncos_arcanos"])
    tag(kind, "minecraft", "logs_that_burn", [f"#{MOD}:troncos_arcanos"])
    tag(kind, "minecraft", "planks", [f"{MOD}:tablones_arcanos"])
    tag(kind, "minecraft", "wooden_stairs", [f"{MOD}:escalera_arcana"])
    tag(kind, "minecraft", "wooden_slabs", [f"{MOD}:losa_arcana"])
    tag(kind, "minecraft", "leaves", [f"{MOD}:hojas_arcanas"])
    tag(kind, "minecraft", "saplings", [f"{MOD}:retono_arcano"])
    tag(kind, "minecraft", "small_flowers", [f"{MOD}:flor_de_mana"])
tag("blocks", "minecraft", "mineable/axe", logs + [f"{MOD}:tablones_arcanos", f"{MOD}:escalera_arcana", f"{MOD}:losa_arcana"])
tag("blocks", "minecraft", "mineable/hoe", [f"{MOD}:hojas_arcanas"])
tag("blocks", "minecraft", "mineable/pickaxe", [f"{MOD}:cristal_de_mana"])
tag("blocks", "minecraft", "sword_efficient", [f"{MOD}:hojas_arcanas", f"{MOD}:retono_arcano", f"{MOD}:flor_de_mana", f"{MOD}:hongo_luminico"])
tag("blocks", "minecraft", "replaceable_by_trees", [f"{MOD}:hojas_arcanas"])

# ------------------------------------------------------------------ worldgen
WG = os.path.join(D, "worldgen")
def state(name, props=None):
    s = {"Name": f"{MOD}:{name}"}
    if props:
        s["Properties"] = props
    return s
leaf = state("hojas_arcanas", {"distance": "7", "persistent": "false", "waterlogged": "false"})
trunk = state("tronco_arcano", {"axis": "y"})
def tree(trunk_placer, foliage_placer, size):
    return {"type": "minecraft:tree", "config": {
        "decorators": [], "dirt_provider": {"type": "minecraft:simple_state_provider", "state": {"Name": "minecraft:dirt"}},
        "foliage_placer": foliage_placer, "foliage_provider": {"type": "minecraft:simple_state_provider", "state": leaf},
        "force_dirt": False, "ignore_vines": True, "minimum_size": size,
        "trunk_placer": trunk_placer, "trunk_provider": {"type": "minecraft:simple_state_provider", "state": trunk}}}
w(f"{WG}/configured_feature/arbol_arcano_alto.json", tree(
    {"type": "minecraft:fancy_trunk_placer", "base_height": 4, "height_rand_a": 11, "height_rand_b": 0},
    {"type": "minecraft:fancy_foliage_placer", "height": 4, "offset": 4, "radius": 3},
    {"type": "minecraft:two_layers_feature_size", "limit": 0, "lower_size": 0, "min_clipped_height": 4, "upper_size": 0}))
w(f"{WG}/configured_feature/arbol_arcano_curvo.json", tree(
    {"type": "minecraft:bending_trunk_placer", "base_height": 4, "bend_length": {"type": "minecraft:uniform", "value": {"max_inclusive": 3, "min_inclusive": 1}}, "height_rand_a": 3, "height_rand_b": 0, "min_height_for_leaves": 3},
    {"type": "minecraft:random_spread_foliage_placer", "foliage_height": 2, "leaf_placement_attempts": 60, "offset": 0, "radius": 3},
    {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 1}))
w(f"{WG}/configured_feature/arbol_arcano.json", tree(
    {"type": "minecraft:forking_trunk_placer", "base_height": 5, "height_rand_a": 2, "height_rand_b": 2},
    {"type": "minecraft:acacia_foliage_placer", "offset": 0, "radius": 3},
    {"type": "minecraft:two_layers_feature_size", "limit": 1, "lower_size": 0, "upper_size": 2}))
w(f"{WG}/configured_feature/arboles_arcanos.json", {"type": "minecraft:random_selector", "config": {
    "default": f"{MOD}:arbol_arcano",
    "features": [{"chance": 0.30, "feature": f"{MOD}:arbol_arcano_alto"}, {"chance": 0.40, "feature": f"{MOD}:arbol_arcano_curvo"}]}})
def patch(name, block, tries, spread=6):
    w(f"{WG}/configured_feature/{name}.json", {"type": "minecraft:random_patch", "config": {"tries": tries, "xz_spread": spread, "y_spread": 3, "feature": {
        "feature": {"type": "minecraft:simple_block", "config": {"to_place": {"type": "minecraft:simple_state_provider", "state": {"Name": f"{MOD}:{block}"}}}},
        "placement": [{"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:all_of", "predicates": [
            {"type": "minecraft:matching_blocks", "blocks": "minecraft:air"},
            {"type": "minecraft:would_survive", "state": {"Name": f"{MOD}:{block}"}}]}}]}}})
patch("parche_flor_mana", "flor_de_mana", 48)
patch("parche_hongo_luminico", "hongo_luminico", 40, 5)
patch("parche_cristal_mana", "cristal_de_mana", 14, 4)
for n in ("arbol_arcano", "arbol_arcano_alto", "arbol_arcano_curvo"):
    w(f"{WG}/placed_feature/{n}.json", {"feature": f"{MOD}:{n}", "placement": [
        {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": {"Name": f"{MOD}:retono_arcano", "Properties": {"stage": "0"}}}}]})
w(f"{WG}/placed_feature/arboles_arcanos.json", {"feature": f"{MOD}:arboles_arcanos", "placement": [
    {"type": "minecraft:count", "count": {"type": "minecraft:weighted_list", "distribution": [{"data": 9, "weight": 9}, {"data": 11, "weight": 1}]}},
    {"type": "minecraft:in_square"}, {"type": "minecraft:surface_water_depth_filter", "max_water_depth": 0},
    {"type": "minecraft:heightmap", "heightmap": "OCEAN_FLOOR"},
    {"type": "minecraft:block_predicate_filter", "predicate": {"type": "minecraft:would_survive", "state": {"Name": f"{MOD}:retono_arcano", "Properties": {"stage": "0"}}}},
    {"type": f"{MOD}:fuera_de_aldea"},
    {"type": "minecraft:biome"}]})
def placed(name, chance, extra_count=None):
    pl = [{"type": "minecraft:rarity_filter", "chance": chance}, {"type": "minecraft:in_square"}, {"type": "minecraft:heightmap", "heightmap": "MOTION_BLOCKING"}, {"type": f"{MOD}:fuera_de_aldea"}, {"type": "minecraft:biome"}]
    w(f"{WG}/placed_feature/{name}.json", {"feature": f"{MOD}:{name}", "placement": pl})
placed("parche_flor_mana", 2)
placed("parche_hongo_luminico", 3)
placed("parche_cristal_mana", 8)

# bioma: parte del bosque de vainilla con árboles y flora propios, colores y partículas de ensueño
forest = json.load(open(f"{VAN}/biome/forest.json")) if os.path.exists(f"{VAN}/biome/forest.json") else json.load(open("/tmp/vanilla/data/minecraft/worldgen/biome/forest.json"))
forest["temperature"] = 0.65
forest["downfall"] = 0.8
fx = forest["effects"]
fx.update({"sky_color": 0x8f9cff, "fog_color": 0xbea6f2, "water_color": 0x6f56d8, "water_fog_color": 0x2a1a6e,
           "grass_color": 0x66d6b0, "foliage_color": 0x9a6cf0,
           "particle": {"probability": 0.006, "options": {"type": "minecraft:spore_blossom_air"}},
           "ambient_sound": "minecraft:ambient.crimson_forest.loop"})
fx.pop("ambient_sound", None)
fx["mood_sound"] = {"block_search_extent": 8, "offset": 2.0, "sound": "minecraft:ambient.cave", "tick_delay": 6000}
feats = forest["features"]
veg = feats[9]
veg = [f for f in veg if f not in ("minecraft:trees_birch_and_oak", "minecraft:forest_flowers", "minecraft:flower_default", "minecraft:brown_mushroom_normal", "minecraft:red_mushroom_normal", "minecraft:patch_pumpkin")]
veg = [f"{MOD}:arboles_arcanos", f"{MOD}:parche_flor_mana", f"{MOD}:parche_hongo_luminico", f"{MOD}:parche_cristal_mana"] + veg
feats[9] = veg
sp = forest["spawners"]
sp["monster"] = [m for m in sp["monster"] if m["type"] != "minecraft:witch"]
sp["monster"].append({"type": f"{MOD}:mago", "weight": 22, "minCount": 1, "maxCount": 1})
sp["creature"].append({"type": "minecraft:rabbit", "weight": 6, "minCount": 2, "maxCount": 3})
w(f"{WG}/biome/bosque_arcano.json", forest)

# Aldea Arcana: estructura y su conjunto de colocación (rara y solo dentro del Bosque Arcano)
w(f"{WG}/structure/aldea_arcana.json", {"type": f"{MOD}:aldea_arcana", "biomes": [f"{MOD}:bosque_arcano"], "step": "surface_structures",
                                          "spawn_overrides": {}, "terrain_adaptation": "none"})
w(f"{WG}/structure_set/aldeas_arcanas.json", {"structures": [{"structure": f"{MOD}:aldea_arcana", "weight": 1}],
                                               "placement": {"type": "minecraft:random_spread", "spacing": 8, "separation": 3, "salt": 1894271}})

for name in ("is_overworld", "is_forest", "has_structure/mineshaft", "has_structure/ruined_portal_standard", "has_structure/stronghold"):
    w(f"{ROOT}/data/minecraft/tags/worldgen/biome/{name}.json", {"replace": False, "values": [f"{MOD}:bosque_arcano"]})
# modificador de bioma: los magos del bosque arcano usan la misma regla de aparición que el resto del mundo
print("ok")
