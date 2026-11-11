package dev.behemoon.paliers.mixin;

import dev.behemoon.paliers.compat.Behemoth;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.List;

/**
 * Reads the list of moons Behemoth Moon may draw tonight and leaves out the advanced moons while no online
 * player has the required tier. Behemoth Moon itself is not modified: only the returned list is filtered.
 * Optional (require = 0, @Pseudo, config "required": false): if the method disappears, nothing happens.
 */
@Pseudo
@Mixin(targets = "dev.behemothmoon.world.MoonScheduler", remap = false)
public abstract class MoonSchedulerMixin {

    @Inject(method = "validWeights", at = @At("RETURN"), cancellable = true, require = 0, remap = false)
    private static void paliers$filterWeights(ServerLevel level, CallbackInfoReturnable<List<Object>> cir) {
        List<Object> filtered = Behemoth.filterWeights(level, cir.getReturnValue());
        if (filtered != null) {
            cir.setReturnValue(filtered);
        }
    }
}
