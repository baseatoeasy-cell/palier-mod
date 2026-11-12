package dev.behemoon.paliers.net;

import dev.behemoon.paliers.display.TierBadges;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

/** Server -> client: tiers of the connected players (badge next to their name above their head). */
public final class TiersPacket {

    public final boolean reset;
    public final boolean nametag;
    public final Map<UUID, Integer> tiers;

    public TiersPacket(boolean reset, boolean nametag, Map<UUID, Integer> tiers) {
        this.reset = reset;
        this.nametag = nametag;
        this.tiers = tiers;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBoolean(reset);
        buf.writeBoolean(nametag);
        buf.writeVarInt(tiers.size());
        tiers.forEach((id, tier) -> {
            buf.writeUUID(id);
            buf.writeVarInt(tier);
        });
    }

    public static TiersPacket decode(FriendlyByteBuf buf) {
        boolean reset = buf.readBoolean();
        boolean nametag = buf.readBoolean();
        int size = Math.min(buf.readVarInt(), 4096);
        Map<UUID, Integer> tiers = new HashMap<>();
        for (int i = 0; i < size; i++) {
            tiers.put(buf.readUUID(), buf.readVarInt());
        }
        return new TiersPacket(reset, nametag, tiers);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        TierBadges.receive(this);
        ctx.get().setPacketHandled(true);
    }
}
