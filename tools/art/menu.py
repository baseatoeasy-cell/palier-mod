"""Behemoon main menu art: layers of a night scene under the Behemoth Moon (pixel art, tileable horizontally),
the logo, the Cumulus menu icon, the button icons and the menu backgrounds (options screens).

usage: python3 menu.py <textures dir> [preview.png]
Everything is drawn for a 270-pixel-high canvas (scaled to the screen height in game).
"""
import math
import os
import random
import sys

from PIL import Image, ImageFilter

sys.path.insert(0, os.path.dirname(__file__))
import logo as logo_gen  # noqa: E402

BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]
W = 512  # tile width of the scrolling layers


def clamp(v, lo=0, hi=255):
    return max(lo, min(hi, int(round(v))))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


def ramp(colors, t, x, y):
    """Dithered pick in a palette ramp (t in 0..1)."""
    t = max(0.0, min(0.9999, t))
    pos = t * (len(colors) - 1)
    i = int(pos)
    f = pos - i
    threshold = (BAYER[y % 4][x % 4] + 0.5) / 16
    return colors[i + 1] if f > threshold else colors[i]


class PNoise:
    """Value noise, periodic along x (period in pixels), smooth (cosine) interpolation."""

    def __init__(self, seed, period, cell):
        self.rng = random.Random(seed)
        self.cell = cell
        self.nx = max(1, period // cell)
        self.vals = {}

    def v(self, ix, iy):
        key = (ix % self.nx, iy)
        if key not in self.vals:
            self.vals[key] = self.rng.random()
        return self.vals[key]

    def __call__(self, x, y=0.0):
        fx, fy = x / self.cell, y / self.cell
        ix, iy = math.floor(fx), math.floor(fy)
        tx, ty = fx - ix, fy - iy
        sx = (1 - math.cos(tx * math.pi)) / 2
        sy = (1 - math.cos(ty * math.pi)) / 2
        a = self.v(ix, iy) * (1 - sx) + self.v(ix + 1, iy) * sx
        b = self.v(ix, iy + 1) * (1 - sx) + self.v(ix + 1, iy + 1) * sx
        return a * (1 - sy) + b * sy


def fbm(noises, x, y=0.0):
    total, amp, norm = 0.0, 1.0, 0.0
    for n in noises:
        total += n(x, y) * amp
        norm += amp
        amp *= 0.5
    return total / norm


def octaves(seed, period, cells):
    return [PNoise(seed + i * 7, period, c) for i, c in enumerate(cells)]


# ---------------------------------------------------------------------------------------------------- moon

MOON_RAMP = [(46, 6, 40), (84, 10, 60), (128, 18, 82), (172, 32, 110), (214, 58, 138), (240, 98, 168), (255, 150, 205)]
VEIN = (255, 196, 232)
VEIN_SOFT = (255, 95, 174)


def moon(size=128, radius=54, seed=7):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    p = img.load()
    rng = random.Random(seed)
    c = size / 2
    noise = [PNoise(seed + i, 4096, cell) for i, cell in enumerate((22, 11, 5))]
    craters = [(rng.uniform(-0.75, 0.75), rng.uniform(-0.75, 0.75), rng.uniform(0.07, 0.2)) for _ in range(9)]
    light = (0.55, -0.45, 0.70)
    ln = math.sqrt(sum(v * v for v in light))
    light = tuple(v / ln for v in light)

    # glowing veins: random walks from a few roots
    veins = set()
    for _ in range(5):
        x, y = c + rng.uniform(-20, 20), c + rng.uniform(-20, 20)
        ang = rng.uniform(0, math.tau)
        for _ in range(rng.randint(28, 60)):
            veins.add((int(x), int(y)))
            ang += rng.uniform(-0.7, 0.7)
            x += math.cos(ang)
            y += math.sin(ang)
            if rng.random() < 0.06:  # small branch
                bx, by, ba = x, y, ang + rng.choice((-1, 1)) * 1.1
                for _ in range(rng.randint(5, 14)):
                    veins.add((int(bx), int(by)))
                    ba += rng.uniform(-0.5, 0.5)
                    bx += math.cos(ba)
                    by += math.sin(ba)

    for y in range(size):
        for x in range(size):
            dx, dy = (x + 0.5 - c) / radius, (y + 0.5 - c) / radius
            d2 = dx * dx + dy * dy
            if d2 > 1.0:
                continue
            z = math.sqrt(1 - d2)
            lam = max(0.0, dx * light[0] + dy * light[1] + z * light[2])
            t = 0.22 + 0.62 * lam
            t += (fbm(noise, x * 3, y * 3) - 0.5) * 0.35
            for cx, cy, cr in craters:
                ddx, ddy = dx - cx, dy - cy
                dd = math.sqrt(ddx * ddx + ddy * ddy)
                if dd < cr:
                    t -= 0.16 * (1 - dd / cr)
                    # lit rim on the side facing the light
                    if dd > cr * 0.72 and (ddx * light[0] + ddy * light[1]) < 0:
                        t += 0.12
            if d2 > 0.86:  # glowing atmosphere at the edge
                t += (d2 - 0.86) * 1.6
            col = ramp(MOON_RAMP, t, x, y)
            if (x, y) in veins:
                col = VEIN if lam > 0.25 else VEIN_SOFT
            elif any((x + ox, y + oy) in veins for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1))):
                col = mix(col, VEIN_SOFT, 0.45)
            p[x, y] = col + (255,)
    return img


def glow(size=256, color=(255, 60, 160), power=2.2, strength=0.9):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    p = img.load()
    c = size / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x + 0.5 - c, y + 0.5 - c) / c
            if d < 1:
                a = (1 - d) ** power * strength
                p[x, y] = color + (clamp(a * 255),)
    return img


# ---------------------------------------------------------------------------------------------------- clouds / fog

def clouds(h=96, seed=11, base=(34, 12, 52), lit=(168, 52, 138), mid=(64, 20, 84), density=0.52):
    """Broken puffs, darker on top, lit from below by the moon."""
    img = Image.new("RGBA", (W, h), (0, 0, 0, 0))
    p = img.load()
    shape = octaves(seed, W, (48, 24, 12, 6))
    band = octaves(seed + 50, W, (128, 64))
    gaps = octaves(seed + 90, W, (96, 32))

    def dens(x, y):
        center = h * (0.3 + 0.4 * fbm(band, x))
        env = max(0.0, 1 - abs(y - center) / (h * 0.30))
        holes = fbm(gaps, x)
        return fbm(shape, x, y * 1.8) * env * (0.55 + holes)

    thr = density * 0.62
    for y in range(h):
        for x in range(W):
            v = dens(x, y)
            if v < thr:
                continue
            under = dens(x, y + 2) < thr
            over = dens(x, y - 2) < thr
            t = min(1.0, (v - thr) / 0.22)
            if under:
                col, alpha = lit, 210
            elif over:
                col, alpha = mix(base, mid, 0.3), 170
            else:
                col = ramp([mid, base], t, x, y)
                alpha = 190 if t > 0.3 else 150
            p[x, y] = col + (alpha,)
    return img


def fog(h=48, seed=21):
    img = Image.new("RGBA", (W, h), (0, 0, 0, 0))
    p = img.load()
    n = octaves(seed, W, (96, 48, 24))
    for y in range(h):
        env = math.sin(math.pi * y / (h - 1))
        for x in range(W):
            v = fbm(n, x, y * 2.2) * env
            level = 0
            if v > 0.42:
                level = 1
            if v > 0.52:
                level = 2
            if v > 0.6:
                level = 3
            if level:
                th = BAYER[y % 4][x % 4] / 16
                a = (40, 70, 100)[level - 1] if th < 0.9 else 0
                p[x, y] = (190, 104, 186, a)
    return img


# ---------------------------------------------------------------------------------------------------- silhouettes

def profile(seed, base, amp, cells, ridged=False):
    n = octaves(seed, W, cells)
    out = []
    for x in range(W):
        v = fbm(n, x)
        if ridged:
            v = 1 - abs(v * 2 - 1)
        out.append(base + amp * v)
    return out


def silhouette(h, heights, body, rim, rim2=None, fade_to=None, fade_rows=0):
    img = Image.new("RGBA", (W, h), (0, 0, 0, 0))
    p = img.load()
    for x in range(W):
        top = int(h - heights[x])
        right = heights[(x + 1) % W]
        left = heights[(x - 1) % W]
        facing = right < heights[x] - 0.2  # slope going down to the right: lit by the moon
        for y in range(max(0, top), h):
            col = body
            depth = y - top
            if depth == 0:
                col = rim if facing or left < heights[x] - 1.5 else mix(body, rim, 0.45)
            elif depth == 1 and facing and rim2:
                col = rim2
            if fade_to and y >= h - fade_rows:
                t = (y - (h - fade_rows)) / fade_rows
                if (BAYER[y % 4][x % 4] + 0.5) / 16 < t:
                    col = fade_to
            p[x, y] = col + (255,)
    return img


def put(p, x, y, col, h):
    x %= W
    if 0 <= y < h:
        p[x, y] = col + (255,)


def dead_tree(p, x, ground, h, rng, col, height):
    """Twisted dead tree: trunk then branches (recursive)."""
    def branch(bx, by, ang, length, depth):
        for _ in range(int(length)):
            put(p, int(round(bx)), int(round(by)), col, h)
            if depth == 0:
                put(p, int(round(bx)) + 1, int(round(by)), col, h)
            bx += math.cos(ang)
            by += math.sin(ang)
            ang += rng.uniform(-0.18, 0.18)
        if depth < 3 and length > 3:
            for _ in range(rng.randint(2, 3)):
                branch(bx, by, ang + rng.uniform(-0.9, 0.9), length * rng.uniform(0.45, 0.65), depth + 1)
    branch(x, ground, -math.pi / 2 + rng.uniform(-0.15, 0.15), height, 0)


def mountains(seed=3):
    h = 120
    heights = profile(seed, 24, 70, (128, 64, 24, 8), ridged=True)
    img = silhouette(h, heights, body=(44, 15, 64), rim=(168, 70, 160), rim2=(98, 36, 110),
                     fade_to=(62, 22, 80), fade_rows=26)
    p = img.load()
    # meteor beacon spire on the highest peak, its tip glowing
    peak = max(range(W), key=lambda i: heights[i])
    top = int(h - heights[peak])
    for y in range(top - 16, top + 1):
        for x in (peak - 1, peak, peak + 1) if y > top - 10 else (peak,):
            put(p, x, y, (30, 10, 44), h)
    for gx, gy, col in ((0, -17, (255, 220, 240)), (0, -18, (255, 95, 174)), (-1, -17, (255, 95, 174)),
                        (1, -17, (255, 95, 174)), (0, -16, (255, 95, 174))):
        put(p, peak + gx, top + gy, col, h)
    return img, (peak, top - 17)


def hills(seed=5):
    h = 100
    heights = profile(seed, 18, 40, (96, 48, 16))
    img = silhouette(h, heights, body=(24, 8, 36), rim=(118, 40, 112), rim2=(52, 16, 64))
    p = img.load()
    rng = random.Random(seed)
    for _ in range(14):
        x = rng.randrange(W)
        dead_tree(p, x, int(h - heights[x]) + 1, h, rng, (24, 8, 36), rng.randint(9, 20))
    # a ruined tower with a lit window
    tx = rng.randrange(40, W - 40)
    ground = int(h - heights[tx])
    for y in range(ground - 34, ground + 2):
        for x in range(tx - 5, tx + 6):
            put(p, x, y, (24, 8, 36), h)
    for x in range(tx - 6, tx + 7, 2):
        if rng.random() < 0.7:
            for y in range(ground - 38, ground - 34):
                put(p, x, y, (24, 8, 36), h)
    for x in range(tx - 1, tx + 1):
        for y in range(ground - 26, ground - 22):
            put(p, x, y, (255, 130, 190), h)
    for y in range(ground - 34, ground):  # rim light on the right side
        put(p, tx + 5, y, (118, 40, 112), h)
    return img


def ground(seed=9):
    h = 64
    heights = profile(seed, 14, 22, (64, 24, 8))
    img = silhouette(h, heights, body=(11, 4, 17), rim=(70, 22, 72))
    glow_img = Image.new("RGBA", (W, h), (0, 0, 0, 0))
    p = img.load()
    g = glow_img.load()
    rng = random.Random(seed)
    # grass tufts
    for _ in range(260):
        x = rng.randrange(W)
        top = int(h - heights[x])
        for i in range(rng.randint(2, 6)):
            put(p, x, top - i, (11, 4, 17), h)
    # behemoth crystals
    for _ in range(11):
        x = rng.randrange(W)
        top = int(h - heights[x]) + 2
        for k in range(rng.randint(1, 3)):
            ch = rng.randint(6, 13)
            lean = rng.uniform(-0.35, 0.35)
            cx = x + k * 3 - 3
            for i in range(ch):
                width = 2 if i < ch - 3 else 1
                for wx in range(width):
                    px = int(round(cx + lean * i)) + wx
                    col = (255, 95, 174) if wx == 0 else (200, 31, 105)
                    if i == ch - 1:
                        col = (255, 210, 235)
                    put(p, px, top - i, col, h)
                    if 0 <= top - i < h:
                        g[px % W, top - i] = (255, 80, 170, 255)
    # gold specks (shards)
    for _ in range(40):
        x = rng.randrange(W)
        y = int(h - heights[x]) + rng.randint(2, 10)
        put(p, x, y, (220, 180, 83) if rng.random() < 0.5 else (113, 63, 151), h)
    glow_img = glow_img.filter(ImageFilter.GaussianBlur(4))
    # keep the colour, boost the alpha of the blur
    gp = glow_img.load()
    for y in range(h):
        for x in range(W):
            r, gg, b, a = gp[x, y]
            if a:
                gp[x, y] = (255, 80, 170, clamp(a * 2.2))
    return img, glow_img


# ---------------------------------------------------------------------------------------------------- small pieces

def icon16():
    img = Image.new("RGBA", (16, 16), (12, 4, 22, 255))
    m = moon(16, 6.6, seed=3)
    img.alpha_composite(m, (0, 0))
    p = img.load()
    rng = random.Random(4)
    for _ in range(6):
        x, y = rng.randrange(16), rng.randrange(16)
        if p[x, y][:3] == (12, 4, 22):
            p[x, y] = (230, 200, 255, 255)
    return img


def button_icons():
    """24x12: globe (language) and person (accessibility), 12x12 each, white (tinted in game)."""
    img = Image.new("RGBA", (24, 12), (0, 0, 0, 0))
    p = img.load()
    globe = ["000111111000", "001101101100", "011001100110", "010001100010", "111111111111", "100001100001",
             "100001100001", "111111111111", "010001100010", "011001100110", "001101101100", "000111111000"]
    person = ["000011110000", "000011110000", "000011110000", "000000000000", "111111111111", "000011110000",
              "000011110000", "000011110000", "000110011000", "000110011000", "001100001100", "001100001100"]
    for oy, rows in ((0, globe),):
        pass
    for ox, rows in ((0, globe), (12, person)):
        for y, row in enumerate(rows):
            for x, ch in enumerate(row):
                if ch == "1":
                    p[ox + x, y] = (255, 255, 255, 255)
    return img


def stone_tile(seed, base, dark, vein, size=16):
    """Dark purple stone with pink veins (options screens background, drawn at 25 % in game)."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    p = img.load()
    n = [PNoise(seed + i, size, c) for i, c in enumerate((8, 4, 2))]
    for y in range(size):
        for x in range(size):
            t = fbm(n, x, y)
            p[x, y] = ramp([dark, base, mix(base, (255, 255, 255), 0.12)], t, x, y) + (255,)
    x, y = rng.randrange(size), 0
    for _ in range(size + 6):
        p[x % size, y % size] = vein + (255,)
        y += 1
        x += rng.choice((-1, 0, 0, 1))
    return img


def separator(color_top, color_bottom):
    img = Image.new("RGBA", (32, 2))
    p = img.load()
    for x in range(32):
        p[x, 0] = color_top + (255,)
        p[x, 1] = color_bottom + (255,)
    return img


# ---------------------------------------------------------------------------------------------------- main

def main():
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    layers = {}
    layers["moon"] = moon()
    layers["moon_glow"] = glow()
    layers["logo_glow"] = glow(256, (190, 80, 255), power=2.6, strength=0.7)
    layers["clouds_far"] = clouds(seed=11, base=(28, 10, 46), lit=(120, 40, 112), mid=(44, 16, 66), density=0.55)
    layers["clouds_near"] = clouds(seed=17, base=(36, 12, 54), lit=(196, 64, 150), mid=(70, 22, 88), density=0.5)
    layers["fog"] = fog()
    mnt, beacon = mountains()
    layers["mountains"] = mnt
    layers["hills"] = hills()
    layers["ground"], layers["ground_glow"] = ground()
    layers["icon"] = icon16()
    layers["button_icons"] = button_icons()
    layers["bg_regular"] = stone_tile(31, (128, 92, 150), (88, 58, 108), (255, 120, 200))
    layers["bg_dark"] = stone_tile(37, (104, 72, 124), (70, 44, 88), (220, 90, 170))
    layers["header_separator"] = separator((255, 95, 174), (40, 12, 50))
    layers["footer_separator"] = separator((40, 12, 50), (255, 95, 174))
    style = dict(stone=(150, 140, 168), glow=(255, 70, 170), cracks=6, chips=0.06, debris=5, moss=False, ring=True,
                 glow_strength=0.85, dark=0.10)
    layers["logo"] = logo_gen.render("BEHEMOON", style, seed=2026, moon_index=6)
    for name, img in layers.items():
        img.save(os.path.join(out, name + ".png"))
    print("beacon at", beacon, "logo", layers["logo"].size)

    if len(sys.argv) > 2:
        preview(layers, sys.argv[2])


def preview(L, path, w=480, h=270, t=0.0):
    """Rough still of the scene (the game animates it)."""
    img = Image.new("RGBA", (w, h))
    p = img.load()
    for y in range(h):
        col = mix((7, 3, 16), (30, 9, 50), min(1, y / (h * 0.55))) if y < h * 0.55 else \
            mix((30, 9, 50), (96, 20, 74), (y - h * 0.55) / (h * 0.45))
        for x in range(w):
            p[x, y] = col + (255,)
    rng = random.Random(1)
    for _ in range(90):
        x, y = rng.randrange(w), rng.randrange(int(h * 0.6))
        p[x, y] = (230, 210, 255, 255)
    mx, my = int(w * 0.70), int(h * 0.30)
    g = L["moon_glow"].resize((300, 300))
    img.alpha_composite(g, (mx - 150, my - 150))
    img.alpha_composite(L["moon"], (mx - 64, my - 64))
    img.alpha_composite(L["clouds_far"].crop((0, 0, w, 96)), (0, int(h * 0.18)))
    img.alpha_composite(L["mountains"].crop((40, 0, 40 + w, 120)), (0, h - 64 - 120 + 20))
    img.alpha_composite(L["clouds_near"].crop((100, 0, 100 + w, 96)), (0, int(h * 0.40)))
    img.alpha_composite(L["fog"].crop((0, 0, w, 48)), (0, h - 110))
    img.alpha_composite(L["hills"].crop((80, 0, 80 + w, 100)), (0, h - 64 - 100 + 34))
    img.alpha_composite(L["ground"].crop((10, 0, 10 + w, 64)), (0, h - 64))
    gl = L["ground_glow"].crop((10, 0, 10 + w, 64))
    img.alpha_composite(gl, (0, h - 64))
    lg = L["logo"]
    lw, lh = lg.size[0] // 2, lg.size[1] // 2
    img.alpha_composite(L["logo_glow"].resize((lw + 80, lh + 80)), (w // 2 - lw // 2 - 40, 14 - 40))
    img.alpha_composite(lg.resize((lw, lh), Image.NEAREST), (w // 2 - lw // 2, 14))
    # buttons
    for i, label in enumerate(("Solo", "Multijoueur", "Mods")):
        bx, by = w // 2 - 100, h // 4 + 48 + 24 * i
        for y in range(by, by + 20):
            for x in range(bx, bx + 200):
                edge = y in (by, by + 19) or x in (bx, bx + 199)
                p2 = (91, 58, 122, 255) if edge else (20, 10, 30, 200)
                img.putpixel((x, y), p2 if edge else tuple(mix(img.getpixel((x, y))[:3], p2[:3], 0.78)) + (255,))
    img.resize((w * 3, h * 3), Image.NEAREST).convert("RGB").save(path)


if __name__ == "__main__":
    main()
