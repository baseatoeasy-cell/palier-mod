package dev.behemoon.paliers.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.stream.JsonReader;
import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import net.minecraft.world.item.Item;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.InputStream;
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** config/paliers/paliers.json, with the defaults shipped in the jar for anything missing. */
public final class PaliersConfig {

    private static final String DEFAULT_RESOURCE = "/paliers/default_config.json";
    /** Bumped when the defaults change in a way old files must follow (the old file is backed up). */
    private static final int CONFIG_VERSION = 11;
    private static volatile PaliersConfig current = null;

    // ------------------------------------------------------------------ values

    public final String[] majruszStages = {"normal", "adventurer", "expert", "master", "legend", "legend", "legend"};

    // 1.5.0: Ascendant and Astral Hero start with the Legend values (a test base, not decided)
    public final int[][] bands = {{1, 5}, {6, 15}, {16, 20}, {21, 30}, {31, 40}, {41, 50}, {51, 70}};
    /** Bonus at the lowest and highest level of each tier's band: [tier][0 = min, 1 = max]. */
    public final double[][] health = {{0, 0.10}, {0.125, 0.35}, {0.375, 0.475}, {0.50, 0.725}, {0.75, 0.975}, {1.00, 1.225}, {1.25, 1.725}};
    public final double[][] damage = {{0, 0.06}, {0.075, 0.21}, {0.225, 0.285}, {0.30, 0.435}, {0.45, 0.585}, {0.60, 0.735}, {0.75, 1.035}};
    public final double[][] resistance = {{0, 0}, {0, 0.05}, {0.05, 0.10}, {0.10, 0.20}, {0.20, 0.30}, {0.30, 0.40}, {0.40, 0.55}};
    public double xpPerLevel = 0.03;
    public int playerRadius = 128;
    public PatternList extraEntities = PatternList.EMPTY;
    public PatternList excludedEntities = PatternList.EMPTY;
    public boolean ownedFollowOwner = true;

    public final double[] bossHealth = {0, 0, 0.15, 0.30, 0.80, 1.10, 1.50};
    public final double[] bossDamage = {0, 0, 0.15, 0.30, 0.80, 1.10, 1.50};
    public final double[] bossResistance = {0, 0, 0.05, 0.10, 0.20, 0.25, 0.30};
    public double bossPerExtraPlayer = 0.25;
    public int bossRadius = 128;
    public boolean bossUseForgeTag = true;
    public final List<String> bossPersistentTags = new ArrayList<>();
    public PatternList bossEntities = PatternList.EMPTY;

    public int moonRequiredTier = Tier.EXPERT;
    public PatternList advancedMoons = PatternList.EMPTY;
    public PatternList advancedSeals = PatternList.EMPTY;

    /** 1.6.0: blocks that wake a great boss (the Golden Warden's seal), silent below a tier. */
    public PatternList bossSeals = PatternList.EMPTY;
    public int bossSealTier = Tier.MAITRE;

    public final List<String> countedDimensions = new ArrayList<>();
    public PatternList excludedDimensions = PatternList.EMPTY;
    public boolean newDimensionMenu = true;

    public boolean jlfEnabled = true;
    public final int[] jlfCap = {8, 16, 24, 32, 32, 32, 32};
    /** Checks / repairs Just Leveling's lock list at every server start. */
    public boolean jlfAutoFix = true;
    /** Most entries left in Just Leveling's lock list (its clients refuse more than 1024). */
    public int jlfMaxEntries = 1000;

    /** Tier badge before player names. */
    public boolean badgeChat = true;
    public boolean badgeTab = true;
    public boolean badgeNametag = true;
    /** Sound and particles when a player reaches a tier; notice when a condition is met. */
    public boolean celebration = true;
    public boolean conditionNotices = true;

    /** Modded gear reserved to its tier (from its stats). */
    public boolean gearEnabled = true;
    public PatternList gearIgnored = PatternList.EMPTY;

    public int readyPromptMinutes = 20;
    public int menuDelayTicks = 40;

    /** 1.10.0: entering the world. */
    public boolean intro = true;
    public boolean startClear = true;
    public int startClearTicks = 100;
    public int startWatchTicks = 1200;
    public PatternList startKeep = PatternList.EMPTY;
    public PatternList startRemove = PatternList.EMPTY;
    public boolean chatClean = true;
    public List<String> chatHidden = List.of();

    /** 1.10.0: the journey to Behemoon, closed until every other condition of the Ascendant is met. */
    public String journeyDimension = "behemothmoon:behemoon";
    public PatternList journeyAltars = PatternList.EMPTY;

    public String endDimension = "minecraft:the_end";
    public int endTier = Tier.MAITRE;
    public int endFinalRadius = 192;

    /** Conditions to reach each tier (index 0 is always empty). */
    public final List<List<Cond>> conditions = new ArrayList<>();
    public final boolean[] locked = new boolean[Tier.COUNT];

    /** Every item pattern used by ITEMS conditions: those items are remembered when carried. */
    private PatternList watchedItems = PatternList.EMPTY;
    private final Map<Item, Boolean> watchedCache = new IdentityHashMap<>();

    private PaliersConfig() {
        for (int i = 0; i < Tier.COUNT; i++) {
            conditions.add(new ArrayList<>());
        }
        locked[Tier.MYSTERE] = true;
        locked[Tier.HEROS_ASTRAL] = true;
    }

    // ------------------------------------------------------------------ access

    public static PaliersConfig get() {
        PaliersConfig cfg = current;
        if (cfg == null) {
            synchronized (PaliersConfig.class) {
                if (current == null) {
                    reload();
                }
                cfg = current;
            }
        }
        return cfg;
    }

    /** (Re)reads the file. Never throws: on error, the defaults are used and the error is logged. */
    public static synchronized String reload() {
        String message;
        JsonObject defaults = readDefaults();
        JsonObject user = null;
        Path path = FMLPaths.CONFIGDIR.get().resolve("paliers").resolve("paliers.json");
        try {
            if (!Files.exists(path)) {
                Files.createDirectories(path.getParent());
                try (InputStream in = Paliers.class.getResourceAsStream(DEFAULT_RESOURCE)) {
                    if (in != null) {
                        Files.write(path, in.readAllBytes());
                    }
                }
            }
            user = parse(Files.readString(path, StandardCharsets.UTF_8));
            int version = user.has("config_version") ? user.get("config_version").getAsInt() : 1;
            if (version < CONFIG_VERSION) {
                Path backup = path.resolveSibling("paliers.v" + version + ".json.bak");
                Files.copy(path, backup, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
                try (InputStream in = Paliers.class.getResourceAsStream(DEFAULT_RESOURCE)) {
                    if (in != null) {
                        Files.write(path, in.readAllBytes());
                    }
                }
                Paliers.LOGGER.warn("[Paliers] {} was from an older version: replaced by the new defaults (old file kept as {})",
                        path, backup.getFileName());
                user = parse(Files.readString(path, StandardCharsets.UTF_8));
                message = "updated to version " + CONFIG_VERSION + " (old file: " + backup.getFileName() + ")";
            } else {
                message = "ok";
            }
        } catch (Exception e) {
            Paliers.LOGGER.error("[Paliers] Could not read {} - using the defaults", path, e);
            message = e.getClass().getSimpleName() + ": " + e.getMessage();
        }
        PaliersConfig cfg = new PaliersConfig();
        try {
            cfg.apply(merge(defaults, user));
        } catch (Exception e) {
            Paliers.LOGGER.error("[Paliers] Invalid config - using the defaults", e);
            message = e.getClass().getSimpleName() + ": " + e.getMessage();
            cfg = new PaliersConfig();
            cfg.apply(defaults);
        }
        current = cfg;
        return message;
    }

    private static JsonObject readDefaults() {
        try (InputStream in = Paliers.class.getResourceAsStream(DEFAULT_RESOURCE)) {
            if (in != null) {
                return parse(new String(in.readAllBytes(), StandardCharsets.UTF_8));
            }
        } catch (Exception e) {
            Paliers.LOGGER.error("[Paliers] Could not read the default config", e);
        }
        return new JsonObject();
    }

    private static JsonObject parse(String text) {
        JsonReader reader = new JsonReader(new StringReader(text));
        reader.setLenient(true);
        JsonElement element = JsonParser.parseReader(reader);
        return element.isJsonObject() ? element.getAsJsonObject() : new JsonObject();
    }

    /** Sections missing from the user file come from the defaults (one level deep). */
    private static JsonObject merge(JsonObject defaults, JsonObject user) {
        if (user == null) {
            return defaults;
        }
        JsonObject out = new JsonObject();
        for (Map.Entry<String, JsonElement> e : defaults.entrySet()) {
            out.add(e.getKey(), e.getValue());
        }
        for (Map.Entry<String, JsonElement> e : user.entrySet()) {
            JsonElement def = defaults.get(e.getKey());
            if (def != null && def.isJsonObject() && e.getValue().isJsonObject()) {
                JsonObject section = new JsonObject();
                for (Map.Entry<String, JsonElement> d : def.getAsJsonObject().entrySet()) {
                    section.add(d.getKey(), d.getValue());
                }
                for (Map.Entry<String, JsonElement> u : e.getValue().getAsJsonObject().entrySet()) {
                    section.add(u.getKey(), u.getValue());
                }
                out.add(e.getKey(), section);
            } else {
                out.add(e.getKey(), e.getValue());
            }
        }
        return out;
    }

    private void apply(JsonObject json) {
        List<String> stages = Cond.strings(json, "majrusz_stages");
        for (int i = 0; i < Math.min(stages.size(), majruszStages.length); i++) {
            majruszStages[i] = stages.get(i);
        }

        JsonObject levels = obj(json, "levels");
        JsonArray bandArr = Cond.array(levels, "bands");
        if (bandArr != null) {
            for (int i = 0; i < upTo(bandArr, bands.length); i++) {
                JsonArray b = bandArr.get(i).getAsJsonArray();
                int min = Math.max(1, b.get(0).getAsInt());
                int max = Math.max(min, b.get(1).getAsInt());
                bands[i] = new int[]{min, max};
            }
        }
        JsonArray stats = Cond.array(levels, "stats");
        if (stats != null) {
            for (int i = 0; i < upTo(stats, health.length); i++) {
                JsonObject st = stats.get(i).getAsJsonObject();
                readRange(Cond.array(st, "health"), health[i]);
                readRange(Cond.array(st, "damage"), damage[i]);
                readRange(Cond.array(st, "resistance"), resistance[i]);
            }
        }
        xpPerLevel = Cond.dbl(levels, "xp_per_level", xpPerLevel);
        playerRadius = Cond.integer(levels, "player_radius", playerRadius);
        extraEntities = new PatternList(Cond.strings(levels, "extra_entities"));
        excludedEntities = new PatternList(Cond.strings(levels, "excluded_entities"));
        ownedFollowOwner = Cond.bool(levels, "owned_follow_owner", ownedFollowOwner);

        JsonObject bosses = obj(json, "bosses");
        readDoubles(Cond.array(bosses, "health_bonus"), bossHealth);
        readDoubles(Cond.array(bosses, "damage_bonus"), bossDamage);
        readDoubles(Cond.array(bosses, "resistance"), bossResistance);
        bossPerExtraPlayer = Cond.dbl(bosses, "per_extra_player_health", bossPerExtraPlayer);
        bossRadius = Cond.integer(bosses, "radius", bossRadius);
        bossUseForgeTag = Cond.bool(bosses, "use_forge_bosses_tag", bossUseForgeTag);
        bossPersistentTags.addAll(Cond.strings(bosses, "persistent_tags"));
        bossEntities = new PatternList(Cond.strings(bosses, "entities"));

        JsonObject moons = obj(json, "moons");
        moonRequiredTier = Tier.clamp(Cond.integer(moons, "required_palier", moonRequiredTier));
        advancedMoons = new PatternList(Cond.strings(moons, "advanced_moons"));
        advancedSeals = new PatternList(Cond.strings(moons, "advanced_seals"));

        JsonObject seals = obj(json, "boss_seals");
        bossSeals = new PatternList(Cond.strings(seals, "blocks"));
        bossSealTier = Tier.clamp(Cond.integer(seals, "required_palier", bossSealTier));

        JsonObject dims = obj(json, "dimensions");
        countedDimensions.addAll(Cond.strings(dims, "counted"));
        excludedDimensions = new PatternList(Cond.strings(dims, "excluded"));
        newDimensionMenu = Cond.bool(dims, "new_dimension_menu", newDimensionMenu);

        JsonObject jlf = obj(json, "just_leveling");
        jlfEnabled = Cond.bool(jlf, "enabled", jlfEnabled);
        JsonArray caps = Cond.array(jlf, "aptitude_cap");
        if (caps != null) {
            for (int i = 0; i < Math.min(caps.size(), jlfCap.length); i++) {
                jlfCap[i] = Math.max(1, caps.get(i).getAsInt());
            }
        }
        jlfAutoFix = Cond.bool(jlf, "auto_fix", jlfAutoFix);
        jlfMaxEntries = Math.max(1, Math.min(1024, Cond.integer(jlf, "max_entries", jlfMaxEntries)));

        JsonObject badges = obj(json, "badges");
        badgeChat = Cond.bool(badges, "chat", badgeChat);
        badgeTab = Cond.bool(badges, "tab", badgeTab);
        badgeNametag = Cond.bool(badges, "nametag", badgeNametag);
        JsonObject effects = obj(json, "effects");
        celebration = Cond.bool(effects, "promotion", celebration);
        conditionNotices = Cond.bool(effects, "condition_notices", conditionNotices);

        JsonObject gear = obj(json, "gear");
        gearEnabled = Cond.bool(gear, "enabled", gearEnabled);
        gearIgnored = new PatternList(Cond.strings(gear, "ignored"));

        JsonObject menu = obj(json, "menu");
        readyPromptMinutes = Math.max(0, Cond.integer(menu, "ready_prompt_minutes", readyPromptMinutes));
        menuDelayTicks = Math.max(0, Cond.integer(menu, "menu_delay_ticks", menuDelayTicks));

        JsonObject arrival = obj(json, "arrival");
        intro = Cond.bool(arrival, "intro", intro);
        startClear = Cond.bool(arrival, "empty_hands", startClear);
        startClearTicks = Cond.integer(arrival, "empty_hands_ticks", startClearTicks);
        startWatchTicks = Cond.integer(arrival, "remove_ticks", startWatchTicks);
        startKeep = new PatternList(Cond.strings(arrival, "keep"));
        startRemove = new PatternList(Cond.strings(arrival, "remove"));
        chatClean = Cond.bool(arrival, "clean_chat", chatClean);
        chatHidden = List.copyOf(Cond.strings(arrival, "hidden_messages"));

        JsonObject journey = obj(json, "journey");
        journeyDimension = Cond.str(journey, "dimension", journeyDimension);
        journeyAltars = new PatternList(Cond.strings(journey, "altars"));

        JsonObject end = obj(json, "end_door");
        endDimension = Cond.str(end, "dimension", endDimension);
        endTier = Tier.clamp(Cond.integer(end, "palier", endTier));
        endFinalRadius = Cond.integer(end, "final_radius", endFinalRadius);

        List<String> itemPatterns = new ArrayList<>();
        JsonArray tiers = Cond.array(json, "paliers");
        if (tiers != null) {
            for (JsonElement t : tiers) {
                JsonObject tierJson = t.getAsJsonObject();
                int tier = Tier.clamp(Cond.integer(tierJson, "palier", -1));
                if (tier <= 0) {
                    continue;
                }
                locked[tier] = Cond.bool(tierJson, "locked", false);
                JsonArray conds = Cond.array(tierJson, "conditions");
                if (conds == null) {
                    continue;
                }
                for (JsonElement c : conds) {
                    Cond cond = Cond.parse(c.getAsJsonObject(), tier);
                    if (cond == null) {
                        Paliers.LOGGER.warn("[Paliers] Ignored an invalid condition: {}", c);
                        continue;
                    }
                    conditions.get(tier).add(cond);
                    if (cond.type == Cond.Type.CRAFTED && cond.orCarried) {
                        itemPatterns.addAll(cond.patterns.sources());
                    }
                    if (cond.type == Cond.Type.ITEMS) {
                        for (List<PatternList> set : cond.sets) {
                            for (PatternList part : set) {
                                itemPatterns.addAll(part.sources());
                            }
                        }
                    }
                }
            }
        }
        watchedItems = new PatternList(itemPatterns);
    }

    private static JsonObject obj(JsonObject json, String key) {
        return json.has(key) && json.get(key).isJsonObject() ? json.getAsJsonObject(key) : new JsonObject();
    }

    private static void readRange(JsonArray arr, double[] into) {
        if (arr == null || arr.size() == 0) {
            return;
        }
        into[0] = arr.get(0).getAsDouble();
        into[1] = arr.size() > 1 ? arr.get(1).getAsDouble() : into[0];
    }

    private static void readDoubles(JsonArray arr, double[] into) {
        if (arr == null) {
            return;
        }
        for (int i = 0; i < upTo(arr, into.length); i++) {
            into[i] = arr.get(i).getAsDouble();
        }
    }

    /**
     * 1.5.1: a file written for six tiers (1.4.4 / 1.5.0) gave tier 5 the Legend values: its per-tier lists are read
     * for the five first tiers only, and the two astral tiers keep their own values (41-50, 51-70, stronger).
     */
    private static int upTo(JsonArray arr, int length) {
        int n = Math.min(arr.size(), length);
        return arr.size() < Tier.COUNT ? Math.min(n, Tier.ASCENDANT) : n;
    }

    // ------------------------------------------------------------------ helpers

    public int[] band(int tier) {
        return bands[Tier.clamp(tier)];
    }

    /** Value of a [min, max] range at a level of the tier's band (linear). */
    public double atLevel(double[][] table, int tier, int level) {
        int t = Tier.clamp(tier);
        int[] band = band(t);
        double[] range = table[t];
        if (band[1] <= band[0]) {
            return range[1];
        }
        double f = Math.max(0, Math.min(1, (level - band[0]) / (double) (band[1] - band[0])));
        return range[0] + (range[1] - range[0]) * f;
    }

    public int jlfCap(int tier) {
        return jlfCap[Tier.clamp(tier)];
    }

    public String majruszStage(int tier) {
        return majruszStages[Tier.clamp(tier)];
    }

    /** Conditions asked for a tier; those that nothing in this pack can meet are left aside (see logic/Availability). */
    public List<Cond> conditions(int tier) {
        if (tier < 0 || tier >= conditions.size()) {
            return List.of();
        }
        List<Cond> all = conditions.get(tier);
        if (impossible.isEmpty()) {
            return all;
        }
        List<Cond> out = new ArrayList<>(all.size());
        for (Cond c : all) {
            if (!impossible.contains(c.id)) {
                out.add(c);
            }
        }
        return out;
    }

    /** Every condition written in the file, the impossible ones too (for /paliers verifier). */
    public List<Cond> writtenConditions() {
        List<Cond> out = new ArrayList<>();
        conditions.forEach(out::addAll);
        return out;
    }

    /** Ids of the conditions that cannot be met here (their mod or their item is missing): never asked for. */
    private volatile java.util.Set<String> impossible = java.util.Set.of();

    public java.util.Set<String> impossible() {
        return impossible;
    }

    public void setImpossible(java.util.Set<String> ids) {
        impossible = java.util.Set.copyOf(ids);
    }

    public List<Cond> allConditions() {
        List<Cond> out = new ArrayList<>();
        for (int tier = 0; tier < conditions.size(); tier++) {
            out.addAll(conditions(tier));
        }
        return out;
    }

    public boolean isLocked(int tier) {
        // 1.5.0: the astral tiers are always shown (their "locked" flag of older files is ignored); they are reached
        // by an event of the journey only - see readyForMenu and AstralTiers
        return tier > Tier.MAX || !Tier.isEvent(tier) && locked[Tier.clamp(tier)];
    }

    /** Is this item remembered when carried (used by an ITEMS condition)? */
    public boolean isWatched(Item item) {
        synchronized (watchedCache) {
            return watchedCache.computeIfAbsent(item, i -> watchedItems.matches(ForgeRegistries.ITEMS.getKey(i)));
        }
    }

    /** Does a visited dimension count (not excluded, not the overworld)? */
    public boolean countsDimension(String id) {
        return !id.equals("minecraft:overworld") && !excludedDimensions.matches(id);
    }
}
