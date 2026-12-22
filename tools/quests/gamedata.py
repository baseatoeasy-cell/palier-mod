#!/usr/bin/env python3
"""
Author's tool, never run by the build: reads the mods' public recipes, names and advancements (db.pkl and adv.pkl,
made on the author's computer) and writes gamedata.json, which keeps only what the sheets use.

Usage: python3 gamedata.py <folder of db.pkl and adv.pkl>
"""
import collections
import glob
import json
import os
import pickle
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import tree  # noqa: E402

SRC = sys.argv[1]
sys.path.append(SRC)
REC, TAGS, LANG = pickle.load(open(os.path.join(SRC, "db.pkl"), "rb"))
ADV = pickle.load(open(os.path.join(SRC, "adv.pkl"), "rb"))
KNOWN = set(json.load(open(os.path.join(SRC, "known.json")))["ids"])
EN, FR = LANG["en"], LANG["fr"]
MC_BLOCKS = {b["name"] for b in json.load(open(os.path.join(SRC, "mc_blocks.json")))}

# recipe types worth a word; anything else is only named by the machine's own item when we know it
KIND = {"shaped": "craft", "shapeless": "craft", "smelting": "smelt", "blasting": "blast", "smoking": "smoke", "campfire_cooking": "camp", "stonecutting": "stonecut",
        "smithing_transform": "smith", "smithing": "smith", "brewing": "brew"}
MACHINE = {
    "create:crushing": "create:crushing_wheel", "create:milling": "create:millstone", "create:mixing": "create:mechanical_mixer", "create:pressing": "create:mechanical_press",
    "create:compacting": "create:mechanical_press", "create:deploying": "create:deployer", "create:filling": "create:spout", "create:emptying": "create:item_drain",
    "create:splashing": "create:encased_fan", "create:haunting": "create:encased_fan", "create:cutting": "create:mechanical_saw", "create:mechanical_crafting": "create:mechanical_crafter",
    "create:sequenced_assembly": "create:deployer", "create:item_application": "minecraft:crafting_table", "createaddition:rolling": "createaddition:rolling_mill",
    "createaddition:charging": "createaddition:tesla_coil", "mekanism:sawing": "mekanism:precision_sawmill", "mekanism:crushing": "mekanism:crusher",
    "mekanism:enriching": "mekanism:enrichment_chamber", "mekanism:combining": "mekanism:combiner", "mekanism:metallurgic_infusing": "mekanism:metallurgic_infuser",
    "mekanism:mek_data": "minecraft:crafting_table", "mekanism:crystallizing": "mekanism:chemical_crystallizer", "mekanism:reaction": "mekanism:pressurized_reaction_chamber",
    "mysticalagriculture:infusion": "mysticalagriculture:infusion_altar", "mysticalagriculture:awakening": "mysticalagriculture:awakening_altar",
    "ars_nouveau:enchanting_apparatus": "ars_nouveau:enchanting_apparatus", "ars_nouveau:imbuement": "ars_nouveau:imbuement_chamber", "ars_nouveau:glyph": "ars_nouveau:scribes_table",
    "ars_elemental:armor_upgrade": "ars_nouveau:enchanting_apparatus", "occultism:ritual": "occultism:golden_sacrificial_bowl", "occultism:spirit_fire": "occultism:spirit_fire",
    "goety:ritual": "goety:dark_altar", "goety:cursed_infuser_recipes": "goety:cursed_infuser", "goety:brazier": "goety:necro_brazier", "goety:cauldron": "goety:witch_cauldron",
    "naturesaura:altar": "naturesaura:nature_altar", "naturesaura:tree_ritual": "naturesaura:wood_stand", "naturesaura:offering": "naturesaura:offering_table",
    "powah:energizing": "powah:energizing_orb", "draconicevolution:fusion_crafting": "draconicevolution:crafting_core", "ae2:inscriber": "ae2:inscriber", "ae2:charger": "ae2:charger",
    "farmersdelight:cooking": "farmersdelight:cooking_pot", "farmersdelight:cutting": "farmersdelight:cutting_board", "betterend:infusion": "betterend:infusion_pedestal",
    "bclib:smithing": "minecraft:smithing_table", "bclib:alloying": "betterend:end_stone_smelter", "forbidden_arcanus:clibano_combustion": "forbidden_arcanus:clibano_core",
    "eternal_starlight:alloy": "eternal_starlight:alloy_furnace", "apotheosis:enchanting": "minecraft:enchanting_table", "apotheosis:fletching": "minecraft:fletching_table",
    "iceandfire:dragonforge": "iceandfire:dragonforge_fire_core", "productivebees:centrifuge": "productivebees:centrifuge", "productivebees:advanced_beehive": "productivebees:advanced_oak_beehive",
    "productivebees:bottler": "productivebees:bottler", "saintsdragons:draconic_crucible": "saintsdragons:draconic_crucible", "aether:enchanting": "aether:altar", "aether:freezing": "aether:freezer",
    "toughasnails:water_purifying": "toughasnails:water_purifier", "mob_grinding_utils:solidify": "mob_grinding_utils:xpsolidifier", "occultism:miner": "occultism:dimensional_mineshaft",
}
SKIP = re.compile(r"painting|reprocess|recycl|salvag|stonecut|sawing|bee_conversion|bee_spawning|crush|milling|splashing|fossil|combiner|tconstruct|thermal|immersive|eidolon|astral|alchemistry|botania|campfire")


def clean(key):
    return not re.search(r"[%&{}\\§]", EN.get(key, "") + FR.get(key, ""))


def name_key(item):
    ns, _, path = item.partition(":")
    path = path.replace("/", ".")
    if ns == "minecraft":
        return ("block.minecraft." if path in MC_BLOCKS and path not in ("wheat", "string") else "item.minecraft.") + path
    for kind in ("item", "block"):
        k = "%s.%s.%s" % (kind, ns, path)
        if k in EN:
            # a name with a hole in it ("%s Jetpack") cannot be written alone
            return k if clean(k) else None
    return None


def tag_item(tag):
    """The object that stands for a tag in a short recipe."""
    ns, _, path = tag.partition(":")
    head, _, tail = path.partition("/")
    guess = {"rods/wooden": "stick", "chests/wooden": "chest", "chests": "chest", "glass": "glass", "cobblestone": "cobblestone", "stone": "stone", "string": "string", "leather": "leather",
             "feathers": "feather", "gunpowder": "gunpowder", "ender_pearls": "ender_pearl", "obsidian": "obsidian", "slimeballs": "slime_ball", "nether_stars": "nether_star", "bones": "bone",
             "planks": "oak_planks", "logs": "oak_log", "wool": "white_wool", "glass/colorless": "glass", "dusts/redstone": "redstone", "dusts/glowstone": "glowstone_dust",
             "gems/lapis": "lapis_lazuli", "ingots/brick": "brick", "ingots/nether_brick": "nether_brick", "rods/blaze": "blaze_rod", "wooden_slabs": "oak_slab", "glass_panes": "glass_pane",
             "fences/wooden": "oak_fence", "workbench": "crafting_table", "crops/wheat": "wheat", "dusts/prismarine": "prismarine_shard", "seeds": "wheat_seeds", "eggs": "egg",
             "barrels/wooden": "barrel", "heads": "skeleton_skull", "saplings": "oak_sapling", "coals": "coal", "sand": "sand", "gravel": "gravel", "end_stones": "end_stone",
             "netherrack": "netherrack", "leaves": "oak_leaves", "small_flowers": "poppy", "flowers": "poppy", "candles": "candle", "gems/quartz": "quartz", "gems/prismarine": "prismarine_crystals"}
    if path in guess and "minecraft:" + guess[path] in KNOWN:
        return "minecraft:" + guess[path]
    alias = {"alloys/basic": "mekanism:alloy_infused", "alloys/infused": "mekanism:alloy_infused"}
    if path in alias:
        return alias[path]
    if tail:
        forms = {"ingots": ["%s_ingot", "ingot_%s"], "gems": ["%s", "%s_gem"], "dusts": ["%s_dust", "dust_%s", "%s"], "nuggets": ["%s_nugget", "nugget_%s"], "plates": ["%s_sheet", "%s_plate"],
                 "storage_blocks": ["%s_block", "block_%s"], "dyes": ["%s_dye"], "circuits": ["%s_control_circuit"], "alloys": ["alloy_%s"], "rods": ["%s_rod"], "raw_materials": ["raw_%s"],
                 "crops": ["%s"], "essences": ["%s_essence"], "wires": ["%s_wire"], "ores": ["%s_ore"]}.get(head, [])
        for n in ("minecraft", ns, "create", "mekanism", "behemothmoon", "mysticalagriculture"):
            for f in forms:
                if n + ":" + f % tail.replace("/", "_") in KNOWN:
                    return n + ":" + f % tail.replace("/", "_")
    seen, todo = set(), [tag]
    while todo:
        t = todo.pop(0)
        for v in sorted(TAGS.get(t, []), key=lambda v: (not v.startswith("minecraft:"), len(v))):
            if v.startswith("#"):
                if v[1:] not in seen:
                    seen.add(v[1:])
                    todo.append(v[1:])
            elif v in KNOWN:
                return v
    return None


def recipes(item):
    """The recipes of an object, the most natural one first."""
    ns, path = item.split(":", 1)
    out = []
    for kind, count, ing, name in REC.get(item, []):
        real = {}
        for i, n in ing.items():
            r = tag_item(i[1:]) if i.startswith("#") else i
            if r and r != item:
                real[r] = real.get(r, 0) + n
        if not real:
            continue
        score = 0
        if SKIP.search(kind):
            score += 5
        if any(re.search(r"(_block|_nugget|_storage_block)$|:block_|:nugget_", r) and len(real) == 1 for r in real):
            score += 4
        if len(real) == 1 and "craft" not in kind:
            score += 0.5
        if name[:-5].split("/")[-1] == path:
            score -= 1
        out.append((score, -len(real), kind, count, real))
    out.sort(key=lambda r: r[:2])
    return [r[2:] for r in out]


def kind_of(kind):
    tail = kind.split(":")[-1]
    if kind in MACHINE:
        return "@" + MACHINE[kind]
    if kind.startswith("minecraft:") or ":" not in kind or kind.split(":")[0] in ("cucumber", "bclib"):
        for k, v in KIND.items():
            if k in tail:
                return v
    if "upgrade" in tail or "shape" in tail or "craft" in tail or "tier" in tail or "storage" in tail:
        return "craft"
    return None


def special(token):
    """comb:NAME = the comb of a bee, model:PATH = a data model of Hostile Neural Networks (one object of the game, told apart by its data)."""
    kind, _, name = token.partition(":")
    if kind == "comb":
        import bees
        lines, bee = [], bees.bees[name]
        for how in bees.src.get(name, []) + bees.src.get(name + "_bee", []):
            if how[0] == "breed":
                lines.append("{behemoon.q.breed} §f{%s}§7 + §f{%s}" % (bee_key(how[1]), bee_key(how[2])))
            elif how[0] == "convert":
                thing = how[2].get("item") or tag_item(how[2].get("tag", ""))
                if thing and name_key(thing):
                    lines.append("{behemoon.q.convert} §f{%s}§7 + §f{%s}" % (bee_key(how[1]), name_key(thing)))
            elif how[0] == "nest" and how[1].get("item") and name_key(how[1]["item"]):
                lines.append("{behemoon.q.nest} §f{%s}" % name_key(how[1]["item"]))
        flower = bee.get("flowerBlock") or bee.get("flowerItem") or tag_item(bee.get("flowerTag", ""))
        if flower and name_key(flower):
            lines.append("{behemoon.q.flower} §f{%s}" % name_key(flower))
        return {"id": "productivebees:configurable_honeycomb", "tag": {"EntityTag": {"type": "productivebees:" + name}}, "n": "entity.productivebees.%s_bee" % name, "x": lines[:4]}
    path = glob.glob(os.path.join(SRC, "..", "ext", "hnn", "**", "data_models", name + ".json"), recursive=True)[0]
    j = json.load(open(path))
    drops = [d for d in j.get("fabricator_drops", []) if name_key(d.get("item", "")) and d["item"].split(":")[0] in NAMESPACES]
    lines = ["{behemoon.q.drops}", "§f" + "§7, §f".join("{%s}%s" % (name_key(d["item"]), " ×%d" % d["count"] if d.get("count", 1) > 1 else "") for d in drops[:8])] if drops else []
    n = j["name"] if isinstance(j["name"], str) else j["name"].get("translate")
    return {"id": "hostilenetworks:data_model", "tag": {"data_model": {"id": "hostilenetworks:" + name}}, "n": n, "x": lines}


def bee_key(bee):
    ns, name = bee.split(":")
    return "entity.minecraft." + name if ns == "minecraft" else "entity.productivebees.%s_bee" % re.sub("_bee$", "", name)


NAMESPACES = {i.split(":")[0] for i in KNOWN}


def crops():
    """Mystical Agriculture's seeds are not in the public recipes: they are read from its list of crops."""
    out = {}
    tiers = {"ELEMENTAL": "inferium", "ONE": "inferium", "TWO": "prudentium", "THREE": "tertium", "FOUR": "imperium", "FIVE": "supremium", "SIX": "awakened_supremium"}
    for f in ("ModCrops.java", "ModCropsAdd.java"):
        for m in re.finditer(r'"(\w+)"\), (?:\w+\.)?(\w+), CropType\.(\w+), LazyIngredient\.(item|tag)\("([^"]+)"', open(os.path.join(SRC, f)).read()):
            thing = m[5] if m[4] == "item" else tag_item(m[5])
            base = "soulium_seed_base" if m[3] == "MOB" else "prosperity_seed_base"
            essence = "insanium" if f == "ModCropsAdd.java" else tiers.get(m[2], "inferium")
            essence = "mysticalagradditions:insanium_essence" if essence == "insanium" else "mysticalagriculture:%s_essence" % essence
            if thing and name_key(thing):
                out["mysticalagriculture:%s_seeds" % m[1]] = ["@block.mysticalagriculture.infusion_altar", [[name_key("mysticalagriculture:" + base), 1], [name_key(essence), 4], [name_key(thing), 4]]]
    return out


def nearest(item, nodes, order, usage):
    if item.startswith("comb:"):
        import bees
        name = item[5:]
        return ["comb:" + re.sub("_bee$", "", p.split(":")[1]) for how in bees.src.get(name, []) + bees.src.get(name + "_bee", []) for p in how[1:3]
                if isinstance(p, str) and "comb:" + re.sub("_bee$", "", p.split(":")[1]) in nodes]
    if item.startswith("model:"):
        return []
    """The object of the section this one is made from: the closest in the recipes, then the most specific one."""
    seen, layer = {item}, [item]
    for depth in range(5):
        found, following = [], []
        for i in layer:
            for kind, count, real in recipes(i)[:1 if depth else 2]:
                for r in real:
                    if r in seen:
                        continue
                    seen.add(r)
                    if r in nodes:
                        found.append(r)
                    following.append(r)
        if found:
            return found
        layer = following
    return []


TIERS = [["basic", "advanced", "elite", "ultimate"], ["starter", "basic", "hardened", "blazing", "niotic", "spirited", "nitro"], ["inferium", "prudentium", "tertium", "imperium", "supremium", "awakened_supremium"],
         ["1k", "4k", "16k", "64k", "256k", "1024k", "4096k"], ["novice", "apprentice", "archmage"], ["iron", "gold", "diamond", "netherite"], ["wyvern", "draconic", "chaotic"],
         ["tier_1", "tier_2", "tier_3", "tier_4", "tier_5"], ["common", "uncommon", "rare", "epic", "mythic"]]


def lower_tier(item, nodes):
    """ultimate_x -> elite_x when the recipe is not public."""
    for tiers in TIERS:
        for i in range(len(tiers) - 1, 0, -1):
            m = re.search(r"(?<![a-z0-9])%s(?![a-z0-9])" % tiers[i], item.replace("_", " ").replace(tiers[i].replace("_", " "), tiers[i]))
            if m:
                for lower in reversed(tiers[:i]):
                    other = item.replace(tiers[i], lower)
                    if other in nodes and other != item:
                        return other
                break
    return None


def section_parents(sec, out):
    nodes = {}
    for q in sec["quests"]:
        for t in q["tasks"]:
            if t["type"] == "item":
                nodes.setdefault(t["item"], q["key"])
    order = {q["key"]: i for i, q in enumerate(sec["quests"])}
    cand = {}
    for item, key in nodes.items():
        cand[key] = [nodes[f] for f in nearest(item, nodes, order, None) if nodes[f] != key]
    usage = collections.Counter(c for cs in cand.values() for c in set(cs))
    advs = {q["adv"]: q["key"] for q in sec["quests"] if q.get("adv")}
    parents = {}

    def under(k, target):
        while k:
            if k == target:
                return True
            k = parents.get(k)
        return False

    first = sec["quests"][0]["key"]
    lead = first if not sec["quests"][0].get("shared") else None
    last, heads, below = None, {}, collections.Counter()
    sizes = collections.Counter(q["shared"] for q in sec["quests"] if q.get("shared"))
    for q in sec["quests"]:
        k = q["key"]
        if q.get("parent"):
            p = nodes.get(q["parent"])
            if not p:
                print("no such parent in the section:", k, q["parent"])
            elif not under(p, k):
                parents[k] = p
        elif q.get("adv"):
            a = ADV.get(q["adv"], {}).get("parent")
            while a and a not in advs:
                a = ADV.get(a, {}).get("parent")
            if a and not under(advs[a], k):
                parents[k] = advs[a]
        else:
            for p in sorted(set(cand.get(k, [])), key=lambda p: (usage[p], order[p])):
                if p != k and not under(p, k):
                    parents[k] = p
                    break
        if k not in parents and q.get("auto"):
            low = lower_tier(q["auto"], nodes)
            if low and not under(nodes[low], k):
                parents[k] = nodes[low]
        g = q.get("shared")
        if g and lead and (k not in parents or sizes[g] > 3 and parents[k] in (lead, first)):
            # a list without recipes: its first object hangs under the object written just before it, the others under that first one
            up = heads.get(g) or (last if last and below[lead] >= 5 else lead)
            if not under(up, k):
                parents[k] = up
            if g not in heads:
                heads[g] = last = k
                below[lead] += 1
        if not g:
            lead, last = k, None
        if k not in parents and k != first and not under(first, k):
            parents[k] = first
    out.update(parents)


def advancement(a):
    d = ADV[a]["display"]
    icon = d.get("icon", {})
    out = {"icon": icon.get("item") or icon.get("id"), "frame": d.get("frame", "task")}
    for k in ("title", "description"):
        v = d.get(k)
        if isinstance(v, dict) and "translate" in v:
            if not clean(v["translate"]):
                continue
            out[k] = "k:" + v["translate"]
            if v["translate"] not in FR:
                out["en"] = True
        elif isinstance(v, dict) and v.get("text"):
            out[k] = v["text"]
        elif isinstance(v, str):
            out[k] = v
    if out["icon"] not in KNOWN:
        out["icon"] = None
    return out


def main():
    own = {"behemothmoon", "thieves_tides", "sentinelles", "goldenwarden", "rottweilercompanions", "lunardynasty", "behemoon_backpacks", "behemoon_robotics", "renforceur", "linkedcrafting"}
    children = {}
    for k, v in ADV.items():
        children.setdefault(v.get("parent"), []).append(k)

    def family(k):
        return [k] + [d for c in children.get(k, []) for d in family(c)]

    lines = [l for p in glob.glob(os.path.join(tree.HERE, "sheets", "*.txt")) for l in open(p, encoding="utf-8") if l.startswith("% ")]
    data = {"items": {}, "adv": {}, "parents": {}, "family": {}}
    for l in lines:
        for a in l[2:].split():
            if a.endswith(">"):
                data["family"][a.strip("!>")] = family(a.strip("!>"))
            for k in ADV:
                if k == a or (a.endswith("*") and k.startswith(a[:-1])) or (a.endswith(">") and k in data["family"][a.strip("!>")]):
                    d = ADV[k].get("display")
                    triggers = {c.get("trigger") for c in ADV[k].get("criteria", {}).values()}
                    if d and (not d.get("hidden") or k == a) and not (triggers <= {"minecraft:tick"} or (not ADV[k].get("parent") and triggers <= {"minecraft:tick", "minecraft:location"})):
                        e = advancement(k)
                        if k.split(":")[0] in own or not e.pop("en", None):      # another mod's text only if it exists in French
                            e.pop("en", None)
                            data["adv"][k] = e
    tree.DATA.clear()
    tree.DATA.update(data)
    import sheet
    bad, seeds = [], crops()
    for ch in sheet.read_all():
        for sec in ch["sections"]:
            if not any(q.get("auto") or q.get("adv") for q in sec["quests"]):
                continue
            if "grid" not in sec["opt"]:
                section_parents(sec, data["parents"])
            for q in sec["quests"]:
                if q.get("auto"):
                    i = q["auto"]
                    if i.startswith(("comb:", "model:")):
                        data["items"][i] = special(i)
                        continue
                    if i not in KNOWN:
                        bad.append("%s %s" % (q["where"], i))
                    e = {}
                    k = name_key(i)
                    if k:
                        e["n"] = k
                    rs = recipes(i)
                    if rs:
                        kind, count, real = rs[0]
                        m = kind_of(kind)
                        names = [[name_key(r) or "", n] for r, n in sorted(real.items(), key=lambda r: -r[1])]
                        if m and m.startswith("@"):
                            m = name_key(m[1:]) and "@" + name_key(m[1:])
                        if m and len(names) <= 7 and all(n[0] for n in names):
                            e["r"] = [m, names]
                    if i in seeds:
                        e["r"] = seeds[i]
                    data["items"][i] = e
    json.dump(data, open(os.path.join(tree.HERE, "gamedata.json"), "w", encoding="utf-8"), ensure_ascii=False, sort_keys=True, indent=0, separators=(",", ":"))
    print(len(data["items"]), "objects,", sum("n" in e for e in data["items"].values()), "named,", sum("r" in e for e in data["items"].values()), "with a recipe,",
          len(data["adv"]), "advancements,", len(data["parents"]), "branches")
    for b in bad:
        print("unknown object:", b)


if __name__ == "__main__":
    main()
