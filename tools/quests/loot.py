#!/usr/bin/env python3
"""
Random finds given by the quests: one theme per chapter, three sizes. A quest marked s, m or l draws one object at random
in its chapter's table: useful in what you are doing, never enough to skip a step.

THEMES: chapter theme -> icon, name, color, objects "id s m l weight" (0 = not in that size).
"""
COMMON = """minecraft:emerald 1 3 8 3
minecraft:experience_bottle 1 4 10 3
minecraft:iron_ingot 2 5 12 3
minecraft:gold_ingot 0 3 8 2
minecraft:diamond 0 1 3 1
waystones:warp_scroll 0 1 3 1"""

THEMES = {
    "chemin": ("minecraft:chest", "Trouvaille du voyageur", "Traveller's find", """minecraft:cooked_beef 4 8 16 4
minecraft:golden_carrot 2 6 12 3
minecraft:torch 8 16 32 3
minecraft:arrow 8 16 32 3
minecraft:ender_pearl 0 2 4 2
minecraft:golden_apple 0 1 2 1"""),
    "table": ("farmersdelight:cooking_pot", "Panier garni", "Picnic basket", """farmersdelight:tomato_seeds 2 4 8 3
farmersdelight:rice 2 6 12 3
farmersdelight:onion 2 6 12 3
farmersdelight:cabbage_seeds 2 4 8 3
toughasnails:purified_water_bottle 1 2 4 3
minecraft:honey_bottle 1 2 4 2
farmersdelight:hamburger 1 2 4 2
farmersdelight:canvas 2 4 8 2"""),
    "maison": ("minecraft:lantern", "Coup de main du bricoleur", "Handyman's help", """minecraft:oak_log 8 16 32 3
minecraft:glass 8 16 32 3
minecraft:bricks 8 16 32 2
minecraft:lantern 2 4 8 3
minecraft:chest 1 2 4 3
minecraft:leather 2 4 8 3
minecraft:redstone 4 8 16 3
supplementaries:flax_seeds 2 4 6 1"""),
    "nature": ("minecraft:oak_sapling", "Cadeau de la forêt", "Gift of the forest", """minecraft:bone_meal 4 8 16 3
minecraft:lead 1 2 4 3
minecraft:name_tag 0 1 2 2
minecraft:beef 4 8 16 3
minecraft:cod 4 8 16 3
minecraft:apple 4 8 12 3
minecraft:golden_carrot 0 4 8 2
minecraft:leather 2 4 8 2"""),
    "village": ("minecraft:emerald", "Bourse du marchand", "Merchant's purse", """minecraft:emerald 3 6 14 5
minecraft:bread 4 8 16 3
minecraft:book 1 3 6 3
minecraft:paper 6 12 24 2
minecraft:hay_block 1 3 6 2
minecraft:gold_nugget 6 12 24 3"""),
    "mers": ("minecraft:heart_of_the_sea", "Trésor échoué", "Washed up treasure", """minecraft:cod 4 8 12 3
minecraft:prismarine_shard 3 8 16 3
minecraft:gold_nugget 6 14 27 4
minecraft:nautilus_shell 0 1 3 2
minecraft:gunpowder 2 6 12 3
minecraft:kelp 6 12 24 2
minecraft:sponge 0 0 2 1"""),
    "explorer": ("minecraft:compass", "Besace d'explorateur", "Explorer's satchel", """minecraft:bread 4 8 16 3
minecraft:torch 12 24 48 3
minecraft:map 1 2 3 1
waystones:warp_scroll 1 2 4 3
minecraft:firework_rocket 3 8 16 3
minecraft:ender_pearl 1 3 6 3
minecraft:scaffolding 6 12 24 2
minecraft:golden_apple 0 1 2 1"""),
    "nether": ("minecraft:blaze_powder", "Butin du Nether", "Nether loot", """minecraft:quartz 4 10 20 4
minecraft:blaze_powder 1 3 6 3
minecraft:magma_cream 1 2 4 2
minecraft:glowstone_dust 4 8 16 3
minecraft:soul_sand 4 8 16 2
minecraft:nether_wart 2 5 10 2
minecraft:obsidian 2 5 10 3
minecraft:netherite_scrap 0 0 1 1"""),
    "end": ("minecraft:chorus_fruit", "Butin de l'End", "End loot", """minecraft:chorus_fruit 4 8 16 3
minecraft:ender_pearl 2 4 8 4
minecraft:end_stone 8 16 32 2
minecraft:purpur_block 8 16 32 1
minecraft:shulker_shell 0 1 2 2
minecraft:dragon_breath 0 1 3 1
minecraft:obsidian 3 6 12 3"""),
    "combat": ("minecraft:iron_sword", "Prise de guerre", "Spoils of war", """minecraft:arrow 8 20 40 4
minecraft:cooked_beef 4 8 16 3
minecraft:golden_apple 0 1 2 2
minecraft:gunpowder 2 5 10 3
minecraft:bone 4 8 16 3
minecraft:shield 0 1 1 1
minecraft:spectral_arrow 4 10 20 2"""),
    "equip": ("apotheosis:gem_dust", "Coffret d'enchanteur", "Enchanter's case", """minecraft:lapis_lazuli 4 10 20 4
minecraft:book 2 4 8 3
minecraft:experience_bottle 2 5 12 4
apotheosis:gem_dust 1 3 6 3
apotheosis:common_material 1 3 6 2
apotheosis:uncommon_material 0 2 4 2
apotheosis:rare_material 0 0 2 1"""),
    "boss": ("minecraft:wither_skeleton_skull", "Trophée", "Trophy", """minecraft:golden_apple 1 2 4 4
minecraft:arrow 16 32 64 3
minecraft:totem_of_undying 0 0 1 1
minecraft:diamond 0 2 4 2
minecraft:ghast_tear 0 1 3 2
minecraft:netherite_scrap 0 0 2 1
minecraft:cooked_beef 6 12 20 3"""),
    "lune": ("behemothmoon:lunar_almanac", "Éclat du ciel", "Shard of the sky", """behemothmoon:lunar_coal 2 5 10 3
minecraft:amethyst_shard 3 8 16 3
minecraft:golden_carrot 3 6 12 3
minecraft:glowstone_dust 4 8 16 3
minecraft:spectral_arrow 6 12 24 3
behemothmoon:lunar_silver_ingot 0 2 5 2
behemothmoon:selenite_gem 0 1 2 1"""),
    "ars": ("ars_nouveau:source_gem", "Besace d'apprenti", "Apprentice's satchel", """ars_nouveau:source_gem 2 6 12 4
ars_nouveau:magebloom_fiber 1 3 6 3
ars_nouveau:sourceberry_bush 3 6 12 3
minecraft:lapis_lazuli 3 8 16 3
ars_nouveau:blank_parchment 1 2 4 2
minecraft:amethyst_shard 2 6 12 3"""),
    "sorts": ("irons_spellbooks:arcane_essence", "Sacoche de mage", "Mage's pouch", """irons_spellbooks:arcane_essence 2 5 10 4
irons_spellbooks:common_ink 1 2 4 3
irons_spellbooks:uncommon_ink 0 1 3 2
irons_spellbooks:rare_ink 0 0 2 1
irons_spellbooks:magic_cloth 0 1 3 2
minecraft:paper 4 8 16 3
minecraft:lapis_lazuli 3 8 16 3"""),
    "occulte": ("occultism:otherworld_ashes", "Offrande", "Offering", """occultism:otherworld_ashes 2 5 10 3
occultism:otherworld_essence 0 2 5 2
occultism:datura_seeds 2 4 8 3
minecraft:candle 1 3 6 3
minecraft:redstone 4 8 16 3
evilcraft:dark_gem 0 1 3 2
evilcraft:hardened_blood_shard 1 3 6 2"""),
    "aura": ("naturesaura:gold_leaf", "Don de l'aura", "Gift of the aura", """naturesaura:gold_leaf 1 3 6 4
naturesaura:gold_powder 1 3 6 3
naturesaura:infused_iron 0 2 5 3
forbidden_arcanus:arcane_crystal 0 1 3 2
forbidden_arcanus:rune 0 1 2 1
minecraft:oak_sapling 2 4 8 3
minecraft:bone_meal 4 8 16 3"""),
    "goety": ("goety:ectoplasm", "Reste d'une âme", "Remains of a soul", """goety:ectoplasm 1 3 6 3
goety:cursed_ingot 0 1 3 3
goety:dark_ingot 0 0 2 1
minecraft:bone 4 8 16 3
minecraft:rotten_flesh 6 12 24 3
minecraft:soul_sand 4 8 16 3
goety:magic_emerald 0 1 2 2"""),
    "create": ("create:cogwheel", "Caisse d'ingénieur", "Engineer's crate", """create:andesite_alloy 4 8 16 4
create:shaft 4 8 16 3
create:cogwheel 2 6 12 3
create:zinc_ingot 2 6 12 3
create:brass_ingot 0 3 8 3
create:rose_quartz 1 3 6 2
create:electron_tube 0 1 3 2
create:precision_mechanism 0 0 1 1"""),
    "mekanism": ("mekanism:ingot_osmium", "Colis de l'usine", "Factory parcel", """mekanism:ingot_osmium 2 5 10 4
mekanism:ingot_steel 1 3 8 3
mekanism:alloy_infused 1 3 6 3
mekanism:basic_control_circuit 1 2 4 3
mekanism:advanced_control_circuit 0 1 2 2
mekanism:alloy_reinforced 0 1 3 2
mekanism:enriched_redstone 2 4 8 2
mekanism:energy_tablet 0 1 2 1"""),
    "energie": ("powah:steel_energized", "Batterie de secours", "Spare battery", """powah:dielectric_paste 2 5 10 3
powah:uraninite_raw 1 3 6 3
powah:steel_energized 0 2 5 3
powah:capacitor_basic_tiny 1 2 4 3
minecraft:coal 6 12 24 3
minecraft:redstone 6 12 24 3
powah:capacitor_basic 0 1 2 2"""),
    "draco": ("draconicevolution:draconium_ingot", "Écaille ancienne", "Ancient scale", """draconicevolution:draconium_dust 1 3 6 4
draconicevolution:draconium_ingot 0 2 4 3
minecraft:obsidian 4 8 16 3
minecraft:ender_pearl 2 4 8 3
minecraft:gold_ingot 3 6 12 3
minecraft:diamond 0 2 4 2"""),
    "robots": ("sentinelles:bullets", "Caisse de pièces", "Crate of parts", """sentinelles:bullets 8 20 40 4
minecraft:redstone 6 12 24 3
minecraft:copper_ingot 6 12 24 3
minecraft:iron_ingot 4 8 16 3
create:andesite_alloy 4 8 16 2
sentinelles:blank_module 0 1 2 1
minecraft:gunpowder 2 6 12 2"""),
    "logi": ("pipez:item_pipe", "Carton de livraison", "Delivery box", """minecraft:hopper 1 2 4 3
minecraft:redstone 6 12 24 4
minecraft:repeater 2 4 8 3
minecraft:observer 1 2 4 2
pipez:item_pipe 4 8 16 3
modularrouters:blank_module 1 2 4 2
minecraft:quartz 4 8 16 3"""),
    "ae2": ("ae2:fluix_crystal", "Paquet du réseau", "Network packet", """ae2:certus_quartz_crystal 3 8 16 4
ae2:fluix_crystal 1 4 8 3
ae2:silicon 2 5 10 3
ae2:logic_processor 0 1 3 2
ae2:calculation_processor 0 1 3 2
ae2:engineering_processor 0 0 2 1
minecraft:redstone 6 12 24 3"""),
    "rs": ("refinedstorage:quartz_enriched_iron", "Paquet du réseau", "Network packet", """refinedstorage:quartz_enriched_iron 2 5 10 4
refinedstorage:silicon 2 5 10 3
refinedstorage:basic_processor 0 1 3 3
refinedstorage:improved_processor 0 1 2 2
refinedstorage:advanced_processor 0 0 2 1
minecraft:quartz 4 10 20 3
minecraft:redstone 6 12 24 3"""),
    "mystique": ("mysticalagriculture:inferium_essence", "Récolte surprise", "Surprise harvest", """mysticalagriculture:inferium_essence 4 12 24 4
mysticalagriculture:prosperity_shard 2 6 12 4
mysticalagriculture:prudentium_essence 0 3 8 3
mysticalagriculture:tertium_essence 0 1 4 2
mysticalagriculture:imperium_essence 0 0 2 1
mysticalagriculture:mystical_fertilizer 0 2 4 2
minecraft:bone_meal 6 12 24 3"""),
    "abeilles": ("minecraft:honeycomb", "Panier de l'apiculteur", "Beekeeper's basket", """minecraft:honeycomb 3 6 12 4
minecraft:honey_bottle 2 4 8 3
minecraft:poppy 4 8 16 3
productivebees:honey_treat 1 2 4 3
minecraft:glass_bottle 3 6 12 2
productivebees:wax 2 5 10 2"""),
    "monstres": ("minecraft:rotten_flesh", "Échantillon", "Sample", """minecraft:bone 6 12 24 3
minecraft:gunpowder 3 6 12 3
minecraft:string 4 8 16 3
minecraft:blaze_rod 0 2 4 2
minecraft:ender_pearl 1 3 6 3
minecraft:slime_ball 2 5 10 3
minecraft:ghast_tear 0 1 2 1
minecraft:experience_bottle 2 5 10 3"""),
}

THEME_OF = {"v_table": "table", "v_maison": "maison", "v_stockage": "maison", "v_compagnons": "nature", "v_prehist": "nature", "v_village": "village", "v_mers": "mers", "e_voyage": "explorer",
            "e_nether": "nether", "e_end": "end", "c_combat": "combat", "c_equip": "equip", "c_reliques": "equip", "c_boss": "boss", "c_dragons": "boss", "c_lunes": "lune", "b_lune": "lune", "b_ciel": "lune", "m_ars": "ars",
            "m_sorts": "sorts", "m_occulte": "occulte", "m_evil": "occulte", "m_nature": "aura", "m_goety": "goety", "a_create": "create", "a_mek": "mekanism", "a_energie": "energie", "a_draco": "draco",
            "a_robots": "robots", "a_logi": "logi", "a_secu": "logi", "a_ae2": "ae2", "a_rs": "rs", "r_mystique": "mystique", "r_graines": "mystique", "r_abeilles": "abeilles", "r_monstres": "monstres"}
THEME_OF.update({k: t for t, ks in {
    "nature": "rottw golemsx hedgem natural betes arbres varietes raxi", "table": "soif saisonsm fermier poissons", "village": "marchem villageoism easyv recrue illagersb nainsd", "chemin": "competences portes tombe",
    "maison": "stockage sacsados fours coffresfer linked meublescfm supplem chippedm comfortsm poche photo fetesm",
    "explorer": "boussolesm waystonesm ruines avions petitsnavires bop skyd alexsc prehistd undergd aetherd twilight othersd starld", "energie": "jetpacks mekgen elec",
    "nether": "netherd bygoned lavepeche", "abeilles": "bumbled", "end": "endd bettend enderitem",
    "mers": "aquatique piratesm maraisb", "combat": "epicf betterc simplew samourai", "equip": "lunaired renfo apotheosem relique artefactsm enigmatique reliquairem coeursb",
    "boss": "doreb cataclysme dragonsiaf saintd mowzieb massif legendaires mutants", "monstres": "chaosb mortsb reseauxn fermesm", "ars": "arsn", "sorts": "traveloptic grimoiresc",
    "occulte": "occultm evilc", "aura": "auram arcanusm", "goety": "goety", "robots": "tourelles", "logi": "pipezm routeursm paquetsm dimsto poubelles securite redpen",
    "ae2": "ae2plus", "mystique": "potsb"}.items() for k in ks.split()})
SIZES = {"s": ("", ""), "m": (" (belle)", " (good)"), "l": (" (rare)", " (rare)")}


def theme(chapter):
    if chapter in THEME_OF:
        return THEME_OF[chapter]
    return "explorer" if chapter.startswith("e_") else "chemin"


def tables():
    """Every table: key, icon, French, English, rewards [(item, count, weight)]"""
    out = []
    for key, (icon, fr, en, text) in THEMES.items():
        rows = [l.split() for l in (text + "\n" + COMMON).split("\n")]
        for i, size in enumerate(SIZES):
            seen, rewards = set(), []
            for row in rows:
                n = int(row[1 + i])
                if n and row[0] not in seen:
                    seen.add(row[0])
                    rewards.append((row[0], n, int(row[4])))
            out.append(("find_%s_%s" % (key, size), icon, fr + SIZES[size][0], en + SIZES[size][1], rewards))
    return out
