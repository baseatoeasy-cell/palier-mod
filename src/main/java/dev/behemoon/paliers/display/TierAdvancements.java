package dev.behemoon.paliers.display;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.logic.Progression;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementProgress;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

/**
 * One advancement per tier (paliers:paliers/expert...), granted with the tier: the quests can check them
 * ("Advancement" task). No toast nor chat message, the promotion already shows.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class TierAdvancements {

    private TierAdvancements() {
    }

    public static ResourceLocation id(int tier) {
        return new ResourceLocation(Paliers.MODID, "paliers/" + Tier.id(tier));
    }

    /** Grants the tiers reached, takes back those above (after /paliers set to a lower tier). */
    public static void sync(ServerPlayer player) {
        if (player instanceof FakePlayer) {
            return;
        }
        int tier = Progression.tier(player);
        for (int t = 0; t <= Tier.MAX; t++) {
            Advancement adv = player.server.getAdvancements().getAdvancement(id(t));
            if (adv == null) {
                continue;
            }
            AdvancementProgress progress = player.getAdvancements().getOrStartProgress(adv);
            for (String criterion : adv.getCriteria().keySet()) {
                if (t <= tier && !progress.isDone()) {
                    player.getAdvancements().award(adv, criterion);
                } else if (t > tier && progress.isDone()) {
                    player.getAdvancements().revoke(adv, criterion);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Paliers.safely("advancements", () -> {
                sync(player);
                ConditionAdvancements.sync(player, Progression.progress(player), true);
            });
        }
    }
}
