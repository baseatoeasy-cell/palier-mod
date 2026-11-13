"""Behemoon main menu, three territories (left to right):
  Seleniens (green / turquoise, day, nature, white temple) | Peuple du Croissant (violet night, jagged mountains,
  battlefield) | Legion Ecarlate (red, fire, volcano, castle).
One panorama 520 x 270 "art pixels" per depth, with built-in transitions between the territories, plus the
sprites the game animates (sun, rays, crescent, red moon, flames, clouds, glows) and the tri-colour logo.

usage: python3 menu3.py <textures dir> [preview.png]
"""
import math
import os
import random
import sys

from PIL import Image, ImageFilter

sys.path.insert(0, os.path.dirname(__file__))
import logo as logo_gen  # noqa: E402
from menu import BAYER, PNoise, clamp, fbm, mix, ramp  # noqa: E402

PW, PH = 520, 270
B1, B2, T = 173, 347, 36  # territory borders and half-width of the transitions

# ------------------------------------------------------------------------------------------------ palettes

SEL = dict(sky_top=(40, 128, 156), sky_mid=(120, 200, 196), sky_low=(214, 240, 196),
           far=(104, 166, 156), far_rim=(226, 252, 236), mid=(54, 124, 84), mid_rim=(150, 220, 150),
           front=(34, 92, 54), front_rim=(104, 184, 104))
CRO = dict(sky_top=(12, 6, 30), sky_mid=(44, 18, 74), sky_low=(104, 46, 136),
           far=(74, 38, 106), far_rim=(196, 140, 255), mid=(42, 22, 64), mid_rim=(132, 80, 190),
           front=(26, 14, 40), front_rim=(96, 56, 140))
LEG = dict(sky_top=(30, 4, 8), sky_mid=(96, 16, 14), sky_low=(220, 74, 26),
           far=(62, 16, 14), far_rim=(255, 120, 44), mid=(32, 10, 10), mid_rim=(150, 40, 24),
           front=(18, 7, 7), front_rim=(120, 34, 18))


def smooth(e0, e1, x):
    t = max(0.0, min(1.0, (x - e0) / (e1 - e0)))
    return t * t * (3 - 2 * t)


def weights(x):
    wl = 1 - smooth(B1 - T, B1 + T, x)
    wr = smooth(B2 - T, B2 + T, x)
    return wl, max(0.0, 1 - wl - wr), wr


def blend(x, key, wobble=0.0):
    wl, wm, wr = weights(x + wobble)
    a, b, c = SEL[key], CRO[key], LEG[key]
    return tuple(clamp(a[i] * wl + b[i] * wm + c[i] * wr) for i in range(3))


def dither_pick(c1, c2, t, x, y):
    return c2 if t > (BAYER[y % 4][x % 4] + 0.5) / 16 else c1


# ------------------------------------------------------------------------------------------------ sky

def sky():
    img = Image.new("RGBA", (PW, PH))
    p = img.load()
    for y in range(PH):
        wob = 9 * math.sin(y / 21.0)
        for x in range(PW):
            t = y / (PH - 1)
            top, midc, low = blend(x, "sky_top", wob), blend(x, "sky_mid", wob), blend(x, "sky_low", wob)
            c = mix(top, midc, t / 0.55) if t < 0.55 else mix(midc, low, (t - 0.55) / 0.45)
            # quantize lightly with dithering for a pixel look
            q = []
            for v in c:
                f = v / 6.0
                lo = math.floor(f)
                q.append(clamp((lo + (1 if (f - lo) > (BAYER[y % 4][x % 4] + 0.5) / 16 else 0)) * 6))
            p[x, y] = tuple(q) + (255,)
    return img


# ------------------------------------------------------------------------------------------------ silhouettes

def profile(fn_left, fn_mid, fn_right):
    out = []
    for x in range(PW):
        wl, wm, wr = weights(x)
        out.append(fn_left(x) * wl + fn_mid(x) * wm + fn_right(x) * wr)
    return out


def paint_silhouette(h, heights, key_body, key_rim, fade_bottom=None):
    img = Image.new("RGBA", (PW, h), (0, 0, 0, 0))
    p = img.load()
    for x in range(PW):
        top = int(round(h - heights[x]))
        body = blend(x, key_body)
        rim = blend(x, key_rim)
        wl, wm, wr = weights(x)
        left_h, right_h = heights[max(0, x - 1)], heights[min(PW - 1, x + 1)]
        # light: from the sun (upper left) in the west, from the fires (right) in the east
        lit_from_left = left_h < heights[x] - 0.15
        lit_from_right = right_h < heights[x] - 0.15
        lit = (wl * lit_from_left + wr * lit_from_right + wm * (lit_from_left or lit_from_right)) > 0.45
        for y in range(max(0, top), h):
            d = y - top
            c = body
            if d == 0:
                c = rim if lit else mix(body, rim, 0.4)
            elif d == 1 and lit:
                c = mix(body, rim, 0.45)
            if fade_bottom is not None:
                f = max(0.0, (y - (h - fade_bottom[1])) / fade_bottom[1])
                if f > 0:
                    c = dither_pick(c, blend(x, fade_bottom[0]), f * 0.85, x, y)
            p[x, y] = c + (255,)
    return img


def put(p, w, h, x, y, c):
    if 0 <= x < w and 0 <= y < h:
        p[x, y] = c + (255,) if len(c) == 3 else c


def far_layer(seed=3):
    h = 130
    nl = [PNoise(seed, 4096, c) for c in (96, 40)]
    nm = [PNoise(seed + 10, 4096, c) for c in (56, 20, 8, 3)]
    nr = [PNoise(seed + 20, 4096, c) for c in (80, 30)]
    volcano_x = 470

    def left(x):
        return 22 + 30 * fbm(nl, x)

    def middle(x):
        v = fbm(nm, x)
        ridge = 1 - abs(v * 2 - 1)
        return 30 + 86 * ridge ** 1.4

    def right(x):
        base = 24 + 30 * fbm(nr, x)
        d = abs(x - volcano_x)
        cone = max(0, 96 - d * 1.35)
        if d < 7:  # crater
            cone -= (7 - d) * 1.6
        return max(base, cone)

    heights = profile(left, middle, right)
    img = paint_silhouette(h, heights, "far", "far_rim")
    # crags: darker streaks running down the slopes (middle and east)
    pc = img.load()
    rng_c = random.Random(seed + 77)
    for _ in range(140):
        x = rng_c.randrange(B1 - 20, PW)
        top = int(h - heights[x]) + rng_c.randint(3, 10)
        for i in range(rng_c.randint(4, 14)):
            y = top + i
            if 0 <= y < h and pc[x, y][3]:
                r, gg, b, a = pc[x, y]
                pc[x, y] = (int(r * 0.78), int(gg * 0.78), int(b * 0.78), a)
            x += rng_c.choice((0, 0, 1, -1))
            if not 0 <= x < PW:
                break
    p = img.load()
    # Selenian towers: white, turquoise conical roofs, a lit crystal on top
    glow = Image.new("RGBA", (PW, h), (0, 0, 0, 0))
    g = glow.load()
    for sx, sh, tw in ((30, 22, 2), (56, 34, 3), (82, 18, 2), (128, 28, 3)):
        base = int(h - heights[sx]) + 2
        top = base - sh
        for y in range(top, base):
            for xx in range(sx - tw, sx + tw + 1):
                put(p, PW, h, xx, y, (222, 238, 232) if xx < sx else (176, 206, 200))
        for wy in range(top + 4, base - 3, 6):
            put(p, PW, h, sx, wy, (90, 220, 210))
            put(g, PW, h, sx, wy, (90, 255, 230, 160))
        for i in range(tw * 3 + 2):
            half = max(0, tw + 1 - (i * (tw + 1)) // (tw * 3 + 2))
            for xx in range(sx - half, sx + half + 1):
                put(p, PW, h, xx, top - 1 - i, (70, 200, 190) if xx < sx else (40, 150, 150))
        tip = top - tw * 3 - 3
        put(p, PW, h, sx, tip, (170, 255, 240))
        put(g, PW, h, sx, tip, (130, 255, 235, 255))
    # volcano mouth
    vtop = int(h - heights[volcano_x])
    for dx in range(-5, 6):
        for dy in range(0, 3):
            put(p, PW, h, volcano_x + dx, vtop + dy, (255, 150, 60) if dy == 0 else (220, 70, 30))
            put(g, PW, h, volcano_x + dx, vtop + dy, (255, 120, 40, 255))
    return img, glow, (volcano_x, vtop)


def round_tree(p, w, h, x, ground, rng, size):
    trunk = (86, 58, 38)
    for y in range(ground - size, ground + 1):
        put(p, w, h, x, y, trunk)
    cy = ground - size - size // 2
    r = size * 0.75 + 2
    for yy in range(int(cy - r), int(cy + r) + 1):
        for xx in range(int(x - r), int(x + r) + 1):
            d = math.hypot(xx - x, (yy - cy) * 1.1)
            if d <= r + rng.uniform(-0.6, 0.6):
                lit = (xx - x) + (yy - cy) < -r * 0.3
                dark = (xx - x) + (yy - cy) > r * 0.5
                c = (120, 206, 140) if lit else ((44, 116, 76) if dark else (74, 164, 106))
                put(p, w, h, xx, yy, c)


def temple(p, g, w, h, x, ground):
    white, shade, dark = (232, 240, 236), (182, 206, 200), (120, 150, 150)
    # base steps
    for i, half in enumerate((18, 16, 14)):
        for xx in range(x - half, x + half + 1):
            put(p, w, h, xx, ground - i, white if i % 2 == 0 else shade)
    # columns
    for cx in (x - 12, x - 6, x + 6, x + 12):
        for y in range(ground - 22, ground - 2):
            put(p, w, h, cx, y, white)
            put(p, w, h, cx + 1, y, shade)
    # entablature + dome
    for xx in range(x - 15, x + 16):
        put(p, w, h, xx, ground - 23, white)
        put(p, w, h, xx, ground - 24, shade)
    for yy in range(0, 10):
        half = int(math.sqrt(max(0, 100 - (yy * 1.1) ** 2)) * 1.3)
        for xx in range(x - half, x + half + 1):
            put(p, w, h, xx, ground - 25 - yy, white if xx < x + half // 2 else shade)
    # crystal spire
    for yy in range(0, 9):
        half = 2 if yy < 5 else 1
        for xx in range(x - half, x + half + 1):
            c = (130, 255, 236) if xx <= x else (60, 200, 190)
            put(p, w, h, xx, ground - 36 - yy, c)
            put(g, w, h, xx, ground - 36 - yy, (110, 255, 230, 255))
    # door
    for yy in range(ground - 12, ground - 2):
        for xx in range(x - 2, x + 3):
            put(p, w, h, xx, yy, dark)


def banner(p, w, h, x, ground, rng):
    pole = (70, 52, 40)
    top = ground - rng.randint(22, 30)
    for y in range(top, ground + 1):
        put(p, w, h, x, y, pole)
    lean = rng.choice((-1, 1))
    for yy in range(top + 1, top + 12):
        for xx in range(1, 7):
            if yy - top > 9 and xx in (3, 4):  # notch
                continue
            c = (150, 70, 206) if xx < 5 else (110, 46, 160)
            put(p, w, h, x + xx * lean, yy + (1 if xx > 4 and yy % 3 == 0 else 0), c)
    # crescent emblem
    for (dx, dy) in ((3, 3), (2, 4), (2, 5), (3, 6), (4, 3)):
        put(p, w, h, x + dx * lean, top + dy, (238, 216, 255))


def castle(p, g, w, h, x, ground):
    wall, wall_l, roof, roof_l = (26, 9, 11), (56, 18, 18), (70, 12, 16), (130, 30, 26)
    window = (255, 170, 64)

    def rect(x0, y0, x1, y1, c):
        for yy in range(y0, y1 + 1):
            for xx in range(x0, x1 + 1):
                put(p, w, h, xx, yy, c)

    # curtain wall
    rect(x - 34, ground - 34, x + 30, ground, wall)
    for xx in range(x - 34, x + 31, 4):
        rect(xx, ground - 37, xx + 1, ground - 35, wall)
    # keep
    rect(x - 12, ground - 60, x + 10, ground - 34, wall)
    for xx in range(x - 12, x + 11, 4):
        rect(xx, ground - 63, xx + 1, ground - 61, wall)
    # towers with pointed roofs (left tall, right)
    for tx, top, tw in ((x - 36, ground - 70, 6), (x + 32, ground - 58, 5)):
        rect(tx - tw, top, tx + tw, ground, wall)
        for i in range(0, tw * 3):
            half = max(0, tw + 1 - i // 3)
            for xx in range(tx - half, tx + half + 1):
                put(p, w, h, xx, top - 1 - i, roof_l if xx < tx else roof)
        # banner tip
        put(p, w, h, tx, top - tw * 3 - 2, (255, 60, 40))
        put(p, w, h, tx + 1, top - tw * 3 - 2, (200, 30, 20))
    # rim light (fires below / right)
    for yy in range(ground - 60, ground):
        put(p, w, h, x + 10, yy, wall_l)
    for yy in range(ground - 34, ground):
        put(p, w, h, x + 30, yy, wall_l)
    # windows
    rnd = random.Random(5)
    spots = [(x - 6, ground - 52), (x + 3, ground - 52), (x - 2, ground - 44), (x - 36, ground - 60), (x - 36, ground - 48),
             (x + 32, ground - 48), (x - 24, ground - 24), (x + 18, ground - 24), (x - 10, ground - 22)]
    for wx, wy in spots:
        rect(wx, wy, wx + 1, wy + 2, window)
        for yy in range(wy, wy + 3):
            for xx in range(wx, wx + 2):
                put(g, w, h, xx, yy, (255, 150, 50, 255))
    # gate
    for yy in range(ground - 14, ground + 1):
        half = 4 if yy > ground - 11 else max(0, 4 - (ground - 11 - yy))
        for xx in range(x - 2 - half, x - 2 + half + 1):
            put(p, w, h, xx, yy, (90, 24, 12) if yy > ground - 3 else (14, 4, 6))
    return spots


def mid_layer(seed=5):
    h = 110
    n = [PNoise(seed, 4096, c) for c in (70, 24)]
    heights = profile(lambda x: 22 + 20 * fbm(n, x), lambda x: 16 + 9 * fbm(n, x + 300), lambda x: 18 + 12 * fbm(n, x + 600))
    img = paint_silhouette(h, heights, "mid", "mid_rim", fade_bottom=None)
    glow = Image.new("RGBA", (PW, h), (0, 0, 0, 0))
    p, g = img.load(), glow.load()
    rng = random.Random(seed)
    ground = lambda x: int(round(h - heights[x]))  # noqa: E731
    # Selenians: trees and the temple
    for x in sorted(rng.sample(range(6, 150), 13)):
        if abs(x - 104) < 26:
            continue
        round_tree(p, PW, h, x, ground(x) + 1, rng, rng.randint(5, 9))
    temple(p, g, PW, h, 104, ground(104) + 1)
    # Crescent people: standing stones and banners on the battlefield plateau
    for x in (196, 218, 300, 324):
        gy = ground(x) + 1
        hh = rng.randint(8, 14)
        for yy in range(gy - hh, gy + 1):
            for xx in (x, x + 1, x + 2):
                put(p, PW, h, xx, yy, (64, 44, 86) if xx == x else (44, 28, 62))
    for x in (236, 262, 284):
        banner(p, PW, h, x, ground(x) + 1, rng)
    # Scarlet legion: dead trees and the castle
    for x in (368, 388, 500):
        _dead(p, x, ground(x) + 1, h, rng)
    windows = castle(p, g, PW, h, 440, ground(440) + 1)
    return img, glow, windows


def _dead(p, x, ground, h, rng):
    col = (28, 10, 12)

    def branch(bx, by, ang, length, depth):
        for _ in range(int(length)):
            put(p, PW, h, int(round(bx)), int(round(by)), col)
            bx += math.cos(ang)
            by += math.sin(ang)
            ang += rng.uniform(-0.2, 0.2)
        if depth < 2 and length > 3:
            for _ in range(2):
                branch(bx, by, ang + rng.uniform(-0.9, 0.9), length * 0.55, depth + 1)
    branch(x, ground, -math.pi / 2, rng.randint(9, 14), 0)


def front_layer(seed=9):
    h = 70
    n = [PNoise(seed, 4096, c) for c in (60, 18, 6)]
    heights = profile(lambda x: 18 + 12 * fbm(n, x), lambda x: 14 + 10 * fbm(n, x + 200), lambda x: 16 + 12 * fbm(n, x + 400))
    img = paint_silhouette(h, heights, "front", "front_rim")
    glow = Image.new("RGBA", (PW, h), (0, 0, 0, 0))
    p, g = img.load(), glow.load()
    rng = random.Random(seed)
    ground = lambda x: int(round(h - heights[x]))  # noqa: E731
    # pond (west)
    pond = []
    cx, cy, rx, ry = 52, ground(52) + 14, 30, 6
    for yy in range(cy - ry, cy + ry + 1):
        for xx in range(cx - rx, cx + rx + 1):
            if ((xx - cx) / rx) ** 2 + ((yy - cy) / ry) ** 2 <= 1:
                t = (yy - (cy - ry)) / (2 * ry)
                put(p, PW, h, xx, yy, dither_pick((92, 196, 210), (50, 140, 170), t, xx, yy))
                pond.append((xx, yy))
    # grass blades + flowers (west), fading east
    for _ in range(420):
        x = rng.randrange(PW)
        wl, wm, wr = weights(x)
        top = ground(x)
        if wl > 0.3 and rng.random() < wl:
            for i in range(rng.randint(2, 6)):
                put(p, PW, h, x, top - i, (52, 128, 70) if i < 3 else (90, 176, 96))
            if rng.random() < 0.18:
                put(p, PW, h, x, top - 7, rng.choice(((255, 236, 120), (255, 160, 200), (210, 240, 255))))
        elif wm > 0.5:
            if rng.random() < 0.25:
                for i in range(rng.randint(1, 3)):
                    put(p, PW, h, x, top - i, (40, 24, 58))
        elif wr > 0.5 and rng.random() < 0.15:
            for i in range(rng.randint(2, 5)):  # charred spikes
                put(p, PW, h, x, top - i, (12, 4, 4))
    # battlefield: swords and spears stuck in the ground (middle)
    for x in (204, 228, 251, 279, 296, 318):
        gy = ground(x) + 2
        lean = rng.choice((-1, 0, 1))
        length = rng.randint(9, 14)
        for i in range(length):
            put(p, PW, h, x + (i * lean) // 5, gy - i, (170, 160, 184) if i > 2 else (90, 80, 100))
        guard_y = gy - length + 4
        if rng.random() < 0.6:
            for dx in (-2, -1, 1, 2):
                put(p, PW, h, x + ((length - 4) * lean) // 5 + dx, guard_y, (120, 90, 60))
    # violet crystals (middle)
    for x in (214, 266, 308, 242):
        gy = ground(x) + 2
        for k in range(rng.randint(2, 3)):
            ch = rng.randint(4, 9)
            for i in range(ch):
                px = x + k * 2 - 2 + (i // 4) * (1 if k % 2 else -1)
                c = (226, 170, 255) if i == ch - 1 else ((176, 110, 240) if k % 2 == 0 else (120, 64, 180))
                put(p, PW, h, px, gy - i, c)
                put(g, PW, h, px, gy - i, (180, 110, 255, 255))
    # lava cracks (east)
    flames = []
    for _ in range(9):
        x = rng.randrange(B2 + 20, PW - 4)
        y = ground(x) + rng.randint(4, 12)
        for _ in range(rng.randint(6, 16)):
            put(p, PW, h, x, y, (255, 140, 40))
            put(g, PW, h, x, y, (255, 110, 30, 255))
            x += rng.choice((-1, 1))
            y += rng.choice((-1, 0, 0, 1))
    for x in (372, 398, 421, 466, 489, 512, 384, 452):
        flames.append((x, ground(x) + 1))
    glow = glow.filter(ImageFilter.GaussianBlur(2.2))
    gp = glow.load()
    for y in range(h):
        for x in range(PW):
            r, gg, b, a = gp[x, y]
            if a:
                gp[x, y] = (r, gg, b, clamp(a * 2.6))
    return img, glow, pond, flames


# ------------------------------------------------------------------------------------------------ sprites

def white_glow(size=128):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    p = img.load()
    c = size / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x + 0.5 - c, y + 0.5 - c) / c
            if d < 1:
                p[x, y] = (255, 255, 255, clamp((1 - d) ** 2.2 * 255))
    return img


def sun(size=40):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    p = img.load()
    c = size / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x + 0.5 - c, y + 0.5 - c)
            if d <= 15:
                t = d / 15
                col = ramp([(255, 255, 236), (255, 246, 170), (255, 222, 110), (250, 190, 80)], t, x, y)
                p[x, y] = col + (255,)
    return img


def rays(size=128, count=12):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    p = img.load()
    c = size / 2
    for y in range(size):
        for x in range(size):
            dx, dy = x + 0.5 - c, y + 0.5 - c
            d = math.hypot(dx, dy) / c
            if d >= 1 or d < 0.18:
                continue
            ang = math.atan2(dy, dx)
            ray = (math.cos(ang * count) + 1) / 2
            ray = ray ** 6
            a = ray * (1 - d) ** 1.5 * 0.9
            if a > 0.02:
                p[x, y] = (255, 255, 255, clamp(a * 255))
    return img


def crescent(size=40):
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    p = img.load()
    c = size / 2
    for y in range(size):
        for x in range(size):
            d1 = math.hypot(x + 0.5 - c, y + 0.5 - c)
            d2 = math.hypot(x + 0.5 - c - 8, y + 0.5 - c + 5)
            if d1 <= 15 and d2 > 13:
                t = (d1 / 15) * 0.6 + (x / size) * 0.4
                p[x, y] = ramp([(250, 240, 255), (222, 196, 255), (176, 132, 240)], t, x, y) + (255,)
    return img


def red_moon(size=72, radius=30, seed=13):
    """Crimson moon with an angry face: slanted glowing eyes, jagged mouth."""
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    p = img.load()
    c = size / 2
    n = [PNoise(seed + i, 4096, cell) for i, cell in enumerate((12, 5))]
    ramp_c = [(60, 4, 8), (110, 10, 14), (166, 24, 22), (214, 54, 32), (246, 104, 56)]
    for y in range(size):
        for x in range(size):
            dx, dy = (x + 0.5 - c) / radius, (y + 0.5 - c) / radius
            d2 = dx * dx + dy * dy
            if d2 > 1:
                continue
            z = math.sqrt(1 - d2)
            lam = max(0.0, -0.35 * dx - 0.25 * dy + 0.85 * z)
            t = 0.22 + 0.62 * lam + (fbm(n, x * 3, y * 3) - 0.5) * 0.3
            col = None
            for side in (-1, 1):
                ex, ey = 0.34 * side, -0.14
                # slanted almond eye, lower towards the nose (angry)
                u = (dx - ex) / 0.2
                v = (dy - ey + (dx - ex) * 0.55 * side) / 0.075
                if u * u + v * v < 1:
                    t -= 0.6
                    if u * u + v * v < 0.3:
                        col = (255, 196, 70)  # glowing pupil
                # brow ridge above
                vb = (dy - ey + 0.13 + (dx - ex) * 0.75 * side) / 0.05
                if u * u + vb * vb < 1:
                    t += 0.25
            if 0.2 < dy < 0.34 and abs(dx) < 0.42:
                jag = 0.27 + (0.05 if int((dx + 1) * 14) % 2 else -0.04)
                if dy > jag - 0.06:
                    t -= 0.55
                    if abs(dy - jag) < 0.02:
                        col = (255, 120, 40)
            if d2 > 0.86:
                t += (d2 - 0.86) * 1.8
            p[x, y] = (col or ramp(ramp_c, t, x, y)) + (255,)
    return img


def mist(seed=31):
    """Low mist between the far mountains and the hills, coloured by territory (moved by the game)."""
    h = 40
    img = Image.new("RGBA", (PW, h), (0, 0, 0, 0))
    p = img.load()
    n = [PNoise(seed + i, 4096, c) for i, c in enumerate((60, 24, 10))]
    for y in range(h):
        env = math.sin(math.pi * y / (h - 1))
        for x in range(PW):
            v = fbm(n, x, y * 2.5) * env
            if v < 0.36:
                continue
            col = blend(x, "sky_low")
            col = mix(col, (255, 255, 255), 0.15)
            a = 70 if v < 0.46 else (110 if v < 0.56 else 150)
            p[x, y] = col + (a,)
    return img


def fire_frames(frames=4, w=12, h=20, seed=17):
    sheet = Image.new("RGBA", (w * frames, h), (0, 0, 0, 0))
    p = sheet.load()
    rng = random.Random(seed)
    cols = [(255, 250, 200), (255, 220, 90), (255, 150, 40), (230, 70, 20), (150, 24, 10)]
    for f in range(frames):
        n = [PNoise(seed + f * 31 + i, 4096, cell) for i, cell in enumerate((5, 3))]
        for y in range(h):
            for x in range(w):
                fy = 1 - y / (h - 1)  # 0 at bottom
                cx = (x + 0.5 - w / 2) / (w / 2)
                width = (1 - fy) ** 0.8 * (0.95 + 0.1 * math.sin(f * 1.7 + fy * 6))
                v = width - abs(cx) + (fbm(n, x * 4, y * 4 + f * 9) - 0.5) * 0.7
                if v > 0:
                    heat = min(1, v * 1.6 + (1 - fy) * 0.4)
                    p[f * w + x, y] = ramp(list(reversed(cols)), heat, x, y) + (255,)
    return sheet


def cloud_sheet(seed=23):
    w, h, n_var = 64, 26, 3
    sheet = Image.new("RGBA", (w, h * n_var), (0, 0, 0, 0))
    p = sheet.load()
    for v in range(n_var):
        rng = random.Random(seed + v)
        blobs = [(rng.uniform(12, 52), rng.uniform(12, 18), rng.uniform(6, 11)) for _ in range(6)]
        for y in range(h):
            for x in range(w):
                inside = any(math.hypot(x - bx, (y - by) * 1.4) < br for bx, by, br in blobs) and y < 22
                if inside:
                    top = not any(math.hypot(x - bx, (y - 2 - by) * 1.4) < br for bx, by, br in blobs)
                    shade = 255 if top else (226 if y < 14 else 196)
                    p[x, v * h + y] = (shade, shade, shade, 230)
    return sheet


def veil():
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    p = img.load()
    for y in range(64):
        for x in range(64):
            bx = math.exp(-((x - 31.5) / 14) ** 2)
            a = bx * (0.25 + 0.75 * y / 63)
            p[x, y] = (255, 255, 255, clamp(a * 255))
    return img


def tri_logo():
    styles = [
        dict(stone=(150, 196, 182), glow=(90, 240, 210), cracks=3, chips=0.03, debris=2, moss=True, ring=True,
             glow_strength=0.8, dark=0.02),
        dict(stone=(150, 136, 172), glow=(176, 100, 255), cracks=6, chips=0.06, debris=4, moss=False, ring=True,
             glow_strength=0.85, dark=0.10),
        dict(stone=(150, 104, 98), glow=(255, 80, 40), cracks=9, chips=0.10, debris=6, moss=False, ring=True,
             glow_strength=0.9, dark=0.18),
    ]
    imgs = [logo_gen.render("BEHEMOON", s, seed=2026, moon_index=6) for s in styles]
    _, _, letters = logo_gen.build_mask("BEHEMOO*N")
    margin = 14
    cell = logo_gen.BLOCK

    def gap_x(i):  # middle of the gap after letter i
        _, x, w = letters[i]
        return margin + (x + w) * cell + cell // 2

    s1, s2 = gap_x(1), gap_x(4)
    W, H = imgs[0].size
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    po = out.load()
    pa, pb, pc = imgs[0].load(), imgs[1].load(), imgs[2].load()
    for y in range(H):
        for x in range(W):
            th = (BAYER[y % 4][x % 4] + 0.5) / 16
            t1 = smooth(s1 - 6, s1 + 6, x)
            t2 = smooth(s2 - 6, s2 + 6, x)
            src = pa if t1 < th else (pb if t2 < th else pc)
            po[x, y] = src[x, y]
    return out


def tri_icon():
    """Menu List icon (16x16): a crescent moon whose light runs turquoise -> violet -> red, on a dark night disc."""
    S = 16
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    p = img.load()
    c = 7.5
    stars = {(3, 4), (12, 3), (11, 12)}
    for y in range(S):
        for x in range(S):
            d = math.hypot(x - c, y - c)
            if d > 7.6:
                continue
            col = (16, 8, 28)
            if d > 6.7:
                col = (58, 36, 84)  # rim of the disc
            # crescent: inside a circle, outside a shifted one
            d1 = math.hypot(x - 7.0, y - 7.5)
            d2 = math.hypot(x - 10.4, y - 5.6)
            if d1 <= 5.8 and d2 > 4.6:
                f = (y + 0.5) / S  # top -> bottom
                tone = (110, 255, 226) if f < 0.4 else ((214, 170, 255) if f < 0.66 else (255, 104, 70))
                edge = d1 > 4.5
                col = mix(tone, (255, 255, 255), 0.35) if not edge else tone
            elif (x, y) in stars:
                col = (236, 226, 255)
            p[x, y] = col + (255,)
    return img


def dark_tile(seed, base, dark, vein, size=16):
    """Background tile drawn without darkening by the game (lists): must be dark itself."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    p = img.load()
    n = [PNoise(seed + i, size, c) for i, c in enumerate((8, 4))]
    for y in range(size):
        for x in range(size):
            t = fbm(n, x, y)
            p[x, y] = ramp([dark, base], t, x, y) + (255,)
    x = rng.randrange(size)
    for y in range(size):
        if rng.random() < 0.7:
            p[x % size, y] = vein + (255,)
        x += rng.choice((-1, 0, 0, 1))
    return img


def regular_tile(seed=31, size=16):
    """Options screens background (the game draws it at 25 %): calm violet stone, faint veins."""
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, size))
    p = img.load()
    n = [PNoise(seed + i, size, c) for i, c in enumerate((8, 4))]
    for y in range(size):
        for x in range(size):
            t = fbm(n, x, y)
            p[x, y] = ramp([(92, 66, 116), (112, 82, 138)], t, x, y) + (255,)
    x = rng.randrange(size)
    for y in range(size):
        if rng.random() < 0.6:
            p[x % size, y] = (150, 104, 170, 255)
        x += rng.choice((-1, 0, 0, 1))
    return img


# ------------------------------------------------------------------------------------------------ main

def main():
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    L = {}
    L["sky"] = sky()
    L["far"], L["far_glow"], volcano = far_layer()
    L["mid"], L["mid_glow"], windows = mid_layer()
    L["front"], L["front_glow"], pond, flames = front_layer()
    L["rays"] = rays()
    L["crescent"] = crescent()
    L["fire"] = fire_frames()
    L["clouds"] = cloud_sheet()
    L["veil"] = veil()
    L["mist"] = mist()
    L["glow_white"] = white_glow()
    L["logo"] = tri_logo()
    L["icon"] = tri_icon()
    L["bg_dark"] = dark_tile(37, (34, 22, 44), (24, 14, 32), (60, 30, 72))
    L["bg_regular"] = regular_tile()
    for name, img in L.items():
        img.save(os.path.join(out, name + ".png"))
    xs = [x for x, _ in pond]
    ys = [y for _, y in pond]
    print("volcano", volcano)
    print("pond", min(xs), max(xs), min(ys), max(ys))
    print("flames", flames)
    print("logo", L["logo"].size)
    if len(sys.argv) > 2:
        preview(L, flames, volcano, sys.argv[2])


def preview(L, flames, volcano, path):
    img = Image.new("RGBA", (PW, PH))
    img.alpha_composite(L["sky"])
    gw = L["glow_white"]

    def glow_at(x, y, size, color, alpha):
        g = gw.resize((size, size))
        r, gg, b = color
        px = g.load()
        for yy in range(size):
            for xx in range(size):
                a = px[xx, yy][3]
                px[xx, yy] = (r, gg, b, int(a * alpha))
        img.alpha_composite(g, (int(x - size / 2), int(y - size / 2)))

    import presences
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
    lg = L["logo"]
    lw = 300
    lh = int(lg.size[1] * lw / lg.size[0])
    img.alpha_composite(lg.resize((lw, lh), Image.NEAREST), ((PW - lw) // 2, 40))
    img.crop((20, 0, 500, 270)).resize((480 * 4, 270 * 4), Image.NEAREST).convert("RGB").save(path)


if __name__ == "__main__":
    main()
