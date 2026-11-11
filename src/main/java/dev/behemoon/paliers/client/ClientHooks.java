package dev.behemoon.paliers.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.logic.MobLevels;
import dev.behemoon.paliers.net.ActionPacket;
import dev.behemoon.paliers.net.LevelPacket;
import dev.behemoon.paliers.net.MenuPacket;
import dev.behemoon.paliers.net.Net;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.event.RenderLivingEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Matrix4f;
import org.lwjgl.glfw.GLFW;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/** Client side: the menu key, opening the menu, and the level shown above mobs. */
@Mod.EventBusSubscriber(modid = Paliers.MODID, value = Dist.CLIENT)
public final class ClientHooks {

    public static final KeyMapping OPEN_KEY = new KeyMapping("key.paliers.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P,
            "key.categories.paliers");

    /** A menu that arrived while another screen was open (loading screen after a portal...). */
    @Nullable
    private static MenuPacket pending = null;
    private static final Map<Integer, int[]> PENDING_LEVELS = new HashMap<>();
    private static final double NAMEPLATE_DISTANCE = 24.0;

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

    @SubscribeEvent
    public static void onRenderLiving(RenderLivingEvent.Post<?, ?> event) {
        LivingEntity entity = event.getEntity();
        if (entity instanceof Player) {
            return;
        }
        int level = entity.getPersistentData().getInt(MobLevels.TAG_LEVEL);
        if (level <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || entity.isInvisibleTo(mc.player) || mc.options.hideGui) {
            return;
        }
        double max = NAMEPLATE_DISTANCE;
        if (mc.getEntityRenderDispatcher().distanceToSqr(entity) > max * max) {
            return;
        }
        int tier = entity.getPersistentData().getInt(MobLevels.TAG_TIER);
        Component text = Component.translatable("paliers.nameplate", level);
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        float y = entity.getBbHeight() + 0.5F + (entity.shouldShowName() ? 0.3F : 0.0F);
        pose.translate(0.0F, y, 0.0F);
        pose.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        pose.scale(-0.025F, -0.025F, 0.025F);
        Matrix4f matrix = pose.last().pose();
        Font font = mc.font;
        float x = -font.width(text) / 2.0F;
        int background = (int) (mc.options.getBackgroundOpacity(0.25F) * 255.0F) << 24;
        int color = 0xFF000000 | Tier.COLORS[Tier.clamp(tier)];
        font.drawInBatch(text, x, 0, color, false, matrix, event.getMultiBufferSource(), Font.DisplayMode.NORMAL, background,
                event.getPackedLight());
        pose.popPose();
    }
}
