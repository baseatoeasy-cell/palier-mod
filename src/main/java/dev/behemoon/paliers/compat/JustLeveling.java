package dev.behemoon.paliers.compat;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.logic.GearLevels;
import dev.behemoon.paliers.logic.Progression;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiPredicate;

/**
 * Just Leveling Fork, tied to the tiers:
 * <ul>
 *     <li>the tier caps the aptitude levels (Débutant 8, Aventurier 16, Expert 24...), through JLF's own
 *     level-up cancellation hook (the existing hook, KubeJS's, is kept and called first);</li>
 *     <li>JLF's lock list is kept under the 1024 entries its clients accept (see {@link #prepare});
 *     modded gear is reserved by GearGate, with the same levels, without any count limit.</li>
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
    @Nullable
    private static Method clientGet;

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
        if (aptitudeName == null) {
            aptitudeName = aptitude.getClass().getMethod("getName");
            aptitudeKey = aptitude.getClass().getMethod("getKey");
        }
        return level(player, (String) aptitudeName.invoke(aptitude));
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

    // ------------------------------------------------------------------ aptitude levels (for GearGate)

    /** Aptitude level of a player on the server ("Defense" or "defense"), -1 if unknown. */
    public static int level(ServerPlayer player, String aptitude) {
        if (!loaded()) {
            return -1;
        }
        try {
            if (progressGet == null) {
                Class<?> service = Class.forName("com.seniors.justlevelingfork.common.player.PlayerProgressService");
                progressGet = service.getMethod("get", ServerPlayer.class);
            }
            Object optional = progressGet.invoke(null, player);
            if (!(optional instanceof Optional<?> opt) || opt.isEmpty()) {
                return -1;
            }
            return levelOf(opt.get(), aptitude);
        } catch (Throwable t) {
            return -1;
        }
    }

    /**
     * Every aptitude (strength, constitution, dexterity, defense, intelligence, building, magic, luck) at the level
     * the tier allows, in one go and synced to the client. Used by /paliers set.
     *
     * @return the level given, -1 if nothing was changed
     */
    @SuppressWarnings("unchecked")
    public static int levelAll(ServerPlayer player, int tier) {
        PaliersConfig cfg = PaliersConfig.get();
        if (!loaded() || !cfg.jlfEnabled) {
            return -1;
        }
        int asked = cfg.jlfCap(tier);
        try {
            asked = Math.min(asked, (Integer) Class.forName("com.seniors.justlevelingfork.common.config.CommonConfigService")
                    .getMethod("aptitudeMaxLevel").invoke(null));
        } catch (Throwable ignored) {
            // its own limit cannot be read: the tier's is used
        }
        int level = Math.max(1, asked);
        try {
            Class<?> service = Class.forName("com.seniors.justlevelingfork.common.player.PlayerProgressService");
            java.util.function.Consumer<Object> raise = progress -> {
                try {
                    Map<String, Integer> levels = (Map<String, Integer>) progress.getClass().getField("aptitudeLevel").get(progress);
                    levels.replaceAll((name, old) -> level);
                } catch (ReflectiveOperationException e) {
                    throw new IllegalStateException(e);
                }
            };
            Object done = service.getMethod("update", ServerPlayer.class, java.util.function.Consumer.class).invoke(null, player, raise);
            return Boolean.TRUE.equals(done) ? level : -1;
        } catch (Throwable t) {
            Paliers.LOGGER.warn("[Paliers] Just Leveling Fork: the aptitudes could not be set: {}", t.toString());
            return -1;
        }
    }

    /** Aptitude level of the local player (client side, JLF's own synced copy), -1 if unknown. */
    public static int clientLevel(String aptitude) {
        if (!loaded()) {
            return -1;
        }
        try {
            if (clientGet == null) {
                clientGet = Class.forName("com.seniors.justlevelingfork.common.player.PlayerProgressClientState").getMethod("get");
            }
            Object optional = clientGet.invoke(null);
            if (!(optional instanceof Optional<?> opt) || opt.isEmpty()) {
                return -1;
            }
            return levelOf(opt.get(), aptitude);
        } catch (Throwable t) {
            return -1;
        }
    }

    private static int levelOf(Object progress, String aptitude) throws ReflectiveOperationException {
        if (progressLevel == null) {
            progressLevel = progress.getClass().getMethod("getAptitudeLevel", String.class);
        }
        Object value = progressLevel.invoke(progress, aptitude.toLowerCase(Locale.ROOT));
        return value instanceof Integer i ? i : -1;
    }

    /** JLF's translation key of an aptitude ("aptitude.justlevelingfork.defense"). */
    public static String aptitudeKey(String aptitude) {
        return "aptitude." + MOD_ID + "." + aptitude.toLowerCase(Locale.ROOT);
    }

    // ------------------------------------------------------------------ JLF lock list

    /**
     * Just Leveling sends its whole lock list to every player who connects, and the client refuses more than
     * 1024 entries ("Invalid lock items count"). Modded gear is therefore handled by GearGate, not by this list.
     */
    public static final int CLIENT_LIMIT = 1024;

    /** Items present in JLF's list (GearGate leaves them to JLF). */
    private static Map<String, List<GearLevels.Requirement>> locked = new HashMap<>();

    public record Prep(boolean ok, String error, int before, int after, int legacyRemoved, int trimmed, int lowered,
                       boolean written, boolean reloaded) {
    }

    public static Set<String> lockedIds() {
        return locked.keySet();
    }

    /** JLF's own requirements, item by item (from its list as it is after prepare). */
    public static Map<String, List<GearLevels.Requirement>> lockedRequirements() {
        return locked;
    }

    /**
     * Keeps JLF's list usable, every time the server starts:
     * <ul>
     *     <li>removes, once, the modded entries Paliers 1.2.1 added (they are compared with the copy kept before);</li>
     *     <li>lowers the requirement of items a tier's conditions ask for (End crystals...);</li>
     *     <li>never leaves more than max_entries (vanilla first): a player could not connect anymore.</li>
     * </ul>
     * Writes only if something changed, then reloads JLF's list in memory.
     */
    public static Prep prepare(Map<String, Integer> caps, boolean fix) {
        Path file = FMLPaths.CONFIGDIR.get().resolve(LOCK_FILE);
        if (!loaded()) {
            locked = new HashMap<>();
            return new Prep(false, "Just Leveling Fork absent", 0, 0, 0, 0, 0, false, false);
        }
        if (!Files.exists(file)) {
            locked = new HashMap<>();
            return new Prep(true, "", 0, 0, 0, 0, 0, false, false);
        }
        JsonArray list;
        String original;
        try {
            original = Files.readString(file, StandardCharsets.UTF_8);
            list = JsonParser.parseString(original).getAsJsonArray();
        } catch (Exception e) {
            Paliers.LOGGER.warn("[Paliers] {} unreadable, left as it is: {}", LOCK_FILE, e.toString());
            locked = new HashMap<>();
            return new Prep(false, LOCK_FILE + " : " + e.getClass().getSimpleName(), 0, 0, 0, 0, 0, false, false);
        }
        int before = list.size();
        int legacy = 0;
        int lowered = 0;
        int trimmed = 0;
        if (fix) {
            try {
                Path backup = file.resolveSibling(LOCK_FILE + ".avant-paliers");
                Path marker = FMLPaths.CONFIGDIR.get().resolve("paliers").resolve("jlf_nettoyage_1.2.2.txt");
                // 1. entries added by /paliers jlf in 1.2.1 (modded, absent from the copy made before)
                if (Files.exists(backup) && !Files.exists(marker)) {
                    Set<String> kept = ids(JsonParser.parseString(Files.readString(backup, StandardCharsets.UTF_8)).getAsJsonArray());
                    JsonArray cleaned = new JsonArray();
                    for (JsonElement e : list) {
                        String id = id(e);
                        if (id != null && !id.startsWith("minecraft:") && !kept.contains(id)) {
                            legacy++;
                        } else {
                            cleaned.add(e);
                        }
                    }
                    list = cleaned;
                    Files.createDirectories(marker.getParent());
                    Files.writeString(marker, "Paliers 1.2.2 : " + legacy + " verrous ajoutes par /paliers jlf (1.2.1) retires de "
                            + LOCK_FILE + ".\nL'equipement modde est maintenant reserve par palier par Paliers lui-meme.\n"
                            + "Supprimer ce fichier relance ce nettoyage au prochain demarrage.\n", StandardCharsets.UTF_8);
                }
                // 2. condition items stay usable one tier earlier
                for (JsonElement e : list) {
                    String id = id(e);
                    Integer cap = id == null ? null : caps.get(id);
                    if (cap == null || !e.getAsJsonObject().has("Aptitudes")) {
                        continue;
                    }
                    for (JsonElement a : e.getAsJsonObject().getAsJsonArray("Aptitudes")) {
                        JsonObject apt = a.getAsJsonObject();
                        if (apt.has("Level") && apt.get("Level").getAsInt() > cap) {
                            apt.addProperty("Level", cap);
                            lowered++;
                        }
                    }
                }
                // 3. never more than the client accepts
                int limit = Math.max(1, Math.min(CLIENT_LIMIT, PaliersConfig.get().jlfMaxEntries));
                if (list.size() > limit) {
                    JsonArray kept = new JsonArray();
                    for (int pass = 0; pass < 2; pass++) {
                        for (JsonElement e : list) {
                            String id = id(e);
                            boolean vanilla = id != null && id.startsWith("minecraft:");
                            if ((pass == 0) == vanilla && kept.size() < limit) {
                                kept.add(e);
                            }
                        }
                    }
                    trimmed = list.size() - kept.size();
                    Paliers.LOGGER.warn("[Paliers] {} had {} entries, Just Leveling clients accept {} at most: {} removed (modded first)",
                            LOCK_FILE, list.size(), CLIENT_LIMIT, trimmed);
                    list = kept;
                }
            } catch (Exception e) {
                Paliers.LOGGER.error("[Paliers] Could not check the Just Leveling lock list", e);
                locked = requirements(list);
                return new Prep(false, e.getClass().getSimpleName() + ": " + e.getMessage(), before, list.size(), 0, 0, 0, false, false);
            }
        }
        locked = requirements(list);
        boolean written = false;
        boolean reloaded = false;
        if (legacy > 0 || lowered > 0 || trimmed > 0) {
            try {
                Path backup = file.resolveSibling(LOCK_FILE + ".avant-paliers");
                if (!Files.exists(backup)) {
                    Files.writeString(backup, original, StandardCharsets.UTF_8);
                }
                Gson gson = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
                Files.writeString(file, gson.toJson(list), StandardCharsets.UTF_8);
                written = true;
                reloaded = reloadJlf();
                Paliers.LOGGER.info("[Paliers] Just Leveling lock list: {} -> {} entries ({} old Paliers entries removed, {} lowered, {} over the limit)",
                        before, list.size(), legacy, lowered, trimmed);
            } catch (Exception e) {
                Paliers.LOGGER.error("[Paliers] Could not write the Just Leveling lock list", e);
                return new Prep(false, e.getClass().getSimpleName() + ": " + e.getMessage(), before, list.size(), legacy, trimmed, lowered, false, false);
            }
        }
        return new Prep(true, "", before, list.size(), legacy, trimmed, lowered, written, reloaded);
    }

    @Nullable
    private static String id(JsonElement e) {
        if (e.isJsonObject() && e.getAsJsonObject().has("Item")) {
            return e.getAsJsonObject().get("Item").getAsString();
        }
        return null;
    }

    private static Map<String, List<GearLevels.Requirement>> requirements(JsonArray list) {
        Map<String, List<GearLevels.Requirement>> out = new HashMap<>();
        for (JsonElement e : list) {
            String id = id(e);
            if (id == null || !e.getAsJsonObject().has("Aptitudes")) {
                continue;
            }
            List<GearLevels.Requirement> reqs = new ArrayList<>();
            try {
                for (JsonElement a : e.getAsJsonObject().getAsJsonArray("Aptitudes")) {
                    JsonObject apt = a.getAsJsonObject();
                    if (apt.has("Aptitude") && apt.has("Level")) {
                        reqs.add(new GearLevels.Requirement(apt.get("Aptitude").getAsString(), apt.get("Level").getAsInt()));
                    }
                }
            } catch (Exception ignored) {
                // malformed entry: JLF ignores it too
            }
            out.put(id, reqs);
        }
        return out;
    }

    private static Set<String> ids(JsonArray list) {
        Set<String> out = new HashSet<>();
        for (JsonElement e : list) {
            String id = id(e);
            if (id != null) {
                out.add(id);
            }
        }
        return out;
    }

    /** Applies the list at once (server side); players get it when they connect. */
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
}
