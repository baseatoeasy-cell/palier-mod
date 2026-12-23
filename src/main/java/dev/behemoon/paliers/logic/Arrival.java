package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.net.IntroPacket;
import dev.behemoon.paliers.net.Net;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 1.10.0 (Alexandre) - entering the world: the opening scene (client/IntroScreen), nothing can hurt the player while it plays,
 * a new player starts with empty hands (every mod wants to give its book), and a single line in the chat.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class Arrival {

    /** The scene never lasts longer than this for the server, whatever the client says. */
    private static final int LONGEST = 45 * 20;

    private static final class State {
        final boolean first;
        int ticks = 0;
        boolean done = false;
        boolean announced = false;

        State(boolean first) {
            this.first = first;
        }
    }

    private static final Map<UUID, State> ARRIVING = new HashMap<>();

    private Arrival() {
    }

    /** Called by Tracking at every login. */
    static void begin(ServerPlayer player, boolean first) {
        PaliersConfig cfg = PaliersConfig.get();
        State state = new State(first);
        state.done = !cfg.intro;
        ARRIVING.put(player.getUUID(), state);
        if (cfg.intro) {
            Net.toPlayer(player, new IntroPacket(first, Progression.tier(player)));
        }
    }

    /** The scene is over on the player's screen. */
    public static void introDone(ServerPlayer player) {
        State state = ARRIVING.get(player.getUUID());
        if (state != null) {
            state.done = true;
        }
    }

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        State state = ARRIVING.get(player.getUUID());
        if (state == null) {
            return;
        }
        state.ticks++;
        if (state.ticks >= LONGEST) {
            state.done = true;
        }
        PaliersConfig cfg = PaliersConfig.get();
        if (state.first && cfg.startClear) {
            // nobody can have picked anything up yet: whatever is there was given by a mod
            boolean all = state.ticks <= cfg.startClearTicks || !state.done;
            if (all || state.ticks % 5 == 0) {
                clear(player.getInventory(), cfg, all);
            }
        }
        if (state.done && !state.announced && state.ticks > 20) {
            state.announced = true;
            if (state.first) {
                player.server.getPlayerList().broadcastSystemMessage(Component.translatable("paliers.msg.awaken",
                        player.getDisplayName(), Component.translatable("paliers.msg.awaken.place").withStyle(ChatFormatting.LIGHT_PURPLE))
                        .withStyle(ChatFormatting.GRAY), false);
            }
        }
        if (state.announced && state.ticks > Math.max(cfg.startWatchTicks, cfg.startClearTicks)) {
            ARRIVING.remove(player.getUUID());
        }
    }

    /** @return how many stacks were taken away */
    public static int clear(Inventory inventory, PaliersConfig cfg, boolean everything) {
        int count = 0;
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (stack.isEmpty()) {
                continue;
            }
            String id = Ids.of(stack.getItem());
            if (cfg.startKeep.matches(id)) {
                continue;
            }
            if (everything || cfg.startRemove.matches(id)) {
                Paliers.LOGGER.info("[Paliers] Starting item taken away: {} ({})", id, stack.getHoverName().getString());
                inventory.setItem(i, ItemStack.EMPTY);
                count++;
            }
        }
        return count;
    }

    @SubscribeEvent
    public static void onAttack(LivingAttackEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !ARRIVING.isEmpty()) {
            State state = ARRIVING.get(player.getUUID());
            if (state != null && !state.done && !event.getSource().is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setCanceled(true);
            }
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        ARRIVING.remove(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopped(ServerStoppedEvent event) {
        ARRIVING.clear();
    }
}
