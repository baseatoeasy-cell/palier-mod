package dev.behemoon.paliers.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.logic.MobLevels;
import dev.behemoon.paliers.net.ActionPacket;
import dev.behemoon.paliers.net.LevelPacket;
import dev.behemoon.paliers.net.MenuPacket;
import dev.behemoon.paliers.net.Net;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Client side: the menu key, opening the menu, and the mob levels (read by the Jade plugin). */
@Mod.EventBusSubscriber(modid = Paliers.MODID, value = Dist.CLIENT)
public final class ClientHooks {

    public static final KeyMapping OPEN_KEY = new KeyMapping("key.paliers.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P,
            "key.categories.paliers");

    /** A menu that arrived while another screen was open (loading screen after a portal...). */
    @Nullable
    private static MenuPacket pending = null;
    private static final Map<Integer, int[]> PENDING_LEVELS = new HashMap<>();

    private ClientHooks() {
    }

    @Mod.EventBusSubscriber(modid = Paliers.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.MOD)
    public static final class ModEvents {
        private ModEvents() {
        }

        @SubscribeEvent
        public static void onRegisterKeys(RegisterKeyMappingsEvent event) {
            event.register(OPEN_KEY);
        }
    }

    // ------------------------------------------------------------------ menu

    public static void onMenu(MenuPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.screen == null || mc.screen instanceof PaliersScreen) {
            mc.setScreen(new PaliersScreen(packet));
        } else {
            pending = packet;
        }
    }

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            pending = null;
            return;
        }
        while (OPEN_KEY.consumeClick()) {
            if (mc.screen == null) {
                Net.CHANNEL.sendToServer(new ActionPacket(ActionPacket.OPEN));
            }
        }
        if (pending != null && mc.screen == null && mc.level != null) {
            MenuPacket packet = pending;
            pending = null;
            mc.setScreen(new PaliersScreen(packet));
        }
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        pending = null;
        PENDING_LEVELS.clear();
        dev.behemoon.paliers.display.TierBadges.clearClient();
    }

    /** The names above the heads are computed once: redone after a tier change. */
    public static void refreshPlayerNames() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null) {
            for (net.minecraft.world.entity.player.Player player : mc.level.players()) {
                player.refreshDisplayName();
            }
        }
    }

    // ------------------------------------------------------------------ mob levels

    public static void onLevel(LevelPacket packet) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        Entity entity = mc.level.getEntity(packet.entityId);
        if (entity != null) {
            store(entity, packet.level, packet.tier);
        } else {
            if (PENDING_LEVELS.size() > 1024) {
                PENDING_LEVELS.clear();
            }
            PENDING_LEVELS.put(packet.entityId, new int[]{packet.level, packet.tier});
        }
    }

    private static void store(Entity entity, int level, int tier) {
        entity.getPersistentData().putInt(MobLevels.TAG_LEVEL, level);
        entity.getPersistentData().putInt(MobLevels.TAG_TIER, tier);
    }

    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (!event.getLevel().isClientSide() || PENDING_LEVELS.isEmpty()) {
            return;
        }
        int[] value = PENDING_LEVELS.remove(event.getEntity().getId());
        if (value != null) {
            store(event.getEntity(), value[0], value[1]);
        }
    }
}
