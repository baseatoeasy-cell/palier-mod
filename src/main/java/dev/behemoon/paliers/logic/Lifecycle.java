package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.command.PaliersCommand;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.data.PaliersData;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class Lifecycle {

    private Lifecycle() {
    }

    @SubscribeEvent
    public static void onServerStarting(ServerAboutToStartEvent event) {
        PaliersConfig.reload();
        PaliersData.clearCache();
        Scheduler.clear();
    }

    @SubscribeEvent
    public static void onServerStopped(ServerStoppedEvent event) {
        PaliersData.clearCache();
        Scheduler.clear();
        Tracking.clear();
        Gates.clear();
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        PaliersCommand.register(event.getDispatcher());
    }
}
