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
    private static volatile PaliersConfig current = null;

    // ------------------------------------------------------------------ values

    public final String[] majruszStages = {"normal", "adventurer", "expert", "master", "legend", "legend"};

    public final int[][] bands = {{1, 5}, {6, 15}, {16, 20}, {21, 30}, {31, 40}, {31, 40}};
    public double healthPerLevel = 0.025;
    public double damagePerLevel = 0.015;
    public double xpPerLevel = 0.03;
    public int playerRadius = 128;
    public PatternList extraEntities = PatternList.EMPTY;
    public PatternList excludedEntities = PatternList.EMPTY;
    public boolean ownedFollowOwner = true;

    public final double[] bossHealth = {0, 0, 0.15, 0.30, 0.80, 0.80};
    public final double[] bossDamage = {0, 0, 0.15, 0.30, 0.80, 0.80};
    public double bossPerExtraPlayer = 0.25;
    public int bossRadius = 128;
    public boolean bossUseForgeTag = true;
    public final List<String> bossPersistentTags = new ArrayList<>();
    public PatternList bossEntities = PatternList.EMPTY;

    public int moonRequiredTier = Tier.EXPERT;
    public PatternList advancedMoons = PatternList.EMPTY;
    public PatternList advancedSeals = PatternList.EMPTY;

    public final List<String> countedDimensions = new ArrayList<>();
    public PatternList excludedDimensions = PatternList.EMPTY;
    public boolean newDimensionMenu = true;

    public int readyPromptMinutes = 20;
    public int menuDelayTicks = 40;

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
            message = "ok";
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
            for (int i = 0; i < Math.min(bandArr.size(), bands.length); i++) {
                JsonArray b = bandArr.get(i).getAsJsonArray();
                int min = Math.max(1, b.get(0).getAsInt());
                int max = Math.max(min, b.get(1).getAsInt());
                bands[i] = new int[]{min, max};
            }
        }
        healthPerLevel = Cond.dbl(levels, "health_per_level", healthPerLevel);
        damagePerLevel = Cond.dbl(levels, "damage_per_level", damagePerLevel);
        xpPerLevel = Cond.dbl(levels, "xp_per_level", xpPerLevel);
        playerRadius = Cond.integer(levels, "player_radius", playerRadius);
        extraEntities = new PatternList(Cond.strings(levels, "extra_entities"));
        excludedEntities = new PatternList(Cond.strings(levels, "excluded_entities"));
        ownedFollowOwner = Cond.bool(levels, "owned_follow_owner", ownedFollowOwner);

        JsonObject bosses = obj(json, "bosses");
        readDoubles(Cond.array(bosses, "health_bonus"), bossHealth);
        readDoubles(Cond.array(bosses, "damage_bonus"), bossDamage);
        bossPerExtraPlayer = Cond.dbl(bosses, "per_extra_player_health", bossPerExtraPlayer);
        bossRadius = Cond.integer(bosses, "radius", bossRadius);
        bossUseForgeTag = Cond.bool(bosses, "use_forge_bosses_tag", bossUseForgeTag);
        bossPersistentTags.addAll(Cond.strings(bosses, "persistent_tags"));
        bossEntities = new PatternList(Cond.strings(bosses, "entities"));

        JsonObject moons = obj(json, "moons");
        moonRequiredTier = Tier.clamp(Cond.integer(moons, "required_palier", moonRequiredTier));
        advancedMoons = new PatternList(Cond.strings(moons, "advanced_moons"));
        advancedSeals = new PatternList(Cond.strings(moons, "advanced_seals"));

        JsonObject dims = obj(json, "dimensions");
        countedDimensions.addAll(Cond.strings(dims, "counted"));
        excludedDimensions = new PatternList(Cond.strings(dims, "excluded"));
        newDimensionMenu = Cond.bool(dims, "new_dimension_menu", newDimensionMenu);

        JsonObject menu = obj(json, "menu");
        readyPromptMinutes = Math.max(0, Cond.integer(menu, "ready_prompt_minutes", readyPromptMinutes));
        menuDelayTicks = Math.max(0, Cond.integer(menu, "menu_delay_ticks", menuDelayTicks));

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

    private static void readDoubles(JsonArray arr, double[] into) {
        if (arr == null) {
            return;
        }
        for (int i = 0; i < Math.min(arr.size(), into.length); i++) {
            into[i] = arr.get(i).getAsDouble();
        }
    }

    // ------------------------------------------------------------------ helpers

    public int[] band(int tier) {
        return bands[Tier.clamp(tier)];
    }

    public String majruszStage(int tier) {
        return majruszStages[Tier.clamp(tier)];
    }

    public List<Cond> conditions(int tier) {
        return tier >= 0 && tier < conditions.size() ? conditions.get(tier) : List.of();
    }

    public List<Cond> allConditions() {
        List<Cond> out = new ArrayList<>();
        for (List<Cond> list : conditions) {
            out.addAll(list);
        }
        return out;
    }

    public boolean isLocked(int tier) {
        return tier > Tier.MAX || locked[Tier.clamp(tier)];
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
