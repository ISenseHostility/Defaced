"""Draws Skin Deep's own textures. Run from the project root: python3 tools/make_textures.py"""
import random
from pathlib import Path
from PIL import Image

OUT = Path("src/main/resources/assets/skindeep/textures")
OUT_26 = Path("src/main/resources-26/assets/skindeep/textures")


def blank():
    # A pale, skinned surface with the faint dents of the face that used to be there.
    rng = random.Random(7)
    img = Image.new("RGBA", (16, 16))
    base = [(222, 205, 190), (214, 196, 181), (229, 213, 199)]
    for y in range(16):
        for x in range(16):
            img.putpixel((x, y), base[rng.choice([0, 0, 0, 1, 2])] + (255,))
    edge, dent, light = (188, 166, 151, 255), (196, 174, 160, 255), (238, 225, 213, 255)
    for i in range(16):
        for p in ((i, 0), (i, 15), (0, i), (15, i)):
            img.putpixel(p, edge)
    for x, y in [(4, 5), (5, 5), (4, 6), (5, 6), (10, 5), (11, 5), (10, 6), (11, 6)]:
        img.putpixel((x, y), dent)
    for x in (4, 5, 10, 11):
        img.putpixel((x, 7), light)
    for x in range(5, 11):
        img.putpixel((x, 11), dent)
        img.putpixel((x, 12), light)
    return img


def the_blank():
    """An unfinished person: a player-shaped body in the same bare skin as blank blocks. Uses the usual 64x64 layout."""
    rng = random.Random(11)
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    skin, seam, dent = [(222, 205, 190), (217, 199, 184), (227, 211, 197)], (196, 174, 160), (178, 154, 140)

    def box(u, v, w, h, d, shade=lambda y: 0):
        # Top and bottom, then right, front, left and back.
        for x0, y0, bw, bh, side in [(u + d, v, 2 * w, d, False), (u, v + d, 2 * (w + d), h, True)]:
            for x in range(x0, x0 + bw):
                for y in range(y0, y0 + bh):
                    dark = shade(y - y0) if side else 0
                    img.putpixel((x, y), tuple(max(0, c - dark) for c in rng.choice(skin)) + (255,))

    def seams(u, v, w, h, d):
        for x in (u + d, u + d + w - 1, u + 2 * d + w, u + 2 * d + 2 * w - 1):
            for y in range(v + d, v + d + h):
                img.putpixel((x, y), seam + (255,))

    box(0, 0, 8, 8, 8)
    box(16, 16, 8, 12, 4, lambda y: y)
    box(40, 16, 4, 12, 4, lambda y: y * 2 if y > 7 else 0)
    box(0, 16, 4, 12, 4, lambda y: 10 + y * 2)
    seams(16, 16, 8, 12, 4)
    # Dents where the eyes and mouth should be.
    for x, y in [(9, 12), (10, 12), (13, 12), (14, 12), (10, 14), (11, 14), (12, 14), (13, 14)]:
        img.putpixel((x, y), dent + (255,))
    return img


PEELER = [
    "................",
    "...........aaa..",
    "..........abbba.",
    ".........abcccba",
    "........abc.cba.",
    ".......abc.cba..",
    "......abc.cba...",
    ".....abc.cba....",
    ".....abccba.....",
    "....hhabba......",
    "...hiihaa.......",
    "..hiijh.........",
    ".hiijh..........",
    "hiijh...........",
    "hijh............",
    ".hh.............",
]
COLORS = {
    "a": (68, 74, 82), "b": (216, 222, 228), "c": (142, 152, 164),
    "h": (62, 33, 24), "i": (190, 92, 60), "j": (146, 62, 42),
}


# Older versions colour in the game's own spawn egg instead. It has no eyes, of course, only the dents.
SPAWN_EGG = [
    "................",
    "......pppp......",
    ".....plllsp.....",
    "....pllsssp.....",
    "....plsssssp....",
    "...plsssssssp...",
    "...plsddsddsp...",
    "..plssddsddssp..",
    "..plsllssllssp..",
    "..pssssssssssp..",
    "..pssssssssssp..",
    "..psssddddsstp..",
    "...psssllsstp...",
    "...pssssssttp...",
    "....ppttttpp....",
    "......pppp......",
]
COLORS |= {"p": (120, 98, 88), "l": (238, 225, 213), "s": (222, 205, 190), "d": (174, 143, 128), "t": (196, 174, 160)}


def drawing(rows):
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y, row in enumerate(rows):
        assert len(row) == 16, (y, len(row))
        for x, ch in enumerate(row):
            if ch != ".":
                img.putpixel((x, y), COLORS[ch] + (255,))
    return img


for path, img in {
    OUT / "block/blank_block.png": blank(),
    OUT / "item/peeler.png": drawing(PEELER),
    OUT / "entity/the_blank.png": the_blank(),
    OUT_26 / "item/the_blank_spawn_egg.png": drawing(SPAWN_EGG),
}.items():
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path)
