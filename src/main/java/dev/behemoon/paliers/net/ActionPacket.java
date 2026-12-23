package dev.behemoon.paliers.net;

import dev.behemoon.paliers.logic.Menus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/** Client -> server: a button of the tier menu, or the menu key. */
public final class ActionPacket {

    public static final int OPEN = 0;
    public static final int READY = 1;
    public static final int CLOSE = 2;
    public static final int END_CONSENT = 3;
    public static final int INTRO_DONE = 4;

    public final int action;

    public ActionPacket(int action) {
        this.action = action;
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(action);
    }

    public static ActionPacket decode(FriendlyByteBuf buf) {
        return new ActionPacket(buf.readVarInt());
    }

    public void handle(Supplier<NetworkEvent.Context> ctx) {
        ServerPlayer player = ctx.get().getSender();
        if (player != null) {
            if (action == INTRO_DONE) {
                dev.behemoon.paliers.logic.Arrival.introDone(player);
            } else {
                Menus.onAction(player, action);
            }
        }
        ctx.get().setPacketHandled(true);
    }
}
