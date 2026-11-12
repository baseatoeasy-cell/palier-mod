package dev.behemoon.paliers.config;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import net.minecraft.resources.ResourceLocation;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** One condition to reach a tier, as described in the config. */
public final class Cond {

    public enum Type {
        /** Hostile mobs killed by the player, all mods together (total since day 1). */
        KILLS,
        /** Specific mobs (bosses...) killed: counts for every player within the radius. */
        KILL,
        /** Best armor piece per slot (worn or carried), compared to minimum armor points. */
        ARMOR,
        /** Items carried at least once; any one of the sets must be complete. */
        ITEMS,
        /** Dimensions visited (count, required ones, or all the counted ones). */
        DIMENSIONS,
        /** A biome visited. */
        BIOME,
        /** Enchanted gear carried, by category (helmet, chestplate, leggings, boots, sword, pickaxe). */
        ENCHANTED,
        /** A mob of the listed types owned by the player. */
        TAMED,
        /** Fish caught, per dimension. */
        FISHED,
        /** An Extra Golems golem of the listed materials built near the player. */
        GOLEM,
        /** An advancement earned. */
        ADVANCEMENT,
        /** Animals of the listed types bred by the player. */
        BRED,
        /** A villager brought to the master level (5) by trading. */
        VILLAGER_MASTER,
        /** Blocks / parts placed: one of each group. */
        PLACED,
        /** An item of the list crafted (the game's "crafted" statistic: counts crafts made before too). */
        CRAFTED,
        /** A trade made with a merchant of the listed entity types (villagers, dwarves...). */
        TRADED,
        /** A trade made with every villager profession of the game (vanilla and modded), except "excluded". */
        PROFESSIONS
    }

    public final String id;
    public final int tier;
    public final Type type;

    public int count = 1;
    public int radius = 128;
    /** Final condition: only met through the tier's door (the dragon for Maitre). */
    public boolean isFinal = false;
    @Nullable
    public String label;

    public PatternList patterns = PatternList.EMPTY;
    public int[] minDefense = new int[4];
    /** ITEMS: sets of patterns; each set is a list of single patterns that must all be met. */
    public final List<List<PatternList>> sets = new ArrayList<>();
    /** PLACED: groups, one id of each must be placed. */
    public final List<PatternList> groups = new ArrayList<>();
    public final List<String> required = new ArrayList<>();
    public boolean all = false;
    public final List<String> categories = new ArrayList<>();
    public final Map<String, Integer> perDimension = new LinkedHashMap<>();
    public String entity = "";
    public PatternList materials = PatternList.EMPTY;
    @Nullable
    public ResourceLocation advancement;
    /** PROFESSIONS: professions not asked for (patterns). */
    public PatternList excluded = PatternList.EMPTY;

    private Cond(String id, int tier, Type type) {
        this.id = id;
        this.tier = tier;
        this.type = type;
    }

    @Nullable
    public static Cond parse(JsonObject json, int tier) {
        String id = str(json, "id", "");
        String typeName = str(json, "type", "");
        if (id.isEmpty() || typeName.isEmpty()) {
            return null;
        }
        Type type;
        try {
            type = Type.valueOf(typeName.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException e) {
            return null;
        }
        Cond c = new Cond(id, tier, type);
        c.count = Math.max(1, integer(json, "count", 1));
        c.radius = integer(json, "radius", type == Type.GOLEM ? 16 : 128);
        c.isFinal = bool(json, "final", false);
        c.label = json.has("label") ? str(json, "label", null) : null;
        c.patterns = new PatternList(strings(json, "patterns"));
        JsonArray defense = array(json, "min_defense");
        for (int i = 0; i < 4 && defense != null && i < defense.size(); i++) {
            c.minDefense[i] = defense.get(i).getAsInt();
        }
        JsonArray sets = array(json, "sets");
        if (sets != null) {
            for (JsonElement set : sets) {
                List<PatternList> parts = new ArrayList<>();
                for (JsonElement part : set.getAsJsonArray()) {
                    parts.add(PatternList.of(part.getAsString()));
                }
                if (!parts.isEmpty()) {
                    c.sets.add(parts);
                }
            }
        }
        JsonArray groups = array(json, "groups");
        if (groups != null) {
            for (JsonElement group : groups) {
                List<String> list = new ArrayList<>();
                for (JsonElement e : group.getAsJsonArray()) {
                    list.add(e.getAsString());
                }
                c.groups.add(new PatternList(list));
            }
        }
        c.required.addAll(strings(json, "required"));
        c.all = bool(json, "all", false);
        c.categories.addAll(strings(json, "categories"));
        if (json.has("per_dimension") && json.get("per_dimension").isJsonObject()) {
            for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("per_dimension").entrySet()) {
                c.perDimension.put(e.getKey(), Math.max(1, e.getValue().getAsInt()));
            }
        }
        c.entity = str(json, "entity", "golems:golem");
        c.materials = new PatternList(strings(json, "materials"));
        String adv = str(json, "advancement", "");
        c.advancement = adv.isEmpty() ? null : ResourceLocation.tryParse(adv);
        c.excluded = new PatternList(strings(json, "excluded"));
        return c;
    }

    /** Lang key of the label. */
    public String labelKey() {
        return "paliers.cond." + id;
    }

    // ------------------------------------------------------------------ json helpers

    static String str(JsonObject json, String key, String fallback) {
        return json.has(key) && json.get(key).isJsonPrimitive() ? json.get(key).getAsString() : fallback;
    }

    static int integer(JsonObject json, String key, int fallback) {
        try {
            return json.has(key) ? json.get(key).getAsInt() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    static double dbl(JsonObject json, String key, double fallback) {
        try {
            return json.has(key) ? json.get(key).getAsDouble() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    static boolean bool(JsonObject json, String key, boolean fallback) {
        try {
            return json.has(key) ? json.get(key).getAsBoolean() : fallback;
        } catch (RuntimeException e) {
            return fallback;
        }
    }

    @Nullable
    static JsonArray array(JsonObject json, String key) {
        return json.has(key) && json.get(key).isJsonArray() ? json.getAsJsonArray(key) : null;
    }

    static List<String> strings(JsonObject json, String key) {
        List<String> out = new ArrayList<>();
        JsonArray arr = array(json, key);
        if (arr != null) {
            for (JsonElement e : arr) {
                if (e.isJsonPrimitive()) {
                    out.add(e.getAsString());
                }
            }
        }
        return out;
    }
}
