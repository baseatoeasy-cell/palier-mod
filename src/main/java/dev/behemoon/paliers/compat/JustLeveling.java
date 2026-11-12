package dev.behemoon.paliers.compat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.common.collect.Multimap;
import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.config.PatternList;
import dev.behemoon.paliers.logic.Progression;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ElytraItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileWeaponItem;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TieredItem;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.BiPredicate;

/**
 * Just Leveling Fork, tied to the tiers:
 * <ul>
 *     <li>the tier caps the aptitude levels (Débutant 8, Aventurier 16, Expert 24...), through JLF's own
 *     level-up cancellation hook (the existing hook, KubeJS's, is kept and called first);</li>
 *     <li>/paliers jlf adds lock entries for every modded weapon, armor and tool to JLF's lock list, with a level
 *     computed from their stats (iron 8, diamond 16, netherite 24, above 32).</li>
 * </ul>
 * Only reflection on JLF's public classes: if JLF changes, the cap simply stops (nothing breaks).
 */
public final class JustLeveling {

    private static final String MOD_ID = "justlevelingfork";
    private static final String LOCK_FILE = "just_leveling_fork.lock_items.json";

    private static boolean installed = false;
    @Nullable
    private static Method progressGet;
    @Nullable
    private static Method progressLevel;
    @Nullable
    private static Method aptitudeName;
    @Nullable
    private static Method aptitudeKey;

    // armor points + toughness per slot (head, chest, legs, feet)
    private static final int[] CHAIN = {2, 5, 4, 1};
    private static final int[] IRON = {2, 6, 5, 2};
    private static final int[] DIAMOND = {5, 10, 8, 5};
    private static final int[] NETHERITE = {6, 11, 9, 6};
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private JustLeveling() {
    }

    public static boolean loaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    // ------------------------------------------------------------------ aptitude cap

    /** Chains the tier cap onto JLF's level-up hook. Called once, after every mod is constructed. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void install() {
        if (installed || !loaded()) {
            return;
        }
        try {
            Class<?> events = Class.forName("com.seniors.justlevelingfork.common.integration.AptitudeLevelUpEvents");
            Field field = events.getDeclaredField("cancellationHook");
            field.setAccessible(true);
            BiPredicate previous = (BiPredicate) field.get(null);
            BiPredicate hook = (player, aptitude) -> (previous != null && previous.test(player, aptitude)) || blocked(player, aptitude);
            events.getMethod("setCancellationHook", BiPredicate.class).invoke(null, hook);
            installed = true;
            Paliers.LOGGER.info("[Paliers] Just Leveling Fork: aptitude levels are now capped by the tiers");
        } catch (Throwable t) {
            Paliers.LOGGER.warn("[Paliers] Just Leveling Fork found but its level-up hook is not reachable, no cap: {}", t.toString());
        }
    }

    /** True to refuse a level-up: the aptitude already reached the cap of the player's tier. */
    static boolean blocked(Object player, Object aptitude) {
        try {
            if (!(player instanceof ServerPlayer sp) || sp.isCreative()) {
                return false;
            }
            PaliersConfig cfg = PaliersConfig.get();
            if (!cfg.jlfEnabled) {
                return false;
            }
            int level = aptitudeLevel(sp, aptitude);
            if (level < 0) {
                return false;
            }
            int tier = Progression.tier(sp);
            int cap = cfg.jlfCap(tier);
            if (level < cap) {
                return false;
            }
            Component name = aptitudeName(aptitude);
            int next = tier + 1;
            net.minecraft.network.chat.MutableComponent message =
                    Component.translatable("paliers.msg.jlf_cap", Tier.name(tier), cap, name);
            if (next <= Tier.MAX && cfg.jlfCap(next) > cap && !cfg.isLocked(next)) {
                message.append(" ").append(Component.translatable("paliers.msg.jlf_cap_next", Tier.name(next), cfg.jlfCap(next)));
            }
            sp.sendSystemMessage(message.withStyle(ChatFormatting.GOLD));
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    private static int aptitudeLevel(ServerPlayer player, Object aptitude) throws ReflectiveOperationException {
        if (progressGet == null) {
            Class<?> service = Class.forName("com.seniors.justlevelingfork.common.player.PlayerProgressService");
            progressGet = service.getMethod("get", ServerPlayer.class);
            Class<?> progress = Class.forName("com.seniors.justlevelingfork.common.player.PlayerProgress");
            progressLevel = progress.getMethod("getAptitudeLevel", String.class);
        }
        if (aptitudeName == null) {
            aptitudeName = aptitude.getClass().getMethod("getName");
            aptitudeKey = aptitude.getClass().getMethod("getKey");
        }
        Object optional = progressGet.invoke(null, player);
        if (!(optional instanceof Optional<?> opt) || opt.isEmpty()) {
            return -1;
        }
        Object value = progressLevel.invoke(opt.get(), (String) aptitudeName.invoke(aptitude));
        return value instanceof Integer i ? i : -1;
    }

    private static Component aptitudeName(Object aptitude) {
        try {
            if (aptitudeKey != null) {
                return Component.translatable((String) aptitudeKey.invoke(aptitude));
            }
        } catch (Throwable ignored) {
            // fall back to the raw name
        }
        return Component.literal(String.valueOf(aptitude));
    }

    // ------------------------------------------------------------------ lock list for modded gear

    public record Report(boolean ok, String error, int scanned, int gear, int added, int already, int lowered,
                         Map<Integer, Integer> byLevel, Map<String, Integer> byAptitude, boolean reloaded, Path listFile) {
    }

    private record Requirement(String aptitude, int level) {
    }

    /** Adds the modded weapons, armor and tools to JLF's lock list (existing entries are kept). */
    public static Report generate() {
        Path file = FMLPaths.CONFIGDIR.get().resolve(LOCK_FILE);
        Map<Integer, Integer> byLevel = new TreeMap<>();
        Map<String, Integer> byAptitude = new TreeMap<>();
        if (!loaded()) {
            return new Report(false, "Just Leveling Fork absent", 0, 0, 0, 0, 0, byLevel, byAptitude, false, null);
        }
        if (!Files.exists(file)) {
            return new Report(false, LOCK_FILE + " introuvable / not found", 0, 0, 0, 0, 0, byLevel, byAptitude, false, null);
        }
        try {
            JsonArray list = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonArray();
            Set<String> existing = new HashSet<>();
            for (JsonElement e : list) {
                if (e.isJsonObject() && e.getAsJsonObject().has("Item")) {
                    existing.add(e.getAsJsonObject().get("Item").getAsString());
                }
            }
            Map<String, Integer> caps = conditionCaps();

            // existing entries needed by a condition (End crystals for the dragon...) are lowered to the cap
            int lowered = 0;
            for (JsonElement e : list) {
                if (!e.isJsonObject()) {
                    continue;
                }
                JsonObject entry = e.getAsJsonObject();
                Integer cap = caps.get(entry.get("Item").getAsString());
                if (cap == null || !entry.has("Aptitudes")) {
                    continue;
                }
                for (JsonElement a : entry.getAsJsonArray("Aptitudes")) {
                    JsonObject apt = a.getAsJsonObject();
                    if (apt.has("Level") && apt.get("Level").getAsInt() > cap) {
                        apt.addProperty("Level", cap);
                        lowered++;
                    }
                }
            }

            List<String> lines = new ArrayList<>();
            int added = 0;
            int scanned = 0;
            int gear = 0;
            int already = 0;
            for (Map.Entry<ResourceKey<Item>, Item> entry : ForgeRegistries.ITEMS.getEntries()) {
                String id = entry.getKey().location().toString();
                String ns = entry.getKey().location().getNamespace();
                if (ns.equals("minecraft") || ns.equals(MOD_ID)) {
                    continue;
                }
                scanned++;
                if (existing.contains(id)) {
                    already++;
                    gear++;
                    lines.add(id + " : " + describe(list, id));
                    continue;
                }
                List<Requirement> reqs = requirements(entry.getValue());
                if (!reqs.isEmpty()) {
                    gear++;
                }
                Integer cap = caps.get(id);
                JsonArray aptitudes = new JsonArray();
                StringBuilder text = new StringBuilder();
                for (Requirement r : reqs) {
                    int level = cap == null ? r.level() : Math.min(r.level(), cap);
                    if (level < 2) {
                        continue;
                    }
                    JsonObject apt = new JsonObject();
                    apt.addProperty("Aptitude", r.aptitude());
                    apt.addProperty("Level", level);
                    aptitudes.add(apt);
                    text.append(' ').append(r.aptitude()).append(' ').append(level);
                    byAptitude.merge(r.aptitude(), 1, Integer::sum);
                    byLevel.merge(level, 1, Integer::sum);
                }
                if (aptitudes.isEmpty()) {
                    continue;
                }
                JsonObject lock = new JsonObject();
                lock.addProperty("Item", id);
                lock.add("Aptitudes", aptitudes);
                lock.addProperty("Droppable", false);
                list.add(lock);
                lines.add(id + " :" + text + (cap != null ? "   (condition de palier)" : "") + "   (nouveau)");
                added++;
            }

            Path backup = file.resolveSibling(LOCK_FILE + ".avant-paliers");
            if (!Files.exists(backup)) {
                Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
            }
            Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
            Files.writeString(file, gson.toJson(list), StandardCharsets.UTF_8);

            Path listFile = FMLPaths.CONFIGDIR.get().resolve("paliers").resolve("jlf_verrous_ajoutes.txt");
            Files.createDirectories(listFile.getParent());
            lines.sort(String::compareTo);
            Files.write(listFile, lines, StandardCharsets.UTF_8);

            return new Report(true, "", scanned, gear, added, already, lowered, byLevel, byAptitude, reloadJlf(), listFile);
        } catch (Exception e) {
            Paliers.LOGGER.error("[Paliers] Could not write the Just Leveling lock list", e);
            return new Report(false, e.getClass().getSimpleName() + ": " + e.getMessage(), 0, 0, 0, 0, 0, byLevel, byAptitude, false, null);
        }
    }

    /** "Defense 16 Strength 8" for an entry already in the list. */
    private static String describe(JsonArray list, String id) {
        StringBuilder out = new StringBuilder();
        for (JsonElement e : list) {
            if (!e.isJsonObject() || !id.equals(e.getAsJsonObject().get("Item").getAsString())) {
                continue;
            }
            JsonObject entry = e.getAsJsonObject();
            if (entry.has("Aptitudes")) {
                for (JsonElement a : entry.getAsJsonArray("Aptitudes")) {
                    JsonObject apt = a.getAsJsonObject();
                    out.append(apt.get("Aptitude").getAsString()).append(' ').append(apt.get("Level").getAsInt()).append(' ');
                }
            }
            break;
        }
        return out.toString().trim();
    }

    /** Applies the new list at once (server side); clients see the locks in tooltips after reconnecting. */
    private static boolean reloadJlf() {
        try {
            Class<?> store = Class.forName("com.seniors.justlevelingfork.config.ForgeLockItemStore");
            Object instance = store.getMethod("instance").invoke(null);
            store.getMethod("reload").invoke(instance);
            return true;
        } catch (Throwable t) {
            Paliers.LOGGER.info("[Paliers] Just Leveling lock list not reloaded live ({}), a restart applies it", t.toString());
            return false;
        }
    }

    /**
     * Items a tier's conditions ask for must stay usable one tier earlier: their level is capped to the cap of
     * the tier below (e.g. Imperium armor, asked for Maître, is usable in Expert). End crystals (to bring back
     * the dragon) follow the End door.
     */
    private static Map<String, Integer> conditionCaps() {
        PaliersConfig cfg = PaliersConfig.get();
        Map<String, Integer> caps = new HashMap<>();
        List<PatternList> patterns = new ArrayList<>();
        List<Integer> limits = new ArrayList<>();
        for (Cond c : cfg.allConditions()) {
            if (c.type != Cond.Type.ITEMS || c.tier < 1) {
                continue;
            }
            for (List<PatternList> set : c.sets) {
                for (PatternList part : set) {
                    patterns.add(part);
                    limits.add(cfg.jlfCap(c.tier - 1));
                }
            }
        }
        patterns.add(PatternList.of("minecraft:end_crystal", "minecraft:ender_eye"));
        limits.add(cfg.jlfCap(cfg.endTier - 1));
        for (Map.Entry<ResourceKey<Item>, Item> entry : ForgeRegistries.ITEMS.getEntries()) {
            String id = entry.getKey().location().toString();
            for (int i = 0; i < patterns.size(); i++) {
                if (patterns.get(i).matches(id)) {
                    caps.merge(id, limits.get(i), Math::min);
                }
            }
        }
        return caps;
    }

    // ------------------------------------------------------------------ stats -> levels

    private static List<Requirement> requirements(Item item) {
        List<Requirement> out = new ArrayList<>();
        ItemStack stack;
        try {
            stack = new ItemStack(item);
        } catch (Throwable t) {
            return out;
        }
        try {
            if (item instanceof ArmorItem armor) {
                int slot = slotIndex(armor.getEquipmentSlot());
                if (slot >= 0) {
                    int score = Math.max(armor.getDefense() + Math.round(armor.getToughness()),
                            (int) Math.floor(sum(stack, armor.getEquipmentSlot(), Attributes.ARMOR)
                                    + sum(stack, armor.getEquipmentSlot(), Attributes.ARMOR_TOUGHNESS) + 0.001));
                    out.add(new Requirement("Defense", armorLevel(slot, score)));
                }
            } else if (item instanceof ElytraItem) {
                out.add(new Requirement("Dexterity", 30));
            } else if (item instanceof ShieldItem || stack.canPerformAction(ToolActions.SHIELD_BLOCK)) {
                int level = durabilityLevel(stack.getMaxDamage(), 336, 800, 1600, 4);
                out.add(new Requirement("Defense", level));
                out.add(new Requirement("Constitution", level));
            } else if (item instanceof ProjectileWeaponItem) {
                int level = durabilityLevel(stack.getMaxDamage(), 465, 1000, 2000, 6);
                out.add(new Requirement("Dexterity", level));
                out.add(new Requirement("Strength", Math.max(2, level * 2 / 3)));
            } else if (item instanceof TieredItem tiered) {
                int level = tierLevel(tiered.getTier());
                if (item instanceof AxeItem || stack.canPerformAction(ToolActions.AXE_DIG)) {
                    out.add(new Requirement("Strength", level));
                    out.add(new Requirement("Building", level));
                } else if (item instanceof SwordItem) {
                    out.add(new Requirement("Strength", level));
                } else if (item instanceof DiggerItem || stack.canPerformAction(ToolActions.PICKAXE_DIG)
                        || stack.canPerformAction(ToolActions.SHOVEL_DIG) || stack.canPerformAction(ToolActions.HOE_DIG)) {
                    out.add(new Requirement("Building", level));
                } else {
                    out.add(new Requirement("Strength", Math.max(level, damageLevel(sum(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE)))));
                }
            } else if (stack.getMaxStackSize() == 1 && stack.isDamageableItem()) {
                double damage = sum(stack, EquipmentSlot.MAINHAND, Attributes.ATTACK_DAMAGE);
                if (damage > 0) {
                    out.add(new Requirement("Strength", damageLevel(damage)));
                }
            }
        } catch (Throwable ignored) {
            // an item that fails to describe itself is left alone
        }
        return out;
    }

    private static int slotIndex(EquipmentSlot slot) {
        for (int i = 0; i < SLOTS.length; i++) {
            if (SLOTS[i] == slot) {
                return i;
            }
        }
        return -1;
    }

    private static int armorLevel(int slot, int score) {
        if (score < CHAIN[slot]) {
            return 0;
        }
        if (score < IRON[slot]) {
            return 4;
        }
        if (score <= IRON[slot]) {
            return 8;
        }
        if (score <= DIAMOND[slot]) {
            return 16;
        }
        if (score <= NETHERITE[slot]) {
            return 24;
        }
        return 32;
    }

    /** Vanilla tiers: iron (level 2, +2) = 8, diamond (3, +3) = 16, netherite (4, +4) = 24, above = 32. */
    private static int tierLevel(net.minecraft.world.item.Tier tier) {
        @SuppressWarnings("deprecation")
        int harvest = tier.getLevel();
        float bonus = tier.getAttackDamageBonus();
        int byHarvest = harvest <= 1 ? 0 : harvest == 2 ? 8 : harvest == 3 ? 16 : harvest == 4 ? 24 : 32;
        int byBonus = bonus <= 1.0F ? 0 : bonus <= 2.0F ? 8 : bonus <= 3.0F ? 16 : bonus <= 4.0F ? 24 : 32;
        return Math.max(byHarvest, byBonus);
    }

    /** Weapons without a tier: compared to the swords (iron 5, diamond 6, netherite 7 attack damage). */
    private static int damageLevel(double damage) {
        if (damage <= 4.0) {
            return 0;
        }
        if (damage <= 5.0) {
            return 8;
        }
        if (damage <= 6.5) {
            return 16;
        }
        if (damage <= 8.0) {
            return 24;
        }
        return 32;
    }

    private static int durabilityLevel(int durability, int a, int b, int c, int base) {
        if (durability <= a) {
            return base;
        }
        if (durability <= b) {
            return Math.max(base, 8);
        }
        if (durability <= c) {
            return 16;
        }
        return 24;
    }

    private static double sum(ItemStack stack, EquipmentSlot slot, Attribute attribute) {
        double total = 0;
        Multimap<Attribute, AttributeModifier> modifiers = stack.getAttributeModifiers(slot);
        for (AttributeModifier modifier : modifiers.get(attribute)) {
            if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                total += modifier.getAmount();
            }
        }
        return total;
    }

    /** For the report: "8" -> number of entries. */
    public static Map<String, Integer> sortedCounts(Map<Integer, Integer> byLevel) {
        Map<String, Integer> out = new LinkedHashMap<>();
        byLevel.forEach((k, v) -> out.put(String.valueOf(k), v));
        return out;
    }
}
