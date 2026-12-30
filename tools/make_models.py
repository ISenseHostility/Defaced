"""Writes the item models for every face. Run from the project root: python3 tools/make_models.py

The order of both lists must match FaceType and MobFace. Block faces are numbered from 1 and mob faces from 51,
in hundredths, which is how DefacedClient tells the Peeler which face to show. MobFace skips the mobs that a version of the
game doesn't have, so the numbers of the ones after those are different there.

Some versions of the game want other files as well or instead. Those go in resources-<version>, see gradle/common.gradle.

Mob faces are cut out of the player's own copy of the game (see atlases/blocks.json), so none of Mojang's art is
included in the mod, and resource packs change the faces too.
"""
import json
from pathlib import Path

RESOURCES = Path("src/main/resources")
FOR_1_20 = Path("src/main/resources-1.20.1")  # no bogged yet
FOR_26 = Path("src/main/resources-26")  # an extra file for each item says which model to use when
FOR_26_4 = Path("src/main/resources-26.4")  # comes on top of the one before
MODELS = "assets/defaced/models/item"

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
    ("enderman", "enderman/enderman", 8, 8), ("parched", "skeleton/parched", 8, 8), ("frostbite", "zombie/frostbite", 8, 8),
]
# Mobs that weren't there yet in older versions of the game. Everything else is for all of them.
SINCE = {"bogged": "1.21", "parched": "26", "frostbite": "26.4"}
TALL = {"zombie", "husk", "drowned", "parched", "frostbite"}  # 64x64 textures; the rest are 64x32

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


def mobs(version):
    """The ones that there are in this version of the game, in the order of MobFace."""
    number = lambda text: [int(part) for part in text.split(".")]
    return [it for it in MOBS if number(SINCE.get(it[0], "0")) <= number(version)]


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
    textures = {"face": f"defaced:face/{name}", "particle": f"defaced:face/{name}"}
    if name == "enderman":
        textures |= {"jaw": "defaced:face/enderman_jaw", "eyes": "defaced:face/enderman_eyes"}
    return textures


def item(name, model, resources=FOR_26):
    write(f"assets/defaced/items/{name}.json", {"model": model}, resources)


def model(name):
    return {"type": "minecraft:model", "model": f"defaced:item/{name}"}


def peeler(name, textures, panels):
    # A model can't mix pictures from the items atlas with pictures from the blocks atlas, so "face/peeler" is a copy of
    # "item/peeler" that is always in the latter.
    write(f"{MODELS}/peeler_{name}.json", {
        "gui_light": "front", "textures": {"peeler": "defaced:face/peeler", **textures},
        "elements": [flat([0, 0, 7.5], [16, 16, 8.5], "#peeler"), *panels], "display": PEELER_DISPLAY})


BLADE = ([8, 8, 7], [16, 16, 9])
for name, texture in BLOCKS:
    write(f"{MODELS}/{name}_face.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"minecraft:block/{texture}"}})
    peeler(name, {"face": f"minecraft:block/{texture}", "particle": "defaced:face/peeler"}, [flat(*BLADE, "#face")])
for name, *_ in MOBS:
    write(f"{MODELS}/{name}_face.json", {
        "gui_light": "front", "textures": mob_textures(name),
        "elements": mob_panels(name, [0, 0, 7.5], [16, 16, 8.5]), "display": MASK_DISPLAY})
    peeler(name, mob_textures(name), mob_panels(name, *BLADE))

for name, *_ in BLOCKS + MOBS:
    item(f"{name}_face", model(f"{name}_face"))

# Drawn by PlayerFaceRenderer, because the picture depends on whose face it is.
write(f"{MODELS}/player_face.json", {"parent": "minecraft:builtin/entity", "gui_light": "front", "display": MASK_DISPLAY})
write(f"{MODELS}/player_face.json", {"textures": {"particle": "minecraft:block/soul_sand"}, "gui_light": "front", "display": MASK_DISPLAY}, FOR_26)
item("player_face", {"type": "minecraft:special", "base": "defaced:item/player_face", "model": {"type": "defaced:player_face"}})

write(f"{MODELS}/the_blank_spawn_egg.json", {"parent": "minecraft:item/template_spawn_egg"})
write(f"{MODELS}/the_blank_spawn_egg.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "defaced:item/the_blank_spawn_egg"}}, FOR_26)
item("the_blank_spawn_egg", model("the_blank_spawn_egg"))



def overrides(version):
    numbered = [(1 + i, name) for i, (name, _) in enumerate(BLOCKS)] + [(51 + i, name) for i, (name, *_) in enumerate(mobs(version))]
    return [{"predicate": {"defaced:held_face": number / 100}, "model": f"defaced:item/peeler_{name}"} for number, name in numbered]


PEELER = {"parent": "minecraft:item/handheld", "textures": {"layer0": "defaced:item/peeler"}, "display": FIRST_PERSON}
write(f"{MODELS}/peeler.json", {**PEELER, "overrides": overrides("1.21.1")})
write(f"{MODELS}/peeler.json", {**PEELER, "overrides": overrides("1.20.1")}, FOR_1_20)
write(f"{MODELS}/peeler.json", PEELER, FOR_26)


def by_component(component, faces, otherwise):
    return {"type": "minecraft:select", "property": "minecraft:component", "component": f"defaced:{component}",
            "cases": [{"when": name, "model": model(f"peeler_{name}")} for name, *_ in faces], "fallback": otherwise}


for version, resources in (("26.1.2", FOR_26), ("26.4.1", FOR_26_4)):
    item("peeler", by_component("held_face", BLOCKS, by_component("held_mob_face", mobs(version), model("peeler"))), resources)


def cut(texture, height, **regions):
    return {"type": "minecraft:unstitch", "resource": f"minecraft:entity/{texture}", "divisor_x": 64, "divisor_y": height,
            "regions": [{"sprite": f"defaced:face/{sprite}", "x": x, "y": y, "width": 16, "height": 16} for sprite, (x, y) in regions.items()]}


for version, resources in (("1.20.1", FOR_1_20), ("1.21.1", RESOURCES), ("26.1.2", FOR_26), ("26.4.1", FOR_26_4)):
    cuts = {name: cut(texture, 64 if name in TALL else 32, **{name: (x, y)}) for name, texture, x, y in mobs(version)}
    cuts["enderman"] = cut("enderman/enderman", 32, enderman=(8, 8), enderman_jaw=(8, 16))
    cuts["enderman's eyes"] = cut("enderman/enderman_eyes", 32, enderman_eyes=(8, 8))
    copy = {"type": "minecraft:single", "resource": "defaced:item/peeler", "sprite": "defaced:face/peeler"}
    write("assets/minecraft/atlases/blocks.json", {"sources": [copy, *cuts.values()]}, resources)


def recipe(ingredient, result):
    return {"type": "minecraft:crafting_shaped", "category": "equipment", "pattern": ["  I", " I ", "S  "],
            "key": {"I": ingredient("minecraft:iron_ingot"), "S": ingredient("minecraft:stick")}, "result": result}


write("data/defaced/recipe/peeler.json", recipe(lambda it: {"item": it}, {"id": "defaced:peeler", "count": 1}))
write("data/defaced/recipes/peeler.json", recipe(lambda it: {"item": it}, {"item": "defaced:peeler"}), FOR_1_20)
write("data/defaced/recipe/peeler.json", recipe(lambda it: it, {"id": "defaced:peeler"}), FOR_26)


def unlock(path, items, recipe, resources=RESOURCES):
    """Puts the recipe in the recipe book once a player has iron, as the game does for its own tools."""
    write(f"data/defaced/{path}/recipes/tools/peeler.json", {
        "parent": "minecraft:recipes/root",
        "criteria": {
            "has_iron_ingot": {"trigger": "minecraft:inventory_changed", "conditions": {"items": [{"items": items}]}},
            "has_the_recipe": {"trigger": "minecraft:recipe_unlocked", "conditions": {recipe: "defaced:peeler"}},
        },
        "requirements": [["has_the_recipe", "has_iron_ingot"]],
        "rewards": {"recipes": ["defaced:peeler"]},
    }, resources)


unlock("advancement", "minecraft:iron_ingot", "recipe")
unlock("advancements", ["minecraft:iron_ingot"], "recipe", FOR_1_20)
unlock("advancement", "minecraft:iron_ingot", "recipes", FOR_26_4)
