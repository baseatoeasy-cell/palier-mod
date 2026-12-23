package dev.behemoon.paliers;

import com.mojang.logging.LogUtils;
import dev.behemoon.paliers.compat.JustLeveling;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.net.Net;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

/**
 * Behemoon : Paliers.
 * <p>
 * Per-player difficulty tiers (Debutant, Aventurier, Expert, Maitre, Legende, then a locked mystery tier),
 * the tier menu, mob levels, boss scaling, the End door and the moon gating for Behemoth Moon.
 * <p>
 * Other mods are never required: Behemoth Moon, Majrusz's Progressive Difficulty, Extra Golems... are reached
 * by id, by command or by reflection, and every bridge fails safely (it just does nothing) if they change.
 */
@Mod(Paliers.MODID)
public final class Paliers {

    public static final String MODID = "paliers";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Paliers() {
        Net.register();
        PaliersConfig.reload();
        dev.behemoon.paliers.compat.OldChapters.putAside(net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("ftbquests"));
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }

    /** What Paliers does while a player joins: an error there would forbid the world to them ("Invalid player data"). */
    public static void safely(String what, Runnable work) {
        try {
            work.run();
        } catch (Throwable t) {
            LOGGER.error("[Paliers] Login: {} failed, the player joins anyway", what, t);
        }
    }

    private void setup(FMLCommonSetupEvent event) {
        // after every mod's constructor: Just Leveling Fork has set up its own level-up hook by now
        event.enqueueWork(JustLeveling::install);
    }
}
