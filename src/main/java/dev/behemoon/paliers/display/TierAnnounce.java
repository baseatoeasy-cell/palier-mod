package dev.behemoon.paliers.display;

import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.DisplayInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;

/**
 * 1.5.3 (Alexandre) - the tier advancements are announced like Minecraft's own ("X a réalisé le progrès [..]",
 * "a atteint l'objectif", "a relevé le défi"); Légende, Ascendant and Héros astral get the orange legendary line,
 * the same as Behemoth Moon's legendary advancements. This replaces the old "X a atteint le palier Y" line.
 */
@Mod.EventBusSubscriber(modid = "paliers")
public final class TierAnnounce {

    private static final Set<String> LEGENDARY = Set.of("paliers/legende", "paliers/mystere", "paliers/heros_astral");

    private TierAnnounce() {
    }

    @SubscribeEvent
    public static void onEarn(AdvancementEvent.AdvancementEarnEvent event) {
        Advancement adv = event.getAdvancement();
        if (!adv.getId().getNamespace().equals("paliers") || !adv.getId().getPath().startsWith("paliers/")
                || adv.getDisplay() == null || !(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (adv.getId().getPath().equals("paliers/debutant")) {
            return;     // said by logic/Arrival, once the opening scene is over
        }
        Component line = line(player, adv, LEGENDARY.contains(adv.getId().getPath()));
        if (player.serverLevel().getGameRules().getBoolean(GameRules.RULE_ANNOUNCE_ADVANCEMENTS)) {
            player.server.getPlayerList().broadcastSystemMessage(line, false);
        } else {
            player.sendSystemMessage(line);
        }
    }

    static Component line(ServerPlayer player, Advancement adv, boolean legendary) {
        DisplayInfo d = adv.getDisplay();
        if (!legendary) {
            return Component.translatable("chat.type.advancement." + d.getFrame().getName(), player.getDisplayName(), adv.getChatComponent());
        }
        MutableComponent hover = d.getTitle().copy().withStyle(ChatFormatting.GOLD).append("\n").append(d.getDescription());
        MutableComponent title = ComponentUtils.wrapInSquareBrackets(d.getTitle().copy()
                .withStyle(st -> st.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover)))).withStyle(ChatFormatting.GOLD);
        return Component.translatable("paliers.advancement.legendary", player.getDisplayName(), title);
    }
}
