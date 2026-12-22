package dev.behemoon.paliers.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Everything remembered about one player (their journal, from day 1). */
public final class PlayerProgress {

    public int tier = 0;
    public boolean initialized = false;
    public long kills = 0;
    /** Dimensions visited (ids), the overworld excluded. */
    public final Set<String> dims = new HashSet<>();
    /** Counters of the conditions, by condition id (kills of a boss, golems built, bees bred...). */
    public final Map<String, Integer> counters = new HashMap<>();
    /** Items carried at least once (only the items some condition looks for). */
    public final Set<String> seen = new HashSet<>();
    /** Best armor points carried, per slot: head, chest, legs, feet. */
    public final int[] armor = new int[4];
    /** Enchanted gear categories carried (helmet, chestplate, leggings, boots, sword, pickaxe). */
    public final Set<String> enchanted = new HashSet<>();
    /** Blocks / parts placed (only the ids some condition looks for). */
    public final Set<String> placed = new HashSet<>();
    /** Fish caught, per dimension. */
    public final Map<String, Integer> fish = new HashMap<>();
    /** Entity types the player traded with (villagers, dwarves, wandering traders...). */
    public final Set<String> traded = new HashSet<>();
    /** Villager professions the player traded with. */
    public final Set<String> professions = new HashSet<>();
    /** 1.6.0: different things found, by condition id (caves, sea structures, data models...). */
    public final Map<String, Set<String>> distinct = new HashMap<>();
    /** 1.6.0: conditions validated by an operator (/paliers valider). */
    public final Set<String> forced = new HashSet<>();
    public int lastFishStat = -1;
    /** Agreed to enter the End (Maitre door). */
    public boolean endConsent = false;
    /** 1.5.0: arrived on Behemoon through the light of an altar (Ascendant), and first victory over Khar'Zuul (Astral Hero). */
    public boolean arrivedBehemoon = false;
    public boolean astralVictory = false;
    /** Game time of the last automatic "you are ready" menu. */
    public long lastReadyPrompt = Long.MIN_VALUE / 2;
    /** Tier for which the "you are ready" message was already sent. */
    public int readyNotified = -1;
    /** Not saved: conditions of the next tier already met (for the notices), and which tier they are for. */
    public final Set<String> noticed = new HashSet<>();
    public int noticedTier = -1;

    // not saved
    public int fishEventsSinceScan = 0;

    public int counter(String id) {
        return counters.getOrDefault(id, 0);
    }

    public int distinctCount(String id) {
        Set<String> set = distinct.get(id);
        return set == null ? 0 : set.size();
    }

    /** @return true if it was not known yet */
    public boolean addDistinct(String id, String value) {
        return distinct.computeIfAbsent(id, k -> new HashSet<>()).add(value);
    }

    public void add(String id, int amount) {
        counters.merge(id, amount, Integer::sum);
    }

    public void atLeast(String id, int value) {
        if (counter(id) < value) {
            counters.put(id, value);
        }
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putInt("tier", tier);
        tag.putBoolean("initialized", initialized);
        tag.putLong("kills", kills);
        tag.put("dims", strings(dims));
        CompoundTag c = new CompoundTag();
        counters.forEach(c::putInt);
        tag.put("counters", c);
        tag.put("seen", strings(seen));
        tag.putIntArray("armor", armor);
        tag.put("enchanted", strings(enchanted));
        tag.put("placed", strings(placed));
        CompoundTag f = new CompoundTag();
        fish.forEach(f::putInt);
        tag.put("fish", f);
        tag.put("traded", strings(traded));
        tag.put("professions", strings(professions));
        CompoundTag d = new CompoundTag();
        distinct.forEach((id, set) -> d.put(id, strings(set)));
        tag.put("distinct", d);
        tag.put("forced", strings(forced));
        tag.putInt("lastFishStat", lastFishStat);
        tag.putBoolean("endConsent", endConsent);
        tag.putBoolean("arrivedBehemoon", arrivedBehemoon);
        tag.putBoolean("astralVictory", astralVictory);
        tag.putLong("lastReadyPrompt", lastReadyPrompt);
        tag.putInt("readyNotified", readyNotified);
        return tag;
    }

    public static PlayerProgress load(CompoundTag tag) {
        PlayerProgress p = new PlayerProgress();
        p.tier = tag.getInt("tier");
        p.initialized = tag.getBoolean("initialized");
        p.kills = tag.getLong("kills");
        readStrings(tag, "dims", p.dims);
        CompoundTag c = tag.getCompound("counters");
        for (String key : c.getAllKeys()) {
            p.counters.put(key, c.getInt(key));
        }
        readStrings(tag, "seen", p.seen);
        int[] armor = tag.getIntArray("armor");
        System.arraycopy(armor, 0, p.armor, 0, Math.min(4, armor.length));
        readStrings(tag, "enchanted", p.enchanted);
        readStrings(tag, "placed", p.placed);
        CompoundTag f = tag.getCompound("fish");
        for (String key : f.getAllKeys()) {
            p.fish.put(key, f.getInt(key));
        }
        readStrings(tag, "traded", p.traded);
        readStrings(tag, "professions", p.professions);
        CompoundTag d = tag.getCompound("distinct");
        for (String key : d.getAllKeys()) {
            readStrings(d, key, p.distinct.computeIfAbsent(key, k -> new HashSet<>()));
        }
        readStrings(tag, "forced", p.forced);
        p.lastFishStat = tag.contains("lastFishStat") ? tag.getInt("lastFishStat") : -1;
        p.endConsent = tag.getBoolean("endConsent");
        p.arrivedBehemoon = tag.getBoolean("arrivedBehemoon");
        p.astralVictory = tag.getBoolean("astralVictory");
        if (tag.contains("lastReadyPrompt")) {
            p.lastReadyPrompt = tag.getLong("lastReadyPrompt");
        }
        p.readyNotified = tag.contains("readyNotified") ? tag.getInt("readyNotified") : -1;
        return p;
    }

    private static ListTag strings(Set<String> set) {
        ListTag list = new ListTag();
        for (String s : set) {
            list.add(StringTag.valueOf(s));
        }
        return list;
    }

    private static void readStrings(CompoundTag tag, String key, Set<String> into) {
        ListTag list = tag.getList(key, Tag.TAG_STRING);
        for (int i = 0; i < list.size(); i++) {
            into.add(list.getString(i));
        }
    }
}
