package dev.behemoon.paliers.net;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Server -> client: the level of a mob (shown above its head). */
public final class LevelPacket {

    public final int entityId;
    public final int level;
    public final int tier;

    public LevelPacket(int entityId, int level, int tier) {
        this.entityId = entityId;
        this.level = level;
        this.tier = tier;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeVarInt(level);
        buf.writeVarInt(tier);
    }

    public static LevelPacket decode(FriendlyByteBuf buf) {
        return new LevelPacket(buf.readVarInt(), buf.readVarInt(), buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> dev.behemoon.paliers.client.ClientHooks.onLevel(this));
        ctx.get().setPacketHandled(true);
    }
}
