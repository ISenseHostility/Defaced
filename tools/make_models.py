"""Writes the item models for every face. Run from the project root: python3 tools/make_models.py

The order of both lists must match FaceType and MobFace. Block faces are numbered from 1 and mob faces from 51,
in hundredths, which is how SkinDeepClient tells the Peeler which face to show.

Some versions of the game want other files as well or instead. Those go in resources-<version>, see gradle/common.gradle.

Mob faces are cut out of the player's own copy of the game (see atlases/blocks.json), so none of Mojang's art is
included in the mod, and resource packs change the faces too.
"""
import json
from pathlib import Path

RESOURCES = Path("src/main/resources")
FOR_1_20 = Path("src/main/resources-1.20.1")  # no bogged yet
FOR_26 = Path("src/main/resources-26")  # an extra file for each item says which model to use when
MODELS = "assets/skindeep/models/item"

BLOCKS = [
    ("furnace", "furnace_front"), ("glass", "glass"), ("slime", "slime_block"), ("ice", "ice"), ("magma", "magma"),
    ("crafting_table", "crafting_table_front"), ("barrel", "barrel_top"), ("jack_o_lantern", "jack_o_lantern"),
    ("redstone", "redstone_block"), ("tnt", "tnt_side"), ("honey", "honey_block_top"),
]
# name, texture, where the front of the head starts
MOBS = [
    ("creeper", "creeper/creeper", 8, 8), ("zombie", "zombie/zombie", 8, 8), ("husk", "zombie/husk", 8, 8),
    ("drowned", "zombie/drowned", 8, 8), ("skeleton", "skeleton/skeleton", 8, 8), ("stray", "skeleton/stray", 8, 8),
    ("bogged", "skeleton/bogged", 8, 8), ("spider", "spider/spider", 40, 12), ("cave_spider", "spider/cave_spider", 40, 12),
    ("enderman", "enderman/enderman", 8, 8),
]
TALL = {"zombie", "husk", "drowned"}  # 64x64 textures; the rest are 64x32

FIRST_PERSON = {
    "firstperson_righthand": {"rotation": [0, -90, 25], "translation": [1.13, 2.4, 1.13], "scale": [0.48, 0.48, 0.48]},
    "firstperson_lefthand": {"rotation": [0, 90, -25], "translation": [1.13, 2.4, 1.13], "scale": [0.48, 0.48, 0.48]},
}
PEELER_DISPLAY = {
    "thirdperson_righthand": {"rotation": [0, -90, 55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "thirdperson_lefthand": {"rotation": [0, 90, -55], "translation": [0, 4, 0.5], "scale": [0.85, 0.85, 0.85]},
    "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "fixed": {"rotation": [0, 180, 0]},
    **FIRST_PERSON,
}
MASK_DISPLAY = {
    "ground": {"translation": [0, 2, 0], "scale": [0.5, 0.5, 0.5]},
    "thirdperson_righthand": {"translation": [0, 3, 1], "scale": [0.55, 0.55, 0.55]},
    "firstperson_righthand": {"rotation": [0, -75, 15], "translation": [-1.2, 3.2, 0], "scale": [0.4, 0.4, 0.4]},
    "firstperson_lefthand": {"rotation": [0, 75, -15], "translation": [-1.2, 3.2, 0], "scale": [0.4, 0.4, 0.4]},
    "fixed": {"rotation": [0, 180, 0]},
    # Shrunk to 8 pixels wide and held just in front of the wearer's hat layer.
    "head": {"translation": [0, 0, -7.7], "scale": [0.82, 0.82, 0.82]},
}


def write(path, data, resources=RESOURCES):
    path = resources / path
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(data, indent=2) + "\n")


def slab(low, high, texture, uv=(0, 0, 16, 16)):
    """A thin upright panel showing the texture on both sides, with its edge pixels wrapped round the rim."""
    u0, v0, u1, v1 = uv
    sides = {
        "south": [u0, v0, u1, v1], "north": [u0, v0, u1, v1],
        "up": [u0, v0, u1, v0 + 0.5], "down": [u0, v1 - 0.5, u1, v1],
        "west": [u0, v0, u0 + 0.5, v1], "east": [u1 - 0.5, v0, u1, v1],
    }
    return {"from": low, "to": high, "faces": {side: {"uv": box, "texture": texture} for side, box in sides.items()}}


def flat(low, high, texture):
    return {"from": low, "to": high, "faces": {
        "south": {"uv": [0, 0, 16, 16], "texture": texture}, "north": {"uv": [16, 0, 0, 16], "texture": texture}}}


def mob_panels(name, low, high):
    """Cut-outs are 16 pixels square so that they don't lower the whole game's mipmaps; the face is their top left."""
    face = (0, 0, 8, 8)
    if name != "enderman":
        return [slab(low, high, "#face", face)]
    # An enderman's jaw and eyes are separate from its face, so stack them.
    grow = lambda by: ([low[0], low[1], low[2] - by], [high[0], high[1], high[2] + by])
    return [slab(low, high, "#jaw", (0, 8, 8, 16)), slab(*grow(0.05), "#face", face), slab(*grow(0.1), "#eyes", face)]


def mob_textures(name):
    textures = {"face": f"skindeep:face/{name}", "particle": f"skindeep:face/{name}"}
    if name == "enderman":
        textures |= {"jaw": "skindeep:face/enderman_jaw", "eyes": "skindeep:face/enderman_eyes"}
    return textures


def item(name, model):
    write(f"assets/skindeep/items/{name}.json", {"model": model}, FOR_26)


def model(name):
    return {"type": "minecraft:model", "model": f"skindeep:item/{name}"}


overrides = []


def peeler(name, number, textures, panels):
    # A model can't mix pictures from the items atlas with pictures from the blocks atlas, so "face/peeler" is a copy of
    # "item/peeler" that is always in the latter.
    write(f"{MODELS}/peeler_{name}.json", {
        "gui_light": "front", "textures": {"peeler": "skindeep:face/peeler", **textures},
        "elements": [flat([0, 0, 7.5], [16, 16, 8.5], "#peeler"), *panels], "display": PEELER_DISPLAY})
    overrides.append({"predicate": {"skindeep:held_face": number / 100}, "model": f"skindeep:item/peeler_{name}"})


BLADE = ([8, 8, 7], [16, 16, 9])
for i, (name, texture) in enumerate(BLOCKS):
    write(f"{MODELS}/{name}_face.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"minecraft:block/{texture}"}})
    peeler(name, 1 + i, {"face": f"minecraft:block/{texture}", "particle": "skindeep:face/peeler"}, [flat(*BLADE, "#face")])
for i, (name, *_) in enumerate(MOBS):
    write(f"{MODELS}/{name}_face.json", {
        "gui_light": "front", "textures": mob_textures(name),
        "elements": mob_panels(name, [0, 0, 7.5], [16, 16, 8.5]), "display": MASK_DISPLAY})
    peeler(name, 51 + i, mob_textures(name), mob_panels(name, *BLADE))

for name, *_ in BLOCKS + MOBS:
    item(f"{name}_face", model(f"{name}_face"))

# Drawn by PlayerFaceRenderer, because the picture depends on whose face it is.
write(f"{MODELS}/player_face.json", {"parent": "minecraft:builtin/entity", "gui_light": "front", "display": MASK_DISPLAY})
write(f"{MODELS}/player_face.json", {"textures": {"particle": "minecraft:block/soul_sand"}, "gui_light": "front", "display": MASK_DISPLAY}, FOR_26)
item("player_face", {"type": "minecraft:special", "base": "skindeep:item/player_face", "model": {"type": "skindeep:player_face"}})

write(f"{MODELS}/the_blank_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
write(f"{MODELS}/the_blank_spawn_egg.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "skindeep:item/the_blank_spawn_egg"}}, FOR_26)
item("the_blank_spawn_egg", model("the_blank_spawn_egg"))

PEELER = {"parent": "minecraft:item/handheld", "textures": {"layer0": "skindeep:item/peeler"}, "display": FIRST_PERSON}
write(f"{MODELS}/peeler.json", {**PEELER, "overrides": overrides})
write(f"{MODELS}/peeler.json", {**PEELER, "overrides": [it for it in overrides if "bogged" not in it["model"]]}, FOR_1_20)
write(f"{MODELS}/peeler.json", PEELER, FOR_26)


def by_component(component, faces, otherwise):
    return {"type": "minecraft:select", "property": "minecraft:component", "component": f"skindeep:{component}",
            "cases": [{"when": name, "model": model(f"peeler_{name}")} for name, *_ in faces], "fallback": otherwise}


item("peeler", by_component("held_face", BLOCKS, by_component("held_mob_face", MOBS, model("peeler"))))


def cut(texture, height, **regions):
    return {"type": "minecraft:unstitch", "resource": f"minecraft:entity/{texture}", "divisor_x": 64, "divisor_y": height,
            "regions": [{"sprite": f"skindeep:face/{sprite}", "x": x, "y": y, "width": 16, "height": 16} for sprite, (x, y) in regions.items()]}


cuts = {name: cut(texture, 64 if name in TALL else 32, **{name: (x, y)}) for name, texture, x, y in MOBS}
cuts["enderman"] = cut("enderman/enderman", 32, enderman=(8, 8), enderman_jaw=(8, 16))
cuts["enderman's eyes"] = cut("enderman/enderman_eyes", 32, enderman_eyes=(8, 8))
copy = {"type": "minecraft:single", "resource": "skindeep:item/peeler", "sprite": "skindeep:face/peeler"}
write("assets/minecraft/atlases/blocks.json", {"sources": [copy, *cuts.values()]})
write("assets/minecraft/atlases/blocks.json", {"sources": [copy, *(it for name, it in cuts.items() if name != "bogged")]}, FOR_1_20)


def recipe(ingredient, result):
    return {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["  I", " I ", "S  "],
            "key": {"I": ingredient("minecraft:iron_ingot"), "S": ingredient("minecraft:stick")}, "result": result}


write("data/skindeep/recipe/peeler.json", recipe(lambda it: {"item": it}, {"id": "skindeep:peeler", "count": 1}))
write("data/skindeep/recipes/peeler.json", recipe(lambda it: {"item": it}, {"item": "skindeep:peeler"}), FOR_1_20)
write("data/skindeep/recipe/peeler.json", recipe(lambda it: it, {"id": "skindeep:peeler"}), FOR_26)
