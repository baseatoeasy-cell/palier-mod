import json, sys, os
out = sys.argv[1]
fr = {}
en = {}
def add(key, f, e):
    fr[key] = f; en[key] = e

add("key.categories.paliers", "Behemoon : Paliers", "Behemoon: Tiers")
add("key.paliers.open", "Menu des paliers", "Tier menu")

tiers = {
 "debutant": ("Débutant", "Beginner"),
 "aventurier": ("Aventurier", "Adventurer"),
 "expert": ("Expert", "Expert"),
 "maitre": ("Maître", "Master"),
 "legende": ("Légende", "Legend"),
 "mystere": ("Ascendant", "Ascendant"),
 "heros_astral": ("Héros astral", "Astral Hero"),
}
for k,(f,e) in tiers.items():
    add("paliers.tier."+k, f, e)

add("paliers.unknown", "?", "?")

# messages
add("paliers.msg.awaken", "☾ %1$s ouvre les yeux sous %2$s.", "☾ %1$s opens their eyes under %2$s.")
add("paliers.msg.awaken.place", "la Lune de Behemoon", "the Moon of Behemoon")
add("paliers.intro.first", "La Lune s'est levée. Elle t'attendait, %s.", "The Moon has risen. It was waiting for you, %s.")
add("paliers.intro.first2", "Tout le monde commence en bas. Personne n'est forcé d'y rester.", "Everyone starts at the bottom. No one has to stay there.")
add("paliers.intro.back", "La Lune se souvient de toi, %s.", "The Moon remembers you, %s.")
add("paliers.intro.back2", "Palier : %s", "Tier: %s")
add("paliers.intro.loading", "Le monde s'éveille... %s %%", "The world awakens... %s%%")
add("paliers.intro.ready", "Le monde est prêt", "The world is ready")
add("paliers.schema.no_recipe", "Pas de recette : il se trouve, se gagne ou s'obtient autrement. L'explication est juste en dessous.", "No recipe: it is found, won or obtained another way. The explanation is just below.")
add("paliers.schema.layer", "Étage %s / %s", "Layer %s / %s")
add("paliers.msg.ready", "Tu peux passer au palier %s ! Ouvre le menu des paliers (%s) quand tu te sens prêt.",
    "You can move up to the %s tier! Open the tier menu (%s) when you feel ready.")
add("paliers.msg.door_open", "L'End s'ouvre à toi. Entre dans un portail de l'End pour tenter de devenir %s.",
    "The End opens to you. Step into an End portal to try to become %s.")
add("paliers.advancement.legendary", "%s a accompli l'exploit légendaire %s", "%s has achieved the legendary feat %s")
add("paliers.msg.promoted_all", "%s a atteint le palier %s !", "%s reached the %s tier!")
add("paliers.msg.promoted_subtitle", "Nouveau palier atteint • touche P", "New tier reached • P key")
add("paliers.msg.end_consent", "C'est décidé. Passe le portail : quand l'Ender Dragon tombera, tu deviendras Maître.",
    "It is decided. Go through the portal: when the Ender Dragon falls, you will become a Master.")
add("paliers.msg.end_sealed", "L'End est scellé. Conditions de Maître : %s/%s.", "The End is sealed. Master conditions: %s/%s.")
add("paliers.msg.end_sealed_tier", "L'End est scellé. Deviens d'abord %s.", "The End is sealed. Become %s first.")
add("paliers.msg.seal_locked", "Ce sceau ne répond qu'à partir du palier %s.", "This seal only answers from the %s tier.")

add("paliers.msg.boss_seal_locked", "Le sceau reste muet. Il n'éveille le Golden Warden qu'à partir du palier %s.", "The seal stays silent. It only wakes the Golden Warden from the %s tier.")
add("paliers.msg.ascendant_waits", "Tu as marché sur Béhémoon ! Il reste des épreuves avant de devenir %s : %s/%s remplies. Menu des paliers : %s.",
    "You have walked on Behemoon! Trials remain before you become %s: %s/%s met. Tier menu: %s.")
add("paliers.msg.hero_waits", "Khar'Zuul est tombé ! Il reste des épreuves avant de devenir %s : %s/%s remplies. Menu des paliers : %s.",
    "Khar'Zuul has fallen! Trials remain before you become %s: %s/%s met. Tier menu: %s.")
add("paliers.msg.journey_sealed", "La lumière te repousse : Béhémoon est la dernière épreuve. %s/%s autres réussies.", "The light pushes you back: Behemoon is the last trial. %s/%s others passed.")
add("paliers.msg.journey_tier", "La lumière te repousse : elle n'emporte personne en dessous de %s.", "The light pushes you back: it carries no one below %s.")
# info / commands
add("paliers.cmd.verify_all_possible", "Les %s conditions des paliers peuvent toutes être remplies dans ce pack.", "All %s tier conditions can be met in this pack.")
add("paliers.cmd.verify_impossible", "%s condition(s) impossibles dans ce pack, donc plus demandées : %s", "%s condition(s) impossible in this pack, so no longer asked for: %s")
add("paliers.cmd.forced", "%s condition(s) validées à la main pour %s.", "%s condition(s) validated by hand for %s.")
add("paliers.cmd.unforced", "%s validation(s) à la main retirées pour %s.", "%s hand validation(s) removed for %s.")
add("paliers.cmd.force_unknown", "Aucune condition ne correspond à « %s ».", "No condition matches \"%s\".")
# Golden Warden: the advancements its own mod leaves out
for k, ft, fd, et, ed in [
    ("golden_city", "La cité oubliée", "Trouver la cité dorée ancienne.", "The Forgotten City", "Find the Golden Ancient City."),
    ("golden_sword", "Le poids de l'histoire", "Obtenir l'épée dorée ancienne.", "The Weight of History", "Get the Ancient Golden Sword."),
    ("sanctuary_bow", "Trait de lumière", "Obtenir l'arc du Sanctuaire.", "Shaft of Light", "Get the Sanctuary Bow."),
    ("ancient_pickaxe", "La roche s'incline", "Obtenir la pioche dorée ancienne.", "The Rock Bows", "Get the Ancient Golden Pickaxe."),
    ("golden_arsenal", "L'arsenal du Sanctuaire", "Réunir l'épée, l'arc et la pioche de l'ancienne cité.", "Arsenal of the Sanctuary", "Gather the sword, the bow and the pickaxe of the ancient city."),
]:
    add("advancements.goldenwarden.%s.title" % k, ft, et)
    add("advancements.goldenwarden.%s.description" % k, fd, ed)
add("paliers.info.header", "%s : palier %s", "%s: %s tier")
add("paliers.info.none", "Aucun palier suivant disponible pour l'instant.", "No next tier available for now.")
add("paliers.info.next", "Pour le palier %s :", "For the %s tier:")
add("paliers.cmd.reload", "Config des paliers relue (%s).", "Tier config reloaded (%s).")
add("paliers.cmd.set", "%s est maintenant au palier %s.", "%s is now at the %s tier.")
add("paliers.cmd.set_skills", "Toutes les compétences sont au niveau %s.", "Every skill is at level %s.")
add("paliers.cmd.verify_ok", "Tous les identifiants de la config existent dans le pack.", "Every id of the config exists in the pack.")
add("paliers.cmd.verify_problems", "%s identifiant(s) ne trouvent rien dans le pack :", "%s id(s) match nothing in the pack:")
add("paliers.cmd.verify_extra_dim", "Dimension comptée mais absente de la liste « counted » : %s", "Dimension counted but missing from the \"counted\" list: %s")
add("paliers.cmd.candidates", "%s mobs costauds (150 PV ou plus) ne sont pas traités comme des boss :", "%s strong mobs (150+ health) are not treated as bosses:")

# menu
add("paliers.menu.title", "Paliers", "Tiers")
add("paliers.menu.brand", "B E H E M O O N", "B E H E M O O N")
add("paliers.menu.ready", "Je suis prêt", "I am ready")
add("paliers.menu.confirm", "Confirmer (pas de retour)", "Confirm (no going back)")
add("paliers.menu.not_ready", "Pas encore", "Not yet")
add("paliers.menu.enter_end", "J'entre dans l'End", "I enter the End")
add("paliers.menu.continue", "Continuer", "Continue")
add("paliers.menu.close", "Fermer", "Close")
add("paliers.menu.conditions", "Conditions (dans l'ordre que tu veux)", "Conditions (in any order)")
add("paliers.menu.conditions_done", "Conditions de ce palier", "Conditions of this tier")
add("paliers.menu.final_prefix", "Puis : ", "Then: ")
add("paliers.menu.hint_ready", "Tout est prêt. Pas de retour possible une fois le palier franchi.", "Everything is ready. There is no going back once you move up.")
add("paliers.menu.hint_progress", "Tout ce que tu as fait depuis le premier jour compte déjà.", "Everything you did since day one already counts.")
add("paliers.menu.hint_end", "L'End reste scellé tant que les autres conditions ne sont pas remplies.", "The End stays sealed until the other conditions are met.")
add("paliers.menu.hint_door", "L'End s'ouvre : passe un portail de l'End pour donner ton accord.", "The End opens: step into an End portal to give your consent.")
add("paliers.menu.hint_dragon", "Tu as donné ton accord : tue l'Ender Dragon pour devenir Maître (s'il est déjà mort, fais-le revenir avec 4 cristaux de l'End).",
    "You gave your consent: kill the Ender Dragon to become a Master (if it is already dead, bring it back with 4 End crystals).")
add("paliers.menu.status_current", "Ton palier", "Your tier")
add("paliers.menu.status_reached", "Atteint", "Reached")
add("paliers.menu.status_ready", "Prêt !", "Ready!")
add("paliers.menu.status_next", "Prochain palier", "Next tier")
add("paliers.menu.status_later", "Plus tard", "Later")
add("paliers.menu.slide", "%s/%s", "%s/%s")
add("paliers.menu.levels", "Monstres niveau %s à %s", "Mobs level %s to %s")
add("paliers.menu.boss", "Boss +%s %%", "Bosses +%s%%")
add("paliers.menu.banner_dimension", "Nouvelle dimension : %s (%s/%s)", "New dimension: %s (%s/%s)")
add("paliers.menu.banner_ready", "Tu es prêt pour le palier suivant !", "You are ready for the next tier!")
add("paliers.menu.banner_end", "Le seuil de l'End", "The threshold of the End")
add("paliers.menu.banner_promoted", "Nouveau palier atteint !", "New tier reached!")

# what changes
add("paliers.change.debutant",
    "Le début de l'aventure. Seules les lunes classiques se lèvent (lune de sang, de la moisson, bleue). Remplis les conditions du palier suivant dans l'ordre que tu veux : tout ce que tu fais depuis le premier jour est noté. Aucune dimension n'est fermée, sauf l'End, et le passage vers Béhémoon tout à la fin.",
    "The adventure begins. Only the classic moons rise (blood, harvest, blue). Meet the next tier's conditions in any order: everything you do since day one is written down. No dimension is closed, except the End, and the passage to Behemoon at the very end.")
add("paliers.change.aventurier",
    "Les monstres montent en niveau : plus de vie, plus de dégâts, et plus d'expérience (+3 % par niveau). Majrusz passe au stade Aventurier. Les lunes restent classiques.",
    "Mobs level up: more health, more damage, and more experience (+3% per level). Majrusz moves to the Adventurer stage. The moons stay classic.")
add("paliers.change.expert",
    "Toutes les lunes peuvent maintenant se lever : super lunes et Lune Béhémoth, et les sceaux lunaires avancés répondent. Les boss deviennent plus coriaces (+25 % de vie par joueur en plus). Les pirates qui t'en veulent lancent leurs raids. Majrusz passe au stade Expert.",
    "Every moon can now rise: super moons and the Behemoth Moon, and the advanced lunar seals answer. Bosses get tougher (+25% health per extra player). Pirates who hold a grudge start their raids. Majrusz moves to the Expert stage.")
add("paliers.change.maitre",
    "Le palier se gagne dans l'End : quand toutes les autres conditions sont remplies, l'End s'ouvre. Entre, et tue l'Ender Dragon. Le sceau du Golden Warden te répondra. Majrusz passe au stade Maître.",
    "This tier is won in the End: once every other condition is met, the End opens. Go in, and kill the Ender Dragon. The Golden Warden's seal will answer you. Majrusz moves to the Master stage.")
add("paliers.change.legende",
    "Le sommet de ton monde. Atteindre Légende, c'est avoir tout affronté ici-bas... et pouvoir enfin rejoindre Béhémoon.",
    "The summit of your world. Reaching Legend means having faced everything down here... and being able to join Behemoon at last.")
add("paliers.change.mystere",
    "Le passage vers Béhémoon. Remplis les plus grandes épreuves de ton monde, dans l'ordre que tu veux. Alors seulement, la lumière d'un autel sélénien te portera sur la lune : c'est la dernière.",
    "The passage to Behemoon. Pass the greatest trials of your world, in any order. Only then will the light of a Selenian altar carry you to the moon: the last one.")
add("paliers.change.heros_astral",
    "Le dernier palier. Connais chaque peuple, chaque créature et chaque rivage de Béhémoon, abats les deux bras de la Légion et leur Chef, puis Khar'Zuul, le Cœur Noir.",
    "The last tier. Know every people, every creature and every shore of Behemoon, bring down both arms of the Legion and their Chief, then Khar'Zuul, the Black Heart.")
add("paliers.event.mystere",
    "Pour devenir Ascendant : remplis toutes ces conditions, puis pars pour Béhémoon. Ce voyage est la dernière étape : avant, la lumière de l'autel sélénien te repousse. Le palier vient alors tout seul.",
    "To become Ascendant: meet all these conditions, then leave for Behemoon. That journey is the last step: until then, the light of the Selenian altar pushes you back. The tier then comes by itself.")
add("paliers.event.heros_astral",
    "Pour devenir Héros astral : vis pleinement sur Béhémoon et mets fin au règne de Khar'Zuul. Remplis toutes ces conditions, dans l'ordre que tu veux : le palier vient alors tout seul.",
    "To become an Astral Hero: live fully on Behemoon and end the reign of Khar'Zuul. Meet all these conditions, in any order: the tier then comes by itself.")
add("paliers.event.done",
    "Palier atteint par ton voyage.",
    "Tier reached by your journey.")

# conditions
conds = {
 "aventurier_armure": ("Une armure complète en fer, ou mieux", "A full set of iron armor, or better"),
 "aventurier_monstres": ("Tuer %s monstres hostiles", "Kill %s hostile mobs"),
 "aventurier_sac": ("Fabriquer un sac à dos", "Craft a backpack"),
 "aventurier_grotte": ("Visiter une grotte d'Alex's Caves", "Visit an Alex's Caves cave"),
 "aventurier_dimension": ("Franchir une dimension (n'importe laquelle)", "Cross into a dimension (any)"),
 "aventurier_recrue": ("Avoir une recrue (Villager Recruits)", "Have a recruit (Villager Recruits)"),
 "aventurier_boussole": ("Fabriquer une Nature's Compass", "Craft a Nature's Compass"),
 "expert_dimensions": ("Visiter %s dimensions, dont le Nether (les autres au choix)", "Visit %s dimensions, including the Nether (any others)"),
 "expert_armure": ("Une armure complète en diamant, ou mieux", "A full set of diamond armor, or better"),
 "expert_enchante": ("Casque, plastron, jambières, bottes, épée et pioche enchantés", "Enchanted helmet, chestplate, leggings, boots, sword and pickaxe"),
 "expert_avion": ("Fabriquer un avion (Immersive Aircraft)", "Build an aircraft (Immersive Aircraft)"),
 "expert_rottweiler": ("Adopter un rottweiler", "Adopt a rottweiler"),
 "expert_peche": ("Pêcher dans l'Overworld et dans la lave du Nether", "Fish in the Overworld and in the Nether's lava"),
 "expert_monstres": ("Tuer %s monstres hostiles", "Kill %s hostile mobs"),
 "expert_golem": ("Construire un golem en or (Extra Golems)", "Build a gold golem (Extra Golems)"),
 "expert_bestiaire": ("Apprivoiser une créature de Hedge's Bestiary", "Tame a Hedge's Bestiary creature"),
 "maitre_murk": ("Apprivoiser un Murk (Hedge's Bestiary)", "Tame a Murk (Hedge's Bestiary)"),
 "maitre_nain": ("Faire un échange avec un nain (Dwarf's Tyranny)", "Trade with a dwarf (Dwarf's Tyranny)"),
 "maitre_extracteur": ("Fabriquer un Soul Extractor (Forbidden & Arcanus)", "Craft a Soul Extractor (Forbidden & Arcanus)"),
 "maitre_netherite": ("Une armure complète en Netherite", "A full set of Netherite armor"),
 "maitre_imperium": ("Une armure complète en Imperium (Mystical Agriculture)", "A full set of Imperium armor (Mystical Agriculture)"),
 "maitre_masque": ("Fabriquer un masque Kitsune ou Oni (Samurai Dynasty)", "Craft a Kitsune or Oni mask (Samurai Dynasty)"),
 "maitre_lune": ("Survivre à une Lune Béhémoth", "Survive a Behemoth Moon"),
 "maitre_monstres": ("Tuer %s monstres hostiles", "Kill %s hostile mobs"),
 "maitre_villageois": ("Amener un villageois au niveau Maître", "Bring a villager to the Master level"),
 "maitre_golem": ("Construire un golem de diamant", "Build a diamond golem"),
 "maitre_cristal": ("Obtenir un cristal Spirited (Powah)", "Get a Spirited crystal (Powah)"),
 "maitre_abeilles": ("Faire naître %s abeilles de Productive Bees", "Breed %s Productive Bees bees"),
 "maitre_raid": ("Gagner un raid de village", "Win a village raid"),
 "maitre_eolienne": ("Fabriquer une éolienne (Mekanism Generators)", "Build a wind generator (Mekanism Generators)"),
 "maitre_robot": ("Assembler un automate mécanique (robot Create)", "Assemble a mechanical automaton (Create robot)"),
 "maitre_dragon": ("entrer dans l'End et tuer l'Ender Dragon", "enter the End and kill the Ender Dragon"),
 "legende_wither": ("Tuer le Wither", "Kill the Wither"),
 "legende_cataclysm": ("Vaincre %s boss de L'Ender's Cataclysm", "Defeat %s L'Ender's Cataclysm bosses"),
 "legende_bomd": ("Vaincre un boss de Bosses of Mass Destruction", "Defeat a Bosses of Mass Destruction boss"),
 "legende_dimensions": ("Visiter toutes les dimensions", "Visit every dimension"),
 "legende_phare": ("Fabriquer le Phare météore (Behemoth Moon)", "Build the Meteor Beacon (Behemoth Moon)"),
 "legende_enderite": ("Une armure complète en Enderite", "A full set of Enderite armor"),
 "legende_metiers": ("Commercer avec chaque métier de villageois (vanilla et mods)", "Trade with every villager profession (vanilla and modded)"),
 "legende_behemoth": ("Obtenir une pièce d'armure Béhémoth", "Get a piece of Behemoth armor"),
 "legende_golem": ("Construire un golem de Netherite", "Build a Netherite golem"),
 "legende_supremium": ("Produire du Supremium (Mystical Agriculture)", "Produce Supremium (Mystical Agriculture)"),
 "legende_monstres": ("Tuer %s monstres hostiles", "Kill %s hostile mobs"),
 "legende_dragon_iaf": ("Tuer un dragon d'Ice and Fire", "Kill an Ice and Fire dragon"),
 "legende_dragon_saint": ("Tuer un dragon de Saint's Dragons", "Kill a Saint's Dragons dragon"),
 "legende_hydre": ("Vaincre l'Hydre (Twilight Forest)", "Defeat the Hydra (Twilight Forest)"),
 "legende_camera": ("Fabriquer une caméra de surveillance (SecurityCraft)", "Build a security camera (SecurityCraft)"),
 "legende_ars": ("Un ensemble complet d'armure d'Ars Nouveau", "A full Ars Nouveau armor set"),
 "legende_me": ("Un réseau ME : ME Drive, terminal et Energy Acceptor (AE2)", "An ME network: ME Drive, terminal and Energy Acceptor (AE2)"),
}
conds.update({
 # 1.6.0
 "aventurier_tourelle": ("Fabriquer une tourelle (Sentinelles)", "Craft a turret (Sentinelles)"),
 "aventurier_navire": ("Monter sur un navire de la Marine, des pirates ou d'un marchand (Thieves of the Tides)", "Board a Navy, pirate or merchant ship (Thieves of the Tides)"),
 "aventurier_table": ("Fabriquer un Établi relié (Linked Crafting)", "Craft a Linked Crafting Table (Linked Crafting)"),
 "aventurier_relique": ("Obtenir une première relique (Relics)", "Get a first relic (Relics)"),
 "expert_rituel": ("Accomplir un rituel (Occultism)", "Perform a ritual (Occultism)"),
 "expert_nid": ("Trouver un nid de dragon (Ice and Fire)", "Find a dragon's nest (Ice and Fire)"),
 "expert_illageurs": ("Tuer %s illageois, de n'importe quel type", "Kill %s illagers of any kind"),
 "expert_ocean": ("Visiter %s monuments ou structures océaniques", "Visit %s ocean monuments or structures"),
 "expert_capitaine": ("Tuer un capitaine pirate (Thieves of the Tides)", "Kill a pirate captain (Thieves of the Tides)"),
 "expert_arme_create": ("Fabriquer une première arme de Create (canon à patates ou épée en carton)", "Craft a first Create weapon (potato cannon or cardboard sword)"),
 "expert_mutant": ("Tuer un mutant (Mutant Monsters)", "Kill a mutant (Mutant Monsters)"),
 "expert_grimoire": ("Fabriquer un grimoire (Ars Nouveau)", "Craft a spell book (Ars Nouveau)"),
 "expert_rs": ("Construire un premier stockage Refined Storage", "Build a first Refined Storage system"),
 "expert_navire_pirate": ("Prendre le commandement d'un navire pirate (Thieves of the Tides)", "Take command of a pirate ship (Thieves of the Tides)"),
 "maitre_raid_pirate": ("Survivre au raid pirate le plus fort (rancune au maximum, ou Colère des Grands Corsaires sur un fort)", "Survive the strongest pirate raid (highest grudge, or the Wrath of the Grand Corsairs on a fort)"),
 "maitre_warden": ("Tuer le Warden", "Kill the Warden"),
 "maitre_grottes": ("Découvrir %s grottes différentes d'Alex's Caves", "Discover %s different Alex's Caves caves"),
 "maitre_boussole": ("Fabriquer une boussole des structures (Explorer's Compass)", "Craft a structure compass (Explorer's Compass)"),
 "maitre_planeur": ("Fabriquer un planeur (Sky Lands)", "Craft a glider (Sky Lands)"),
 "maitre_neurones": ("Capturer et stocker %s types de monstres (Hostile Neural Networks)", "Capture and store %s kinds of mobs (Hostile Neural Networks)"),
 "maitre_mutant_creeper": ("Tuer un creeper mutant (Mutant Monsters)", "Kill a mutant creeper (Mutant Monsters)"),
 "maitre_mineur": ("Fabriquer un Digital Miner (Mekanism)", "Craft a Digital Miner (Mekanism)"),
 "legende_golden_warden": ("Vaincre le Golden Warden", "Defeat the Golden Warden"),
 "legende_varasuchus": ("Adopter un Varasuchus (Saint's Dragons)", "Tame a Varasuchus (Saint's Dragons)"),
 "legende_goety": ("Vaincre %s boss de Goety", "Defeat %s Goety bosses"),
 "legende_monstruosite": ("Tuer la Monstruosité de redstone (Goety)", "Kill the Redstone Monstrosity (Goety)"),
 "legende_serviteurs": ("Avoir %s serviteurs près de toi (Goety)", "Have %s servants near you (Goety)"),
 "legende_rottweiler": ("Ton rottweiler a fait %s victimes", "Your rottweiler has made %s kills"),
 "legende_concasseur": ("Fabriquer une usine de broyage avancée (Mekanism)", "Craft an Advanced Crushing Factory (Mekanism)"),
 "legende_samurai": ("Une armure complète de Samurai Dynasty", "A full Samurai Dynasty armor set"),
 "legende_predictions": ("Obtenir les données de simulation de %s monstres différents (Hostile Neural Networks)", "Get the simulation data of %s different mobs (Hostile Neural Networks)"),
 "legende_robot_arcanique": ("Assembler un automate arcanique (robot Ars Nouveau)", "Assemble an arcane automaton (Ars Nouveau robot)"),
 "legende_robot_technologique": ("Assembler un robot technologique (robot Mekanism)", "Assemble a technological robot (Mekanism robot)"),
 "legende_reacteur": ("Fabriquer un réacteur draconique (Draconic Evolution)", "Craft a Draconic Reactor (Draconic Evolution)"),
 "ascendant_ignivorus": ("Tuer Ignivorus (Saint's Dragons)", "Kill Ignivorus (Saint's Dragons)"),
 "ascendant_monstres": ("Tuer %s monstres hostiles", "Kill %s hostile mobs"),
 "ascendant_cataclysm": ("Vaincre %s boss de L'Ender's Cataclysm", "Defeat %s L'Ender's Cataclysm bosses"),
 "ascendant_goety": ("Vaincre %s boss de Goety", "Defeat %s Goety bosses"),
 "ascendant_abomination": ("Vaincre la Withered Abomination (Legendary Monsters)", "Defeat the Withered Abomination (Legendary Monsters)"),
 "ascendant_mimic": ("Vaincre le Shulker Mimic (Legendary Monsters)", "Defeat the Shulker Mimic (Legendary Monsters)"),
 "ascendant_skeletosaurus": ("Adopter un Skeletosaurus (Legendary Monsters)", "Tame a Skeletosaurus (Legendary Monsters)"),
 "ascendant_behemoth": ("Tout l'équipement de Béhémoth : armure, épée et marteau", "The whole Behemoth gear: armor, sword and warhammer"),
 "ascendant_cristal": ("Avoir un cristal Spirited (Powah)", "Have a Spirited crystal (Powah)"),
 "ascendant_supremium": ("Avoir une essence de Supremium (Mystical Agriculture)", "Have a Supremium Essence (Mystical Agriculture)"),
 "ascendant_rottweiler": ("Ton rottweiler a fait %s victimes", "Your rottweiler has made %s kills"),
 "ascendant_canister": ("Fabriquer un Soul Heart Canister (Baubley Heart Canisters)", "Craft a Soul Heart Canister (Baubley Heart Canisters)"),
 "ascendant_peche": ("Pêcher dans l'Overworld et dans la lave du Nether", "Fish in the Overworld and in the Nether's lava"),
 "ascendant_raids": ("Gagner %s raids de village", "Win %s village raids"),
 "ascendant_corsaires": ("Tuer %s Grands Corsaires (Thieves of the Tides)", "Kill %s Grand Corsairs (Thieves of the Tides)"),
 "ascendant_recoltes": ("Récolter %s cultures mûres, tous mods confondus", "Harvest %s ripe crops, all mods together"),
 "ascendant_dragon_tue": ("Tuer un dragon de stade 5 (Ice and Fire)", "Kill a stage 5 dragon (Ice and Fire)"),
 "ascendant_dragon_monte": ("Chevaucher ton propre dragon de stade 5 (Ice and Fire)", "Ride your own stage 5 dragon (Ice and Fire)"),
 "ascendant_voyage": ("En dernier : tes premiers pas sur Béhémoon, par la lumière d'un autel sélénien", "Last: your first steps on Behemoon, through the light of a Selenian altar"),
 "heros_voyage": ("Fouler les %s régions de Béhémoon : le Val, les mers de Régolithe, les Terres et la Mer écarlates", "Set foot in the %s regions of Behemoon: the Vale, the Regolith Seas, the Scarlet Wastes and Sea"),
 "heros_faune": ("Vaincre chaque créature sauvage de Béhémoon (%s espèces)", "Defeat every wild creature of Behemoon (%s species)"),
 "heros_legion": ("Vaincre chaque soldat de la Légion (%s troupes)", "Defeat every soldier of the Legion (%s troops)"),
 "heros_peche": ("Pêcher les 14 poissons de Béhémoon", "Catch the 14 fish of Behemoon"),
 "heros_cultures": ("Récolter les 7 cultures de Béhémoon", "Harvest the 7 crops of Behemoon"),
 "heros_metiers": ("Mener les %s métiers du Val au rang de maître, en commerçant", "Bring the %s trades of the Vale to master rank, by trading"),
 "heros_golem": ("Construire un golem de sélénite", "Build a selenite golem"),
 "heros_auberge": ("Poser une auberge complète : comptoir, billot, fourneau, tireuse et table", "Place a complete inn: counter, chopping block, stove, tap and table"),
 "heros_eleveur": ("Faire naître un Valcorne, un Sautefaille et un Tusker", "Breed a Valcorne, a Sautefaille and a Tusker"),
 "heros_loup": ("Apprivoiser un loup des îles", "Tame an island wolf"),
 "heros_regime": ("Goûter 20 plats de Béhémoon", "Taste 20 dishes of Behemoon"),
 "heros_armure": ("Une armure complète en héliorite", "A full set of heliorite armor"),
 "heros_vesh": ("L'armure complète de Vesh", "The whole Vesh armor"),
 "heros_trempe": ("Porter une pièce au rang IV de la trempe solaire", "Bring a piece to rank IV of the solar tempering"),
 "heros_sac": ("Fabriquer le sac à dos en héliorite", "Craft the heliorite backpack"),
 "heros_varkhun": ("Vaincre Varkhûn, le Fléau des Terres écarlates", "Defeat Varkhûn, the Scourge of the Scarlet Wastes"),
 "heros_korvath": ("Vaincre Korvath, le Bourreau Écarlate (premier bras de la Légion)", "Defeat Korvath, the Scarlet Executioner (first arm of the Legion)"),
 "heros_ysmera": ("Vaincre Ysmera, la Tisseuse de Sang (second bras de la Légion)", "Defeat Ysmera, the Blood Weaver (second arm of the Legion)"),
 "heros_chef": ("Vaincre le Chef des Légions", "Defeat the Chief of the Legions"),
 "heros_kharzuul": ("Vaincre Khar'Zuul, le Cœur Noir", "Defeat Khar'Zuul, the Black Heart"),
})
for k, (f, e) in {"rs_controller": ("Contrôleur", "Controller"), "rs_drive": ("Lecteur de disques", "Disk Drive"), "rs_grid": ("Grille", "Grid")}.items():
    add("paliers.part." + k, f, e)
for k,(f,e) in conds.items():
    add("paliers.cond."+k, f, e)

for k,(f,e) in {"head":("Casque","Helmet"),"chest":("Plastron","Chestplate"),"legs":("Jambières","Leggings"),"feet":("Bottes","Boots")}.items():
    add("paliers.slot."+k, f, e)
for k,(f,e) in {"helmet":("Casque","Helmet"),"chestplate":("Plastron","Chestplate"),"leggings":("Jambières","Leggings"),"boots":("Bottes","Boots"),"sword":("Épée","Sword"),"pickaxe":("Pioche","Pickaxe")}.items():
    add("paliers.category."+k, f, e)

dims = {
 "minecraft.overworld": ("L'Overworld", "The Overworld"),
 "minecraft.the_nether": ("Le Nether", "The Nether"),
 "minecraft.the_end": ("L'End", "The End"),
 "aether.the_aether": ("L'Aether", "The Aether"),
 "twilightforest.twilight_forest": ("La Forêt du Crépuscule", "The Twilight Forest"),
 "undergarden.undergarden": ("L'Undergarden", "The Undergarden"),
 "the_bumblezone.the_bumblezone": ("La Bumblezone", "The Bumblezone"),
 "deeperdarker.otherside": ("L'Otherside", "The Otherside"),
 "eternal_starlight.starlight": ("Eternal Starlight", "Eternal Starlight"),
 "prehistoricfauna.triassic": ("Le Trias", "The Triassic"),
 "prehistoricfauna.jurassic": ("Le Jurassique", "The Jurassic"),
 "prehistoricfauna.cretaceous": ("Le Crétacé", "The Cretaceous"),
}
for k,(f,e) in dims.items():
    add("paliers.dim."+k, f, e)


# jade
add("paliers.jade.level", "Niveau %s", "Level %s")
add("paliers.jade.boss", "Boss renforcé : +%s %% de vie", "Empowered boss: +%s%% health")
add("paliers.jade.boss_plain", "Boss", "Boss")
add("config.jade.plugin_paliers.level", "Niveau des monstres (Paliers)", "Mob level (Tiers)")

# menu additions
add("paliers.menu.armor_points", "%s/%s pts d'armure", "%s/%s armor pts")
add("paliers.menu.fish_count", "%s/%s poissons", "%s/%s fish")
add("paliers.menu.help_tooltip", "Tout savoir sur les paliers", "Everything about the tiers")
add("paliers.menu.signature", "made by Artha", "made by Artha")
add("paliers.menu.next_hint", "Prochain palier : %s. Flèche → pour voir ses conditions et ta progression.",
    "Next tier: %s. Arrow → to see its conditions and your progress.")
add("paliers.menu.next_ready", "Le palier %s t'attend (%s/%s) : flèche →, puis « Je suis prêt ».",
    "The %s tier awaits you (%s/%s): arrow →, then \"I am ready\".")
add("paliers.menu.next_none", "Tu es au sommet... pour l'instant.", "You are at the top... for now.")

add("paliers.cmd.verify_professions", "Métiers de villageois demandés (%s) : %s", "Villager professions asked for (%s): %s")
add("paliers.cmd.verify_professions_none", "Métiers sans échange, laissés de côté : %s", "Professions without trades, left aside: %s")
add("paliers.cmd.candidates_file", "Liste complète écrite dans %s (les 15 premiers ci-dessous).", "Full list written to %s (first 15 below).")
add("paliers.jei.assembly", "Assemblage d'un robot", "Robot assembly")
add("paliers.jei.assembly.head", "3. Tête, posée en dernier", "3. Head, placed last")
add("paliers.jei.assembly.torso", "2. Au milieu", "2. In the middle")
add("paliers.jei.assembly.base", "1. Tout en bas", "1. At the bottom")
add("paliers.jei.assembly.how", "Empile les trois blocs dans le monde : le robot s'éveille quand tu poses la tête.",
    "Stack the three blocks in the world: the robot wakes up when you place the head.")
for _k, _fr, _en in [
    ("mechanical_head", "Pose un carter en andésite, un carter en laiton dessus, puis cette tête : l'automate mécanique s'éveille. Il mine un minerai donné en échantillon, cultive une parcelle de 32 x 32 au plus et sert les canons proches. Il lui faut une pioche, un coffre et la télécommande.",
     "Place an andesite casing, a brass casing on top, then this head: the mechanical automaton wakes up. It mines an ore given as a sample, farms a plot of up to 32 x 32 and mans nearby cannons. It needs a pickaxe, a chest and the controller."),
    ("arcane_head", "Pose de la pierre de Source, un bloc de gemme de Source dessus, puis cette tête : l'automate arcanique s'éveille. Il soigne (100 de Source pour 2 coeurs) ou affaiblit les ennemis (80 de Source), récolte, et alimente une chambre d'imprégnation. Il se recharge sur un bocal de Source.",
     "Place sourcestone, a source gem block on top, then this head: the arcane automaton wakes up. It heals (100 Source for 2 hearts) or weakens enemies (80 Source), harvests, and feeds an imbuement chamber. It recharges on a source jar."),
    ("technological_head", "Pose un bloc d'acier, un boîtier en acier dessus, puis cette tête : le robot technologique s'éveille. Il patrouille sur 8 points au plus, tire au fusil énergétique et pilote les tourelles laser. Il se recharge sur une station.",
     "Place a steel block, a steel casing on top, then this head: the technological robot wakes up. It patrols up to 8 points, fires the energy rifle and mans the laser turrets. It recharges on a station."),
    ("robot_controller", "Clique sur un robot pour l'associer. Accroupi + clic droit dans le vide : change ce que tu vas choisir (coffre, zone, minerai, canon, recharge, atelier, tourelle, point). Clique ensuite sur le bloc voulu.",
     "Click a robot to bind it. Sneak + right-click in the air: changes what you are about to choose (chest, area, ore, cannon, charger, workshop, turret, point). Then click the block you want."),
    ("charging_station", "Donne-lui de l'énergie (Forge Energy) : les robots technologiques et les fusils énergétiques s'y rechargent.",
     "Give it power (Forge Energy): technological robots and energy rifles recharge on it."),
    ("energy_weapon", "Maintiens Utiliser pour viser, Attaquer pour tirer une rafale de 3 tirs. Chaque tir coûte 500 FE. Recharge-le sur une station.",
     "Hold Use to aim, Attack to fire a 3-shot burst. Each shot costs 500 FE. Recharge it on a station."),
    ("heavy_laser_turret", "Un seul tir très puissant, avec une explosion, à très longue portée. Assieds-toi dessus pour viser et maintiens Attaquer, ou confie-la au robot technologique.",
     "A single, very powerful shot with a blast, at very long range. Sit on it to aim and hold Attack, or leave it to the technological robot."),
    ("dual_laser_turret", "Deux canons qui tirent l'un après l'autre, plus vite que la tourelle lourde. Même pilotage : à la main, ou par le robot technologique.",
     "Two cannons firing one after the other, faster than the heavy turret. Same controls: by hand, or by the technological robot."),
]:
    add("paliers.jei.robot." + _k, _fr, _en)
add("paliers.cmd.quests_none", "Aucun fichier de quêtes dans %s.", "No quest file in %s.")
add("paliers.cmd.quests_ok", "Quêtes : les %s références existent toutes dans le jeu.", "Quests: all %s references exist in the game.")
add("paliers.cmd.quests_bad", "Quêtes : sur %s références, %s introuvables.", "Quests: out of %s references, %s not found.")
add("paliers.cmd.quests_size", "Poids du livre envoyé à chaque joueur : %s Ko sur 8192.", "Weight of the book sent to each player: %s KB of 8192.")
add("paliers.search.hint", "Chercher un mod…", "Search a mod…")
add("paliers.search.all", "Tous les mods, de A à Z (%s)", "Every mod, A to Z (%s)")
add("paliers.search.count", "%s résultats", "%s results")
add("paliers.search.one", "1 résultat", "1 result")
add("paliers.search.none", "Rien trouvé. Essaie un mot plus court.", "Nothing found. Try a shorter word.")
add("paliers.search.in", "Mod, sur la page %s", "Mod, on the %s page")
add("paliers.search.frame", "Cadre, sur la page %s", "Frame, on the %s page")
add("paliers.search.quest", "Quête, sur la page %s", "Quest, on the %s page")
add("paliers.search.alone", "Pas de quête : ce mod agit tout seul", "No quest: this mod works by itself")
add("paliers.cmd.export_start", "Lecture des textes de tous les mods… cela peut prendre une minute.", "Reading the texts of every mod… this may take a minute.")
add("paliers.cmd.export_done", "%s fichiers de %s mods copiés dans %s.", "%s files from %s mods copied to %s.")
add("paliers.cmd.quests_files", "Détail dans %s, et liste des objets du pack dans %s.", "Details in %s, and the pack's object list in %s.")
add("paliers.badge.hover", "Palier : %s", "Tier: %s")
add("paliers.msg.condition_done", "✔ %1$s (%2$s/%3$s pour %4$s)", "✔ %1$s (%2$s/%3$s for %4$s)")
for tid, fr_t, fr_d, en_t, en_d in [
    ("debutant", "Sous la Lune de Behemoon", "Tout commence ici. Touche P : tes paliers.", "Under the Moon of Behemoon", "It all starts here. P key: your tiers."),
    ("aventurier", "Aventurier", "Atteindre le palier Aventurier.", "Adventurer", "Reach the Adventurer tier."),
    ("expert", "Expert", "Atteindre le palier Expert.", "Expert", "Reach the Expert tier."),
    ("maitre", "Maître", "Atteindre le palier Maître.", "Master", "Reach the Master tier."),
    ("legende", "Légende", "Atteindre le palier Légende.", "Legend", "Reach the Legend tier."),
    ("mystere", "Ascendant", "Réussir toutes les épreuves d'Ascendant et marcher sur Béhémoon.", "Ascendant", "Pass every trial of the Ascendant and walk on Behemoon."),
    ("heros_astral", "Héros astral", "Réussir toutes les épreuves de Béhémoon et vaincre Khar'Zuul.", "Astral Hero", "Pass every trial of Behemoon and defeat Khar'Zuul."),
]:
    add("paliers.adv.%s.title" % tid, fr_t, en_t)
    add("paliers.adv.%s.desc" % tid, fr_d, en_d)

# help page
add("paliers.help.title", "Tout savoir sur les paliers", "Everything about the tiers")
add("paliers.help.back", "Retour", "Back")
help_fr = [
 ("Les paliers",
  "Chaque joueur a son propre palier : Débutant, Aventurier, Expert, Maître, Légende, puis les deux paliers du voyage : Ascendant et Héros astral.\n"
  "• Chaque palier a ses conditions. Elles se remplissent dans l'ordre que tu veux, et tout ce que tu fais depuis le premier jour compte déjà.\n"
  "• Quand tout est rempli, le bouton « Je suis prêt » apparaît. Pas de retour en arrière : prends ton temps.\n"
  "• Plus ton palier est haut, plus le monde est dangereux... et plus il rapporte (expérience, butin, compétences).\n"
  "• Touche %1$s : ce menu, à tout moment. Il s'ouvre aussi tout seul la première fois que tu arrives dans une dimension."),
 ("Le niveau des monstres",
  "Chaque monstre hostile reçoit un niveau, tiré au hasard dans la tranche du palier du joueur le plus proche. Plus le niveau est haut dans la tranche, plus les bonus sont forts (du plus bas au plus haut niveau) :"),
 ("Les boss",
  "Les boss n'ont pas de niveau : ils sont renforcés d'après le palier le plus haut présent à moins de %1$s blocs, avec +%2$s %% de vie pour chaque joueur en plus :"),
 ("Compétences et équipement",
  "Avec Just Leveling, tu dépenses ton expérience pour monter tes compétences (Force, Défense, Construction, Magie, Dextérité...). Armes, armures et outils, mods compris, demandent un niveau de compétence. Ton palier fixe le niveau maximum de chaque compétence et l'équipement que tu peux porter :"),
 ("Les lunes",
  "• Débutant et Aventurier : seulement les lunes classiques (lune de sang, de la moisson, bleue).\n"
  "• À partir du palier %1$s : les super lunes et la Lune Béhémoth, à condition qu'au moins un joueur de ce palier ou plus soit connecté.\n"
  "• En dessous, tu vois la lune, mais la Lune Béhémoth ne fait apparaître aucun monstre près de toi.\n"
  "• Les Sceaux lunaires des super lunes et de la Lune Béhémoth ne répondent qu'à partir de ce palier."),
 ("La Lune Béhémoth",
  "• Rare : environ 6 %% de chance par nuit, et au moins 12 nuits entre deux. Impossible de dormir.\n"
  "• Seuls les monstres les plus redoutables apparaissent (Mutants, Born in Chaos, Mowzie's, Saint's Dragons...), aussi sous terre et sur l'eau.\n"
  "• Les vagues : 5 vagues de 2 minutes. À chaque vague, les monstres gagnent +15 %% de stats et arrivent plus vite, avec un Ravageur du Béhémoth et 4 Traqueurs par joueur. Ces bonus s'ajoutent au niveau et à la résistance du palier.\n"
  "• Expérience ×2 pendant la lune.\n"
  "• Survis jusqu'à l'aube : c'est le Jour Heureux ! Célérité, vitesse et chance, récoltes et expérience ×2, aucun monstre hostile, soins à l'aube, armure réparée selon tes victimes, le Marchand du Jour Heureux et le Marchand de la Lune (éclats, sceaux)."),
 ("La difficulté de Majrusz",
  "Majrusz's Progressive Difficulty suit ton palier :\n"
  "• Débutant : creepers parfois chargés, groupes de squelettes et de morts-vivants, explosions plus dangereuses.\n"
  "• Aventurier : un peu plus d'apparitions, de butin double et d'expérience ; les creepers se divisent en 3 mini-creepers.\n"
  "• Expert : groupes d'ennemis avec un chef (Born in Chaos, mineurs zombies, araignée mère...), réactions en chaîne de creepers, creepers qui explosent à travers les murs, jockeys, zombies de joueurs, éclairs des noyés.\n"
  "• Maître : les endermen téléportent leur cible, pillards à feux d'artifice, l'Esprit du chaos.\n"
  "• Légende : tout au maximum (apparitions +30 %%, butin double 15 %%, saignements plus forts, 8 mini-creepers).\n"
  "• L'Armée des morts-vivants se lève quand tu tues 25 morts-vivants (puis 100) : ses vagues suivent ton palier."),
 ("Les dimensions et l'End",
  "• Aucune dimension n'est fermée, sauf l'End, et Béhémoon tout à la fin. Elles comptent toutes, dans n'importe quel ordre.\n"
  "• L'End s'ouvre quand toutes les autres conditions du palier %1$s sont remplies. Au portail, le menu te demande ton accord.\n"
  "• Tue ensuite l'Ender Dragon (à moins de %2$s blocs) pour devenir %1$s. S'il est déjà mort, fais-le revenir avec 4 cristaux de l'End."),
 ("En multijoueur",
  "• Chacun a son palier et avance à son rythme. Quand un joueur monte, tout le monde est prévenu (et entend la fanfare de son palier).\n"
  "• Le petit logo devant un pseudo (chat, liste Tab, au-dessus de la tête) montre son palier : pousse = Débutant, étoile = Aventurier, bouclier = Expert, couronne = Maître, lune = Légende.\n"
  "• Un boss ou un dragon tué compte pour tous les joueurs à moins de %1$s blocs.\n"
  "• Un golem construit compte pour les joueurs à moins de 16 blocs.\n"
  "• Joueurs de paliers différents ensemble : monstres mélangés, et les boss suivent le palier le plus haut."),
 ("Besoin d'aide ?",
  "Bloqué sur une condition ? Les quêtes du pack (bientôt disponibles) expliquent chaque mod et te guident pas à pas vers chaque palier.\n"
  "• /paliers : ta progression dans le chat.\n"
  "• JEI : touche R sur un objet pour sa recette, U pour ses usages."),
]
help_en = [
 ("The tiers",
  "Every player has their own tier: Beginner, Adventurer, Expert, Master, Legend, then the two tiers of the journey: Ascendant and Astral Hero.\n"
  "• Each tier has its conditions. Meet them in any order: everything you did since day one already counts.\n"
  "• When everything is met, the \"I am ready\" button appears. There is no going back: take your time.\n"
  "• The higher your tier, the more dangerous the world... and the more it pays (experience, loot, skills).\n"
  "• Key %1$s: this menu, at any time. It also opens by itself the first time you arrive in a dimension."),
 ("Mob levels",
  "Every hostile mob gets a level, drawn at random in the band of the nearest player's tier. The higher the level within the band, the stronger the bonuses (from the lowest to the highest level):"),
 ("Bosses",
  "Bosses have no level: they are empowered by the highest tier present within %1$s blocks, with +%2$s%% health for each extra player:"),
 ("Skills and gear",
  "With Just Leveling, you spend your experience to raise your skills (Strength, Defense, Building, Magic, Dexterity...). Weapons, armor and tools, modded ones included, require a skill level. Your tier sets the maximum level of every skill and the gear you can wear:"),
 ("Moons",
  "• Beginner and Adventurer: only the classic moons (blood, harvest, blue).\n"
  "• From the %1$s tier: the super moons and the Behemoth Moon, as long as at least one player of that tier or higher is online.\n"
  "• Below it, you see the moon, but the Behemoth Moon spawns no mob near you.\n"
  "• The Lunar Seals of the super moons and the Behemoth Moon only answer from that tier."),
 ("The Behemoth Moon",
  "• Rare: about 6%% per night, and at least 12 nights apart. No sleeping.\n"
  "• Only the most fearsome mobs spawn (Mutants, Born in Chaos, Mowzie's, Saint's Dragons...), underground and on the water too.\n"
  "• Waves: 5 waves of 2 minutes. Each wave, mobs gain +15%% stats and come faster, with a Behemoth Ravager and 4 Stalkers per player. These bonuses add up with the tier's level and resistance.\n"
  "• Experience ×2 during the moon.\n"
  "• Survive until dawn: Happy Day! Haste, speed and luck, crops and experience ×2, no hostile mob, healing at dawn, armor repaired according to your kills, the Happy Day Merchant and the Moon Merchant (shards, seals)."),
 ("Majrusz's difficulty",
  "Majrusz's Progressive Difficulty follows your tier:\n"
  "• Beginner: creepers sometimes charged, groups of skeletons and undead, deadlier explosions.\n"
  "• Adventurer: a bit more spawns, double loot and experience; creepers split into 3 creeperlings.\n"
  "• Expert: enemy groups with a leader (Born in Chaos, zombie miners, mother spider...), creeper chain reactions, creepers exploding through walls, jockeys, player zombies, drowned lightning.\n"
  "• Master: endermen teleport their target, pillagers with fireworks, the Spirit of Chaos.\n"
  "• Legend: everything maxed (spawns +30%%, double loot 15%%, stronger bleeding, 8 creeperlings).\n"
  "• The Undead Army rises when you kill 25 undead (then 100): its waves follow your tier."),
 ("Dimensions and the End",
  "• No dimension is closed, except the End, and Behemoon at the very end. They all count, in any order.\n"
  "• The End opens once every other condition of the %1$s tier is met. At the portal, the menu asks for your consent.\n"
  "• Then kill the Ender Dragon (within %2$s blocks) to become %1$s. If it is already dead, bring it back with 4 End crystals."),
 ("Multiplayer",
  "• Everyone has their tier and goes at their own pace. When a player moves up, everyone is told (and hears their tier's fanfare).\n"
  "• The small logo before a name (chat, Tab list, above the head) shows the tier: sprout = Beginner, star = Adventurer, shield = Expert, crown = Master, moon = Legend.\n"
  "• A boss or dragon killed counts for every player within %1$s blocks.\n"
  "• A golem built counts for the players within 16 blocks.\n"
  "• Players of different tiers together: mixed mobs, and bosses follow the highest tier."),
 ("Need help?",
  "Stuck on a condition? The pack's quests (coming soon) explain every mod and guide you step by step to each tier.\n"
  "• /paliers: your progress in the chat.\n"
  "• JEI: R on an item for its recipe, U for its uses."),
]
add("paliers.help.2.line", "(niv. %s-%s) : vie +%s %%, dégâts +%s %%, résistance %s %%",
    "(lv. %s-%s): health +%s%%, damage +%s%%, resistance %s%%")
add("paliers.help.2.more",
    "• +%1$s %% d'expérience par niveau au-dessus de 1.\n"
    "• La résistance réduit les dégâts que le monstre reçoit, après son armure.\n"
    "• Le niveau et la résistance s'affichent sous la vie du monstre quand tu le regardes (Jade).\n"
    "• Les nains de Dwarf's Tyranny, les recrues et les marins de la Marine ont aussi un niveau.\n"
    "• Tes créatures apprivoisées et tes recrues prennent TON palier : elles montent avec toi, jamais avec celui d'un autre joueur.\n"
    "• En multijoueur, un monstre prend le palier du joueur le plus proche : les niveaux se mélangent quand des joueurs de paliers différents jouent ensemble.",
    "• +%1$s%% experience per level above 1.\n"
    "• Resistance reduces the damage the mob takes, after its armor.\n"
    "• The level and the resistance show under the mob's health when you look at it (Jade).\n"
    "• Dwarf's Tyranny dwarves, recruits and the sailors of the Navy have a level too.\n"
    "• Your tamed creatures and recruits take YOUR tier: they level up with you, never with another player.\n"
    "• In multiplayer, a mob takes the nearest player's tier: levels mix when players of different tiers play together.")
add("paliers.help.3.line", "vie +%s %%, dégâts +%s %%, résistance %s %%", "health +%s%%, damage +%s%%, resistance %s%%")
add("paliers.help.3.none", "pas de bonus", "no bonus")
add("paliers.help.3.more",
    "• Sont concernés : le Wither, l'Ender Dragon, les boss de Cataclysm, de la Twilight Forest, de l'Aether, de BOMD, les dragons d'Ice and Fire et de Saint's Dragons, Mowzie's, Goety (Apôtre, Vizir), Alex's Caves, le roi squelette nain...",
    "• This covers the Wither, the Ender Dragon, the bosses of Cataclysm, the Twilight Forest, the Aether, BOMD, the Ice and Fire and Saint's Dragons dragons, Mowzie's, Goety (Apostle, Vizier), Alex's Caves, the skeleton dwarf king...")
add("paliers.help.4.line", "niveau %s maximum", "level %s maximum")
add("paliers.help.4.more",
    "En pratique : fer en Débutant, diamant en Aventurier, Netherite en Expert, le reste à partir de Maître.\n"
    "• L'équipement des mods suit la même logique, d'après ses stats : il est réservé à son palier (« Palier requis » dans sa description) en plus du niveau de compétence. Il est recalculé à chaque lancement : un mod ajouté plus tard est pris en compte tout seul.\n"
    "• Il faut les deux : le bon palier ET le niveau de compétence. Le palier ouvre la limite, l'expérience dépensée dans Just Leveling fait le reste.\n"
    "• Tu peux garder un objet bloqué dans ton inventaire (il compte pour les conditions), mais pas le porter, frapper, miner ou t'en servir. Une armure bloquée, vanilla ou moddée, retourne dans l'inventaire.\n"
    "• Les objets demandés par les conditions d'un palier sont utilisables dès le palier d'avant.\n"
    "• Le palier et le niveau demandés s'affichent dans la description de l'objet.",
    "In practice: iron as a Beginner, diamond as an Adventurer, Netherite as an Expert, the rest from Master.\n"
    "• Modded gear follows the same logic, from its stats: it is reserved to its tier (\"Required tier\" in its tooltip) on top of the skill level. It is recomputed at every launch: a mod added later is handled by itself.\n"
    "• You need both: the right tier AND the skill level. The tier raises the limit, the experience spent in Just Leveling does the rest.\n"
    "• You can keep a locked item in your inventory (it counts for the conditions), but not wear it, hit, mine or use it. Locked armor, vanilla or modded, goes back to the inventory.\n"
    "• The items a tier's conditions ask for are usable from the tier before.\n"
    "• The required tier and level show in the item's tooltip.")
add("paliers.help.4.absent", "Just Leveling Fork n'est pas installé : l'équipement des mods reste réservé à son palier.",
    "Just Leveling Fork is not installed: modded gear stays reserved to its tier.")

# stats, Just Leveling
add("paliers.menu.stats", "Monstres : vie +%s %%, dégâts +%s %%, résistance %s %%", "Mobs: health +%s%%, damage +%s%%, resistance %s%%")
add("paliers.menu.boss_stats", "Boss : vie +%s %%, dégâts +%s %%, résistance %s %%", "Bosses: health +%s%%, damage +%s%%, resistance %s%%")
add("paliers.menu.boss_none", "Boss : pas de bonus", "Bosses: no bonus")
add("paliers.menu.jlf_cap", "Compétences (Just Leveling) : niveau %s maximum", "Skills (Just Leveling): level %s maximum")
add("paliers.jade.resistance", "Résistance %s %%", "Resistance %s%%")
add("paliers.msg.jlf_cap", "Ton palier %s limite tes compétences au niveau %s (%s).", "Your %s tier caps your skills at level %s (%s).")
add("paliers.msg.jlf_cap_next", "Le palier %s permet d'aller jusqu'à %s.", "The %s tier allows up to %s.")
add("paliers.cmd.jlf_error", "Just Leveling : %s", "Just Leveling: %s")
add("paliers.cmd.jlf_list_ok", "Just Leveling : %s verrous dans sa liste (les joueurs en acceptent %s au maximum).",
    "Just Leveling: %s locks in its list (players accept %s at most).")
add("paliers.cmd.jlf_fixed", "Liste réparée : %s → %s entrées (%s anciens verrous de Paliers retirés, %s exigences abaissées pour les conditions, %s retirées au-delà de la limite).",
    "List repaired: %s → %s entries (%s old Paliers locks removed, %s requirements lowered for the conditions, %s removed over the limit).")
add("paliers.cmd.gear_done", "Équipement moddé : %s objets examinés, %s réservés à un palier. %s",
    "Modded gear: %s items scanned, %s reserved to a tier. %s")
add("paliers.cmd.gear_list", "Liste complète par palier : %s", "Full list by tier: %s")
add("paliers.msg.gear_locked", "%s : réservé au palier %s.", "%s: reserved for the %s tier.")
add("paliers.msg.gear_skill", "%1$s : il faut %2$s %3$s dans Just Leveling (tu es à %4$s).", "%1$s: needs %2$s %3$s in Just Leveling (you have %4$s).")
add("paliers.cmd.gear_jlf", "Objets de la liste Just Leveling (vanilla...) : %s, palier affiché, armures bloquées sans le niveau.", "Items of the Just Leveling list (vanilla...): %s, tier shown, armor blocked without the level.")
add("paliers.tooltip.gear_tier", "Palier requis : %s", "Required tier: %s")
add("paliers.menu.gear", "Équipement (mods compris) : jusqu'au niveau %s", "Gear (modded included): up to %s level")
add("paliers.menu.gear_all", "Équipement : tout est permis, même le plus puissant", "Gear: everything allowed, even the strongest")
add("paliers.gear.iron", "du fer", "iron")
add("paliers.gear.diamond", "du diamant", "diamond")
add("paliers.gear.netherite", "de la Netherite", "Netherite")
for i, ((tf, bf), (te, be)) in enumerate(zip(help_fr, help_en), start=1):
    add("paliers.help.%d.title" % i, tf, te)
    add("paliers.help.%d.body" % i, bf, be)

os.makedirs(out, exist_ok=True)
for name, d in (("fr_fr", fr), ("fr_ca", fr), ("en_us", en)):
    with open(os.path.join(out, name + ".json"), "w", encoding="utf-8") as fh:
        json.dump(d, fh, ensure_ascii=False, indent=2)
        fh.write("\n")
print(len(fr), "keys")
