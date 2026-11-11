package dev.behemoon.paliers.compat;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.logic.Progression;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.fml.ModList;

import javax.annotation.Nullable;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;

/**
 * Behemoth Moon, read from the outside: nothing in Behemoth Moon is changed.
 * <ul>
 *     <li>the moon cycle: the advanced moons (super moons, Behemoth Moon) are left out of the draw while no
 *     online player has the required tier (see MoonSchedulerMixin, which only filters the returned list);</li>
 *     <li>its spawner: while it places mobs, mobs near a player below the required tier are not added.</li>
 * </ul>
 * Everything goes through reflection with a fallback: if Behemoth Moon changes, this simply stops filtering.
 */
public final class Behemoth {

    private static final String MOD_ID = "behemothmoon";
    private static final ResourceLocation ORDINARY = new ResourceLocation("behemothmoon", "ordinary_night");

    private static boolean spawnerResolved = false;
    @Nullable
    private static Method isSpawning = null;
    private static boolean entryResolved = false;
    @Nullable
    private static Method entryId = null;
    @Nullable
    private static Constructor<?> entryConstructor = null;
    private static boolean warned = false;

    private Behemoth() {
    }

    public static boolean loaded() {
        return ModList.get().isLoaded(MOD_ID);
    }

    /** True while Behemoth Moon's own spawner is adding a mob. */
    public static boolean isSpawning() {
        if (!spawnerResolved) {
            spawnerResolved = true;
            if (loaded()) {
                try {
                    Class<?> cls = Class.forName("dev.behemothmoon.world.BehemothSpawner");
                    isSpawning = cls.getMethod("isSpawning");
                } catch (Throwable t) {
                    Paliers.LOGGER.info("[Paliers] Behemoth Moon spawner hook not found, moon spawns are not filtered by tier");
                }
            }
        }
        if (isSpawning == null) {
            return false;
        }
        try {
            return (boolean) isSpawning.invoke(null);
        } catch (Throwable t) {
            isSpawning = null;
            return false;
        }
    }

    /**
     * Called by the mixin with the list returned by MoonScheduler.validWeights. Returns the filtered list,
     * or null to keep the original one.
     */
    @Nullable
    public static List<Object> filterWeights(ServerLevel level, @Nullable List<?> weights) {
        try {
            if (weights == null || weights.isEmpty()) {
                return null;
            }
            MinecraftServer server = level.getServer();
            PaliersConfig cfg = PaliersConfig.get();
            if (cfg.advancedMoons.isEmpty() || Progression.anyOnlineAtLeast(server, cfg.moonRequiredTier)) {
                return null;
            }
            List<Object> out = new ArrayList<>();
            boolean changed = false;
            boolean anyMoon = false;
            for (Object entry : weights) {
                ResourceLocation id = entryId(entry);
                if (id == null) {
                    return null;
                }
                if (cfg.advancedMoons.matches(id)) {
                    changed = true;
                    continue;
                }
                out.add(entry);
                if (!id.equals(ORDINARY)) {
                    anyMoon = true;
                }
            }
            if (!changed) {
                return null;
            }
            // Keep the list non-empty so Behemoth Moon keeps planning (an empty list would hand the planning
            // back to Enhanced Celestials, which would bring the super moons back).
            if (!anyMoon && out.isEmpty()) {
                Object ordinary = newEntry(weights.get(0), ORDINARY, 1);
                if (ordinary == null) {
                    return null;
                }
                out.add(ordinary);
            }
            return out;
        } catch (Throwable t) {
            if (!warned) {
                warned = true;
                Paliers.LOGGER.warn("[Paliers] Moon filtering disabled: {}", t.toString());
            }
            return null;
        }
    }

    @Nullable
    private static ResourceLocation entryId(Object entry) throws ReflectiveOperationException {
        if (!entryResolved) {
            entryResolved = true;
            entryId = entry.getClass().getMethod("id");
            try {
                entryConstructor = entry.getClass().getDeclaredConstructor(ResourceLocation.class, int.class);
                entryConstructor.setAccessible(true);
            } catch (NoSuchMethodException ignored) {
                entryConstructor = null;
            }
        }
        if (entryId == null) {
            return null;
        }
        Object value = entryId.invoke(entry);
        return value instanceof ResourceLocation id ? id : null;
    }

    @Nullable
    private static Object newEntry(Object sample, ResourceLocation id, int weight) {
        try {
            return entryConstructor == null ? null : entryConstructor.newInstance(id, weight);
        } catch (Throwable t) {
            return null;
        }
    }
}
