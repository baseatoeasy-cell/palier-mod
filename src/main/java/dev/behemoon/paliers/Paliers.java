package dev.behemoon.paliers;

import com.mojang.logging.LogUtils;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.net.Net;
import net.minecraftforge.fml.common.Mod;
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
    }
}
