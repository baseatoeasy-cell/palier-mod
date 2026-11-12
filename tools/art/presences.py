"""The two Presences of Behemoth Moon, as seen far beyond the horizon of the main menu.

- Dawn Watcher (Selenians, left): colossal sage of jade and gold, crowned with light, leaning on a staff,
  a ring of glyphs turning behind his head; calm gaze.
- Dusk Watcher (Scarlet Legion, right): colossal tyrant of black iron and scarlet crystal, horned, hands on a
  great sword, an eclipsed sun behind his head; cold, hateful gaze.

usage: python3 presences.py <textures dir>
Writes watcher_dawn(.png/_glow), glyph_ring, watcher_dusk(.png/_glow), eclipse.
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(__file__))
from menu import BAYER, PNoise, clamp, fbm, mix, ramp  # noqa: E402

RAMPS_DAWN = {
    1: [(18, 70, 72), (30, 110, 106), (48, 150, 140), (80, 196, 178), (140, 236, 214)],   # jade robe
    2: [(10, 40, 46), (18, 64, 68), (28, 90, 90), (40, 116, 112)],                         # dark jade
    3: [(100, 66, 24), (160, 116, 44), (214, 168, 72), (244, 210, 120), (255, 242, 190)], # gold
    4: [(40, 120, 112), (70, 170, 156), (110, 214, 194), (170, 244, 226)],                # jade face / hands
    5: [(150, 196, 190), (190, 226, 218), (226, 248, 240), (250, 255, 252)],              # beard
    6: [(230, 255, 250)],                                                                 # eyes
    7: [(120, 255, 240)],                                                                 # gem
}
RAMPS_DUSK = {
    1: [(10, 6, 10), (22, 14, 20), (38, 26, 32), (58, 42, 48), (86, 64, 70)],              # black iron
    2: [(5, 2, 5), (12, 7, 10), (22, 12, 18), (32, 20, 26)],                               # dark iron
    3: [(90, 6, 14), (150, 16, 26), (210, 40, 44), (255, 90, 80), (255, 170, 150)],       # scarlet crystal
    4: [(255, 70, 40)],                                                                   # eyes
    5: [(40, 34, 40), (70, 62, 70), (110, 100, 108), (160, 150, 156)],                    # blade
    6: [(16, 10, 12), (36, 26, 28), (62, 48, 48), (96, 78, 74)],                          # horns
    7: [(34, 4, 8), (60, 8, 14), (92, 14, 20), (126, 22, 26)],                            # crimson cape
}
GLOWING = {"dawn": {6, 7}, "dusk": {3, 4}}


def shade(mat, ramps, light, rim, haze, haze_amount, seed):
    """Material map -> pixels. light: (lx, ly) direction the light comes from; rim: rim colour for dusk."""
    w, h = mat.size
    m = mat.load()
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    p = img.load()
    noise = [PNoise(seed + i, 4096, c) for i, c in enumerate((7, 3))]
    for y in range(h):
        for x in range(w):
            k = m[x, y]
            if k == 0:
                continue
            colors = ramps[k]
            if len(colors) == 1:
                p[x, y] = colors[0] + (255,)
                continue
            t = 0.5 + (fbm(noise, x * 2, y * 2) - 0.5) * 0.35
            t += -light[0] * (x / w - 0.5) * 0.5 - light[1] * (y / h - 0.5) * 0.35

            def other(dx, dy):
                xx, yy = x + dx, y + dy
                return not (0 <= xx < w and 0 <= yy < h) or m[xx, yy] != k

            def empty(dx, dy):
                xx, yy = x + dx, y + dy
                return not (0 <= xx < w and 0 <= yy < h) or m[xx, yy] == 0

            if other(-1, 0) or other(0, -1):
                t += 0.28
            if other(1, 0) or other(0, 1):
                t -= 0.25
            c = ramp(colors, t, x, y)
            if rim and (empty(1, 0) or empty(0, 1)) and k in (1, 2, 6, 7):
                c = rim
            c = mix(c, haze, haze_amount)
            p[x, y] = c + (255,)
    return img


def glow_of(mat, kinds, color_by_kind):
    w, h = mat.size
    m = mat.load()
    g = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    p = g.load()
    for y in range(h):
        for x in range(w):
            if m[x, y] in kinds:
                p[x, y] = color_by_kind[m[x, y]] + (255,)
    blur = g.filter(ImageFilter.GaussianBlur(2.5))
    bp = blur.load()
    for y in range(h):
        for x in range(w):
            r, gg, b, a = bp[x, y]
            if a:
                bp[x, y] = (r, gg, b, clamp(a * 2.4))
    blur.alpha_composite(g)
    return blur


def mirror_poly(pts, cx):
    return [(2 * cx - x, y) for x, y in pts]


# ------------------------------------------------------------------------------------------------ dawn

def dawn():
    W, H, cx = 140, 190, 74
    mat = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(mat)
    # staff standing at his side, its ring and gem on top
    d.rectangle([cx - 62, 12, cx - 59, H], fill=3)
    d.ellipse([cx - 69, 1, cx - 52, 18], outline=3, width=2)
    d.ellipse([cx - 63, 7, cx - 58, 12], fill=7)
    # hood
    d.ellipse([cx - 22, 16, cx + 22, 72], fill=2)
    # robe and shoulders
    d.polygon([(cx - 28, 62), (cx + 28, 62), (cx + 40, 80), (cx + 52, H), (cx - 52, H), (cx - 40, 80)], fill=1)
    d.ellipse([cx - 44, 62, cx - 12, 96], fill=1)
    d.ellipse([cx + 12, 62, cx + 44, 96], fill=1)
    d.polygon([(cx - 10, 70), (cx + 10, 70), (cx + 15, H), (cx - 15, H)], fill=2)
    d.line([(cx - 10, 70), (cx - 15, H)], fill=3, width=2)
    d.line([(cx + 10, 70), (cx + 15, H)], fill=3, width=2)
    d.line([(cx - 24, 66), (cx, 88)], fill=3, width=2)
    d.line([(cx + 24, 66), (cx, 88)], fill=3, width=2)
    d.line([(cx - 52, H - 2), (cx + 52, H - 2)], fill=3, width=2)
    # beard
    d.polygon([(cx - 9, 52), (cx + 9, 52), (cx + 8, 78), (cx + 4, 102), (cx, 110), (cx - 4, 102), (cx - 8, 78)], fill=5)
    # face, crown band and points of light
    d.rounded_rectangle([cx - 11, 28, cx + 11, 56], radius=5, fill=4)
    d.rectangle([cx - 12, 25, cx + 12, 28], fill=3)
    for dx in (-10, -5, 0, 5, 10):
        top = 15 if dx == 0 else (19 if abs(dx) == 5 else 21)
        d.polygon([(cx + dx - 2, 25), (cx + dx + 2, 25), (cx + dx, top)], fill=3)
    d.polygon([(cx, 31), (cx + 2, 33), (cx, 35), (cx - 2, 33)], fill=7)  # forehead jewel
    # calm eyes
    d.line([(cx - 7, 41), (cx - 3, 41)], fill=6)
    d.line([(cx + 3, 41), (cx + 7, 41)], fill=6)
    d.line([(cx - 1, 45), (cx - 1, 47)], fill=2)  # nose shadow
    # arm reaching the staff: wide sleeve, gold cuff, hand gripping the staff
    d.polygon([(cx - 40, 70), (cx - 28, 84), (cx - 50, 112), (cx - 62, 102)], fill=1)
    d.polygon([(cx - 50, 112), (cx - 62, 102), (cx - 60, 130), (cx - 54, 124)], fill=2)
    d.line([(cx - 62, 102), (cx - 50, 112)], fill=3, width=2)
    d.ellipse([cx - 67, 94, cx - 55, 106], fill=4)
    # other arm, sleeve hanging
    d.polygon([(cx + 40, 74), (cx + 30, 84), (cx + 40, 142), (cx + 58, 138)], fill=1)
    d.line([(cx + 40, 140), (cx + 58, 136)], fill=3, width=2)
    img = shade(mat, RAMPS_DAWN, light=(-1, -1), rim=None, haze=(150, 215, 205), haze_amount=0.18, seed=41)
    glow = glow_of(mat, GLOWING["dawn"], {6: (200, 255, 250), 7: (110, 255, 235)})
    return fade_bottom(img, 40), glow, (cx, 42)


def glyph_ring(size=100):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    c = size / 2
    gold, gold_d, cyan = (236, 196, 104, 235), (170, 124, 50, 235), (110, 255, 235, 255)
    d.ellipse([c - 46, c - 46, c + 46, c + 46], outline=gold, width=2)
    d.ellipse([c - 38, c - 38, c + 38, c + 38], outline=gold_d, width=1)
    d.ellipse([c - 34, c - 34, c + 34, c + 34], outline=(110, 255, 235, 120), width=1)
    rng = random.Random(7)
    p = img.load()
    for i in range(14):
        a = i / 14 * math.tau
        gx, gy = c + math.cos(a) * 42, c + math.sin(a) * 42
        for _ in range(5):  # a little rune of 3x3
            ox, oy = rng.randint(-1, 1), rng.randint(-1, 1)
            x, y = int(gx + ox), int(gy + oy)
            if 0 <= x < size and 0 <= y < size:
                p[x, y] = cyan
    return img


# ------------------------------------------------------------------------------------------------ dusk

def dusk():
    W, H, cx = 150, 190, 75
    mat = Image.new("L", (W, H), 0)
    d = ImageDraw.Draw(mat)
    # crimson cape behind, tattered
    cape = [(cx - 46, 66), (cx + 46, 66), (cx + 70, H)]
    x = cx + 70
    rng_c = random.Random(3)
    while x > cx - 70:
        cape.append((x, H - rng_c.randint(0, 10)))
        x -= rng_c.randint(5, 9)
    cape.append((cx - 70, H))
    d.polygon(cape, fill=7)
    # torso
    d.polygon([(cx - 30, 64), (cx + 30, 64), (cx + 38, H), (cx - 38, H)], fill=1)
    d.line([(cx, 66), (cx, 108)], fill=2, width=1)
    # pauldrons with spikes (both sides)
    left = [(cx - 66, 84), (cx - 56, 64), (cx - 30, 58), (cx - 18, 72), (cx - 26, 96), (cx - 60, 100)]
    spikes = [[(cx - 58, 67), (cx - 63, 46), (cx - 50, 62)], [(cx - 44, 61), (cx - 46, 40), (cx - 36, 59)]]
    for poly in (left, mirror_poly(left, cx)):
        d.polygon(poly, fill=1)
    for sp in spikes:
        for poly in (sp, mirror_poly(sp, cx)):
            d.polygon(poly, fill=6)
            tip = min(poly, key=lambda q: q[1])
            d.point([tip, (tip[0], tip[1] + 1)], fill=3)
    # upper arms and forearms coming to the hilt
    fore = [(cx - 60, 98), (cx - 40, 96), (cx - 8, 120), (cx - 12, 136), (cx - 58, 120)]
    elbow = [(cx - 58, 112), (cx - 67, 117), (cx - 57, 121)]
    for poly in (fore, mirror_poly(fore, cx)):
        d.polygon(poly, fill=2)
    for a_, b_ in (((cx - 40, 96), (cx - 8, 120)), ((cx + 40, 96), (cx + 8, 120))):
        d.line([a_, b_], fill=6, width=1)
    for poly in (elbow, mirror_poly(elbow, cx)):
        d.polygon(poly, fill=6)
    # sword: blade, crossguard, hands on the grip, pommel
    d.polygon([(cx - 7, 142), (cx + 7, 142), (cx + 6, H), (cx - 6, H)], fill=5)
    d.line([(cx, 144), (cx, H)], fill=2)
    d.rectangle([cx - 28, 138, cx + 28, 142], fill=1)
    d.polygon([(cx - 28, 137), (cx - 34, 140), (cx - 28, 143)], fill=3)
    d.polygon([(cx + 28, 137), (cx + 34, 140), (cx + 28, 143)], fill=3)
    d.rounded_rectangle([cx - 11, 118, cx + 11, 137], radius=3, fill=2)
    d.ellipse([cx - 4, 108, cx + 4, 116], fill=3)
    # chest crystal and veins
    d.polygon([(cx, 78), (cx + 6, 86), (cx, 94), (cx - 6, 86)], fill=3)
    rng = random.Random(9)
    for sx, sy in ((cx - 52, 72), (cx + 44, 70), (cx - 22, 100), (cx + 18, 104), (cx - 26, 150), (cx + 24, 160)):
        x, y = sx, sy
        for _ in range(rng.randint(6, 11)):
            d.point((x, y), fill=3)
            x += rng.choice((-1, 0, 1))
            y += 1
    # horns
    horn = [(cx - 12, 32), (cx - 26, 30), (cx - 36, 20), (cx - 41, 5), (cx - 35, 10), (cx - 30, 20), (cx - 20, 26), (cx - 12, 28)]
    d.polygon(horn, fill=6)
    d.polygon(mirror_poly(horn, cx), fill=6)
    # helm, crown spikes, visor and burning eyes
    d.polygon([(cx - 13, 26), (cx + 13, 26), (cx + 16, 46), (cx + 8, 60), (cx - 8, 60), (cx - 16, 46)], fill=1)
    for dx in (-7, 0, 7):
        d.polygon([(cx + dx - 2, 27), (cx + dx + 2, 27), (cx + dx, 18 if dx == 0 else 21)], fill=6)
    d.line([(cx - 11, 42), (cx + 11, 42)], fill=2)
    d.polygon([(cx - 10, 39), (cx - 3, 42), (cx - 3, 43), (cx - 10, 41)], fill=4)
    d.polygon([(cx + 10, 39), (cx + 3, 42), (cx + 3, 43), (cx + 10, 41)], fill=4)
    d.line([(cx - 6, 52), (cx + 6, 52)], fill=2)
    img = shade(mat, RAMPS_DUSK, light=(1, 1), rim=(150, 42, 30), haze=(110, 22, 18), haze_amount=0.12, seed=43)
    glow = glow_of(mat, GLOWING["dusk"], {3: (255, 60, 50), 4: (255, 90, 40)})
    return fade_bottom(img, 40), glow, (cx, 42)


def eclipse(size=96):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    p = img.load()
    c = size / 2
    for y in range(size):
        for x in range(size):
            dx, dy = x + 0.5 - c, y + 0.5 - c
            dd = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            if dd <= 24:
                p[x, y] = (8, 2, 4, 255)
            elif dd <= 26:
                p[x, y] = (255, 120, 70, 255)
            elif dd <= 27:
                p[x, y] = (230, 50, 40, 255)
            else:
                # corona: flames around the black disc
                flare = 0.5 + 0.5 * math.sin(ang * 9) * math.sin(ang * 4 + 1)
                reach = 27 + 9 * flare
                if dd < reach:
                    f = 1 - (dd - 27) / max(1.0, reach - 27)
                    a = f ** 1.5
                    col = mix((180, 20, 24), (255, 110, 60), f)
                    if a > (BAYER[y % 4][x % 4] + 0.5) / 16 * 0.9:
                        p[x, y] = col + (clamp(120 + 120 * a),)
    return img


def fade_bottom(img, rows):
    """The lower part melts into the horizon haze (it is far away)."""
    w, h = img.size
    p = img.load()
    for y in range(h - rows, h):
        f = (y - (h - rows)) / rows
        for x in range(w):
            r, g, b, a = p[x, y]
            if a and (BAYER[y % 4][x % 4] + 0.5) / 16 < f:
                p[x, y] = (r, g, b, 0)
    return img


def main():
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    img, glow, head = dawn()
    img.save(os.path.join(out, "watcher_dawn.png"))
    glow.save(os.path.join(out, "watcher_dawn_glow.png"))
    print("dawn", img.size, "head", head)
    glyph_ring().save(os.path.join(out, "glyph_ring.png"))
    img, glow, head = dusk()
    img.save(os.path.join(out, "watcher_dusk.png"))
    glow.save(os.path.join(out, "watcher_dusk_glow.png"))
    print("dusk", img.size, "head", head)
    eclipse().save(os.path.join(out, "eclipse.png"))


if __name__ == "__main__":
    main()
