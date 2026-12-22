package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PatternList;
import dev.behemoon.paliers.data.PlayerProgress;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 1.6.0 - places visited: structures of the sea (all mods), and spots told by the blocks around (dragon nests). */
final class Places {

    /** Structures a condition counts, by condition id then structure. */
    private static final Map<String, Map<Structure, Boolean>> COUNTED = new HashMap<>();
    private static final Map<String, List<Set<Block>>> GROUPS = new HashMap<>();

    private Places() {
    }

    // ------------------------------------------------------------------ structures

    /** Remembers the structures this player stands in. @return true if there is a new one */
    static boolean structures(ServerPlayer player, PlayerProgress p, Cond c) {
        ServerLevel level = player.serverLevel();
        BlockPos pos = player.blockPosition();
        if (!level.isLoaded(pos)) {
            return false;
        }
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        boolean changed = false;
        for (Structure structure : level.structureManager().getAllStructuresAt(pos).keySet()) {
            if (!counts(registry, structure, c)) {
                continue;
            }
            ResourceLocation id = registry.getKey(structure);
            for (StructureStart start : level.structureManager().startsForStructure(SectionPos.of(pos), structure)) {
                if (start.isValid() && start.getBoundingBox().inflatedBy(3).isInside(pos)) {
                    changed |= p.addDistinct(c.id, id + "@" + start.getChunkPos().x + "," + start.getChunkPos().z);
                }
            }
        }
        return changed;
    }

    /** Listed in the condition, or a structure of the sea: most of the biomes it appears in are oceans. */
    static boolean counts(Registry<Structure> registry, Structure structure, Cond c) {
        return COUNTED.computeIfAbsent(c.id, k -> new HashMap<>()).computeIfAbsent(structure, s -> {
            ResourceLocation id = registry.getKey(s);
            if (id == null || c.excluded.matches(id)) {
                return false;
            }
            if (c.patterns.matches(id)) {
                return true;
            }
            int all = 0;
            int ocean = 0;
            for (Holder<Biome> biome : s.biomes()) {
                all++;
                if (biome.is(BiomeTags.IS_OCEAN) || biome.is(BiomeTags.IS_DEEP_OCEAN)) {
                    ocean++;
                }
            }
            return all > 0 && ocean * 2 >= all;
        });
    }

    // ------------------------------------------------------------------ blocks around

    /** At least "count" blocks of every group within "radius" (12 blocks up and down). */
    static boolean near(ServerPlayer player, Cond c) {
        List<Set<Block>> groups = groups(c);
        if (groups.isEmpty()) {
            return false;
        }
        ServerLevel level = player.serverLevel();
        BlockPos at = player.blockPosition();
        int r = Math.min(48, c.radius);
        int[] found = new int[groups.size()];
        int minY = Math.max(level.getMinBuildHeight(), at.getY() - 12);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, at.getY() + 12);
        for (int cx = (at.getX() - r) >> 4; cx <= (at.getX() + r) >> 4; cx++) {
            for (int cz = (at.getZ() - r) >> 4; cz <= (at.getZ() + r) >> 4; cz++) {
                LevelChunk chunk = level.getChunkSource().getChunkNow(cx, cz);
                if (chunk == null) {
                    continue;
                }
                for (int sy = minY >> 4; sy <= maxY >> 4; sy++) {
                    LevelChunkSection section = chunk.getSection(chunk.getSectionIndexFromSectionY(sy));
                    if (section.hasOnlyAir() || !section.maybeHas(s -> any(groups, s.getBlock()))) {
                        continue;
                    }
                    for (int y = Math.max(minY, sy << 4); y <= Math.min(maxY, (sy << 4) + 15); y++) {
                        for (int x = 0; x < 16; x++) {
                            for (int z = 0; z < 16; z++) {
                                Block block = section.getBlockState(x, y & 15, z).getBlock();
                                for (int g = 0; g < found.length; g++) {
                                    if (found[g] < c.count && groups.get(g).contains(block)) {
                                        found[g]++;
                                    }
                                }
                            }
                        }
                    }
                    if (complete(found, c.count)) {
                        return true;
                    }
                }
            }
        }
        return complete(found, c.count);
    }

    private static boolean complete(int[] found, int count) {
        for (int n : found) {
            if (n < count) {
                return false;
            }
        }
        return true;
    }

    private static boolean any(List<Set<Block>> groups, Block block) {
        for (Set<Block> group : groups) {
            if (group.contains(block)) {
                return true;
            }
        }
        return false;
    }

    /** The blocks of each group (empty list: a group exists nowhere in the pack). */
    static List<Set<Block>> groups(Cond c) {
        return GROUPS.computeIfAbsent(c.id, k -> {
            List<Set<Block>> out = new ArrayList<>();
            for (PatternList group : c.groups) {
                Set<Block> blocks = new HashSet<>();
                for (Map.Entry<net.minecraft.resources.ResourceKey<Block>, Block> e : ForgeRegistries.BLOCKS.getEntries()) {
                    if (group.matches(e.getKey().location())) {
                        blocks.add(e.getValue());
                    }
                }
                if (blocks.isEmpty()) {
                    return List.of();
                }
                out.add(blocks);
            }
            return out;
        });
    }

    static void clear() {
        COUNTED.clear();
        GROUPS.clear();
    }
}
