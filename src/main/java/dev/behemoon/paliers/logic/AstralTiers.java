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
 * 1.5.0 - the two astral tiers, given by the journey itself, per player, once:
 * <ul>
 *     <li><b>Ascendant</b> (5, id "mystere" kept): the first real arrival on Behemoon, through the light of an altar.
 *     Behemoth Moon grants the advancement {@code behemothmoon:behemoon} at that moment (not for a teleport command).</li>
 *     <li><b>Astral Hero</b> (6): the first narrative victory over Khar'Zuul - the advancement
 *     {@code behemothmoon:kharzuul_first_victory}, which Behemoth Moon will grant when that fight exists.</li>
 * </ul>
 * Each event is remembered in the player's journal (arrivedBehemoon / astralVictory) and applies as soon as the
 * player stands on the tier just below: no tier is skipped, nothing is given twice, a revenge fight gives nothing
 * more. Old worlds: the advancements already earned are read again at login. Tests: /paliers set &lt;player&gt; 5|6.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class AstralTiers {

    public static final ResourceLocation ARRIVAL = new ResourceLocation("behemothmoon", "behemoon");
    public static final ResourceLocation VICTORY = new ResourceLocation("behemothmoon", "kharzuul_first_victory");

    /** setTier calls tryGrant, which may call setTier: one level of re-entry is enough. */
    private static boolean granting;

    private AstralTiers() {
    }

    @SubscribeEvent
    public static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            ResourceLocation id = event.getAdvancement().getId();
            if (id.equals(ARRIVAL) || id.equals(VICTORY)) {
                remember(player);
                tryGrant(player);
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            remember(player);
            tryGrant(player);
        }
    }

    /** Reads the two advancements into the journal (a world from before 1.5.0 keeps its arrival). */
    private static void remember(ServerPlayer player) {
        PlayerProgress p = Progression.progress(player);
        boolean changed = false;
        if (!p.arrivedBehemoon && done(player, ARRIVAL)) {
            p.arrivedBehemoon = true;
            changed = true;
        }
        if (!p.astralVictory && done(player, VICTORY)) {
            p.astralVictory = true;
            changed = true;
        }
        if (changed) {
            Progression.data(player.server).setDirty();
        }
    }

    private static boolean done(ServerPlayer player, ResourceLocation id) {
        Advancement adv = player.server.getAdvancements().getAdvancement(id);
        return adv != null && player.getAdvancements().getOrStartProgress(adv).isDone();
    }

    /** Gives the astral tier the player has earned, if they stand right below it. */
    public static void tryGrant(ServerPlayer player) {
        if (granting || player instanceof FakePlayer) {
            return;
        }
        PlayerProgress p = Progression.progress(player);
        int target = -1;
        if (p.tier == Tier.LEGENDE && p.arrivedBehemoon) {
            target = Tier.ASCENDANT;
        } else if (p.tier == Tier.ASCENDANT && p.astralVictory) {
            target = Tier.HEROS_ASTRAL;
        }
        if (target < 0) {
            return;
        }
        granting = true;
        try {
            Paliers.LOGGER.info("[Paliers] {} reaches the astral tier {}", player.getGameProfile().getName(), Tier.id(target));
            Progression.setTier(player, target, true);
        } finally {
            granting = false;
        }
        // an Ascendant who already won (old world, or both events at once) climbs once more
        tryGrant(player);
    }
}
