package dev.behemoon.paliers.client;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.compat.JustLeveling;
import dev.behemoon.paliers.logic.GearGate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/** "Palier requis : Aventurier" (+ the Just Leveling skills, in JLF's own style) on reserved modded gear. */
@Mod.EventBusSubscriber(modid = Paliers.MODID, value = Dist.CLIENT)
public final class GearTooltip {

    private GearTooltip() {
    }

    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        GearGate.Gate gate = GearGate.clientGate(event.getItemStack().getItem());
        if (gate == null) {
            return;
        }
        List<Component> lines = event.getToolTip();
        boolean skills = JustLeveling.loaded() && gate.aptitudes().length > 0;
        if (gate.tier() <= 0 && !skills) {
            return;
        }
        lines.add(Component.empty());
        if (gate.tier() > 0) {
            boolean tierOk = GearGate.clientTier() >= gate.tier();
            lines.add(Component.translatable("paliers.tooltip.gear_tier", Tier.name(gate.tier()))
                    .withStyle(tierOk ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
        }
        if (!skills) {
            return;
        }
        lines.add(Component.translatable("tooltip.aptitude.item_requirement").withStyle(ChatFormatting.DARK_PURPLE));
        for (int i = 0; i < gate.aptitudes().length; i++) {
            int level = JustLeveling.clientLevel(gate.aptitudes()[i]);
            boolean met = level < 0 || level >= gate.levels()[i];
            lines.add(Component.translatable("tooltip.aptitude.item_requirements",
                            Component.translatable(JustLeveling.aptitudeKey(gate.aptitudes()[i])),
                            Component.literal(String.valueOf(gate.levels()[i])))
                    .withStyle(met ? ChatFormatting.DARK_GREEN : ChatFormatting.RED));
        }
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        GearGate.clearClient();
    }
}
