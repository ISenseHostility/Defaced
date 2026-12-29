"""Draws Skin Deep's animated pixel art for the README and CurseForge. Run from the project root: python3 tools/make_branding.py

Everything is drawn at one pixel per pixel and only made bigger at the very end, so nothing is ever blurred or off the grid.
"""
import random
from collections import Counter
from pathlib import Path

import numpy as np
from PIL import Image

OUT = Path("branding")
INK = (27, 20, 36)
BLANK = [(222, 205, 190), (214, 196, 181), (229, 213, 199)]
BLANK_EDGE, DENT, BLANK_LIGHT = (188, 166, 151), (176, 152, 139), (240, 229, 218)
# The underside of a peeled face.
RAW = [(250, 200, 176), (236, 164, 142), (208, 126, 112), (164, 88, 88)]


# ---- pictures: arrays of height x width x red, green, blue, alpha ----

def empty(w, h):
    return np.zeros((h, w, 4), np.uint8)


def dot(img, x, y, color):
    if 0 <= y < img.shape[0] and 0 <= x < img.shape[1]:
        img[y, x] = (*color[:3], 255)


def fill(img, x, y, w, h, color):
    img[max(0, y):max(0, y + h), max(0, x):max(0, x + w)] = (*color[:3], 255)


def paste(onto, img, x, y):
    x, y = int(x), int(y)
    h, w = img.shape[:2]
    x0, y0, x1, y1 = max(0, x), max(0, y), min(onto.shape[1], x + w), min(onto.shape[0], y + h)
    if x0 < x1 and y0 < y1:
        part = img[y0 - y:y1 - y, x0 - x:x1 - x]
        seen = part[..., 3] > 0
        onto[y0:y1, x0:x1][seen] = part[seen]


def shade(color, by):
    """Darker below 1, and above 1 towards white."""
    return tuple(int(c * by) if by <= 1 else int(c + (255 - c) * (by - 1)) for c in color[:3])


def shaded(img, by):
    out = img.copy()
    rgb = out[..., :3].astype(float)
    out[..., :3] = rgb * by if by <= 1 else rgb + (255 - rgb) * (by - 1)
    return out


def outlined(img, color=INK, corners=False):
    """Adds one pixel all around."""
    h, w = img.shape[:2]
    out = empty(w + 2, h + 2)
    solid = np.zeros((h + 2, w + 2), bool)
    solid[1:-1, 1:-1] = img[..., 3] > 0
    around = np.zeros_like(solid)
    for dx, dy in [(1, 0), (-1, 0), (0, 1), (0, -1)] + ([(1, 1), (1, -1), (-1, 1), (-1, -1)] if corners else []):
        around |= np.roll(solid, (dy, dx), (0, 1))
    out[around] = (*color, 255)
    paste(out, img, 1, 1)
    return out


def noise(w, h, colors, seed, weights=None):
    rng = random.Random(seed)
    img = empty(w, h)
    for y in range(h):
        for x in range(w):
            dot(img, x, y, rng.choices(colors, weights)[0])
    return img


def art(rows, colors):
    img = empty(max(map(len, rows)), len(rows))
    for y, row in enumerate(rows):
        for x, c in enumerate(row):
            if c in colors:
                dot(img, x, y, colors[c])
    return img


# ---- the faces, 16 by 16. t is the frame, for those that move ----

def frame_of(img, light, dark):
    for i in range(16):
        for x, y, c in ((i, 0, light), (0, i, light), (i, 15, dark), (15, i, dark)):
            dot(img, x, y, c)
    return img


def blank(t=0, eyes="shut", w=16, h=16, edge=True):
    img = noise(w, h, BLANK, 7, [3, 1, 1])
    if edge:
        frame_of(img, BLANK_EDGE, BLANK_EDGE)
    cx = w // 2
    for x in (cx - 4, cx + 2):
        if eyes == "shut":
            fill(img, x, 6, 2, 1, DENT)
            fill(img, x, 7, 2, 1, BLANK_LIGHT)
        else:
            look = {"left": -1, "right": 1}.get(eyes, 0)
            fill(img, x, 5, 2, 2, (255, 255, 255))
            fill(img, x + (look > 0), 5, 1, 2, INK)
    fill(img, cx - 3, 11, 6, 1, DENT)
    fill(img, cx - 3, 12, 6, 1, BLANK_LIGHT)
    return img


STONE = [(125, 125, 130), (112, 112, 118), (138, 138, 143)]
FLAMES = [
    ["..r..r....", ".ro.ror.r.", "rooroyorro", "oyyoyyoyyo", "yywyywyywy"],
    ["....r..r..", ".r.ror.or.", "rorooyoorr", "ooyyoyyyoo", "ywyywywyyy"],
    [".r...r....", ".or.ro.rr.", "rooroorooo", "oyyoyoyyoy", "yywyywywyy"],
    ["...r...r..", "r.ro..ror.", "orooroooyr", "oyoyyoyyoo", "ywywyyywyw"],
]
FIRE = {"r": (200, 60, 20), "o": (246, 132, 28), "y": (255, 208, 64), "w": (255, 246, 190)}


def furnace(t=0, lit=True):
    img = noise(16, 16, STONE, 3)
    frame_of(img, (158, 158, 163), (82, 82, 88))
    fill(img, 3, 2, 10, 4, (52, 50, 56))
    fill(img, 3, 2, 10, 1, (30, 28, 34))
    fill(img, 3, 6, 10, 1, (150, 150, 155))
    fill(img, 2, 8, 12, 7, (72, 72, 78))
    fill(img, 3, 9, 10, 6, (24, 20, 26))
    if lit:
        paste(img, art(FLAMES[t // 2 % 4], FIRE), 3, 10)
    else:
        for x in range(3, 13, 2):
            fill(img, x, 13, 1, 2, (60, 58, 64))
    return img


def glass(t=0):
    img = empty(16, 16)
    fill(img, 0, 0, 16, 16, (150, 206, 232))
    fill(img, 0, 11, 16, 5, (104, 168, 96))
    fill(img, 0, 11, 16, 1, (140, 200, 118))
    x = t // 3 % 26 - 5
    for i, (dx, dy) in enumerate([(0, 1), (1, 0), (2, 0), (3, 0), (4, 1), (-1, 1), (1, 1), (2, 1), (3, 1), (5, 1)]):
        if 0 <= x + dx < 16:
            dot(img, x + dx, 4 + dy, (255, 255, 255))
    for x, y in [(3, 5), (4, 4), (5, 3), (4, 6), (5, 5), (6, 4), (10, 12), (11, 11), (12, 10)]:
        dot(img, x, y, (232, 248, 255))
    return frame_of(img, (218, 240, 246), (142, 184, 196))


def slime(t=0):
    img = noise(16, 16, [(116, 196, 92), (124, 204, 100), (108, 186, 84)], 5)
    frame_of(img, (166, 230, 140), (78, 150, 62))
    sag = [0, 0, 1, 1][t // 3 % 4]
    fill(img, 4, 4 + sag, 8, 8 - sag, (86, 164, 70))
    fill(img, 5, 5 + sag, 6, 6 - sag, (98, 178, 78))
    fill(img, 5, 5 + sag, 2, 1, (166, 230, 140))
    return img


def ice(t=0):
    img = noise(16, 16, [(150, 188, 246), (142, 180, 240), (160, 198, 250)], 9)
    for x, y in [(2, 5), (3, 4), (4, 3), (5, 2), (8, 12), (9, 11), (10, 10), (11, 9), (12, 8), (4, 11), (5, 10), (11, 3), (12, 2)]:
        dot(img, x, y, (206, 226, 255))
    s = t % 32
    for i in range(16):
        if 0 <= s - i < 16:
            dot(img, s - i, i, (240, 248, 255))
    return frame_of(img, (190, 216, 255), (110, 150, 220))


CRACKS = ["................", ".##....###...##.", "..##..##.##.##..", "...####...###...", "....##.....#....", "...##......##...",
          ".###........##..", ".#..........##..", ".##.......####..", "..##.....##..##.", "...##...##....#.", "....#####.....#.",
          "....#...##...##.", "...##....#####..", "..##.....#......", "................"]


def magma(t=0, w=16, h=16):
    img = noise(w, h, [(92, 34, 26), (74, 26, 22), (108, 42, 28)], 4)
    glow = [0, 1, 2, 3, 2, 1][t // 2 % 6]
    hot = [(206, 84, 20), (226, 104, 22), (244, 132, 30), (255, 166, 48)][glow]
    for y in range(h):
        for x in range(w):
            if CRACKS[y % 16][x % 16] == "#":
                dot(img, x, y, hot if (x * 7 + y * 3) % 5 else (255, 206, 92))
    return img


def crafting(t=0):
    img = noise(16, 16, [(178, 136, 84), (168, 126, 76), (188, 146, 92)], 6)
    for y in (4, 9, 14):
        fill(img, 0, y, 16, 1, (134, 98, 58))
    frame_of(img, (110, 76, 44), (90, 60, 36))
    lift = [0, 0, 0, 1, 2, 1][t // 2 % 6]
    hammer = art([".mmm.", ".mmm.", "..h..", "..h..", "..h..", "..h.."], {"m": (196, 200, 210), "h": (96, 62, 36)})
    saw = art(["hh...", "hmmmm", ".mmmm", ".m.m."], {"m": (206, 210, 220), "h": (110, 40, 32)})
    paste(img, hammer, 2, 4 - lift)
    paste(img, saw, 9, 5)
    return img


def barrel(t=0):
    img = noise(16, 16, [(150, 112, 68), (140, 104, 62), (160, 120, 74)], 8)
    for x in (4, 8, 12):
        fill(img, x, 1, 1, 14, (110, 80, 46))
    frame_of(img, (100, 72, 44), (78, 54, 34))
    fill(img, 1, 1, 14, 1, (88, 90, 98))
    fill(img, 1, 14, 14, 1, (62, 64, 72))
    fill(img, 6, 6, 4, 4, (52, 36, 24) if t // 12 % 2 else (92, 64, 38))
    frame = (188, 146, 92)
    fill(img, 5, 5, 6, 1, frame), fill(img, 5, 10, 6, 1, frame), fill(img, 5, 5, 1, 6, frame), fill(img, 10, 5, 1, 6, frame)
    return img


def jack(t=0):
    img = noise(16, 16, [(220, 128, 28), (208, 116, 22), (232, 140, 36)], 2)
    for x in (0, 4, 11, 15):
        fill(img, x, 0, 1, 16, (182, 94, 16))
    glow = [(255, 206, 72), (255, 226, 110), (255, 190, 56), (255, 236, 140)][t // 2 % 4]
    rows = ["..#......#..", ".###....###.", ".###....###.", "............", ".#........#.", ".##########.", "..########..", "...##..##..."]
    for color, spread in (((122, 56, 10), [(1, 0), (-1, 0), (0, 1), (0, -1)]), (glow, [(0, 0)])):
        for y, row in enumerate(rows):
            for x, c in enumerate(row):
                if c == "#":
                    for dx, dy in spread:
                        dot(img, x + 2 + dx, y + 4 + dy, color)
    return img


def redstone(t=0, w=16, h=16):
    img = noise(w, h, [(176, 24, 14), (160, 18, 10), (194, 34, 20)], 12)
    lift = [1.0, 1.1, 1.25, 1.1][t // 3 % 4]
    for y in range(h):
        for x in range(w):
            if x % 8 in (0, 7) or y % 8 in (0, 7):
                dot(img, x, y, (112, 12, 8))
            elif x % 8 in (3, 4) and y % 8 in (3, 4):
                dot(img, x, y, shade((255, 84, 58), lift))
    return img


def tnt(t=0):
    img = noise(16, 16, [(206, 60, 36), (192, 50, 30), (218, 72, 44)], 13)
    for x in range(0, 16, 4):
        fill(img, x, 0, 1, 16, (148, 34, 22))
    fill(img, 0, 5, 16, 6, (228, 224, 216))
    for y, row in enumerate(["###.#..#.###", ".#..##.#..#.", ".#..#.##..#.", ".#..#..#..#."]):
        for x, c in enumerate(row):
            if c == "#":
                dot(img, x + 2, y + 6, INK)
    return shaded(img, 1.55) if t % 24 in (0, 1, 2, 6, 7, 8) else img


def honey(t=0):
    img = noise(16, 16, [(246, 176, 48), (240, 166, 40), (250, 188, 64)], 14)
    frame_of(img, (255, 214, 112), (204, 124, 22))
    fill(img, 3, 3, 10, 10, (228, 146, 32))
    fill(img, 4, 4, 8, 8, (238, 160, 40))
    drip = t // 3 % 12
    for x, d in ((2, 0), (7, 5), (12, 8)):
        n = min(11, (drip + d) % 12)
        fill(img, x, 0, 2, 3 + n, (255, 206, 92))
        dot(img, x, 2 + n, (255, 236, 170))
    return img


def dirt(seed=1, w=16, h=16):
    return noise(w, h, [(134, 96, 67), (121, 85, 58), (150, 108, 76), (104, 72, 48)], seed, [5, 4, 3, 1])


def grass_side():
    img = dirt(21)
    rng = random.Random(3)
    for x in range(16):
        for y in range(rng.choice([3, 4, 4, 5])):
            dot(img, x, y, rng.choice([(96, 158, 62), (108, 172, 70), (84, 142, 54)]))
    return img


BLOCK_FACES = {"furnace": furnace, "glass": glass, "slime": slime, "ice": ice, "magma": magma, "crafting_table": crafting, "barrel": barrel,
               "jack_o_lantern": jack, "redstone": redstone, "tnt": tnt, "honey": honey}

# ---- mobs: heads of 8 by 8 ----

HEADS = {
    "creeper": ([(94, 186, 82), (78, 164, 68), (124, 206, 108), (66, 146, 58)],
                ["........", "........", ".##..##.", ".##..##.", "...##...", "..####..", "..####..", "..#..#.."], {"#": (16, 26, 16)}),
    "zombie": ([(92, 142, 74), (80, 128, 64), (104, 156, 84)],
               ["........", "........", "dddddddd", "........", ".#d..d#.", "........", "..dddd..", "........"], {"#": (14, 16, 14), "d": (60, 98, 50)}),
    "husk": ([(170, 150, 104), (156, 136, 92), (184, 164, 116)],
             ["........", "........", "dddddddd", "........", ".#d..d#.", "........", "..dddd..", "........"], {"#": (26, 20, 16), "d": (120, 100, 66)}),
    "drowned": ([(86, 160, 146), (74, 142, 132), (100, 176, 158)],
                ["........", "ddd..ddd", "d......d", "........", ".#a..a#.", "........", "..dddd..", "........"],
                {"#": (170, 255, 240), "d": (48, 104, 102), "a": (40, 220, 210)}),
    "skeleton": ([(196, 196, 196), (184, 184, 184), (208, 208, 208)],
                 ["........", "........", "........", ".##..##.", ".##..##.", "...dd...", ".######.", "........"], {"#": (54, 54, 56), "d": (120, 120, 122)}),
    "stray": ([(150, 170, 176), (138, 158, 166), (166, 186, 192)],
              ["dddddddd", "d.dddd.d", "........", ".##..##.", ".##..##.", "...dd...", ".######.", "........"], {"#": (40, 48, 56), "d": (90, 108, 118)}),
    "spider": ([(54, 46, 42), (46, 38, 36), (64, 54, 48)],
               ["........", "..r..r..", "........", ".rr..rr.", ".rr..rr.", "........", "...dd...", "..d..d.."], {"r": (222, 32, 32), "d": (112, 98, 86)}),
    "enderman": ([(22, 20, 26), (18, 16, 22), (30, 26, 34)],
                 ["........", "........", "........", "........", "vpv..vpv", "........", "........", "........"], {"v": (236, 170, 255), "p": (190, 60, 240)}),
}


def head(name, t=0):
    if name == "blank":
        img = noise(8, 8, BLANK, 7, [3, 1, 1])
        if t % 40 in range(30, 38):
            for x in (1, 5):
                fill(img, x, 3, 2, 2, (255, 255, 255))
                fill(img, x + (t % 40 > 33), 3, 1, 2, INK)
        else:
            fill(img, 1, 4, 2, 1, DENT), fill(img, 5, 4, 2, 1, DENT)
        fill(img, 2, 6, 4, 1, DENT)
        return img
    if name == "player":
        img = noise(8, 8, [(196, 136, 98), (188, 128, 92)], 4)
        fill(img, 0, 0, 8, 2, (44, 34, 34)), dot(img, 0, 2, (44, 34, 34)), dot(img, 7, 2, (44, 34, 34))
        for x in (1, 5):
            dot(img, x + (x == 5), 4, (250, 250, 250)), dot(img, x + (x == 1), 4, (66, 110, 80))
        fill(img, 2, 6, 4, 1, (138, 78, 62))
        return img
    skin, rows, colors = HEADS[name]
    img = noise(8, 8, skin, 31)
    paste(img, art(rows, colors), 0, 0)
    return img


def person(face, t=0, body=None, legs=None, arms=None, stride=0, reach=False):
    """A player-shaped figure of 16 by 32, facing us."""
    img = empty(18, 33)
    bob = 1 if stride % 2 else 0
    skin = lambda w, h, seed: noise(w, h, BLANK, seed, [3, 1, 1])
    part = lambda w, h, seed, c: skin(w, h, seed) if c is None else noise(w, h, [c, shade(c, 0.92)], seed, [3, 1])
    left, right = [(0, 0), (-2, 0), (0, 0), (0, -2)][stride % 4]
    paste(img, shaded(part(4, 12 + left, 2, legs), 0.86), 5, 20)
    paste(img, shaded(part(4, 12 + right, 3, legs), 0.80), 9, 20)
    paste(img, shaded(part(8, 12, 4, body), 0.96), 5, 8 + bob)
    if reach:
        paste(img, shaded(part(4, 4, 5, arms), 1.0), 1, 8 + bob), paste(img, shaded(part(4, 4, 6, arms), 1.0), 13, 8 + bob)
        paste(img, shaded(part(4, 3, 5, arms), 0.8), 1, 12 + bob), paste(img, shaded(part(4, 3, 6, arms), 0.8), 13, 12 + bob)
    else:
        paste(img, shaded(part(4, 12, 5, arms), 0.88), 1, 8 + bob), paste(img, shaded(part(4, 12, 6, arms), 0.84), 13, 8 + bob)
    seam = lambda c: shade(BLANK_EDGE if c is None else c, 0.72)
    fill(img, 5, 8 + bob, 8, 1, seam(body))
    fill(img, 9, 20 + bob, 1, 12 - bob, seam(legs))
    if not reach:
        fill(img, 4, 8 + bob, 1, 12, seam(arms)), fill(img, 13, 8 + bob, 1, 12, seam(arms))
    paste(img, head(face, t), 5, bob)
    return outlined(img)


def creeper(face, t=0):
    img = empty(8, 26)
    body = noise(8, 12, [shade(c, 0.9) for c in HEADS["creeper"][0]], 5)
    paste(img, body, 0, 8)
    for x, s in ((0, 0.72), (4, 0.66)):
        paste(img, shaded(noise(4, 6, HEADS["creeper"][0], 6 + x), s), x, 20)
    fill(img, 0, 8, 8, 1, (44, 96, 40))
    paste(img, head(face, t), 0, 0)
    return outlined(img)


# ---- the Peeler, lying along a fold: handle at the bottom left, blade at the top right ----

def peeler(blade=22, handle=15):
    n = blade + handle
    img = empty(n, n)
    for y in range(n):
        for x in range(n):
            along, across = x + (n - 1 - y), x - (n - 1 - y)
            if along < handle * 2 - 4:
                if abs(across) <= 2 and along > 2:
                    dot(img, x, y, (196, 92, 58) if across <= 0 else (150, 60, 40))
            elif along < handle * 2:
                if abs(across) <= 3:
                    dot(img, x, y, (92, 44, 32))
            elif along < n * 2 - 6 - abs(across):
                if abs(across) <= 4:
                    slot = abs(across) <= 1 and (along // 2 + 1) % 5 < 3 and handle * 2 + 3 < along < n * 2 - 14
                    dot(img, x, y, (70, 76, 90) if slot else (232, 238, 246) if across < -2 else (150, 160, 174) if across > 2 else (190, 198, 210))
    return outlined(img)


# ---- peeling: everything past a slanted line is folded back over it, exactly pixel for pixel ----

def peel(skin, at):
    """Splits a picture along x + y = at: what still sticks, and what is folded back with where it goes."""
    h, w = skin.shape[:2]
    ys, xs = np.nonzero(skin[..., 3])
    past = xs + ys > at
    stuck = skin.copy()
    stuck[ys[past], xs[past]] = 0
    flap = {}
    for x, y in zip(xs[past], ys[past]):
        fold = x + y - at
        flap[(int(at - y), int(at - x))] = RAW[0] if fold <= 3 else RAW[1] if fold <= 9 else RAW[2] if (x + y * 3) % 7 else RAW[1]
    return stuck, flap


def draw_flap(onto, flap, x, y, clip=None):
    """The folded part, with an edge around it and its shadow on what is below."""
    h, w = onto.shape[:2]
    inside = lambda px, py: 0 <= px < w and 0 <= py < h and (clip is None or clip[py, px])
    for fx, fy in flap:
        px, py = x + fx + 1, y + fy + 2
        if (fx + 1, fy + 2) not in flap and inside(px, py) and onto[py, px, 3]:
            onto[py, px, :3] = (onto[py, px, :3] * 0.62).astype(np.uint8)
    for (fx, fy), color in flap.items():
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            if (fx + dx, fy + dy) not in flap and inside(x + fx + dx, y + fy + dy):
                onto[y + fy + dy, x + fx + dx] = (*RAW[3], 255)
    for (fx, fy), color in flap.items():
        if inside(x + fx, y + fy):
            onto[y + fy, x + fx] = (*color, 255)


# ---- writing ----

FONT = {
    "A": ".###.#...##...#######...##...##...#", "B": "####.#...##...#####.#...##...#####.", "C": ".#####....#....#....#....#.....####",
    "D": "####.#...##...##...##...##...#####.", "E": "######....#....####.#....#....#####", "F": "######....#....####.#....#....#....",
    "G": ".#####....#....#..###...##...#.####", "H": "#...##...##...#######...##...##...#", "I": "#######.#....#....#....#..#########",
    "K": "#...##..#.#.#..##...#.#..#..#.#...#", "L": "#....#....#....#....#....#....#####", "N": "#...###..###..##.#.##..###..###...#",
    "O": ".###.#...##...##...##...##...#.###.", "P": "####.#...##...#####.#....#....#....", "R": "####.#...##...#####.#.#..#..#.#...#",
    "S": ".#####....#.....###.....#....#####.", "T": "#####..#....#....#....#....#....#..", "U": "#...##...##...##...##...##...#.###.",
    "W": "#...##...##...##.#.##.#.###.###...#", "Y": "#...##...#.#.#...#....#....#....#..", ".": ".........................##...##...", " ": "." * 35,
}
FONT["I"] = "#####..#....#....#....#....#..#####"


def write(img, text, x, y, color, shadow=None):
    for i, c in enumerate(text):
        rows = FONT[c]
        for j, ink in enumerate(rows):
            if ink == "#":
                px, py = x + j % 5, y + j // 5
                if shadow:
                    dot(img, px + 1, py + 1, shadow)
        for j, ink in enumerate(rows):
            if ink == "#":
                dot(img, x + j % 5, y + j // 5, color)
        x += 4 if c in ". " else 6


def width_of(text):
    return sum(4 if c in ". " else 6 for c in text) - 1


# ---- the title ----

BIG = {
    "S": ["#######", "#######", "##.....", "##.....", "#######", "#######", ".....##", ".....##", "#######", "#######"],
    "K": ["##...##", "##..###", "##.###.", "#####..", "####...", "####...", "#####..", "##.###.", "##..###", "##...##"],
    "I": ["####", "####", ".##.", ".##.", ".##.", ".##.", ".##.", ".##.", "####", "####"],
    "N": ["##...##", "###..##", "###..##", "####.##", "#######", "#######", "##.####", "##..###", "##..###", "##...##"],
    "D": ["#####..", "######.", "##.####", "##..###", "##...##", "##...##", "##..###", "##.####", "######.", "#####.."],
    "E": ["#######", "#######", "##.....", "##.....", "######.", "######.", "##.....", "##.....", "#######", "#######"],
    "P": ["######.", "#######", "##...##", "##...##", "##...##", "#######", "######.", "##.....", "##.....", "##....."],
}
M, DEPTH = 3, 4


def letters():
    """Where each letter of the title starts, with its shape."""
    out, x = [], 0
    for c in "SKIN DEEP":
        if c == " ":
            x += 11
            continue
        shape = np.array([[p == "#" for p in row] for row in BIG[c]]).repeat(M, 0).repeat(M, 1)
        out.append((x, shape))
        x += shape.shape[1] + 3
    return out, x - 3


LETTERS, TITLE_W = letters()
TITLE_H = 10 * M


def carve(texture, shape):
    """Cuts a letter out of a texture and gives it lit and shaded edges."""
    h, w = shape.shape
    big = np.tile(texture, (3, 3, 1))[:h, :w].copy()
    big[~shape] = 0
    padded = np.pad(shape, 1)
    lit = shape & ~(padded[:-2, 1:-1] & padded[1:-1, :-2])
    dark = shape & ~(padded[2:, 1:-1] & padded[1:-1, 2:]) & ~lit
    big[lit, :3] = (big[lit, :3] + (255 - big[lit, :3]) * 0.38).astype(np.uint8)
    big[dark, :3] = (big[dark, :3] * 0.72).astype(np.uint8)
    return big


def eyes_on(img, x, y, color, white=None):
    for dx in (0, 5):
        fill(img, x + dx, y, 2, 2, white or color)
        if white:
            fill(img, x + dx, y, 1, 2, color)


def title_face(i, kind, t):
    """What letter i of the title wears."""
    x, shape = LETTERS[i]
    if kind == "blocks":
        tile = [magma, furnace, ice, slime, tnt, honey, redstone, jack][i](t)
        if i == 1:
            tile = furnace(t)
        return carve(tile, shape)
    if kind == "mobs":
        name = ["creeper", "enderman", "skeleton", "spider", "zombie", "drowned", "husk", "stray"][i]
        skin = HEADS[name][0]
        img = carve(noise(28, 30, skin, 40 + i), shape)
        if name == "enderman":
            for ex in (1, 13):
                fill(img, ex, 2, 4, 1, (236, 170, 255)), fill(img, ex + 1, 2, 2, 1, (190, 60, 240))
        elif name == "spider":
            for ex, ey in ((1, 2), (4, 4), (16, 2), (18, 5)):
                fill(img, ex, ey, 2, 2, (230, 36, 36))
        elif name == "creeper":
            fill(img, 4, 1, 3, 3, (16, 26, 16)), fill(img, 14, 1, 3, 3, (16, 26, 16)), fill(img, 8, 3, 5, 2, (16, 26, 16))
        elif name == "skeleton":
            fill(img, 2, 2, 3, 3, (54, 54, 56)), fill(img, 7, 2, 3, 3, (54, 54, 56))
        elif name == "drowned":
            fill(img, 4, 2, 2, 2, (170, 255, 240)), fill(img, 13, 2, 2, 2, (170, 255, 240))
        elif name == "stray":
            fill(img, 3, 2, 3, 3, (40, 48, 56)), fill(img, 12, 2, 3, 3, (40, 48, 56))
        else:
            fill(img, 4, 2, 2, 2, (14, 16, 14)), fill(img, 13, 2, 2, 2, (14, 16, 14))
        return img
    # Nothing: bare skin, with eyes that open now and then.
    img = carve(noise(28, 30, BLANK, 50 + i, [3, 1, 1]), shape)
    left, right = (1, 8) if i == 2 else (3, 12)
    if i == 3 or i == 1:
        left, right = 1, 15
    for ex in (left, right):
        if kind == "awake":
            fill(img, ex, 2, 3, 3, (255, 255, 255))
            fill(img, ex + 1, 2, 1, 3, INK)
        else:
            fill(img, ex, 3, 3, 1, DENT)
    return img


def extruded(front, depth=DEPTH):
    """The sides of a letter, below its front."""
    h, w = front.shape[:2]
    out = empty(w, h + depth)
    for x in range(w):
        column = np.nonzero(front[:, x, 3])[0]
        for y in column:
            if y + 1 >= h or not front[y + 1, x, 3]:
                for d in range(1, depth + 1):
                    if y + d >= h or not front[y + d, x, 3]:
                        dot(out, x, y + d, shade(front[y, x], 0.62 if d < depth else 0.45))
    paste(out, front, 0, 0)
    return out


# ---- the place where it all happens ----

W, H = 256, 112
SKY = [(24, 18, 44), (36, 24, 60), (54, 32, 76), (80, 44, 90), (116, 60, 100), (158, 82, 106), (204, 114, 112)]
GROUND = 96


def backdrop(w=W, h=H, ground=GROUND, seed=5):
    img = empty(w, h)
    bayer = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
    for y in range(h):
        level = min(len(SKY) - 1.01, y / ground * (len(SKY) - 1))
        for x in range(w):
            step = int(level) + (level % 1 > (bayer[y % 4][x % 4] + 0.5) / 16)
            dot(img, x, y, SKY[min(step, len(SKY) - 1)])
    rng = random.Random(seed)
    for top, color, step in ((ground - 26, (70, 40, 84), 6), (ground - 14, (44, 28, 62), 4)):
        y = top
        for x in range(0, w, step):
            y = max(top - 8, min(top + 7, y + rng.choice([-3, -2, 0, 0, 2, 3])))
            fill(img, x, y, step, h - y, color)
    for x in range(0, w, 16):
        paste(img, grass_side(), x, ground)
        for y in range(ground + 16, h, 16):
            paste(img, dirt(22), x, y)
    return img


def stars(img, t, count=42, top=52, seed=8):
    rng = random.Random(seed)
    for _ in range(count):
        x, y, phase, period = rng.randrange(img.shape[1]), rng.randrange(top), rng.randrange(48), rng.choice([24, 38, 76])
        glow = (t + phase) % period
        dot(img, x, y, (255, 244, 220) if glow < 3 else (170, 140, 176) if glow < 8 or period > 40 else (110, 84, 130))


class Chips:
    """Little bits that fly off and fall."""

    def __init__(self, seed=1):
        self.rng, self.bits = random.Random(seed), []

    def burst(self, x, y, colors, count=6, up=1.6, side=1.4):
        for _ in range(count):
            self.bits.append([x, y, self.rng.uniform(-side, side), self.rng.uniform(-up, 0.2), self.rng.choice(colors), self.rng.randint(5, 11)])

    def draw(self, img, floor):
        for bit in self.bits:
            if bit[5] > 0 and bit[1] < floor:
                dot(img, int(bit[0]), int(bit[1]), bit[4])
            bit[0], bit[1], bit[3], bit[5] = bit[0] + bit[2], bit[1] + bit[3], bit[3] + 0.32, bit[5] - 1
        self.bits = [bit for bit in self.bits if bit[5] > 0]


# ---- saving ----

def save(name, frames, scale, ms=80):
    """One set of colours for all frames, so that nothing flickers. Pixels that don't change are left out."""
    counts = Counter()
    for frame in frames:
        colors, n = np.unique(frame[..., :3].reshape(-1, 3), axis=0, return_counts=True)
        counts.update({tuple(int(v) for v in c): int(k) for c, k in zip(colors, n)})
    clear = any((frame[..., 3] == 0).any() for frame in frames)
    palette = [c for c, _ in counts.most_common(254)]
    table = np.array(palette, int)
    nearest = {c: i if i < 254 else int(((table - c) ** 2).sum(1).argmin()) for i, (c, _) in enumerate(counts.most_common())}
    images, before = [], None
    for frame in frames:
        flat = frame[..., 0].astype(int) << 16 | frame[..., 1].astype(int) << 8 | frame[..., 2]
        keys, back = np.unique(flat, return_inverse=True)
        index = np.array([nearest[(int(k) >> 16, int(k) >> 8 & 255, int(k) & 255)] for k in keys], np.uint8)[back].reshape(flat.shape)
        if clear:
            index[frame[..., 3] == 0] = 255
        whole = index.copy()
        if not clear and before is not None:
            index[index == before] = 255
        before = whole
        image = Image.fromarray(index.repeat(scale, 0).repeat(scale, 1), "P")
        image.putpalette([v for c in palette for v in c] + [0] * (768 - 3 * len(palette)))
        images.append(image)
    path = OUT / name
    path.parent.mkdir(parents=True, exist_ok=True)
    images[0].save(path, save_all=True, append_images=images[1:], duration=ms, loop=0, optimize=False, transparency=255, disposal=2 if clear else 1)
    print(f"{path}: {len(frames)} frames, {images[0].width}x{images[0].height}, {path.stat().st_size // 1024} KB")


def still(name, frame, scale):
    path = OUT / name
    path.parent.mkdir(parents=True, exist_ok=True)
    Image.fromarray(frame.repeat(scale, 0).repeat(scale, 1), "RGBA").save(path, optimize=True)
    print(f"{path}: {frame.shape[1] * scale}x{frame.shape[0] * scale}, {path.stat().st_size // 1024} KB")


# ---- the banner ----

HOLD, PEEL, BARE, SLAP = 22, 25, 14, 17
HALF = HOLD + PEEL + BARE + SLAP
CAPTION = "PEEL IT. STICK IT. IT WORKS."


def banner():
    scene = backdrop()
    tool = peeler()
    x0, y0 = (W - TITLE_W) // 2, 19
    chips = Chips()
    frames = []
    # Twice around, so that what is in the air at the end is there at the start as well.
    for f in range(HALF * 4):
        t = f % (HALF * 2)
        kind, other = ("blocks", "mobs") if t < HALF else ("mobs", "blocks")
        p = t % HALF
        img = scene.copy()
        stars(img, t)

        # Below: a dirt wall that has a furnace's face, and the furnace it came from.
        for bx, by, seed in ((10, 80, 31), (26, 80, 32), (10, 64, 33), (26, 64, 34)):
            paste(img, dirt(seed), bx, by)
        paste(img, furnace(t), 26, 64)
        fill(img, 9, 63, 1, 33, INK), fill(img, 42, 63, 1, 33, INK), fill(img, 9, 63, 34, 1, INK)
        glow = (255, 178, 84) if t // 2 % 3 else (240, 150, 64)
        for gx in range(43, 58):
            if (gx + t // 3) % 2 == 0 and gx % 3:
                dot(img, gx, GROUND, glow)
        paste(img, outlined(blank(eyes=["shut", "left", "left", "right"][t // 6 % 4] if t % 48 > 23 else "shut")), 49, 79)
        fill(img, 49, GROUND, 18, 1, shade((84, 142, 54), 0.6))

        # And a Blank and a creeper, who share one face.
        swapped = (HALF - SLAP + 8 <= t < HALF * 2 - SLAP + 8)
        hop = [0, -2, -3, -2, 0]
        since = (t - (HALF - SLAP + 8)) % HALF
        jump = hop[since] if since < len(hop) else 0
        paste(img, person("creeper" if swapped else "blank", t), 206, 63 + jump)
        paste(img, creeper("blank" if swapped else "creeper", t), 231, 69 + (0 if swapped else jump))
        if since == 0:
            chips.burst(232, 72, BLANK, 8)
        write(img, CAPTION, (W - width_of(CAPTION)) // 2, 60, (255, 236, 214), (44, 28, 62))

        # The title: first the bare letters, then whatever they are wearing.
        slapping = p - (HOLD + PEEL + BARE)
        at = TITLE_W + TITLE_H - (p - HOLD) * 9 + 3 if p >= HOLD else 9999
        sheet = empty(TITLE_W, TITLE_H)
        for i, (lx, shape) in enumerate(LETTERS):
            shake = 0
            awake = HOLD + PEEL + 2 + i // 2 <= p < HOLD + PEEL + BARE - 2 and (p + i) % 11 > 1
            front = title_face(i, "awake" if awake else "bare", t)
            worn = title_face(i, kind, t)
            if p < HOLD + PEEL:
                sheet[:, lx:lx + shape.shape[1]] = worn
                # The sides lose their colour as the front does.
                sides = extruded(worn if at > lx + shape.shape[1] // 2 else front)
            else:
                landed = slapping - i * 1.25
                if landed >= 0:
                    front = title_face(i, other, t)
                    if landed < 1:
                        front = shaded(front, 1.8)
                        shake = 2
                        chips.burst(x0 + lx + shape.shape[1] / 2, y0 + TITLE_H, [(255, 244, 220), tuple(front[1, 1, :3])], 7, 1.8, 2.2)
                    elif landed < 2.3:
                        shake = 1
                sides = extruded(front)
            if p < HOLD + PEEL:
                sides[:TITLE_H][shape] = front[shape]
            paste(img, outlined(sides, corners=True), x0 + lx - 1, y0 - 1 + shake)
        if p < HOLD:
            # A glint runs across.
            for i in range(TITLE_H):
                for g in (0, 1, 2, 5):
                    gx = (p - 6) * 16 - i + g
                    if 0 <= gx < TITLE_W and sheet[i, gx, 3]:
                        sheet[i, gx] = (*shade(sheet[i, gx], 1.6), 255)
            paste(img, sheet, x0, y0)
        elif p < HOLD + PEEL:
            stuck, flap = peel(sheet, at)
            paste(img, stuck, x0, y0)
            draw_flap(img, flap, x0, y0)
            if at > 0:
                paste(img, tool, x0 + at - TITLE_H - 7, y0 - 4)
                chips.burst(x0 + at - TITLE_H // 2, y0 + TITLE_H // 2, BLANK, 2)
        chips.draw(img, GROUND)
        if f >= HALF * 2:
            frames.append(img)
    save("banner.gif", frames, 4)
    still("banner.png", frames[10], 4)
    return frames


# ---- the icon: a bare cube that keeps changing its face ----

def cube(right, left, top, size=16, tall=18):
    """A block seen from a corner, like in the inventory."""
    img = empty(size * 2, size + tall + 1)
    stretch = [round(y * (size - 1) / (tall - 1)) for y in range(tall)]
    for x in range(size):
        for y in range(tall):
            dot(img, x, size // 2 + y + x // 2, shade(left[stretch[y], x], 0.80))
            dot(img, size + x, size // 2 + y + (size - 1 - x) // 2, right[stretch[y], x])
    for v in range(size):
        for u in range(size):
            px, py = size + u - v, (u + v) // 2
            for dx in (0, -1):
                if 0 <= py:
                    dot(img, px + dx, py, shade(top[v, u], 1.12))
    return img


def icon():
    n, size, tall = 48, 16, 18
    wearing = [furnace, jack, slime, magma]
    plain = blank()
    top = noise(16, 16, BLANK, 17, [3, 1, 1])
    side = noise(16, 16, BLANK, 18, [3, 1, 1])
    for i in range(16):
        dot(side, i, 0, BLANK_LIGHT), dot(side, i, 15, BLANK_EDGE), dot(side, 0, i, BLANK_EDGE)
    back = empty(n, n)
    bayer = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
    for y in range(n):
        for x in range(n):
            level = y / n * 4.6 + 0.4
            dot(back, x, y, SKY[int(level) + (level % 1 > (bayer[y % 4][x % 4] + 0.5) / 16)])
    for i in range(n):
        for x, y in ((i, 0), (0, i), (i, n - 1), (n - 1, i)):
            dot(back, x, y, INK)
    for i in range(1, n - 1):
        dot(back, i, 1, (150, 86, 120)), dot(back, 1, i, (126, 70, 110)), dot(back, i, n - 2, (60, 34, 70)), dot(back, n - 2, i, (60, 34, 70))
    ox, oy = 8, 9
    hold, off, bare = 15, 11, 10
    span = hold + off + bare
    chips = Chips(4)
    frames = []
    for f in range(span * len(wearing) * 2):
        k, p = f // span % len(wearing), f % span
        img = back.copy()
        stars(img, f % (span * len(wearing)), 12, 20, 3)
        for i in range(-15, 16):
            for j in (0, 1, 2):
                if abs(i) + j * 3 < 17:
                    dot(img, 24 + i, oy + 34 - j + (1 if abs(i) < 8 else 0), (40, 24, 56))
        eyes = "open" if hold + off + 2 <= p < hold + off + bare - 1 and p != hold + off + 6 else "shut"
        bare_face = blank(eyes=eyes)
        squash = 0
        if p < hold:
            face = wearing[k](f)
            if p == 0:
                face, squash = shaded(face, 1.75), 1
                chips.burst(ox + 24, oy + 22, [(255, 244, 220), (255, 208, 64)], 14, 2.2, 2.6)
            paste(img, outlined(cube(face, side, top)), ox - 1, oy - 1 + squash)
        else:
            shape = outlined(cube(bare_face, side, top))
            if p < hold + off:
                at = 30 - (p - hold + 1) * 3
                stuck, flap = peel(wearing[k](f), at)
                face = bare_face.copy()
                paste(face, stuck, 0, 0)
                shape = outlined(cube(face, side, top))
                paste(img, shape, ox - 1, oy - 1)
                # The folded part, slanted like the side it comes from.
                slanted = {}
                for (fx, fy), c in flap.items():
                    for extra in (0, 1):
                        sy = 8 + round(fy * (tall - 1) / (size - 1)) + extra + (size - 1 - fx) // 2
                        slanted.setdefault((size + fx, sy), c)
                draw_flap(img, slanted, ox, oy)
                chips.burst(ox + 16 + max(0, at) / 2, oy + 24, BLANK, 1, 1.0, 1.0)
            else:
                paste(img, shape, ox - 1, oy - 1)
        chips.draw(img, n - 2)
        if f >= span * len(wearing):
            frames.append(img)
    save("icon.gif", frames, 10)
    still("icon.png", frames[8], 10)
    still("../src/main/resources/assets/skindeep/icon.png", frames[8], 4)
    return frames


# ---- three steps, and what lurks ----

PW, PH = 88, 64


def panel():
    img = backdrop(PW, PH, 48, 9)
    return img


def framed(img):
    fill(img, 0, 0, PW, 1, INK), fill(img, 0, PH - 1, PW, 1, INK), fill(img, 0, 0, 1, PH, INK), fill(img, PW - 1, 0, 1, PH, INK)
    return img


def step_peel():
    frames, tool, chips = [], peeler(10, 8), Chips(2)
    back = panel()
    for f in range(96):
        t, img = f % 48, back.copy()
        stars(img, t, 10, 20)
        x, y = 36, 32
        at = 34 - max(0, t - 12) * 2
        block = outlined(blank(eyes="shut" if t < 34 or t % 12 == 0 else "open"))
        if t < 12:
            paste(img, outlined(furnace(t)), x - 1, y - 1)
            paste(img, tool, x + 22 - min(t, 10), y - 4)
        elif t < 29:
            face = blank()
            stuck, flap = peel(furnace(t), at)
            paste(img, block, x - 1, y - 1)
            paste(img, stuck, x, y)
            draw_flap(img, flap, x, y)
            paste(img, tool, x + at - 19, y - 2)
            chips.burst(x + at // 2, y + 8, BLANK, 1)
        else:
            paste(img, block, x - 1, y - 1)
            lift = min(9, (t - 28) * 2)
            paste(img, outlined(furnace(t)), x - 12, y - 14 - lift)
            paste(img, tool, x + 2, y - 12 - lift)
        chips.draw(img, 48)
        if f >= 48:
            frames.append(framed(img))
    save("step-1-peel.gif", frames, 4)


def wall(img, x, y, seeds=(61, 62, 63, 64, 65, 66), cols=3):
    for i, seed in enumerate(seeds):
        paste(img, dirt(seed), x + i % cols * 16, y + i // cols * 16)
    w, h = cols * 16, len(seeds) // cols * 16
    fill(img, x - 1, y - 1, w + 2, 1, INK), fill(img, x - 1, y, 1, h, INK), fill(img, x + w, y, 1, h, INK)


def step_stick():
    frames, chips = [], Chips(3)
    back = panel()
    for f in range(96):
        t, img = f % 48, back.copy()
        stars(img, t, 10, 14)
        wall(img, 20, 16)
        if t < 14:
            away = 14 - t
            paste(img, outlined(shaded(furnace(t), 1.0)), 35 + away * 3, 15 - int(away * 1.2) - [0, 1, 1, 0][t % 4])
        else:
            face = shaded(furnace(t), 1.7) if t < 16 else furnace(t)
            paste(img, face, 36, 16)
            if t == 14:
                chips.burst(44, 26, [(255, 244, 220), (134, 96, 67)], 16, 2.4, 2.8)
            if t < 17:
                for d in (11, 13):
                    for dx, dy in ((1, 0), (-1, 0), (1, 1), (-1, 1), (1, -1), (-1, -1)):
                        dot(img, 44 + dx * d, 24 + dy * d, (255, 244, 220))
        chips.draw(img, 48)
        if f >= 48:
            frames.append(framed(img))
    save("step-2-stick.gif", frames, 4)


def step_use():
    frames = []
    back = panel()
    ore = art(["..bbb.", ".bhhbb", "bhhbbb", "bhbbdb", ".bbdb.", "..bb.."], {"b": (216, 170, 140), "h": (244, 212, 190), "d": (170, 120, 96)})
    bar = art(["...hhhh", "..hllll", ".hlllld", "hlllld.", "ddddd.."], {"h": (255, 255, 255), "l": (216, 218, 226), "d": (134, 138, 150)})
    for t in range(48):
        img = back.copy()
        stars(img, t, 10, 14)
        wall(img, 20, 16)
        paste(img, furnace(t), 36, 16)
        glow = t // 2 % 3
        for x in range(30, 58):
            for y in range(33, 41 + glow):
                if (x * 3 + y * 5 + t // 4) % 7 == 0 and img[y, x, 3]:
                    dot(img, x, y, shade(img[y, x], 1.18))
        if t < 20:
            paste(img, outlined(ore), int(6 + t * 1.55), int(26 - 9 * np.sin(t / 20 * 3.14)))
        elif t < 28 and t % 4 < 2:
            fill(img, 36, 16, 16, 1, (255, 208, 64)), fill(img, 36, 31, 16, 1, (255, 208, 64))
        elif t >= 28:
            k = min(1, (t - 28) / 14)
            paste(img, outlined(bar), int(42 + k * 32), int(24 + 17 * k - 13 * np.sin(k * 3.14)))
        frames.append(framed(img))
    save("step-3-use.gif", frames, 4)


def theft():
    """The Blank takes someone's face and runs."""
    frames, w = [], 176
    back = backdrop(w, PH, 48, 12)
    chips = Chips(6)
    shirt, trousers, skin = (92, 128, 60), (62, 92, 150), (196, 136, 98)
    n = 84
    for f in range(n * 2):
        t, img = f % n, back.copy()
        stars(img, t, 22, 22)
        gone = t >= 40
        px = 66
        scared = 1 if 40 <= t < 46 and t % 2 else 0
        victim = "player" if not gone or t > 80 else "blank"
        paste(img, person(victim, 0, shirt, trousers, skin), px + scared, 15)
        if t < 40:
            bx = 150 - t * 1.7
            paste(img, person("blank", 32, stride=t // 3, reach=t > 18), bx, 15)
        else:
            if t == 40:
                chips.burst(80, 20, [(196, 136, 98), (255, 244, 220)], 16, 2.2, 2.4)
            bx = 82 + (t - 42) * 3.2 if t > 42 else 82
            thief = person("player", 0, stride=(t - 40) // 2, reach=t < 44)
            # A glow around it.
            paste(img, outlined(thief, (255, 246, 200)), bx - 1, 14)
        if gone and t < 78:
            tx, ty = px + 7, 6
            fill(img, tx, ty, 3, 5, (255, 236, 120)), fill(img, tx, ty + 6, 3, 2, (255, 236, 120))
        chips.draw(img, 48)
        fill(img, 0, 0, w, 1, INK), fill(img, 0, PH - 1, w, 1, INK), fill(img, 0, 0, 1, PH, INK), fill(img, w - 1, 0, 1, PH, INK)
        if f >= n:
            frames.append(img)
    save("the-blank.gif", frames, 4)


def divider():
    """A strip that peels from end to end."""
    w, h, frames = 224, 8, []
    names = [furnace, ice, slime, magma, jack, redstone, honey, barrel]
    skin = empty(w, h)
    for x in range(0, w, 16):
        paste(skin, names[x // 16 % len(names)](2)[4:12], x, 0)
    under = noise(w, h, BLANK, 77, [3, 1, 1])
    for x in range(0, w, 16):
        fill(under, x + 4, 3, 2, 1, DENT), fill(under, x + 10, 3, 2, 1, DENT), fill(under, x + 6, 5, 4, 1, DENT)
    for f in range(72):
        img = empty(w, h + 2)
        paste(img, under if f < 38 else skin, 0, 1)
        if f < 38:
            at = w + h - max(0, f - 6) * 8
            stuck, flap = peel(skin, at)
            paste(img, stuck, 0, 1)
            draw_flap(img, flap, 0, 1)
        else:
            to = (f - 38) * 10
            if to < w:
                img[1:h + 1, to:] = under[:, to:]
                fill(img, to, 1, 3, h, (255, 244, 220))
        frames.append(img)
    save("divider.gif", frames, 4)


def small():
    """One picture for each face, for tables."""
    for name, draw in BLOCK_FACES.items():
        length = {"glass": 78, "ice": 32, "honey": 36}.get(name, 24)
        save(f"faces/{name}.gif", [draw(t) for t in range(length)], 4)
    for name in HEADS:
        frames = []
        for t in range(36):
            img = head(name) if t < 14 or t > 28 else head("blank", 0)
            if 14 <= t < 20:
                stuck, flap = peel(head(name), 14 - (t - 13) * 2.0 // 1)
                paste(img, stuck, 0, 0)
                draw_flap(img, flap, 0, 0)
            elif t == 29:
                img = shaded(img, 1.7)
            frames.append(img)
        save(f"faces/{name}.gif", frames, 8)
    save("faces/the_blank.gif", [head("blank", t) for t in range(40)], 8)
    still("faces/peeler.png", np.array(Image.open("src/main/resources/assets/skindeep/textures/item/peeler.png").convert("RGBA")), 4)


if __name__ == "__main__":
    for draw in (banner, icon, step_peel, step_stick, step_use, theft, divider, small):
        draw()
