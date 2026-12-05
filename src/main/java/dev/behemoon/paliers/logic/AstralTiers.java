package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.data.PlayerProgress;
import net.minecraft.advancements.Advancement;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * 1.5.1 - the two astral tiers, given by the journey itself, per player, at the moment it happens:
 * <ul>
 *     <li><b>Ascendant</b> (5, id "mystere" kept): a Legend who has truly set foot on Behemoon - landed by the light of
 *     an altar, the title gone, walked off the altar onto the ground. Behemoth Moon 2.18+ calls {@link #firstSteps}.</li>
 *     <li><b>Astral Hero</b> (6): the first narrative victory over Khar'Zuul, for an Ascendant - the advancement
 *     {@code behemothmoon:kharzuul_first_victory} (or {@link #astralVictory}), when that fight exists.</li>
 * </ul>
 * Nothing is given later or by memory (a /paliers set or a login never promotes); no tier is skipped, nothing is given
 * twice, a revenge fight gives nothing more. Tests: /paliers set &lt;player&gt; 4, then the altar; or /paliers set 5|6.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class AstralTiers {

    public static final ResourceLocation VICTORY = new ResourceLocation("behemothmoon", "kharzuul_first_victory");

    private AstralTiers() {
    }

    /** Behemoth Moon: this player stands on Behemoon, off the altar. */
    public static void firstSteps(ServerPlayer player) {
        PlayerProgress p = Progression.progress(player);
        p.arrivedBehemoon = true;
        Progression.data(player.server).setDirty();
        if (p.tier == Tier.LEGENDE) {
            Paliers.LOGGER.info("[Paliers] {} set foot on Behemoon: Ascendant", player.getGameProfile().getName());
            Progression.setTier(player, Tier.ASCENDANT, true);
        }
    }

    /** The first victory over Khar'Zuul. */
    public static void astralVictory(ServerPlayer player) {
        PlayerProgress p = Progression.progress(player);
        p.astralVictory = true;
        Progression.data(player.server).setDirty();
        if (p.tier == Tier.ASCENDANT) {
            Paliers.LOGGER.info("[Paliers] {} defeated Khar'Zuul: Astral Hero", player.getGameProfile().getName());
            Progression.setTier(player, Tier.HEROS_ASTRAL, true);
        }
    }

    @SubscribeEvent
    public static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)
                && event.getAdvancement().getId().equals(VICTORY)) {
            astralVictory(player);
        }
    }

    /** Kept for older callers: does nothing now (the tiers come only at the moment of the event). */
    public static void tryGrant(ServerPlayer player) {
    }
}
