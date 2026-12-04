"""
Paliers 1.5.0 - art of the two astral tiers, adapted from the DA concepts (Documentation/Paliers-visuels) and the
original 1.4.4 textures, in their formats:
  gui/bg_5.png, gui/bg_6.png    240 x 160: the scene in the top third, the lower two thirds dark for the text
  gui/logo_5.png, gui/logo_6.png 497 x 89: the BEHEMOON logo of tier 5, recoloured (violet/turquoise, gold/turquoise)
  font/badges.png                112 x 16: the 6 badges, the "?" replaced by Ascendant, + Astral Hero
Run: python3 tools/art/astral_tiers.py <folder with the concepts and Original-1.4.4>
"""
import colorsys
import os
import sys

import numpy as np
from PIL import Image, ImageFilter

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.normpath(os.path.join(HERE, "..", ".."))
TEX = os.path.join(ROOT, "src", "main", "resources", "assets", "paliers", "textures")
SRC = sys.argv[1] if len(sys.argv) > 1 else os.path.join(ROOT, "..", "delivery", "Documentation", "Paliers-visuels")
ORIG = os.path.join(SRC, "Original-1.4.4", "assets", "paliers", "textures")


def background(concept, crop, out, base, glow, seed):
    """The concept's scene (crop box, no title) shrunk into the top third; below, a dark field with sparse motes."""
    im = Image.open(os.path.join(SRC, concept)).convert("RGB").crop(crop)
    h = round(240 * im.height / im.width)
    scene = im.resize((240, h), Image.LANCZOS)
    # a light posterisation keeps the pixel-art feel of the other backgrounds
    scene = scene.quantize(48, method=Image.MEDIANCUT).convert("RGB")
    bg = np.zeros((160, 240, 3), np.float32)
    top, bottom = np.array(base[0], np.float32), np.array(base[1], np.float32)
    for y in range(160):
        t = min(1.0, max(0.0, (y - h + 6) / (160 - h)))
        bg[y] = top * (1 - t) + bottom * t
    s = np.asarray(scene, np.float32)
    # blend the bottom rows of the scene into the field
    for y in range(h):
        k = 1.0 if y < h - 8 else (h - y) / 8.0
        bg[y] = s[y] * k + bg[y] * (1 - k)
    r = np.random.default_rng(seed)
    for _ in range(70):
        x, y = int(r.integers(0, 240)), int(r.integers(h + 4, 160))
        c = glow[int(r.integers(0, len(glow)))]
        bg[y, x] = np.array(c, np.float32) * (0.55 + 0.45 * r.random())
    Image.fromarray(np.clip(bg, 0, 255).astype(np.uint8)).save(os.path.join(TEX, "gui", out))


def stone_around(a, x, y):
    """How many of the 4 neighbours are opaque grey stone (the letters): cracks run inside the letters."""
    n = 0
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        xx, yy = x + dx, y + dy
        if 0 <= yy < a.shape[0] and 0 <= xx < a.shape[1]:
            r, g, b, al = a[yy, xx]
            if al > 0.95 and max(r, g, b) - min(r, g, b) < 0.08 and max(r, g, b) > 0.25:
                n += 1
    return n


def recolor_logo(out, ring, moon, cracks):
    """Tier 5's logo: violet pixels repainted - ring/glow by a left-to-right gradient, the moon, the cracks."""
    l = Image.open(os.path.join(ORIG, "gui", "logo_5.png")).convert("RGBA")
    a = np.asarray(l).astype(np.float32) / 255.0
    out_a = a.copy()
    hgt, wid = a.shape[:2]
    for y in range(hgt):
        for x in range(wid):
            r, g, b, al = a[y, x]
            if al == 0:
                continue
            h, s, v = colorsys.rgb_to_hsv(r, g, b)
            if s < 0.25:
                continue
            if 355 <= x <= 405 and 12 <= y <= 78:
                hue, sat = moon
            elif stone_around(a, x, y) >= 2:
                hue, sat = cracks
            else:
                t = x / wid
                hue = ring[0] * (1 - t) + ring[1] * t if isinstance(ring[0], float) else ring[0]
                sat = ring[2]
            nr, ng, nb = colorsys.hsv_to_rgb(hue % 1.0, min(1.0, s * sat), v)
            out_a[y, x, :3] = (nr, ng, nb)
    Image.fromarray((out_a * 255).astype(np.uint8)).save(os.path.join(TEX, "gui", out))


def badge(mask_rows, colors):
    """A 16x16 badge from a character mask: each letter is a colour, '.' empty; a dark outline is added around."""
    img = np.zeros((16, 16, 4), np.uint8)
    for y, row in enumerate(mask_rows):
        for x, ch in enumerate(row):
            if ch != ".":
                img[y, x] = colors[ch] + (255,)
    filled = img[..., 3] > 0
    outline = np.zeros_like(filled)
    for dy, dx in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        outline |= np.roll(np.roll(filled, dy, 0), dx, 1)
    outline &= ~filled
    img[outline] = (26, 16, 32, 255)
    return img


ASCENDANT = [
    "................",
    ".....vvvvvv.....",
    "....vVVVVVVv....",
    "...vVv....vVv...",
    "...vV......Vv...",
    "..vV...t....Vv..",
    "..vV..tTt...Vv..",
    "..vV.tTWTt..Vv..",
    "..vV..tTt...Vv..",
    "..vV...t....Vv..",
    "..vV........Vv..",
    "..vV........Vv..",
    ".vvVv......vVvv.",
    ".vVVv......vVVv.",
    "................",
    "................",
]
HERO = [
    "................",
    ".......g........",
    ".......G........",
    "...g...G...g....",
    "....G.gGg.G.....",
    ".....GGGGG......",
    "..gGGGtTtGGGg...",
    "gGGGGGTWTGGGGGg.",
    "..gGGGtTtGGGg...",
    ".....GGGGG......",
    "....G.gGg.G.....",
    "...g...G...g....",
    ".......G........",
    ".......g........",
    "................",
    "................",
]


def main():
    background("Ascendant-concept.png", (0, 170, 1536, 610), "bg_5.png", ((26, 12, 44), (9, 5, 18)),
               [(140, 90, 255), (80, 230, 220), (200, 170, 255)], 51)
    background("Heros-astral-concept.png", (0, 60, 1536, 440), "bg_6.png", ((34, 18, 40), (10, 6, 16)),
               [(255, 205, 90), (80, 230, 220), (255, 240, 200)], 61)
    recolor_logo("logo_5.png", (0.76, 0.48, 1.0), (0.48, 0.85), (0.48, 0.8))
    recolor_logo("logo_6.png", (0.12, 0.13, 1.0), (0.13, 0.9), (0.48, 0.8))
    old = np.asarray(Image.open(os.path.join(ORIG, "font", "badges.png")).convert("RGBA"))
    sheet = np.zeros((16, 112, 4), np.uint8)
    sheet[:, :80] = old[:, :80]
    sheet[:, 80:96] = badge(ASCENDANT, {"v": (98, 58, 170), "V": (168, 122, 255), "t": (40, 170, 170), "T": (90, 235, 220),
                                       "W": (230, 255, 250)})
    sheet[:, 96:112] = badge(HERO, {"g": (176, 120, 30), "G": (255, 204, 80), "t": (40, 170, 170), "T": (90, 235, 220),
                                    "W": (255, 255, 235)})
    Image.fromarray(sheet).save(os.path.join(TEX, "font", "badges.png"))
    print("astral tiers art written")


if __name__ == "__main__":
    main()
