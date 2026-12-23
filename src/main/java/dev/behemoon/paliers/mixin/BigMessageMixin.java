package dev.behemoon.paliers.mixin;

import net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * 1.10.1 - The game refuses any mod message over 1 MiB, and FTB Quests sends its whole book in a single one while the player joins:
 * one chapter too many and nobody can enter the world any more ("Invalid player data"). The limit becomes 8 MiB, the size the game
 * itself accepts for a compressed packet. Written when sent and checked again when received, so both sides need Paliers (they do).
 */
@Mixin(value = ClientboundCustomPayloadPacket.class, priority = 1500)
public abstract class BigMessageMixin {

    @ModifyConstant(method = "<init>*", constant = @Constant(intValue = 1048576), require = 0, remap = false)
    private int paliers$roomForTheBook(int limit) {
        return 8388608;
    }
}
