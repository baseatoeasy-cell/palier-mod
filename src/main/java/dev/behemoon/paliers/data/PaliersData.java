package dev.behemoon.paliers.data;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.saveddata.SavedData;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** World save of the tiers: data/paliers.dat in the overworld folder. */
public final class PaliersData extends SavedData {

    private static final String NAME = "paliers";

    private static PaliersData cached = null;
    private static MinecraftServer cachedServer = null;

    private final Map<UUID, PlayerProgress> players = new HashMap<>();

    public PaliersData() {
    }

    public static PaliersData get(MinecraftServer server) {
        if (cached != null && cachedServer == server) {
            return cached;
        }
        PaliersData data = server.overworld().getDataStorage().computeIfAbsent(PaliersData::load, PaliersData::new, NAME);
        cached = data;
        cachedServer = server;
        return data;
    }

    /** Forgets the cache (server stopped). */
    public static void clearCache() {
        cached = null;
        cachedServer = null;
    }

    public PlayerProgress of(UUID id) {
        return players.computeIfAbsent(id, k -> new PlayerProgress());
    }

    @Nullable
    public PlayerProgress peek(UUID id) {
        return players.get(id);
    }

    public Map<UUID, PlayerProgress> all() {
        return players;
    }

    @Override
    public CompoundTag save(CompoundTag tag) {
        CompoundTag list = new CompoundTag();
        players.forEach((id, progress) -> list.put(id.toString(), progress.save()));
        tag.put("players", list);
        tag.putInt("version", 1);
        return tag;
    }

    public static PaliersData load(CompoundTag tag) {
        PaliersData data = new PaliersData();
        CompoundTag list = tag.getCompound("players");
        for (String key : list.getAllKeys()) {
            try {
                data.players.put(UUID.fromString(key), PlayerProgress.load(list.getCompound(key)));
            } catch (IllegalArgumentException ignored) {
                // not a uuid
            }
        }
        return data;
    }
}
