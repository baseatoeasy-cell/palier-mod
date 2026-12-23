package dev.behemoon.paliers.mixin;

import dev.behemoon.paliers.client.Schema;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Quest pictures named "paliers:recipe/..." and "paliers:schema/..." are drawn by the game (client/Schema). Optional. */
@Pseudo
@Mixin(targets = "dev.ftb.mods.ftblibrary.icon.ImageIcon", remap = false)
public abstract class QuestPictureMixin {

    @Shadow(remap = false)
    @Final
    public ResourceLocation texture;

    @Inject(method = "draw", at = @At("HEAD"), cancellable = true, require = 0, remap = false)
    private void paliers$draw(GuiGraphics graphics, int x, int y, int w, int h, CallbackInfo ci) {
        if (Schema.draw(graphics, texture, x, y, w, h)) {
            ci.cancel();
        }
    }
}
