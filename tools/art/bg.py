"""Pixel-art backgrounds of the tier menu (240x160, shown at 1.5x).
From a sunny beginner valley to a void with a shattered moon. The sun / moon sits in the top center,
behind the BEHEMOON logo; the scenery rises on the sides; the foreground sits behind the conditions box.

usage: python3 bg.py <output dir>
"""
import math
import os
import random
import sys

from PIL import Image, ImageDraw

W, H = 240, 160
BAYER = [[0, 8, 2, 10], [12, 4, 14, 6], [3, 11, 1, 9], [15, 7, 13, 5]]


def clamp(v):
    return max(0, min(255, int(round(v))))


def mix(a, b, t):
    return tuple(clamp(a[i] + (b[i] - a[i]) * t) for i in range(3))


def shade(c, f):
    return tuple(clamp(x * f) for x in c)


def hexc(h):
    h = h.lstrip("#")
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


class Scene:
    def __init__(self, seed):
        self.img = Image.new("RGB", (W, H))
        self.px = self.img.load()
        self.d = ImageDraw.Draw(self.img)
        self.rnd = random.Random(seed)

    # ------------------------------------------------------------ basics

    def put(self, x, y, c):
        if 0 <= x < W and 0 <= y < H:
            self.px[x, y] = c

    def blend(self, x, y, c, a):
        if 0 <= x < W and 0 <= y < H:
            self.px[x, y] = mix(self.px[x, y], c, a)

    def rect(self, x0, y0, x1, y1, c):
        self.d.rectangle([x0, y0, x1, y1], fill=c)

    def gradient(self, y0, y1, stops):
        """Vertical gradient through color stops with ordered dithering (pixel-art look)."""
        n = len(stops) - 1
        for y in range(y0, y1):
            t = (y - y0) / max(1, (y1 - y0 - 1)) * n
            i = min(n - 1, int(t))
            f = t - i
            # 4 dithered sub-steps between stops
            steps = 4
            level = f * steps
            for x in range(W):
                k = int(level + BAYER[y % 4][x % 4] / 16.0)
                c = mix(stops[i], stops[i + 1], min(steps, k) / steps)
                self.px[x, y] = c

    def disc(self, cx, cy, r, c):
        for y in range(int(cy - r - 1), int(cy + r + 2)):
            for x in range(int(cx - r - 1), int(cx + r + 2)):
                if (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2 <= r * r:
                    self.put(x, y, c)

    def halo(self, cx, cy, r0, r1, c, strength):
        for y in range(int(cy - r1), int(cy + r1) + 1):
            for x in range(int(cx - r1), int(cx + r1) + 1):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                if r0 < d < r1:
                    t = 1 - (d - r0) / (r1 - r0)
                    a = strength * t * t
                    q = math.floor(a * 6 + BAYER[y % 4][x % 4] / 16.0) / 6.0
                    if q > 0:
                        self.blend(x, y, c, q)

    def stars(self, count, y_max, colors, twinkle=0.15):
        for _ in range(count):
            x, y = self.rnd.randrange(W), self.rnd.randrange(y_max)
            c = self.rnd.choice(colors)
            self.put(x, y, c)
            if self.rnd.random() < twinkle:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    self.blend(x + dx, y + dy, c, 0.5)

    def heights(self, base, amp, freq, seed_off=0.0, rough=0.0):
        ph = [self.rnd.random() * 6.28 for _ in range(4)]
        out = []
        for x in range(W):
            v = (math.sin(x * freq + ph[0] + seed_off) + 0.5 * math.sin(x * freq * 2.3 + ph[1])
                 + 0.25 * math.sin(x * freq * 5.1 + ph[2]))
            v = v / 1.75
            if rough:
                v += (self.rnd.random() - 0.5) * rough
            out.append(int(base - v * amp))
        return out

    def terrain(self, hs, top, body, depth_shade=0.75, top_thick=2, y_end=H):
        for x in range(W):
            h = hs[x]
            for y in range(max(0, h), y_end):
                if y - h < top_thick:
                    c = top
                else:
                    t = min(1.0, (y - h) / 40.0)
                    c = mix(body, shade(body, depth_shade), t)
                    if BAYER[y % 4][x % 4] < 2 and self.rnd.random() < 0.5:
                        c = shade(c, 0.92)
                self.px[x, y] = c

    def mountains(self, peaks, color, snow=None, shadow=0.8):
        for (px, py, w) in peaks:
            for y in range(py, H):
                half = (y - py) * w / 40.0
                for x in range(int(px - half), int(px + half) + 1):
                    if 0 <= x < W:
                        c = color if x < px else shade(color, shadow)
                        if snow and y < py + 6 + (x * 7 % 3):
                            c = snow if x < px else shade(snow, 0.85)
                        self.put(x, y, c)

    def cloud(self, cx, cy, w, c, under):
        r = self.rnd
        for i in range(5):
            ox = cx + (i - 2) * w / 5.0 + r.randint(-2, 2)
            rad = w / 5.0 + r.randint(0, 3)
            self.disc(ox, cy - (2 if i in (1, 2, 3) else 0), rad * 0.8, c)
        self.rect(int(cx - w / 2), int(cy), int(cx + w / 2), int(cy + 3), c)
        for x in range(int(cx - w / 2), int(cx + w / 2) + 1):
            self.put(x, int(cy + 3), under)

    def fog(self, y0, y1, c, strength):
        for y in range(y0, y1):
            t = 1 - abs((y - (y0 + y1) / 2.0) / ((y1 - y0) / 2.0))
            for x in range(W):
                a = strength * t * (0.7 + 0.3 * math.sin(x * 0.07 + y * 0.3))
                q = math.floor(a * 5 + BAYER[y % 4][x % 4] / 16.0) / 5.0
                if q > 0:
                    self.blend(x, y, c, q)

    def vignette(self, strength):
        for y in range(H):
            for x in range(W):
                dx = (x - W / 2.0) / (W / 2.0)
                dy = (y - H / 2.0) / (H / 2.0)
                d = math.sqrt(dx * dx * 0.8 + dy * dy * 0.6)
                a = max(0.0, d - 0.55) * strength
                if a > 0:
                    q = math.floor(a * 6 + BAYER[y % 4][x % 4] / 16.0) / 6.0
                    if q > 0:
                        self.blend(x, y, (0, 0, 0), min(1.0, q))

    # ------------------------------------------------------------ objects

    def oak(self, x, ground, h, leaf=((62, 140, 48), (84, 168, 60), (112, 196, 78))):
        self.rect(x - 1, ground - h, x + 1, ground, (98, 70, 40))
        self.put(x - 1, ground - h // 2, (78, 54, 30))
        cy = ground - h
        r = self.rnd
        for i in range(7):
            ox = x + r.randint(-6, 6)
            oy = cy + r.randint(-5, 2)
            self.disc(ox, oy, r.randint(4, 6), leaf[0])
        for i in range(5):
            self.disc(x + r.randint(-5, 3), cy + r.randint(-6, 0), r.randint(3, 4), leaf[1])
        for i in range(3):
            self.disc(x + r.randint(-4, 1), cy + r.randint(-7, -3), 2, leaf[2])

    def pine(self, x, ground, h, c=(46, 92, 60), dark=(32, 70, 46)):
        self.rect(x, ground - 3, x + 1, ground, (84, 60, 38))
        for i in range(h):
            y = ground - 3 - i
            half = (h - i) * 0.45
            for xx in range(int(x - half), int(x + half) + 2):
                self.put(xx, y, c if xx <= x else dark)

    def dead_tree(self, x, ground, h, c):
        self.d.line([x, ground, x, ground - h], fill=c, width=2)
        r = self.rnd

        def branch(bx, by, ang, ln, depth):
            if depth == 0 or ln < 2:
                return
            ex = bx + math.cos(ang) * ln
            ey = by - math.sin(ang) * ln
            self.d.line([bx, by, ex, ey], fill=c, width=1)
            branch(ex, ey, ang + r.uniform(0.3, 0.7), ln * 0.65, depth - 1)
            branch(ex, ey, ang - r.uniform(0.3, 0.7), ln * 0.65, depth - 1)

        branch(x, ground - h, math.pi / 2, h * 0.45, 4)
        branch(x, ground - h * 0.6, math.pi / 2 + 0.7, h * 0.35, 3)
        branch(x, ground - h * 0.5, math.pi / 2 - 0.8, h * 0.3, 3)

    def house(self, x, ground):
        # foundation, plank walls, roof, door, window, chimney
        self.rect(x, ground - 2, x + 21, ground, (120, 120, 118))
        for y in range(ground - 13, ground - 2):
            for xx in range(x + 1, x + 21):
                c = (172, 128, 78) if (y // 3) % 2 == 0 else (160, 118, 70)
                if xx in (x + 1, x + 20):
                    c = (110, 80, 48)
                self.put(xx, y, c)
        for i in range(9):
            self.rect(x - 1 + i, ground - 14 - i, x + 22 - i, ground - 14 - i, (150, 56, 44) if i % 2 == 0 else (130, 46, 36))
        self.rect(x + 16, ground - 25, x + 18, ground - 18, (110, 110, 108))
        self.rect(x + 4, ground - 9, x + 7, ground - 3, (96, 64, 36))
        self.put(x + 6, ground - 6, (220, 190, 90))
        self.rect(x + 12, ground - 11, x + 16, ground - 7, (90, 66, 40))
        self.rect(x + 13, ground - 10, x + 15, ground - 8, (255, 226, 140))
        for i, (sx, sy) in enumerate(((x + 17, ground - 28), (x + 19, ground - 32), (x + 18, ground - 37))):
            self.disc(sx, sy, 2 + i * 0.4, (232, 232, 236))

    def sheep(self, x, ground):
        self.rect(x, ground - 4, x + 5, ground - 2, (240, 240, 240))
        self.rect(x + 5, ground - 4, x + 6, ground - 3, (60, 52, 48))
        self.put(x + 1, ground - 1, (60, 52, 48))
        self.put(x + 4, ground - 1, (60, 52, 48))

    def tower(self, x, ground, w, h, c, roof=None, lit=None, broken=False):
        top = ground - h
        self.rect(x, top, x + w, ground, c)
        if broken:
            for xx in range(x, x + w + 1):
                cut = self.rnd.randint(0, 6)
                self.rect(xx, top - 1, xx, top + cut, self.px[xx, top - 2] if top - 2 >= 0 else c)
        else:
            for xx in range(x, x + w + 1, 2):
                self.put(xx, top - 1, c)
            if roof:
                for i in range(w // 2 + 2):
                    self.rect(x - 1 + i, top - 2 - i, x + w + 1 - i, top - 2 - i, roof)
        if lit:
            for i in range(2):
                wy = top + 4 + i * 7
                if wy < ground - 3:
                    self.rect(x + w // 2, wy, x + w // 2, wy + 2, lit)

    def castle(self, x, ground, c, lit, broken=False):
        self.rect(x, ground - 14, x + 46, ground, c)
        for xx in range(x, x + 47, 3):
            self.put(xx, ground - 15, c)
        self.tower(x - 4, ground, 8, 30, c, None if broken else shade(c, 0.8), lit, broken)
        self.tower(x + 18, ground, 10, 38, c, None if broken else shade(c, 0.8), lit, broken)
        self.tower(x + 42, ground, 8, 26, c, None if broken else shade(c, 0.8), lit, broken)
        self.rect(x + 21, ground - 6, x + 25, ground, shade(c, 0.6))

    def campfire(self, x, ground):
        self.rect(x - 3, ground - 1, x + 3, ground, (90, 60, 34))
        for i, c in enumerate(((255, 220, 120), (255, 160, 60), (230, 90, 40))):
            self.disc(x, ground - 3 - i, 2.5 - i * 0.7, c)
        self.halo(x, ground - 3, 2, 14, (255, 170, 80), 0.45)

    def tent(self, x, ground):
        for i in range(9):
            self.rect(x - i, ground - 9 + i, x + i, ground - 9 + i, (196, 160, 110) if i < 5 else (176, 140, 92))
        self.rect(x - 1, ground - 4, x + 1, ground, (70, 50, 30))

    def portal(self, x, ground, w=12, h=18, inner=((150, 60, 220), (190, 110, 255), (110, 30, 180))):
        obs = (28, 18, 40)
        self.rect(x, ground - h, x + w, ground, obs)
        r = self.rnd
        for y in range(ground - h + 2, ground - 1):
            for xx in range(x + 2, x + w - 1):
                v = math.sin(xx * 0.9 + y * 0.6) + math.sin(y * 0.35 - xx * 0.2)
                c = inner[0] if v > 0.5 else inner[1] if v > -0.4 else inner[2]
                self.put(xx, y, c)
        for yy in range(ground - h, ground + 1, 3):
            self.put(x, yy, (60, 40, 80))
        self.halo(x + w / 2.0, ground - h / 2.0, h / 2.0, h, inner[1], 0.35)

    def pillar(self, x, ground, h, c=(22, 16, 30), crystal=(255, 120, 220)):
        self.rect(x, ground - h, x + 4, ground, c)
        self.rect(x + 1, ground - h, x + 1, ground, shade(c, 1.6))
        self.disc(x + 2, ground - h - 3, 2.2, crystal)
        self.halo(x + 2, ground - h - 3, 2, 8, crystal, 0.5)

    def dragon(self, cx, cy, s, c=(16, 10, 20), eye=(200, 80, 255), flip=False, wing_up=True):
        """A flying dragon silhouette. s = scale (1 = ~40 px wingspan)."""
        f = -1 if flip else 1

        def P(x, y):
            return (cx + f * x * s, cy + y * s)

        # tail
        for i in range(14):
            t = i / 13.0
            self.disc(*P(-6 - i * 1.6, 1 + math.sin(t * 3.0) * 3), (2.4 - t * 1.9) * s, c)
        self.d.polygon([P(-28, 1), P(-31, -2), P(-30, 4)], fill=c)
        # body
        for i in range(6):
            self.disc(*P(-4 + i * 2, 0), (3.2 - abs(i - 2) * 0.35) * s, c)
        # neck + head
        for i in range(7):
            self.disc(*P(7 + i * 1.6, -1 - i * 1.0), (2.2 - i * 0.15) * s, c)
        self.d.polygon([P(17, -9), P(24, -7), P(25, -5), P(18, -4)], fill=c)
        self.d.polygon([P(18, -9), P(15, -13), P(17, -9)], fill=c)  # horn
        self.d.polygon([P(19, -9), P(17, -14), P(20, -9)], fill=c)
        self.put(int(P(20.5, -7)[0]), int(P(20.5, -7)[1]), eye)
        # wings
        membrane = mix(c, eye, 0.18)
        if wing_up:
            far = [P(2, -2), P(4, -12), P(10, -20), P(13, -12), P(17, -14), P(10, -3)]
            pts = [P(-2, -2), P(-8, -16), P(-4, -30), P(4, -22), P(9, -33), P(12, -20), P(18, -25), P(10, -4), P(4, -2)]
        else:
            far = [P(2, 0), P(6, 8), P(12, 10), P(10, 1)]
            pts = [P(-2, 0), P(-14, 8), P(-8, 18), P(0, 11), P(4, 20), P(7, 10), P(14, 15), P(8, 1)]
        self.d.polygon(far, fill=shade(membrane, 0.8))
        self.d.polygon(pts, fill=membrane)
        # wing bones (slight rim light)
        rim = mix(c, eye, 0.25)
        if wing_up:
            for a, b in ((P(1, -3), P(-4, -30)), (P(2, -3), P(9, -33)), (P(3, -3), P(18, -25))):
                self.d.line([a, b], fill=rim, width=1)
        # legs
        self.d.line([P(-2, 2), P(-3, 6)], fill=c, width=max(1, int(s)))
        self.d.line([P(3, 2), P(4, 6)], fill=c, width=max(1, int(s)))

    def titan(self, cx, ground, s, c=(14, 6, 12), eye=(255, 60, 110)):
        """A colossal horned boss rising behind the horizon."""
        def P(x, y):
            return (cx + x * s, ground + y * s)
        self.d.polygon([P(-30, 0), P(-26, -30), P(-14, -40), P(14, -40), P(26, -30), P(30, 0)], fill=c)  # shoulders
        self.d.polygon([P(-10, -40), P(-9, -52), P(0, -57), P(9, -52), P(10, -40)], fill=c)  # head
        self.d.polygon([P(-8, -52), P(-18, -62), P(-22, -76), P(-14, -64), P(-5, -55)], fill=c)  # horns
        self.d.polygon([P(8, -52), P(18, -62), P(22, -76), P(14, -64), P(5, -55)], fill=c)
        self.d.polygon([P(-30, -28), P(-42, -10), P(-40, 0), P(-32, -8)], fill=c)  # arms
        self.d.polygon([P(30, -28), P(42, -10), P(40, 0), P(32, -8)], fill=c)
        for ex in (-4, 4):
            x, y = P(ex, -48)
            self.rect(int(x) - 1, int(y), int(x) + 1, int(y) + 1, eye)
            self.halo(x, y, 1, 6, eye, 0.6)
        for i in range(6):  # glowing cracks on the chest
            x0, y0 = P(self.rnd.uniform(-14, 14), self.rnd.uniform(-34, -14))
            self.d.line([x0, y0, x0 + self.rnd.randint(-4, 4), y0 + self.rnd.randint(3, 7)], fill=shade(eye, 0.8), width=1)

    def wither(self, cx, cy, s, c=(18, 18, 22), eye=(140, 200, 255)):
        def P(x, y):
            return (cx + x * s, cy + y * s)
        self.d.polygon([P(-10, -2), P(10, -2), P(8, 2), P(-8, 2)], fill=c)
        for hx, hy, r in ((0, -6, 3.2), (-9, -4, 2.4), (9, -4, 2.4)):
            self.disc(*P(hx, hy), r * s, c)
            x, y = P(hx, hy)
            self.put(int(x - 1), int(y), eye)
            self.put(int(x + 1), int(y), eye)
        self.d.line([P(0, 2), P(0, 12)], fill=c, width=max(1, int(1.5 * s)))
        for i in range(3):
            self.d.line([P(-4, 4 + i * 3), P(4, 4 + i * 3)], fill=c, width=1)
        self.d.polygon([P(0, 12), P(-3, 18), P(2, 16)], fill=c)

    def zombie(self, x, ground, c, eye):
        self.rect(x, ground - 9, x + 3, ground - 4, c)
        self.rect(x, ground - 4, x + 1, ground, c)
        self.rect(x + 2, ground - 4, x + 3, ground, c)
        self.rect(x + 3, ground - 9, x + 7, ground - 8, c)
        self.rect(x, ground - 13, x + 3, ground - 10, c)
        self.put(x + 2, ground - 12, eye)

    def skeleton(self, x, ground, c, eye):
        self.rect(x + 1, ground - 9, x + 2, ground - 4, c)
        self.put(x, ground - 3, c)
        self.put(x + 3, ground - 3, c)
        self.rect(x, ground - 2, x, ground, c)
        self.rect(x + 3, ground - 2, x + 3, ground, c)
        self.rect(x, ground - 13, x + 3, ground - 10, c)
        self.put(x + 1, ground - 12, eye)
        self.d.arc([x + 3, ground - 12, x + 9, ground - 4], 270, 90, fill=c)

    def embers(self, n, y0, y1, colors):
        for _ in range(n):
            x, y = self.rnd.randrange(W), self.rnd.randrange(y0, y1)
            self.put(x, y, self.rnd.choice(colors))

    def lightning(self, x, y0, y1, c):
        y = y0
        pts = [(x, y)]
        while y < y1:
            y += self.rnd.randint(3, 7)
            x += self.rnd.randint(-4, 4)
            pts.append((x, y))
        self.d.line(pts, fill=c, width=1)
        for (px, py) in pts:
            self.halo(px, py, 0, 4, c, 0.25)

    def water(self, x0, x1, y0, y1, c, light, reflect_x=None, reflect_c=None):
        for y in range(y0, y1):
            inset = int((y1 - y) * 0.0)
            for x in range(x0 + inset, x1 - inset):
                cc = c if (y + x // 7) % 3 else shade(c, 1.12)
                if (x * 3 + y * 7) % 23 == 0:
                    cc = light
                if reflect_x is not None and abs(x - reflect_x) < 3 - (y - y0) * 0.1 and (y % 2 == 0):
                    cc = reflect_c
                self.put(x, y, cc)

    def moon(self, cx, cy, r, c, dark, crater, glow, glow_r, glow_a, cracks=0, crack_c=None):
        self.halo(cx, cy, r, glow_r, glow, glow_a)
        self.disc(cx, cy, r, c)
        for y in range(int(cy - r), int(cy + r) + 1):
            for x in range(int(cx - r), int(cx + r) + 1):
                d = (x + 0.5 - cx) ** 2 + (y + 0.5 - cy) ** 2
                if d <= r * r and (x + 0.5 - (cx + r * 0.35)) ** 2 + (y + 0.5 - (cy - r * 0.2)) ** 2 > (r * 1.05) ** 2:
                    self.put(x, y, dark)
        for _ in range(int(r * 0.9)):
            a = self.rnd.random() * 6.28
            rr = self.rnd.random() * r * 0.75
            self.disc(cx + math.cos(a) * rr, cy + math.sin(a) * rr, self.rnd.uniform(0.8, r * 0.16), crater)
        for _ in range(cracks):
            x, y = cx + self.rnd.uniform(-r * 0.5, r * 0.5), cy + self.rnd.uniform(-r * 0.5, r * 0.5)
            pts = [(x, y)]
            for _ in range(6):
                x += self.rnd.uniform(-3, 3)
                y += self.rnd.uniform(-3, 3)
                if (x - cx) ** 2 + (y - cy) ** 2 < r * r:
                    pts.append((x, y))
            self.d.line(pts, fill=crack_c, width=1)

    def sun(self, cx, cy, r):
        self.halo(cx, cy, r, r * 3.2, (255, 244, 190), 0.55)
        for i in range(12):
            a = i * math.pi / 6
            for k in range(int(r + 3), int(r * 2.1)):
                if k % 3 != 0:
                    self.blend(int(cx + math.cos(a) * k), int(cy + math.sin(a) * k), (255, 236, 150), 0.6)
        self.disc(cx, cy, r, (255, 236, 120))
        self.disc(cx - r * 0.25, cy - r * 0.25, r * 0.65, (255, 248, 190))


# ---------------------------------------------------------------- rim-lit silhouettes

def rimmed(s, draw_fn, rim, rim_alpha=0.85, fill=None):
    """Draws a silhouette on a separate layer, then pastes it with a 1 px rim light around it."""
    layer = Scene(s.rnd.randint(0, 99999))
    layer.img = Image.new("RGB", (W, H), (255, 0, 255))
    layer.px = layer.img.load()
    layer.d = ImageDraw.Draw(layer.img)
    draw_fn(layer)
    lp = layer.px
    key = (255, 0, 255)
    for y in range(H):
        for x in range(W):
            if lp[x, y] == key:
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    xx, yy = x + dx, y + dy
                    if 0 <= xx < W and 0 <= yy < H and lp[xx, yy] != key:
                        s.blend(x, y, rim, rim_alpha)
                        break
    for y in range(H):
        for x in range(W):
            if lp[x, y] != key:
                s.px[x, y] = lp[x, y]


def shattered_moon(s, cx, cy, r, base, dark, core, gap=3.5, shards=7):
    s.halo(cx, cy, r, r * 2.6, core, 0.6)
    s.disc(cx, cy, r * 0.92, mix(core, (255, 255, 255), 0.35))  # light bursting out of the cracks
    bounds = sorted(s.rnd.uniform(0, 6.283) for _ in range(shards))
    jag = [s.rnd.uniform(-0.25, 0.25) for _ in range(64)]

    def sector(a, d):
        a = (a + jag[int(d) % 64] * 0.6) % 6.283
        for i, b in enumerate(bounds):
            if a < b:
                return i
        return 0

    out = {}
    for y in range(int(cy - r), int(cy + r) + 1):
        for x in range(int(cx - r), int(cx + r) + 1):
            dx, dy = x + 0.5 - cx, y + 0.5 - cy
            d = math.hypot(dx, dy)
            if d > r:
                continue
            k = sector(math.atan2(dy, dx), d)
            mid = (bounds[k - 1] + bounds[k]) / 2.0 if k > 0 else (bounds[-1] - 6.283 + bounds[0]) / 2.0
            ox = math.cos(mid) * gap * (0.6 + d / r)
            oy = math.sin(mid) * gap * (0.6 + d / r)
            c = base if (x * 7 + y * 3) % 9 else shade(base, 0.82)
            if (dx - r * 0.3) ** 2 + (dy + r * 0.2) ** 2 > (r * 1.05) ** 2:
                c = dark
            out[(int(round(x + ox)), int(round(y + oy)))] = c
    for (x, y), c in out.items():
        s.put(x, y, c)
    for _ in range(14):
        a = s.rnd.random() * 6.28
        d = s.rnd.uniform(r + 5, r * 2.0)
        x, y = cx + math.cos(a) * d, cy + math.sin(a) * d * 0.75
        size = s.rnd.randint(1, 2)
        s.rect(int(x), int(y), int(x) + size, int(y) + size, base)
        s.put(int(x), int(y), mix(core, (255, 255, 255), 0.4))


def flowers(s, x0, x1, y0, y1, n, colors):
    for _ in range(n):
        x, y = s.rnd.randrange(x0, x1), s.rnd.randrange(y0, y1)
        s.put(x, y, s.rnd.choice(colors))
        s.put(x, y + 1, (60, 120, 40))


def rocks(s, x, y, c, n=4):
    for _ in range(n):
        w = s.rnd.randint(3, 7)
        h = s.rnd.randint(2, 4)
        xx = x + s.rnd.randint(-10, 10)
        s.rect(xx, y - h, xx + w, y, c)
        s.rect(xx, y - h, xx + w, y - h, shade(c, 1.25))


def grave(s, x, ground, c):
    s.rect(x, ground - 7, x + 4, ground, c)
    s.rect(x + 1, ground - 8, x + 3, ground - 8, c)
    s.rect(x + 2, ground - 6, x + 2, ground - 3, shade(c, 0.6))
    s.rect(x + 1, ground - 5, x + 3, ground - 5, shade(c, 0.6))


def skull(s, x, ground, c):
    s.rect(x, ground - 4, x + 4, ground - 1, c)
    s.rect(x + 1, ground, x + 3, ground, c)
    s.put(x + 1, ground - 3, (0, 0, 0))
    s.put(x + 3, ground - 3, (0, 0, 0))


def crystals(s, x, ground, c):
    for i, h in enumerate((8, 12, 6)):
        xx = x + i * 3
        for k in range(h):
            half = max(0, (h - k) // 4)
            s.rect(xx - half, ground - k, xx + 1 + half, ground - k, c if k % 3 else mix(c, (255, 255, 255), 0.4))
    s.halo(x + 3, ground - 6, 2, 12, c, 0.4)


# ---------------------------------------------------------------- scenes
# Visible zone: the top ~50 rows (around the logo) and the bottom corners; the middle sits behind
# the translucent conditions box.

def tier0():
    s = Scene(10)
    s.gradient(0, 52, [hexc("62b4f2"), hexc("98d2fb"), hexc("d8f0fd")])
    s.sun(206, 18, 10)
    s.cloud(40, 14, 30, (250, 250, 252), (214, 226, 238))
    s.cloud(150, 8, 24, (250, 250, 252), (214, 226, 238))
    s.cloud(90, 26, 16, (250, 250, 252), (214, 226, 238))
    s.mountains([(26, 26, 30), (64, 32, 26), (178, 30, 26), (230, 26, 30)], (140, 170, 200), (238, 244, 250), 0.86)
    s.terrain(s.heights(44, 3, 0.03), (128, 198, 96), (110, 178, 82), 0.92)
    s.water(0, W, 56, 66, (74, 150, 214), (190, 230, 255), 206, (255, 240, 160))
    s.terrain([66 + int(2 * math.sin(x * 0.05)) for x in range(W)], (108, 196, 72), (92, 172, 60), 0.8)
    for x, h in ((10, 12), (30, 10), (226, 11)):
        s.oak(x, 49, h)
    s.house(184, 50)
    s.oak(212, 50, 8)
    s.sheep(48, 52)
    s.sheep(160, 53)
    s.rect(0, 50, W, 50, (96, 170, 70))
    flowers(s, 0, W, 70, H, 90, [(230, 60, 60), (255, 220, 70), (250, 250, 250), (170, 120, 230)])
    for y in range(66, H):
        cx = 120 + (y - 66) * 0.25 + math.sin(y * 0.12) * 4
        for x in range(int(cx - 3 - (y - 66) * 0.08), int(cx + 3 + (y - 66) * 0.08)):
            s.put(x, y, (178, 152, 106) if (x + y) % 5 else (160, 136, 92))
    s.oak(12, 158, 14)
    s.oak(228, 158, 13)
    return s.img


def tier1():
    s = Scene(11)
    s.gradient(0, 50, [hexc("f2855a"), hexc("ffb36b"), hexc("ffdc98")])
    s.sun(34, 34, 12)
    s.cloud(110, 10, 30, (255, 214, 170), (226, 150, 110))
    s.cloud(196, 16, 26, (255, 214, 170), (226, 150, 110))
    s.mountains([(16, 16, 36), (70, 22, 32), (172, 14, 40), (226, 20, 34)], (130, 88, 96), (244, 216, 204), 0.78)
    s.terrain(s.heights(44, 3, 0.025), (166, 122, 70), (132, 98, 60), 0.85)
    for x in range(0, 66, 6):
        s.pine(x + s.rnd.randint(0, 3), 50 + s.rnd.randint(-2, 1), s.rnd.randint(12, 18), (60, 84, 52), (42, 62, 40))
    s.tower(198, 48, 7, 24, (96, 74, 64), (136, 60, 44), (255, 214, 120))
    s.tower(214, 48, 6, 16, (96, 74, 64), (136, 60, 44), (255, 214, 120))
    s.rect(176, 44, 230, 48, (96, 74, 64))
    s.terrain([52 + int(2 * math.sin(x * 0.04)) for x in range(W)], (150, 126, 70), (120, 100, 58), 0.7)
    s.water(0, W, 60, 68, (96, 120, 150), (255, 210, 150), 34, (255, 200, 120))
    s.terrain([68 + int(2 * math.sin(x * 0.07)) for x in range(W)], (140, 116, 64), (112, 92, 54), 0.65)
    s.fog(40, 54, (255, 210, 160), 0.3)
    s.tent(22, 156)
    s.campfire(40, 156)
    rocks(s, 216, 156, (120, 100, 80), 5)
    s.dead_tree(228, 156, 20, (70, 52, 40))
    return s.img


def tier2():
    s = Scene(12)
    s.gradient(0, 52, [hexc("16112a"), hexc("3e3060"), hexc("8a6c9e")])
    s.stars(60, 40, [(220, 210, 255), (180, 170, 230)])
    s.moon(120, 24, 17, (226, 216, 244), (150, 136, 180), (200, 190, 226), (192, 154, 240), 38, 0.4)
    s.mountains([(18, 18, 34), (62, 26, 28), (182, 16, 36), (228, 24, 30)], (54, 44, 74), None, 0.72)
    s.terrain(s.heights(46, 3, 0.03), (72, 64, 84), (54, 48, 66), 0.8)
    s.fog(36, 52, (150, 130, 180), 0.35)
    for x in (8, 26, 222):
        s.dead_tree(x, 50, s.rnd.randint(18, 26), (30, 24, 36))
    s.portal(194, 50, 13, 22)
    s.zombie(46, 48, (24, 28, 28), (120, 255, 120))
    s.skeleton(58, 48, (44, 44, 50), (255, 255, 255))
    s.zombie(160, 49, (24, 28, 28), (120, 255, 120))
    for _ in range(5):
        x, y = s.rnd.randrange(20, 220), s.rnd.randrange(6, 30)
        if abs(x - 120) > 30:
            s.d.line([x - 3, y, x, y + 1, x + 3, y], fill=(16, 12, 22))
    s.terrain([56 + int(2 * math.sin(x * 0.05)) for x in range(W)], (58, 54, 64), (44, 40, 50), 0.7)
    for x in (10, 20, 214, 226):
        grave(s, x, 156 - s.rnd.randint(0, 3), (96, 96, 106))
    s.vignette(0.8)
    return s.img


def tier3():
    s = Scene(13)
    s.gradient(0, 54, [hexc("04050d"), hexc("0e1430"), hexc("2c1a3c")])
    s.stars(110, 50, [(230, 230, 255), (255, 200, 200), (180, 190, 255)])
    s.moon(120, 26, 20, (230, 70, 64), (140, 30, 34), (190, 50, 48), (255, 60, 60), 46, 0.5)
    for x, h in ((178, 22), (194, 32), (212, 18), (228, 28)):
        s.pillar(x, 50, h)
    s.terrain(s.heights(48, 2, 0.03), (44, 32, 58), (28, 22, 40), 0.7)
    for x, h in ((4, 14), (16, 10), (40, 12)):
        s.tower(x, 50, 7, h, (34, 28, 48), None, (255, 90, 70), broken=True)
    s.halo(34, 24, 0, 30, (150, 60, 200), 0.55)
    rimmed(s, lambda l: l.dragon(30, 33, 0.85, (14, 8, 20), (220, 90, 255), flip=False, wing_up=True), (200, 120, 255))
    s.fog(42, 56, (130, 40, 64), 0.35)
    s.terrain([58 + int(2 * math.sin(x * 0.05)) for x in range(W)], (56, 30, 42), (34, 22, 30), 0.6)
    s.embers(50, 40, 160, [(255, 90, 60), (255, 150, 80)])
    rocks(s, 18, 158, (40, 30, 50), 5)
    rocks(s, 222, 158, (40, 30, 50), 5)
    s.vignette(1.0)
    return s.img


def tier4():
    s = Scene(14)
    s.gradient(0, 56, [hexc("030104"), hexc("1c0616"), hexc("50102e")])
    s.stars(40, 30, [(255, 160, 200), (200, 120, 160)])
    s.moon(120, 28, 26, (216, 27, 114), (110, 10, 56), (170, 20, 86), (232, 48, 106), 60, 0.65, cracks=7, crack_c=(255, 170, 210))
    s.halo(206, 34, 0, 36, (232, 48, 106), 0.55)
    rimmed(s, lambda l: l.titan(206, 60, 0.62, (20, 6, 16)), (255, 80, 130), 0.9)
    s.mountains([(10, 34, 26), (58, 40, 22), (170, 40, 20)], (26, 8, 20), None, 0.7)
    s.terrain(s.heights(50, 2, 0.04), (44, 10, 26), (24, 6, 14), 0.7)
    for x, h in ((2, 12), (14, 16), (44, 10)):
        s.tower(x, 52, 6, h, (20, 6, 14), None, (255, 120, 60), broken=True)
        s.halo(x + 3, 52 - h, 0, 8, (255, 110, 40), 0.55)
    s.halo(32, 26, 0, 30, (232, 48, 106), 0.5)
    rimmed(s, lambda l: l.dragon(28, 34, 0.9, (14, 4, 12), (255, 80, 120), flip=False, wing_up=True), (255, 110, 160))
    rimmed(s, lambda l: l.dragon(46, 10, 0.4, (14, 4, 12), (255, 80, 120), flip=False, wing_up=False), (255, 110, 160))
    s.lightning(166, 0, 34, (255, 200, 230))
    s.fog(42, 60, (130, 20, 64), 0.4)
    s.terrain([60 + int(2 * math.sin(x * 0.05)) for x in range(W)], (50, 12, 28), (26, 6, 16), 0.6)
    s.embers(110, 30, 160, [(255, 90, 120), (255, 150, 80), (255, 60, 60)])
    for x in (12, 22, 218, 228):
        skull(s, x, 156 - s.rnd.randint(0, 2), (210, 200, 190))
    s.vignette(1.2)
    return s.img


def tier5():
    s = Scene(15)
    s.gradient(0, H, [hexc("000000"), hexc("0c0516"), hexc("1c0a30"), hexc("05020a")])
    s.stars(30, 60, [(170, 120, 255), (120, 90, 200)])
    shattered_moon(s, 120, 28, 26, (150, 124, 190), (70, 50, 100), (178, 76, 255))
    # floating islands on the sides: the gate to the moon (left), crystals (right)
    for (ix, iy, w) in ((30, 46, 26), (210, 42, 22)):
        for y in range(iy, iy + 16):
            half = w - (y - iy) * w / 16.0 if y > iy + 2 else w
            for x in range(int(ix - half), int(ix + half)):
                c = (60, 40, 80) if y < iy + 2 else (28, 18, 38)
                if (x + y) % 7 == 0:
                    c = shade(c, 0.8)
                s.put(x, y, c)
    gx, gy = 30, 46
    s.d.arc([gx - 12, gy - 30, gx + 12, gy + 4], 180, 360, fill=(100, 80, 130), width=3)
    s.rect(gx - 12, gy - 13, gx - 10, gy, (100, 80, 130))
    s.rect(gx + 10, gy - 13, gx + 12, gy, (100, 80, 130))
    for y in range(gy - 24, gy):
        for x in range(gx - 9, gx + 10):
            if (x - gx) ** 2 / 81.0 + (y - (gy - 11)) ** 2 / 169.0 < 1:
                s.put(x, y, (130, 60, 220) if (x + y) % 3 else (190, 120, 255))
    s.halo(gx, gy - 11, 6, 24, (178, 76, 255), 0.45)
    crystals(s, 204, 42, (178, 76, 255))
    for (ex, ey) in ((14, 120), (226, 104), (200, 146), (40, 150), (120, 140)):
        s.put(ex, ey, (200, 120, 255))
        s.put(ex + 3, ey, (200, 120, 255))
    s.fog(80, 150, (60, 20, 90), 0.4)
    s.vignette(1.3)
    return s.img


def main():
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    for i, fn in enumerate((tier0, tier1, tier2, tier3, tier4, tier5)):
        fn().save(os.path.join(out, "bg_%d.png" % i))
    print("ok")


if __name__ == "__main__":
    main()
