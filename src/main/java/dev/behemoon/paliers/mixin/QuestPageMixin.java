package dev.behemoon.paliers.mixin;

import dev.behemoon.paliers.client.QuestOverlay;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quest book: progress bar at the bottom of the open page. Optional: without FTB Quests nothing happens. */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbquests.client.gui.quests.QuestPanel", remap = false)
public abstract class QuestPageMixin {

    @Inject(method = "draw", at = @At("TAIL"), require = 0, remap = false)
    private void paliers$bar(GuiGraphics graphics, @Coerce Object theme, int x, int y, int w, int h, CallbackInfo ci) {
        QuestOverlay.page(this, graphics, x, y, w, h);
    }
}
