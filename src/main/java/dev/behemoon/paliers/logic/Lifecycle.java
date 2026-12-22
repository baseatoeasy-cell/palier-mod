package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.command.PaliersCommand;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.data.PaliersData;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.server.ServerAboutToStartEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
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
        Tracking.clear();
        // Just Leveling's lock list checked (never more than its clients accept) and modded gear sorted by tier,
        // before any player connects: a mod added or removed since last time is taken into account.
        GearGate.rebuild(PaliersConfig.get().jlfAutoFix);
    }

    /** Worlds, biomes, structures and advancements are all there: which conditions can be met in this pack. */
    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        Availability.check(event.getServer());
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
