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

def frame(w_units, h_units, color, fill_alpha=150, border_alpha=220, corner=4):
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
                a = int(fill_alpha * (1.0 - 0.25 * y / h))
                px[x, y] = (10 + r // 9, 6 + g // 9, 14 + b // 9, a)
    # small diamond studs in the middle of the top and bottom edges
    for yy in (1, h - 2):
        mx = w // 2
        for d in range(-3, 4):
            for e in range(-(3 - abs(d)), 4 - abs(d)):
                if 0 <= yy + e < h:
                    px[mx + d, yy + e] = (min(255, r + 60), min(255, g + 60), min(255, b + 60), 255)
    return img


def label(text, color):
    """A mod's name in chunky pixel letters (same in every language), with a dark outline."""
    from PIL import ImageFont
    try:
        font = ImageFont.load_default(size=13)
    except TypeError:                       # old Pillow
        font = ImageFont.load_default()
    x0, y0, x1, y1 = font.getbbox(text)
    w, h = int(x1 - x0) + 30, int(y1 - y0) + 8      # roomy: pixel letters can be wider than announced
    mask = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(mask)
    d.fontmode = "1"
    d.text((2 - x0, 2 - y0), text, font=font, fill=255)
    d.text((3 - x0, 2 - y0), text, font=font, fill=255)   # bold
    bx = mask.getbbox()
    mask = mask.crop((bx[0] - 1, bx[1] - 1, bx[2] + 1, bx[3] + 1))
    w, h = mask.size
    img = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    m, px = mask.load(), img.load()
    for y in range(h):
        for x in range(w):
            if m[x, y] > 127:
                t = 1 - y / h
                px[x, y] = tuple(min(255, int(c + (255 - c) * (0.15 + 0.45 * t))) for c in color) + (255,)
            elif any(0 <= x + i < w and 0 <= y + j < h and m[x + i, y + j] > 127 for i in (-1, 0, 1) for j in (-1, 0, 1)):
                px[x, y] = (12, 7, 18, 230)
    return img.resize((w * 3, h * 3), Image.NEAREST)


def hint(color):
    """The "?" badge: hover it to read why this mod is advised."""
    pat = ["..####..", ".#oooo#.", "#oo##oo#", "#o#..#o#", ".#..#oo#", "...#oo#.", "...#o#..", "....#...", "...#o#..", "....#..."]
    img = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse((0, 0, 17, 17), fill=(16, 9, 24, 235), outline=color + (255,))
    for y, row in enumerate(pat):
        for x, c in enumerate(row):
            if c == "o":
                img.putpixel((x + 5, y + 4), (255, 255, 255, 255))
            elif c == "#":
                img.putpixel((x + 5, y + 4), tuple(v // 2 for v in color) + (255,))
    return img.resize((72, 72), Image.NEAREST)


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


def divider(w_units, color, diamond=True):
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
    if diamond:
        for d in range(-4, 5):
            for e in range(-(4 - abs(d)), 5 - abs(d)):
                px[m + d, 4 + e] = (r, g, b, 255)
    else:
        for x in range(w):
            fade = min(1.0, min(x, w - 1 - x) / (w * 0.08))
            for yy, a in ((3, 90), (4, 220), (5, 90)):
                px[x, yy] = (r, g, b, int(a * fade))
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
    names = ["debutant", "aventurier", "expert", "maitre", "legende", "mystere", "heros"]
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
    """A player screenshot with a 3 px border in the chapter's accent color.
    Close to 16:9: cropped to 16:9. Otherwise (a menu, a GUI): kept whole, scaled to out_w."""
    img = Image.open(path).convert("RGBA")
    w, h = img.size
    target = 16 / 9
    if abs(w / h - target) > 0.25:
        out_h = int(out_w * h / w)
        img = img.resize((out_w, out_h), Image.LANCZOS)
        d = ImageDraw.Draw(img)
        for k in range(3):
            d.rectangle((k, k, out_w - 1 - k, out_h - 1 - k), outline=accent + (255,))
        return img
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


# ---------------------------------------------------------------- wallpapers (FTB Quests theme backgrounds, 480x270)

WW, WH = 480, 270
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]


def dim(img, factor=0.55, vignette=0.55):
    """Darken a wallpaper so quests stay readable, with a soft dithered vignette."""
    w, h = img.size
    out = img.convert("RGBA").copy()
    px = out.load()
    for y in range(h):
        for x in range(w):
            r, g, b, a = px[x, y]
            dx = (x - w / 2) / (w / 2)
            dy = (y - h / 2) / (h / 2)
            v = min(1.0, (dx * dx * 0.7 + dy * dy) ** 0.5)
            f = factor * (1 - vignette * v ** 2.2)
            f += (BAYER[y % 4][x % 4] / 16 - 0.5) * 0.03
            px[x, y] = (int(r * f), int(g * f), int(b * f), 255)
    return out


def sky_gradient(top, bottom, w=WW, h=WH):
    img = Image.new("RGBA", (w, h))
    px = img.load()
    for y in range(h):
        for x in range(w):
            t = y / (h - 1) + (BAYER[y % 4][x % 4] / 16 - 0.5) * 0.06
            t = max(0.0, min(1.0, t))
            t = round(t * 10) / 10  # banding, pixel-art style
            px[x, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3)) + (255,)
    return img


def stars(img, n, seed, colors=((210, 200, 240), (150, 230, 215), (220, 170, 255)), ymax=None):
    rng = random.Random(seed)
    px = img.load()
    w, h = img.size
    ymax = ymax or h
    for _ in range(n):
        x, y = rng.randrange(w), rng.randrange(ymax)
        c = rng.choice(colors)
        px[x, y] = c + (255,)
        if rng.random() < 0.08 and 1 <= x < w - 1 and 1 <= y < h - 1:
            for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                px[x + dx, y + dy] = tuple(v // 2 for v in c) + (255,)


def disc(img, cx, cy, r, color, alpha=255):
    px = img.load()
    w, h = img.size
    for y in range(max(0, int(cy - r - 1)), min(h, int(cy + r + 2))):
        for x in range(max(0, int(cx - r - 1)), min(w, int(cx + r + 2))):
            if (x - cx) ** 2 + (y - cy) ** 2 <= r * r:
                base = px[x, y]
                a = alpha / 255
                px[x, y] = tuple(int(base[i] * (1 - a) + color[i] * a) for i in range(3)) + (255,)


def glow(img, cx, cy, r, color, strength=0.6):
    px = img.load()
    w, h = img.size
    for y in range(max(0, int(cy - r)), min(h, int(cy + r))):
        for x in range(max(0, int(cx - r)), min(w, int(cx + r))):
            d = math.hypot(x - cx, y - cy) / r
            if d < 1:
                a = (1 - d) ** 2 * strength
                a = round((a + (BAYER[y % 4][x % 4] / 16 - 0.5) * 0.12) * 8) / 8
                a = max(0.0, min(1.0, a))
                base = px[x, y]
                px[x, y] = tuple(min(255, int(base[i] + color[i] * a)) for i in range(3)) + (255,)


def behemoth_moon(img, cx, cy, r):
    """The Behemoth Moon: violet disc, scarlet rim, darker 'wound' craters."""
    glow(img, cx, cy, r * 3.2, (120, 40, 160), 0.55)
    glow(img, cx, cy, r * 1.8, (200, 60, 90), 0.35)
    disc(img, cx, cy, r + 1, (255, 90, 79))
    disc(img, cx, cy, r, (150, 80, 205))
    rng = random.Random(3)
    for _ in range(9):
        a = rng.random() * math.tau
        d = rng.random() * r * 0.7
        disc(img, cx + math.cos(a) * d, cy + math.sin(a) * d, rng.uniform(r * 0.05, r * 0.13), (128, 66, 186))
    # the wound: a scarlet crack across the disc
    px = img.load()
    x, y = cx - r * 0.55, cy - r * 0.25
    rng = random.Random(9)
    for i in range(int(r * 1.2)):
        x += 1
        y += rng.choice((-1, 0, 0, 1)) * 0.6 + 0.25
        for k in (0, 1):
            xi, yi = int(x), int(y) + k
            if (xi - cx) ** 2 + (yi - cy) ** 2 < r * r:
                px[xi, yi] = (255, 120, 90, 255) if k == 0 else (190, 40, 70, 255)


def island(img, cx, top, w, h, stone=(58, 48, 74), grass=None, seed=0):
    """A small floating rock: flat top, jagged underside."""
    rng = random.Random(seed)
    px = img.load()
    W, H = img.size
    for x in range(int(cx - w / 2), int(cx + w / 2)):
        t = abs(x - cx) / (w / 2)
        depth = int(h * (1 - t ** 1.6) + rng.randint(-1, 1))
        for y in range(top, top + max(2, depth)):
            if 0 <= x < W and 0 <= y < H:
                shade = 1.0 - 0.45 * (y - top) / max(1, h)
                if x < cx - w / 2 + 2:
                    shade *= 0.8
                px[x, y] = tuple(int(c * shade) for c in stone) + (255,)
        if grass and 0 <= x < W:
            for y in (top - 1, top):
                if 0 <= y < H:
                    px[x, y] = grass + (255,)


def crystal(img, cx, base, h, color):
    px = img.load()
    for y in range(h):
        half = int((1 - abs(y - h * 0.6) / (h * 0.6)) * 3) if y < h * 0.6 else int((1 - (y - h * 0.6) / (h * 0.4)) * 3)
        half = max(0, half)
        for x in range(-half, half + 1):
            yy = base - h + y
            light = x <= 0
            c = color if light else tuple(int(v * 0.7) for v in color)
            px[int(cx + x), yy] = c + (255,)
    glow(img, cx, base - h * 0.5, h * 2.2, color, 0.45)


def wall_welcome():
    pano = panorama(False)
    crop = pano.crop((20, 0, 500, 270))
    return dim(crop, 0.62, 0.5)


def wall_tiers():
    """An ascent: five floating platforms in the tier colors climbing toward the Behemoth Moon, a sixth in the haze."""
    img = sky_gradient((16, 8, 30), (40, 18, 52))
    stars(img, 260, 21, ymax=200)
    behemoth_moon(img, 392, 58, 30)
    # distant mountains
    px = img.load()
    rng = random.Random(4)
    hgt = 210
    for x in range(WW):
        hgt += rng.choice((-1, 0, 0, 1))
        hgt = max(196, min(226, hgt))
        for y in range(hgt, WH):
            px[x, y] = (24, 14, 34, 255)
    steps = [("debutant", GREEN, 50, 222), ("aventurier", (90, 180, 255), 122, 190), ("expert", (224, 112, 255), 194, 158),
             ("maitre", GOLD, 264, 126), ("legende", SCARLET, 330, 96)]
    for i, (_, color, x, top) in enumerate(steps):
        island(img, x, top, 64, 26, grass=tuple(int(c * 0.6) for c in color), seed=i)
        # two small pillars framing the crystal
        for dx in (-18, 18):
            for y in range(top - 9, top):
                px[x + dx, y] = (86, 72, 104, 255)
                px[x + dx + 1, y] = (60, 50, 76, 255)
            px[x + dx, top - 10] = tuple(min(255, c) for c in color) + (255,)
        crystal(img, x, top - 1, 20, color)
    # the hidden sixth step, faint, below the moon
    ghost = Image.new("RGBA", (WW, WH), (0, 0, 0, 0))
    island(ghost, 392, 104, 44, 16, stone=(80, 60, 110), seed=9)
    a = ghost.split()[3].point(lambda v: v * 90 // 255)
    ghost.putalpha(a)
    img.alpha_composite(ghost)
    # faint dotted path between steps
    for (_, _, x1, t1), (_, _, x2, t2) in zip(steps, steps[1:]):
        for k in range(0, 20):
            t = k / 20
            xx = int(x1 + 30 + (x2 - x1 - 60) * t)
            yy = int(t1 - 8 + (t2 - t1) * t - math.sin(t * math.pi) * 10)
            if k % 3 == 0:
                px[xx, yy] = (200, 180, 230, 255)
    return dim(img, 0.72, 0.45)


def wall_moon():
    """The lore tab: the wounded moon between the two Presences."""
    import presences
    img = sky_gradient((10, 6, 20), (34, 12, 40))
    stars(img, 320, 33)
    behemoth_moon(img, WW // 2, 62, 36)
    dawn, dawn_glow, _ = presences.dawn()
    dusk, dusk_glow, _ = presences.dusk()

    def ghostly(layer, glow_layer, x, y, tint, alpha):
        g = Image.new("RGBA", (WW, WH), (0, 0, 0, 0))
        g.alpha_composite(layer, (x, y))
        g.alpha_composite(glow_layer, (x, y))
        px = g.load()
        for yy in range(WH):
            for xx in range(WW):
                r, gg, b, a = px[xx, yy]
                if a:
                    px[xx, yy] = (int(r * 0.5 + tint[0] * 0.5), int(gg * 0.5 + tint[1] * 0.5), int(b * 0.5 + tint[2] * 0.5),
                                  int(a * alpha))
        img.alpha_composite(g)

    glow(img, 70, 110, 120, (255, 220, 140), 0.25)
    glow(img, 410, 110, 120, (255, 60, 40), 0.25)
    ghostly(dawn, dawn_glow, -6, 40, TURQUOISE, 0.55)
    ghostly(dusk, dusk_glow, 330, 34, SCARLET, 0.55)
    # three lands at the bottom, one color each
    px = img.load()
    rng = random.Random(8)
    hgt = 236
    for x in range(WW):
        hgt += rng.choice((-1, 0, 0, 1))
        hgt = max(226, min(248, hgt))
        c = TURQUOISE if x < 160 else (VIOLET if x < 320 else SCARLET)
        for y in range(hgt, WH):
            k = 0.18 if y > hgt else 0.5
            px[x, y] = tuple(int(v * k) for v in c) + (255,)
    return dim(img, 0.7, 0.4)


def wall_first_steps():
    pano = panorama(False)
    crop = pano.crop((0, 132, 240, 267)).resize((WW, WH), Image.NEAREST)
    return dim(crop, 0.55, 0.5)


def wall_default():
    img = sky_gradient((14, 8, 24), (28, 14, 40))
    stars(img, 300, 5)
    glow(img, 400, 50, 60, (150, 80, 205), 0.4)
    disc(img, 400, 50, 9, (190, 150, 240))
    disc(img, 404, 47, 8, (28, 14, 40))  # crescent cut
    return dim(img, 0.85, 0.35)


def panel_tile():
    """Background of the quest window and menus: plain, very dark, faint dither."""
    img = Image.new("RGBA", (32, 32))
    px = img.load()
    for y in range(32):
        for x in range(32):
            v = BAYER[y % 4][x % 4]
            px[x, y] = ((22, 14, 32) if v < 3 else (19, 12, 28)) + (255,)
    return img


def sun_ring_icon():
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - 7.5, y - 7.5)
            if 5.2 < d < 7.2:
                px[x, y] = (255, 215, 110, 255) if (x + y) % 3 else (255, 245, 190, 255)
            elif d < 3.2:
                px[x, y] = (110, 235, 210, 255)
    return img


def mystery_icon(main, light, dark):
    """A 16x16 question mark in a civilization's colors (placeholder until its own item exists)."""
    rows = [
        "................",
        ".....######.....",
        "....##LLLL##....",
        "...##L....M##...",
        "...##......##...",
        "...........##...",
        "..........##....",
        ".........##.....",
        "........##......",
        ".......##.......",
        ".......##.......",
        "................",
        ".......##.......",
        ".......##.......",
        "................",
        "................",
    ]
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == "#":
                px[x, y] = main + (255,)
            elif ch == "L":
                px[x, y] = light + (255,)
            elif ch == "M":
                px[x, y] = dark + (255,)
    # dark outline
    out = img.copy()
    po = out.load()
    for y in range(16):
        for x in range(16):
            if px[x, y][3] == 0:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + dx, y + dy
                    if 0 <= xx < 16 and 0 <= yy < 16 and px[xx, yy][3]:
                        po[x, y] = dark + (255,)
                        break
    return out


def tinted(img, rgb, strength=0.42):
    """The same landscape in the light of another color."""
    import numpy as np
    a = np.asarray(img.convert("RGB")).astype("float32")
    light = a @ np.array([0.3, 0.59, 0.11], dtype="float32")
    target = light[..., None] * np.array(rgb, dtype="float32") / max(1.0, 0.3 * rgb[0] + 0.59 * rgb[1] + 0.11 * rgb[2])
    out = a * (1 - strength) + target * strength
    return Image.fromarray(np.clip(out, 0, 255).astype("uint8"), "RGB")
