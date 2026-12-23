package dev.behemoon.paliers.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: the player enters the world, play the opening scene. */
public final class IntroPacket {

    public final boolean first;
    public final int tier;

    public IntroPacket(boolean first, int tier) {
        this.first = first;
        this.tier = tier;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(first);
        buf.writeVarInt(tier);
    }

    public static IntroPacket decode(FriendlyByteBuf buf) {
        return new IntroPacket(buf.readBoolean(), buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemoon.paliers.client.ClientArrival.play(first, tier));
        ctx.get().setPacketHandled(true);
    }
}
