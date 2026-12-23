package dev.behemoon.paliers.display;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.logic.Progression;
import dev.behemoon.paliers.net.Net;
import dev.behemoon.paliers.net.TiersPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.server.ServerLifecycleHooks;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Small tier badge before player names: in the chat (and every message naming a player), in the Tab list and
 * above their head. The badges are glyphs of the font "paliers:badges" (one per tier, in its colors).
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class TierBadges {

    public static final ResourceLocation FONT = new ResourceLocation(Paliers.MODID, "badges");

    /** Client side: tiers of the players, received from the server. */
    private static final Map<UUID, Integer> CLIENT_TIERS = new HashMap<>();
    private static boolean clientNametag = true;

    private TierBadges() {
    }

    /** The badge alone: glyph in the tier's font, its name on hover. */
    public static MutableComponent badge(int tier) {
        int t = Tier.clamp(tier);
        char glyph = (char) (0xE100 + t);
        Component hover = Component.translatable("paliers.badge.hover", Tier.name(t));
        return Component.literal(String.valueOf(glyph)).withStyle(Style.EMPTY
                .withFont(FONT)
                .withColor(TextColor.fromRgb(0xFFFFFF))
                .withBold(false).withItalic(false).withUnderlined(false).withStrikethrough(false).withObfuscated(false)
                .withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, hover)));
    }

    private static MutableComponent withBadge(int tier, Component name) {
        return Component.empty().append(badge(tier)).append(" ").append(name);
    }

    // ------------------------------------------------------------------ names

    /** Chat, death messages... (server) and the name above the head (client). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onNameFormat(PlayerEvent.NameFormat event) {
        Player player = event.getEntity();
        if (player instanceof FakePlayer) {
            return;
        }
        Integer tier;
        if (player.level().isClientSide()) {
            if (!clientNametag) {
                return;
            }
            tier = CLIENT_TIERS.get(player.getUUID());
        } else {
            PaliersConfig cfg = PaliersConfig.get();
            if (!cfg.badgeChat || !(player instanceof ServerPlayer sp)) {
                return;
            }
            tier = Progression.tier(sp);
        }
        if (tier != null) {
            event.setDisplayname(withBadge(tier, event.getDisplayname()));
        }
    }

    /** Tab list (server, sent to every client). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onTabName(PlayerEvent.TabListNameFormat event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer || !PaliersConfig.get().badgeTab) {
            return;
        }
        Component name = event.getDisplayName();
        if (name == null) {
            name = PlayerTeam.formatNameForTeam(player.getTeam(), player.getName());
        }
        event.setDisplayName(withBadge(Progression.tier(player), name));
    }

    // ------------------------------------------------------------------ sync

    /** After a tier change: chat name, Tab list and every client's copy. */
    public static void refresh(ServerPlayer player) {
        player.refreshDisplayName();
        player.refreshTabListName();
        Map<UUID, Integer> one = new HashMap<>();
        one.put(player.getUUID(), Progression.tier(player));
        Net.toAll(player.server, new TiersPacket(false, PaliersConfig.get().badgeNametag, one));
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        Paliers.safely("badges", () -> greet(player));
    }

    private static void greet(ServerPlayer player) {
        MinecraftServer server = player.server;
        Map<UUID, Integer> all = new HashMap<>();
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            all.put(other.getUUID(), Progression.tier(other));
        }
        boolean nametag = PaliersConfig.get().badgeNametag;
        Net.toPlayer(player, new TiersPacket(true, nametag, all));
        Map<UUID, Integer> one = new HashMap<>();
        one.put(player.getUUID(), Progression.tier(player));
        for (ServerPlayer other : server.getPlayerList().getPlayers()) {
            if (other != player) {
                Net.toPlayer(other, new TiersPacket(false, nametag, one));
            }
        }
        player.refreshDisplayName();
        player.refreshTabListName();
    }

    /** Client side (packet, main thread). */
    public static void receive(TiersPacket packet) {
        if (packet.reset) {
            CLIENT_TIERS.clear();
        }
        clientNametag = packet.nametag;
        CLIENT_TIERS.putAll(packet.tiers);
        dev.behemoon.paliers.client.ClientHooks.refreshPlayerNames();
    }

    public static void clearClient() {
        CLIENT_TIERS.clear();
    }

    /** Re-reads the config (reload) for everyone. */
    public static void refreshAll() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server == null) {
            return;
        }
        Map<UUID, Integer> all = new HashMap<>();
        for (ServerPlayer p : server.getPlayerList().getPlayers()) {
            p.refreshDisplayName();
            p.refreshTabListName();
            all.put(p.getUUID(), Progression.tier(p));
        }
        Net.toAll(server, new TiersPacket(true, PaliersConfig.get().badgeNametag, all));
    }
}
