package dev.behemoon.paliers.display;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.data.PlayerProgress;
import dev.behemoon.paliers.logic.Progression;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;

/**
 * One hidden advancement per tier condition (paliers:conditions/&lt;condition id&gt;), granted when the condition
 * is met, so a quest can tick itself exactly when the P menu ticks the same line ("Advancement" task).
 * Conditions of the tiers already reached count as met. No display: no toast, nothing in the advancements screen.
 * A condition without its advancement file (added in the config by hand) is simply skipped.
 */
public final class ConditionAdvancements {

    private ConditionAdvancements() {
    }

    public static ResourceLocation id(String condition) {
        return new ResourceLocation(Paliers.MODID, "conditions/" + condition);
    }

    /** Next tier: the conditions met. Tiers reached: all their conditions. */
    public static void sync(ServerPlayer player, PlayerProgress p, boolean reachedToo) {
        if (player instanceof FakePlayer) {
            return;
        }
        PaliersConfig cfg = PaliersConfig.get();
        int next = p.tier + 1;
        if (reachedToo) {
            for (int t = 1; t <= Math.min(p.tier, Tier.MAX); t++) {
                for (Cond c : cfg.conditions(t)) {
                    award(player, c.id);
                }
            }
        }
        if (next <= Tier.MAX && !cfg.isLocked(next) && !Tier.isEvent(next)) {
            for (Cond c : cfg.conditions(next)) {
                if (Progression.view(p, c).done()) {
                    award(player, c.id);
                }
            }
        }
    }

    public static void award(ServerPlayer player, String condition) {
        Advancement adv = player.server.getAdvancements().getAdvancement(id(condition));
        if (adv == null) {
            return;
        }
        AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
        if (progress.isDone()) {
            return;
        }
        for (String criterion : adv.getCriteria().keySet()) {
            player.getAdvancements().award(adv, criterion);
        }
    }
}
