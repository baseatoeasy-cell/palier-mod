package dev.behemoon.paliers.net;

import dev.behemoon.paliers.logic.GearGate;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

/**
 * Server -> client: the player's tier and, in parts, the table of modded gear reserved to a tier
 * (tooltips, and the client must refuse the same actions as the server).
 */
public final class GearPacket {

    /** Entries per packet (the table of a big pack is sent in several parts). */
    public static final int PART = 256;

    public record Entry(String id, int tier, String[] aptitudes, int[] levels, boolean jlf) {
    }

    public final int tier;
    /** True: entries are a part of the table; reset: first part (the old table is dropped). */
    public final boolean table;
    public final boolean reset;
    public final List<Entry> entries;

    public GearPacket(int tier, boolean table, boolean reset, List<Entry> entries) {
        this.tier = tier;
        this.table = table;
        this.reset = reset;
        this.entries = entries;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(tier);
        buf.writeBoolean(table);
        buf.writeBoolean(reset);
        buf.writeVarInt(entries.size());
        for (Entry e : entries) {
            buf.writeUtf(e.id());
            buf.writeVarInt(e.tier());
            buf.writeBoolean(e.jlf());
            buf.writeVarInt(e.aptitudes().length);
            for (int i = 0; i < e.aptitudes().length; i++) {
                buf.writeUtf(e.aptitudes()[i], 64);
                buf.writeVarInt(e.levels()[i]);
            }
        }
    }

    public static GearPacket decode(FriendlyByteBuf buf) {
        int tier = buf.readVarInt();
        boolean table = buf.readBoolean();
        boolean reset = buf.readBoolean();
        int size = Math.min(buf.readVarInt(), PART * 4);
        List<Entry> entries = new ArrayList<>(size);
        for (int n = 0; n < size; n++) {
            String id = buf.readUtf();
            int t = buf.readVarInt();
            boolean jlf = buf.readBoolean();
            int count = Math.min(buf.readVarInt(), 16);
            String[] aptitudes = new String[count];
            int[] levels = new int[count];
            for (int i = 0; i < count; i++) {
                aptitudes[i] = buf.readUtf(64);
                levels[i] = buf.readVarInt();
            }
            entries.add(new Entry(id, t, aptitudes, levels, jlf));
        }
        return new GearPacket(tier, table, reset, entries);
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        GearGate.receive(this);
        ctx.get().setPacketHandled(true);
    }
}
