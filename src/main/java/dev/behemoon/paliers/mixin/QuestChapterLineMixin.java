package dev.behemoon.paliers.mixin;

import dev.behemoon.paliers.client.QuestOverlay;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quest book: tick or percentage at the end of a chapter line. Optional: without FTB Quests nothing happens. */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftbquests.client.gui.quests.ChapterPanel$ChapterButton", remap = false)
public abstract class QuestChapterLineMixin {

    @Inject(method = "draw", at = @At("TAIL"), require = 0, remap = false)
    private void paliers$tick(GuiGraphics graphics, @Coerce Object theme, int x, int y, int w, int h, CallbackInfo ci) {
        QuestOverlay.line(this, "chapter", graphics, x, y, w, h);
    }
}
