package dev.behemoon.paliers.client;

import com.mojang.datafixers.util.Either;
import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.compat.JustLeveling;
import dev.behemoon.paliers.logic.GearGate;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RenderTooltipEvent;
import net.minecraftforge.event.entity.player.ItemTooltipEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.List;

/**
 * Same description for every locked item, vanilla or modded: "Palier requis : X" just above Just Leveling's
 * "Requirements" block. JLF writes that block itself for the items of its list; Paliers writes it, in JLF's
 * style, for modded gear.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID, value = Dist.CLIENT)
public final class GearTooltip {

    private GearTooltip() {
    }

    private static Component tierLine(GearGate.Gate gate) {
        boolean ok = GearGate.clientTier() >= gate.tier();
        return Component.translatable("paliers.tooltip.gear_tier", Tier.name(gate.tier()))
                .withStyle(ok ? ChatFormatting.DARK_GREEN : ChatFormatting.RED);
    }

    /** Modded gear: tier + requirements, in JLF's style. */
    @SubscribeEvent
    public static void onTooltip(ItemTooltipEvent event) {
        GearGate.Gate gate = GearGate.clientGate(event.getItemStack().getItem());
        if (gate == null || gate.jlf()) {
            return;
        }
        List<Component> lines = event.getToolTip();
        lines.add(Component.empty());
        lines.add(tierLine(gate));
        if (!JustLeveling.loaded() || gate.aptitudes().length == 0) {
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

    /** Items of JLF's list: the tier line goes just above JLF's own block (added after the event above). */
    @SubscribeEvent
    public static void onGather(RenderTooltipEvent.GatherComponents event) {
        GearGate.Gate gate = GearGate.clientGate(event.getItemStack().getItem());
        if (gate == null || !gate.jlf()) {
            return;
        }
        List<Either<FormattedText, TooltipComponent>> elements = event.getTooltipElements();
        String header = Component.translatable("tooltip.aptitude.item_requirement").getString();
        for (int i = 0; i < elements.size(); i++) {
            var left = elements.get(i).left();
            if (left.isPresent() && left.get().getString().equals(header)) {
                elements.add(i, Either.left(tierLine(gate)));
                return;
            }
        }
        elements.add(Either.left(Component.empty()));
        elements.add(Either.left(tierLine(gate)));
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        GearGate.clearClient();
    }
}
