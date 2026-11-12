"""Behemoon interface resource pack: buttons, sliders, language button, menu backgrounds, separators.

usage: python3 pack.py <vanilla gui textures dir> <menu textures dir> <output pack dir>
The vanilla widgets.png / slider.png are only used as a base so that everything the pack does not restyle
(hotbar, locks...) stays vanilla.
"""
import os
import random
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(__file__))
import menu as art  # noqa: E402

BLACK = (0, 0, 0)

def tri(f, bright):
    """Colours of the three territories along a button: turquoise -> violet -> red."""
    t, v, r = ((108, 255, 224), (200, 155, 255), (255, 90, 58)) if bright else ((58, 154, 140), (106, 68, 160), (168, 58, 44))
    return art.mix(t, v, f * 2) if f < 0.5 else art.mix(v, r, (f - 0.5) * 2)


TRI_STATES = {"normal": False, "hover": True, "track_focus": True}

STATES = {
    #           body dark,      body light,     inner light,     inner dark,     outer,            vein
    "normal": ((40, 22, 54), (54, 32, 70), (112, 78, 140), (24, 12, 34), BLACK, (120, 50, 120)),
    "hover": ((72, 34, 92), (90, 46, 112), (255, 176, 222), (60, 20, 70), (255, 95, 174), (255, 120, 196)),
    "disabled": ((30, 26, 34), (36, 32, 40), (62, 56, 68), (20, 18, 24), BLACK, (44, 40, 48)),
    "track": ((20, 12, 28), (26, 16, 36), (48, 30, 64), (12, 6, 18), BLACK, (60, 26, 70)),
    "track_focus": ((24, 14, 34), (30, 18, 42), (90, 50, 110), (14, 8, 20), (255, 95, 174), (90, 36, 96)),
}


def paint(w, h, state, seed):
    dark, light, inner_l, inner_d, outer, vein = STATES[state]
    rng = random.Random(seed)
    noise = [art.PNoise(seed + i, 4096, c) for i, c in enumerate((6, 3))]
    img = Image.new("RGBA", (w, h))
    p = img.load()
    for y in range(h):
        for x in range(w):
            t = art.fbm(noise, x * 1.0, y * 1.0)
            t = t * 0.8 + (1 - y / max(1, h - 1)) * 0.35  # a little lighter on top
            p[x, y] = art.ramp([dark, light], t, x, y) + (255,)
    # a few veins
    for _ in range(max(1, w // 60)):
        x, y = rng.randrange(4, w - 4), rng.randrange(3, h - 3)
        for _ in range(rng.randint(3, 7)):
            if 2 <= x < w - 2 and 2 <= y < h - 2:
                p[x, y] = vein + (255,)
            x += rng.choice((-1, 1))
            y += rng.choice((-1, 0, 1))
    tri_mode = TRI_STATES.get(state)
    for x in range(w):
        o = tri(x / max(1, w - 1), tri_mode) if tri_mode is not None else outer
        il = art.mix(inner_l, o, 0.35) if tri_mode is not None else inner_l
        p[x, 0] = o + (255,)
        p[x, h - 1] = o + (255,)
        if 0 < x < w - 1:
            p[x, 1] = il + (255,)
            p[x, h - 2] = inner_d + (255,)
    left = tri(0, tri_mode) if tri_mode is not None else outer
    right = tri(1, tri_mode) if tri_mode is not None else outer
    for y in range(h):
        p[0, y] = left + (255,)
        p[w - 1, y] = right + (255,)
        if 0 < y < h - 1:
            p[1, y] = inner_l + (255,) if y < h - 2 else inner_d + (255,)
            p[w - 2, y] = inner_d + (255,)
    return img


def globe_on(img, color):
    icons = Image.open(os.path.join(MENU_DIR, "button_icons.png")).convert("RGBA")
    globe = icons.crop((0, 0, 12, 12))
    px = globe.load()
    for y in range(12):
        for x in range(12):
            if px[x, y][3]:
                img.putpixel((4 + x, 4 + y), color + (255,))
    return img


def main():
    global MENU_DIR
    vanilla, MENU_DIR, out = sys.argv[1], sys.argv[2], sys.argv[3]
    gui = os.path.join(out, "assets", "minecraft", "textures", "gui")
    os.makedirs(gui, exist_ok=True)

    widgets = Image.open(os.path.join(vanilla, "widgets.png")).convert("RGBA")
    widgets.paste(paint(200, 20, "disabled", 1), (0, 46))
    widgets.paste(paint(200, 20, "normal", 2), (0, 66))
    widgets.paste(paint(200, 20, "hover", 3), (0, 86))
    widgets.paste(globe_on(paint(20, 20, "normal", 4), (230, 200, 255)), (0, 106))
    widgets.paste(globe_on(paint(20, 20, "hover", 5), (255, 236, 246)), (0, 126))
    widgets.save(os.path.join(gui, "widgets.png"))

    slider = Image.open(os.path.join(vanilla, "slider.png")).convert("RGBA")
    slider.paste(paint(200, 20, "track", 6), (0, 0))
    slider.paste(paint(200, 20, "track_focus", 7), (0, 20))
    slider.paste(paint(200, 20, "normal", 8), (0, 40))
    slider.paste(paint(200, 20, "hover", 9), (0, 60))
    slider.save(os.path.join(gui, "slider.png"))

    for src, dst in (("bg_regular", "options_background"), ("bg_dark", "light_dirt_background"),
                     ("header_separator", "header_separator"), ("footer_separator", "footer_separator")):
        Image.open(os.path.join(MENU_DIR, src + ".png")).save(os.path.join(gui, dst + ".png"))

    icon = Image.open(os.path.join(MENU_DIR, "icon.png")).convert("RGBA").resize((64, 64), Image.NEAREST)
    icon.save(os.path.join(out, "pack.png"))
    with open(os.path.join(out, "pack.mcmeta"), "w", encoding="utf-8") as f:
        f.write('{\n  "pack": {\n    "pack_format": 15,\n    "description": "§bBe§5hem§coon §7: interface (boutons, menus)"\n  }\n}\n')
    print("pack written to", out)


if __name__ == "__main__":
    main()
