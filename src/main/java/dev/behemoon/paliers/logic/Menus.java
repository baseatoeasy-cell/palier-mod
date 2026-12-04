package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.data.PlayerProgress;
import dev.behemoon.paliers.net.ActionPacket;
import dev.behemoon.paliers.net.MenuPacket;
import dev.behemoon.paliers.net.Net;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The tier menu, server side: what it shows and what its buttons do. */
public final class Menus {

    /** Players with a menu open that blocks a portal (End consent), with the tick it was sent. */
    private static final Map<UUID, Long> BLOCKING_OPEN = new HashMap<>();

    private Menus() {
    }

    public static MenuPacket build(ServerPlayer player, int mode, String dimension) {
        PaliersConfig cfg = PaliersConfig.get();
        PlayerProgress p = Progression.progress(player);
        MenuPacket packet = new MenuPacket();
        packet.mode = mode;
        packet.tier = p.tier;
        packet.ready = Progression.readyForMenu(p);
        packet.doorOpen = Progression.doorOpen(p);
        packet.endConsent = p.endConsent;
        packet.endTier = cfg.endTier;
        packet.dimension = dimension == null ? "" : dimension;
        int visited = 0;
        for (String dim : cfg.countedDimensions) {
            if (p.dims.contains(dim)) {
                visited++;
            }
        }
        packet.dimsVisited = visited;
        packet.dimsTotal = cfg.countedDimensions.size();
        packet.xpPerLevel = (float) cfg.xpPerLevel;
        packet.jlf = cfg.jlfEnabled && dev.behemoon.paliers.compat.JustLeveling.loaded();
        packet.gear = cfg.gearEnabled && GearGate.count() > 0;
        packet.bossExtraPlayer = (float) cfg.bossPerExtraPlayer;
        packet.moonTier = cfg.moonRequiredTier;
        packet.bossRadius = cfg.bossRadius;
        packet.endRadius = cfg.endFinalRadius;
        for (int tier = 0; tier <= Tier.MAX; tier++) {
            int[] band = cfg.band(tier);
            int boss = (int) Math.round(cfg.bossHealth[tier] * 100.0);
            List<MenuPacket.CondView> conds = new ArrayList<>();
            boolean locked = cfg.isLocked(tier);
            if (!locked && !Tier.isEvent(tier)) {
                for (Cond c : cfg.conditions(tier)) {
                    conds.add(Progression.view(p, c));
                }
            }
            packet.tiers.add(new MenuPacket.TierView(tier, locked, band[0], band[1], boss, conds,
                    (float) cfg.health[tier][0], (float) cfg.health[tier][1],
                    (float) cfg.damage[tier][0], (float) cfg.damage[tier][1],
                    (float) cfg.resistance[tier][0], (float) cfg.resistance[tier][1],
                    (int) Math.round(cfg.bossDamage[tier] * 100.0), (int) Math.round(cfg.bossResistance[tier] * 100.0),
                    cfg.jlfCap(tier)));
        }
        return packet;
    }

    public static void send(ServerPlayer player, int mode, String dimension) {
        Net.toPlayer(player, build(player, mode, dimension));
        if (mode == MenuPacket.MODE_END_CONSENT) {
            BLOCKING_OPEN.put(player.getUUID(), player.server.overworld().getGameTime());
        }
    }

    /** A blocking menu (End consent) is open for this player (forgotten after 60 s). */
    static boolean isBlockingOpen(ServerPlayer player) {
        Long since = BLOCKING_OPEN.get(player.getUUID());
        if (since == null) {
            return false;
        }
        if (player.server.overworld().getGameTime() - since > 1200L) {
            BLOCKING_OPEN.remove(player.getUUID());
            return false;
        }
        return true;
    }

    static void forget(UUID id) {
        BLOCKING_OPEN.remove(id);
    }

    public static void onAction(ServerPlayer player, int action) {
        PlayerProgress p = Progression.progress(player);
        switch (action) {
            case ActionPacket.OPEN -> send(player, MenuPacket.MODE_VIEW, "");
            case ActionPacket.CLOSE -> forget(player.getUUID());
            case ActionPacket.READY -> {
                forget(player.getUUID());
                if (Progression.readyForMenu(p)) {
                    Progression.setTier(player, p.tier + 1, true);
                } else {
                    send(player, MenuPacket.MODE_VIEW, "");
                }
            }
            case ActionPacket.END_CONSENT -> {
                forget(player.getUUID());
                if (Progression.doorOpen(p) && !p.endConsent) {
                    p.endConsent = true;
                    Progression.data(player.server).setDirty();
                    player.sendSystemMessage(Component.translatable("paliers.msg.end_consent").withStyle(ChatFormatting.LIGHT_PURPLE));
                }
            }
            default -> {
            }
        }
    }
}
