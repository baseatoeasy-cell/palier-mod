package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.config.PatternList;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

/**
 * 1.6.0 - no tier may ever be out of reach: a condition that nothing in this pack can meet (its mod was removed, its item
 * renamed...) is found at the server start, written in the log, shown by /paliers verifier, and simply not asked for.
 */
public final class Availability {

    private Availability() {
    }

    public static void check(MinecraftServer server) {
        PaliersConfig cfg = PaliersConfig.get();
        Set<String> impossible = new TreeSet<>();
        for (Cond c : cfg.writtenConditions()) {
            try {
                if (!possible(server, c)) {
                    impossible.add(c.id);
                }
            } catch (RuntimeException e) {
                Paliers.LOGGER.warn("[Paliers] Could not check the condition {}", c.id, e);
            }
        }
        cfg.setImpossible(impossible);
        if (!impossible.isEmpty()) {
            Paliers.LOGGER.warn("[Paliers] Conditions that cannot be met in this pack, not asked for: {}", String.join(", ", impossible));
        }
    }

    static boolean possible(MinecraftServer server, Cond c) {
        Collection<ResourceLocation> entities = ForgeRegistries.ENTITY_TYPES.getKeys();
        Collection<ResourceLocation> items = ForgeRegistries.ITEMS.getKeys();
        Collection<ResourceLocation> blocks = ForgeRegistries.BLOCKS.getKeys();
        return switch (c.type) {
            case KILL -> c.illagers || exists(c.patterns, entities);
            case TAMED, BRED, TRADED, PET_VALUE, RIDDEN -> exists(c.patterns, entities);
            case CRAFTED, VARIANTS -> exists(c.patterns, items);
            case ITEMS -> {
                for (List<PatternList> set : c.sets) {
                    boolean whole = true;
                    for (PatternList part : set) {
                        whole &= exists(part, items);
                    }
                    if (whole) {
                        yield true;
                    }
                }
                yield false;
            }
            case PLACED -> {
                boolean all = !c.groups.isEmpty();
                for (PatternList group : c.groups) {
                    all &= exists(group, items) || exists(group, blocks);
                }
                yield all;
            }
            case KILL_EACH -> !Tracking.preys(c).isEmpty();
            case MASTERS -> !Trades.listedProfessions(c).isEmpty();
            case NEARBY_BLOCKS -> !Places.groups(c).isEmpty();
            case BIOME -> {
                int n = 0;
                for (ResourceLocation id : server.registryAccess().registryOrThrow(Registries.BIOME).keySet()) {
                    if (c.patterns.matches(id)) {
                        n++;
                    }
                }
                yield n >= c.count;
            }
            case STRUCTURES -> {
                Registry<Structure> registry = server.registryAccess().registryOrThrow(Registries.STRUCTURE);
                for (Structure s : registry) {
                    if (Places.counts(registry, s, c)) {
                        yield true;
                    }
                }
                yield false;
            }
            case ADVANCEMENT -> {
                for (ResourceLocation id : c.advancements) {
                    if (server.getAdvancements().getAdvancement(id) != null) {
                        yield true;
                    }
                }
                yield false;
            }
            case STAT -> c.stat != null && BuiltInRegistries.CUSTOM_STAT.containsKey(c.stat);
            case GOLEM -> {
                ResourceLocation id = ResourceLocation.tryParse(c.entity);
                yield id != null && ForgeRegistries.ENTITY_TYPES.containsKey(id);
            }
            case ARRIVAL -> ModList.get().isLoaded("behemothmoon");
            default -> true;
        };
    }

    private static boolean exists(PatternList patterns, Collection<ResourceLocation> ids) {
        for (ResourceLocation id : ids) {
            if (patterns.matches(id)) {
                return true;
            }
        }
        return false;
    }
}
