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
        FMLJavaModLoadingContext.get().getModEventBus().addListener(this::setup);
    }

    private void setup(FMLCommonSetupEvent event) {
        // after every mod's constructor: Just Leveling Fork has set up its own level-up hook by now
        event.enqueueWork(JustLeveling::install);
    }
}
