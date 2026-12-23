package dev.behemoon.paliers.client;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.net.ActionPacket;
import dev.behemoon.paliers.net.Net;
import net.minecraft.Util;
import net.minecraft.client.GuiMessage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.ChatComponent;
import net.minecraft.client.gui.screens.ReceivingLevelScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.lang.reflect.Field;
import java.lang.reflect.ParameterizedType;
import java.util.Iterator;
import java.util.List;
import java.util.regex.Pattern;

/**
 * 1.10.0 (Alexandre) - the player's side of the arrival: opens the scene, and keeps the chat clean. Mods greet the player with
 * adverts, links and version notes: everything said during the arrival is removed (and written in the log), except what players
 * say and what Paliers itself announces.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID, value = Dist.CLIENT)
public final class ClientArrival {

    private static long joined = -1;
    private static long quietUntil = -1;
    @Nullable
    private static IntroScreen waiting = null;
    private static boolean lookedUp = false;
    @Nullable
    private static Field messages = null;
    private static List<Pattern> hidden = List.of();

    private ClientArrival() {
    }

    public static void play(boolean first, int tier) {
        waiting = new IntroScreen(first, tier);
        quietUntil = Long.MAX_VALUE;
    }

    /** The scene is over: clean chat, no pile of "advancement made" cards, and the server may announce the arrival. */
    static void finished() {
        Minecraft mc = Minecraft.getInstance();
        quietUntil = Util.getMillis() + 8000;
        clean(mc);
        mc.getToasts().clear();
        if (mc.getConnection() != null) {
            Net.CHANNEL.sendToServer(new ActionPacket(ActionPacket.INTRO_DONE));
        }
    }

    @SubscribeEvent
    public static void onLoggingIn(ClientPlayerNetworkEvent.LoggingIn event) {
        joined = Util.getMillis();
        quietUntil = joined + 12000;
        hidden = PaliersConfig.get().chatHidden.stream().map(p -> Pattern.compile(p, Pattern.CASE_INSENSITIVE)).toList();
    }

    @SubscribeEvent
    public static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
        joined = -1;
        quietUntil = -1;
        waiting = null;
    }

    @SubscribeEvent
    public static void onTick(TickEvent.ClientTickEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.phase != TickEvent.Phase.END || mc.player == null || mc.level == null) {
            return;
        }
        if (waiting != null && (mc.screen == null || mc.screen instanceof ReceivingLevelScreen)) {
            IntroScreen scene = waiting;
            waiting = null;
            mc.setScreen(scene);
        }
        if (joined >= 0 && Util.getMillis() - joined < 300_000) {
            clean(mc);
        }
    }

    private static void clean(Minecraft mc) {
        if (!PaliersConfig.get().chatClean) {
            return;
        }
        List<GuiMessage> all = messages(mc.gui.getChat());
        if (all == null || all.isEmpty()) {
            return;
        }
        boolean quiet = Util.getMillis() < quietUntil;
        boolean changed = false;
        for (Iterator<GuiMessage> it = all.iterator(); it.hasNext(); ) {
            GuiMessage message = it.next();
            Component content = message.content();
            if (unwanted(content, quiet)) {
                Paliers.LOGGER.info("[Paliers] Welcome message hidden: {}", content.getString().replace('\n', ' '));
                it.remove();
                changed = true;
            }
        }
        if (changed) {
            mc.gui.getChat().rescaleChat();
        }
    }

    private static boolean unwanted(Component content, boolean quiet) {
        String key = content.getContents() instanceof TranslatableContents t ? t.getKey() : "";
        if (key.startsWith("paliers.") || key.startsWith("chat.type.text") || key.startsWith("commands.")) {
            return false;
        }
        if (quiet) {
            return true;
        }
        String text = content.getString();
        for (Pattern p : hidden) {
            if (p.matcher(text).find()) {
                return true;
            }
        }
        return false;
    }

    /** The chat's own list of messages, found by its type (its name differs between the development and the real game). */
    @Nullable
    @SuppressWarnings("unchecked")
    private static List<GuiMessage> messages(ChatComponent chat) {
        try {
            if (!lookedUp) {
                lookedUp = true;
                for (Field f : ChatComponent.class.getDeclaredFields()) {
                    if (f.getGenericType() instanceof ParameterizedType p && p.getRawType() == List.class
                            && p.getActualTypeArguments()[0] == GuiMessage.class) {
                        f.setAccessible(true);
                        messages = f;
                    }
                }
            }
            return messages == null ? null : (List<GuiMessage>) messages.get(chat);
        } catch (Exception e) {
            messages = null;
            return null;
        }
    }
}
