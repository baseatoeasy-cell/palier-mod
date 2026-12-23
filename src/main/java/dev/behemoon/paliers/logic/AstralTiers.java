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
 *     an altar, the title gone, walked off the altar onto the ground (Behemoth Moon 2.18+ calls {@link #firstSteps}),
 *     and who had met every other condition of the tier before leaving (1.10.0: the light pushes the others back).</li>
 *     <li><b>Astral Hero</b> (6): the first victory over Khar'Zuul - the advancement
 *     {@code behemothmoon:kharzuul_first_victory} (or {@link #astralVictory}) - and, since 1.7.0, everything else the
 *     tier asks on Behemoon, in any order.</li>
 * </ul>
 * A /paliers set below Ascendant forgets the journey (see command/PaliersCommand); no tier is skipped, nothing is given
 * twice, a revenge fight gives nothing more. Tests: /paliers set &lt;player&gt; 4, /paliers valider &lt;player&gt; tout, then the altar.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class AstralTiers {

    public static final ResourceLocation VICTORY = new ResourceLocation("behemothmoon", "kharzuul_first_victory");

    private AstralTiers() {
    }

    /** Behemoth Moon: this player stands on Behemoon, off the altar. */
    public static void firstSteps(ServerPlayer player) {
        PlayerProgress p = Progression.progress(player);
        if (Progression.mayJourney(p)) {
            p.arrivedBehemoon = true;       // 1.10.0: the last step only counts once the others are done
            Progression.data(player.server).setDirty();
        }
        if (p.tier == Tier.LEGENDE && !tryAscend(player, p)) {
            int met = 0;
            java.util.List<dev.behemoon.paliers.config.Cond> conds = dev.behemoon.paliers.config.PaliersConfig.get().conditions(Tier.ASCENDANT);
            for (dev.behemoon.paliers.config.Cond c : conds) {
                if (Progression.isDone(p, c)) {
                    met++;
                }
            }
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("paliers.msg.ascendant_waits", Tier.name(Tier.ASCENDANT),
                    met, conds.size(), net.minecraft.network.chat.Component.keybind("key.paliers.open").withStyle(net.minecraft.ChatFormatting.YELLOW)));
        }
    }

    /** 1.6.0: a Legend who has walked on Behemoon becomes Ascendant as soon as every condition of the tier is met. */
    static boolean tryAscend(ServerPlayer player, PlayerProgress p) {
        if (p.tier != Tier.LEGENDE || !p.arrivedBehemoon || !Progression.conditionsMet(p, Tier.ASCENDANT, true)) {
            return false;
        }
        Paliers.LOGGER.info("[Paliers] {} walked on Behemoon with every condition met: Ascendant", player.getGameProfile().getName());
        Progression.setTier(player, Tier.ASCENDANT, true);
        return true;
    }

    /** The first victory over Khar'Zuul. */
    public static void astralVictory(ServerPlayer player) {
        PlayerProgress p = Progression.progress(player);
        p.astralVictory = true;
        Progression.data(player.server).setDirty();
        int met = 0;
        java.util.List<dev.behemoon.paliers.config.Cond> conds = dev.behemoon.paliers.config.PaliersConfig.get().conditions(Tier.HEROS_ASTRAL);
        for (dev.behemoon.paliers.config.Cond c : conds) {
            if (c.advancements.contains(VICTORY)) {
                p.atLeast(c.id, 1);
            }
            if (Progression.isDone(p, c)) {
                met++;
            }
        }
        if (p.tier == Tier.ASCENDANT && !tryHero(player, p)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.translatable("paliers.msg.hero_waits", Tier.name(Tier.HEROS_ASTRAL),
                    met, conds.size(), net.minecraft.network.chat.Component.keybind("key.paliers.open").withStyle(net.minecraft.ChatFormatting.YELLOW)));
        }
    }

    /** 1.7.0: an Ascendant who defeated Khar'Zuul becomes an Astral Hero as soon as every condition of the tier is met. */
    static boolean tryHero(ServerPlayer player, PlayerProgress p) {
        if (p.tier != Tier.ASCENDANT) {
            return false;
        }
        boolean victory = false;
        for (dev.behemoon.paliers.config.Cond c : dev.behemoon.paliers.config.PaliersConfig.get().conditions(Tier.HEROS_ASTRAL)) {
            if (!Progression.isDone(p, c)) {
                return false;
            }
            victory |= c.advancements.contains(VICTORY);
        }
        if (!victory && !p.astralVictory) {
            return false; // a pack without Behemoth Moon, or an emptied list: never by default
        }
        Paliers.LOGGER.info("[Paliers] {} defeated Khar'Zuul with every condition met: Astral Hero", player.getGameProfile().getName());
        Progression.setTier(player, Tier.HEROS_ASTRAL, true);
        return true;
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
