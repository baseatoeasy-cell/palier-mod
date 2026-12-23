package dev.behemoon.paliers.net;

import dev.behemoon.paliers.Paliers;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {

    private static final String VERSION = "7";

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Paliers.MODID, "main"), () -> VERSION, VERSION::equals, VERSION::equals);

    private static boolean registered = false;

    private Net() {
    }

    public static void register() {
        if (registered) {
            return;
        }
        registered = true;
        int id = 0;
        CHANNEL.messageBuilder(MenuPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(MenuPacket::encode).decoder(MenuPacket::decode).consumerMainThread(MenuPacket::handle).add();
        CHANNEL.messageBuilder(LevelPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(LevelPacket::encode).decoder(LevelPacket::decode).consumerMainThread(LevelPacket::handle).add();
        CHANNEL.messageBuilder(GearPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(GearPacket::encode).decoder(GearPacket::decode).consumerMainThread(GearPacket::handle).add();
        CHANNEL.messageBuilder(TiersPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TiersPacket::encode).decoder(TiersPacket::decode).consumerMainThread(TiersPacket::handle).add();
        CHANNEL.messageBuilder(ActionPacket.class, id++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ActionPacket::encode).decoder(ActionPacket::decode).consumerMainThread(ActionPacket::handle).add();
        CHANNEL.messageBuilder(IntroPacket.class, id++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(IntroPacket::encode).decoder(IntroPacket::decode).consumerMainThread(IntroPacket::handle).add();
    }

    public static void toPlayer(ServerPlayer player, Object message) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), message);
    }

    public static void toAll(net.minecraft.server.MinecraftServer server, Object message) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (!(player instanceof net.minecraftforge.common.util.FakePlayer)) {
                toPlayer(player, message);
            }
        }
    }

    public static void toTracking(Entity entity, Object message) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> entity), message);
    }
}
