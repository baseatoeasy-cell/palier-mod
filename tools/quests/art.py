#!/usr/bin/env python3
"""
Behemoon quest book art: theme background, banners, frames, halos, tier icons, framed screenshots.
Everything is pixel art in the menu's palette (tools/art/menu3.py, presences.py), drawn by code.

Called by build_quests.py; images land in kubejs/assets/behemoon/textures/quests/.
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
sys.path.insert(0, os.path.join(ROOT, "tools", "art"))

PPU = 32  # texture pixels per quest-grid unit for frames

# the three peoples + the moon
TURQUOISE = (79, 224, 198)
VIOLET = (181, 123, 255)
SCARLET = (255, 90, 79)
GOLD = (255, 201, 74)
GREEN = (127, 211, 90)
NIGHT = (20, 12, 30)


def hexc(rgb):
    return "#%02X%02X%02X" % rgb


# ---------------------------------------------------------------- theme background

def background(size=128, seed=7):
    """Tileable night: deep violet, soft two-octave noise, scattered stars."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    px = img.load()

    def lattice(g):
        lat = [[rng.random() for _ in range(g)] for _ in range(g)]

        def f(x, y):
            fx = x / size * g
            fy = y / size * g
            x0, y0 = int(fx) % g, int(fy) % g
            x1, y1 = (x0 + 1) % g, (y0 + 1) % g
            tx, ty = fx - int(fx), fy - int(fy)
            tx = tx * tx * (3 - 2 * tx)
            ty = ty * ty * (3 - 2 * ty)
            a = lat[y0][x0] * (1 - tx) + lat[y0][x1] * tx
            b = lat[y1][x0] * (1 - tx) + lat[y1][x1] * tx
            return a * (1 - ty) + b * ty
        return f

    n1, n2 = lattice(4), lattice(8)
    bayer = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
    for y in range(size):
        for x in range(size):
            n = 0.7 * n1(x, y) + 0.3 * n2(x, y)
            t = n + (bayer[y % 4][x % 4] / 16 - 0.5) * 0.22
            px[x, y] = ((17, 11, 27) if t < 0.5 else (22, 14, 34)) + (255,)
    for _ in range(26):
        x, y = rng.randrange(size), rng.randrange(size)
        c = rng.choice([(150, 140, 185), (110, 170, 160), (170, 130, 205), (210, 200, 235)])
        px[x, y] = c + (255,)
    for _ in range(3):  # small crosses
        x, y = rng.randrange(2, size - 2), rng.randrange(2, size - 2)
        px[x, y] = (235, 230, 255, 255)
        for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            px[x + dx, y + dy] = (110, 95, 150, 255)
    return img


# ---------------------------------------------------------------- frames and halos

def frame(w_units, h_units, color, fill_alpha=34, border_alpha=210, corner=4):
    """A panel with a cut-corner border, to group quests. Drawn at the exact size it is shown."""
    w, h = int(round(w_units * PPU)), int(round(h_units * PPU))
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    r, g, b = color
    for y in range(h):
        for x in range(w):
            cx = min(x, w - 1 - x)
            cy = min(y, h - 1 - y)
            if cx + cy < corner:
                continue  # cut corner
            edge = cx < 2 or cy < 2 or cx + cy < corner + 2
            if edge:
                px[x, y] = (r, g, b, border_alpha)
            elif cx < 4 or cy < 4 or cx + cy < corner + 4:
                px[x, y] = (r, g, b, 70)  # inner glow line
            else:
                # faint vertical gradient: brighter at the top
                a = int(fill_alpha * (1.15 - 0.45 * y / h))
                px[x, y] = (r // 3, g // 3, b // 3, a)
    # small diamond studs in the middle of the top and bottom edges
    for yy in (1, h - 2):
        mx = w // 2
        for d in range(-3, 4):
            for e in range(-(3 - abs(d)), 4 - abs(d)):
                if 0 <= yy + e < h:
                    px[mx + d, yy + e] = (min(255, r + 60), min(255, g + 60), min(255, b + 60), 255)
    return img


def halo(color, size=128, strength=0.55):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    px = img.load()
    r, g, b = color
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - c, y - c) / c
            if d < 1:
                a = (1 - d) ** 2.2
                bay = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]][y % 4][x % 4] / 16
                a = round(a * 6 + bay - 0.5) / 6  # posterised, pixel-art steps
                px[x, y] = (r, g, b, int(max(0, a) * 255 * strength))
    return img


def divider(w_units, color):
    """Thin horizontal separator with a diamond in the middle."""
    w = int(w_units * PPU)
    h = 9
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    r, g, b = color
    m = w // 2
    for x in range(w):
        fade = 1 - abs(x - m) / m
        a = int(200 * min(1, fade * 1.6))
        px[x, 4] = (r, g, b, a)
    for d in range(-4, 5):
        for e in range(-(4 - abs(d)), 5 - abs(d)):
            px[m + d, 4 + e] = (r, g, b, 255)
    return img


def arrow(w_units, h_units, color):
    """A pixel-art chevron trail pointing right (three chevrons fading in)."""
    w, h = int(w_units * PPU), int(h_units * PPU)
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    px = img.load()
    r, g, b = color
    n = 3
    cw = w // n
    for k in range(n):
        a = int(90 + 165 * (n - k) / n)
        x0 = k * cw
        for y in range(h):
            dy = abs(y - (h - 1) / 2)
            xc = x0 + int(cw * 0.25 + dy * 0.9)
            for t in range(max(2, cw // 6)):
                x = xc + t
                if x0 <= x < x0 + cw and 0 <= x < w:
                    px[x, y] = (r, g, b, a)
    # drawn as "<" with the brightest on the right: mirror to get ">" brightest at the tip
    return img.transpose(Image.FLIP_LEFT_RIGHT)


# ---------------------------------------------------------------- big pictures

def panorama(with_logo=True):
    """The main menu scene, frozen: the three territories under the Presences."""
    import menu3
    import presences
    L = {}
    L["sky"] = menu3.sky()
    L["far"], L["far_glow"], _ = menu3.far_layer()
    L["mid"], L["mid_glow"], _ = menu3.mid_layer()
    L["front"], L["front_glow"], _, flames = menu3.front_layer()
    L["crescent"] = menu3.crescent()
    L["fire"] = menu3.fire_frames()
    L["clouds"] = menu3.cloud_sheet()
    L["mist"] = menu3.mist()
    L["glow_white"] = menu3.white_glow()
    L["logo"] = menu3.tri_logo()
    img = Image.new("RGBA", (menu3.PW, menu3.PH))
    img.alpha_composite(L["sky"])

    def glow_at(x, y, size, color, alpha):
        g = L["glow_white"].resize((size, size))
        px = g.load()
        for yy in range(size):
            for xx in range(size):
                px[xx, yy] = color + (int(px[xx, yy][3] * alpha),)
        img.alpha_composite(g, (int(x - size / 2), int(y - size / 2)))

    dawn_img, dawn_glow, _ = presences.dawn()
    dusk_img, dusk_glow, _ = presences.dusk()
    glow_at(92, 54, 130, (255, 235, 150), 0.45)
    img.alpha_composite(presences.glyph_ring(), (42, 8))
    img.alpha_composite(dawn_img, (18, 16))
    img.alpha_composite(dawn_glow, (18, 16))
    glow_at(435, 54, 160, (255, 56, 30), 0.45)
    img.alpha_composite(presences.eclipse(), (387, 6))
    img.alpha_composite(dusk_img, (360, 12))
    img.alpha_composite(dusk_glow, (360, 12))
    glow_at(300, 30, 70, (190, 140, 255), 0.5)
    img.alpha_composite(L["crescent"], (280, 10))
    cl = L["clouds"]
    for i, (x, y) in enumerate(((20, 70), (110, 52), (200, 64), (400, 82))):
        img.alpha_composite(cl.crop((0, 26 * (i % 3), 64, 26 * (i % 3) + 26)), (x, y))
    img.alpha_composite(L["far"], (0, 100))
    img.alpha_composite(L["far_glow"], (0, 100))
    img.alpha_composite(L["mist"], (0, 196))
    img.alpha_composite(L["mid"], (0, 150))
    img.alpha_composite(L["mid_glow"], (0, 150))
    img.alpha_composite(L["front"], (0, 200))
    img.alpha_composite(L["front_glow"], (0, 200))
    fire = L["fire"]
    for i, (x, y) in enumerate(flames):
        img.alpha_composite(fire.crop(((i % 4) * 12, 0, (i % 4) * 12 + 12, 20)), (x - 6, 200 + y - 19))
    if with_logo:
        lg = L["logo"]
        lw = 300
        lh = int(lg.size[1] * lw / lg.size[0])
        img.alpha_composite(lg.resize((lw, lh), Image.NEAREST), ((menu3.PW - lw) // 2, 40))
    return img


def bordered(img, colors=(TURQUOISE, VIOLET, SCARLET), width=2):
    """Tri-color border: turquoise on the left third, violet in the middle, scarlet on the right."""
    w, h = img.size
    out = img.copy()
    px = out.load()
    for x in range(w):
        t = x / (w - 1)
        if t < 1 / 3:
            c = colors[0]
        elif t < 2 / 3:
            c = colors[1]
        else:
            c = colors[2]
        for k in range(width):
            px[x, k] = c + (255,)
            px[x, h - 1 - k] = c + (255,)
    for y in range(h):
        for k in range(width):
            px[k, y] = colors[0] + (255,)
            px[w - 1 - k, y] = colors[2] + (255,)
    return out


def welcome_banner():
    pano = panorama(True).crop((20, 0, 500, 270))  # 480 x 270, 16:9
    return bordered(pano)


def territory(which):
    """One third of the landscape, without sky: 'seleniens' (left), 'croissant' (middle), 'legion' (right)."""
    pano = panorama(False)
    x0 = {"seleniens": 0, "croissant": 173, "legion": 346}[which]
    return pano.crop((x0, 140, x0 + 174, 270))


def fade_edges(img, top=0.35, sides=0.12):
    w, h = img.size
    out = img.copy()
    px = out.load()
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            f = 1.0
            if y < top * h:
                f *= y / (top * h)
            sx = min(x, w - 1 - x) / (sides * w)
            if sx < 1:
                f *= sx
            px[x, y] = (r, g, b, int(a * max(0.0, min(1.0, f))))
    return out


def tier_icons():
    """The six tier badges of the Paliers font, one 16x16 icon each."""
    sheet = Image.open(os.path.join(ROOT, "src", "main", "resources", "assets", "paliers", "textures", "font", "badges.png")).convert("RGBA")
    names = ["debutant", "aventurier", "expert", "maitre", "legende", "mystere"]
    out = {}
    for i, n in enumerate(names):
        out["tier_" + n] = sheet.crop((i * 16, 0, i * 16 + 16, 16))
    return out


def menu_icon():
    return Image.open(os.path.join(ROOT, "behemoon-menu", "src", "main", "resources", "assets", "behemoon_menu", "textures", "gui", "icon.png")).convert("RGBA")


def eclipse():
    import presences
    return presences.eclipse()


def crescent():
    import menu3
    return menu3.crescent()


# ---------------------------------------------------------------- screenshots

def framed_shot(path, accent, out_w=640, out_h=360):
    """A player screenshot, cropped to 16:9, scaled, with a 3 px border in the chapter's accent color."""
    img = Image.open(path).convert("RGBA")
    w, h = img.size
    target = 16 / 9
    if w / h > target:
        nw = int(h * target)
        img = img.crop(((w - nw) // 2, 0, (w - nw) // 2 + nw, h))
    else:
        nh = int(w / target)
        img = img.crop((0, (h - nh) // 2, w, (h - nh) // 2 + nh))
    img = img.resize((out_w, out_h), Image.LANCZOS)
    d = ImageDraw.Draw(img)
    for k in range(3):
        d.rectangle((k, k, out_w - 1 - k, out_h - 1 - k), outline=accent + (255,))
    return img
