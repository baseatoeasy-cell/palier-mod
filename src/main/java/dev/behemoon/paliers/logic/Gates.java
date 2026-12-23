package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.data.PaliersData;
import dev.behemoon.paliers.data.PlayerProgress;
import dev.behemoon.paliers.net.MenuPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.entity.EntityTravelToDimensionEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Doors and thresholds: the End (only door that is ever closed), arrivals in new dimensions (menu), the
 * "ready" reminder at portals, and the Lunar Seals of the advanced moons.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class Gates {

    private static final Map<UUID, Long> LAST_MESSAGE = new HashMap<>();

    private Gates() {
    }

    // ------------------------------------------------------------------ the End door

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onTravel(EntityTravelToDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        PaliersConfig cfg = PaliersConfig.get();
        String target = event.getDimension().location().toString();
        if (!target.equals(cfg.endDimension) || player.isCreative() || player.isSpectator()) {
            return;
        }
        PlayerProgress p = Progression.progress(player);
        if (p.tier >= cfg.endTier) {
            return; // Maitre and above: free
        }
        if (Progression.doorOpen(p) && p.endConsent) {
            return; // agreed in the menu
        }
        event.setCanceled(true);
        if (Progression.doorOpen(p)) {
            if (!Menus.isBlockingOpen(player) && cooledDown(player, 100L)) {
                Menus.send(player, MenuPacket.MODE_END_CONSENT, target);
            }
        } else if (cooledDown(player, 60L)) {
            int met = 0;
            int total = 0;
            for (Cond c : cfg.conditions(cfg.endTier)) {
                if (c.isFinal) {
                    continue;
                }
                total++;
                if (Progression.isDone(p, c)) {
                    met++;
                }
            }
            Component text = p.tier < cfg.endTier - 1
                    ? Component.translatable("paliers.msg.end_sealed_tier", Tier.name(cfg.endTier - 1))
                    : Component.translatable("paliers.msg.end_sealed", met, total);
            player.displayClientMessage(text.copy().withStyle(ChatFormatting.DARK_PURPLE), true);
        }
    }

    // ------------------------------------------------------------------ the light of the altars (Behemoon)

    /**
     * 1.10.0 (Alexandre): walking on Behemoon is the last of the Ascendant's trials. Before the others are done, the light of an
     * awakened altar gently pushes the player out: it only takes those who stand still in it. Behemoth Moon itself is not touched.
     */
    @SubscribeEvent
    public static void onTick(net.minecraftforge.event.TickEvent.PlayerTickEvent event) {
        if (event.phase != net.minecraftforge.event.TickEvent.Phase.END || event.player.tickCount % 2 != 0
                || !(event.player instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        PaliersConfig cfg = PaliersConfig.get();
        if (cfg.journeyAltars.isEmpty() || player.isCreative() || player.isSpectator()
                || player.level().dimension().location().toString().equals(cfg.journeyDimension)) {
            return;
        }
        net.minecraft.core.BlockPos altar = altarBelow(player, cfg);
        if (altar == null) {
            return;
        }
        PlayerProgress p = Progression.progress(player);
        if (Progression.mayJourney(p)) {
            return;
        }
        double dx = player.getX() - (altar.getX() + 0.5);
        double dz = player.getZ() - (altar.getZ() + 0.5);
        double d = Math.sqrt(dx * dx + dz * dz);
        if (d < 0.05) {
            double a = player.getRandom().nextDouble() * Math.PI * 2;
            dx = Math.cos(a);
            dz = Math.sin(a);
            d = 1;
        }
        player.setDeltaMovement(dx / d * 0.42, 0.22, dz / d * 0.42);
        player.hurtMarked = true;
        if (cooledDown(player, 30L)) {
            tellJourney(player, p);
            player.playNotifySound(net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_RESONATE, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.5F);
        }
    }

    /** The awakened altar whose light this player stands in, or null. */
    @javax.annotation.Nullable
    private static net.minecraft.core.BlockPos altarBelow(ServerPlayer player, PaliersConfig cfg) {
        net.minecraft.core.BlockPos feet = player.blockPosition();
        for (int down = 0; down <= 5; down++) {
            net.minecraft.core.BlockPos pos = feet.below(down);
            net.minecraft.world.level.block.state.BlockState state = player.level().getBlockState(pos);
            if (state.isAir() || !cfg.journeyAltars.matches(Ids.of(state.getBlock()))) {
                continue;
            }
            for (var property : state.getProperties()) {
                if (property.getName().equals("awake") && Boolean.FALSE.equals(state.getValue(property))) {
                    return null;    // asleep: one may stand on it
                }
            }
            return pos;
        }
        return null;
    }

    private static void tellJourney(ServerPlayer player, PlayerProgress p) {
        int[] count = Progression.beforeJourney(p);
        Component text = p.tier < Tier.LEGENDE ? Component.translatable("paliers.msg.journey_tier", Tier.name(Tier.LEGENDE))
                : Component.translatable("paliers.msg.journey_sealed", count[0], count[1]);
        player.displayClientMessage(text.copy().withStyle(ChatFormatting.LIGHT_PURPLE), true);
    }

    /** The last lock, should anything else carry the player there. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onJourney(EntityTravelToDimensionEvent event) {
        PaliersConfig cfg = PaliersConfig.get();
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer || player.isCreative() || player.isSpectator()
                || cfg.journeyAltars.isEmpty() || !event.getDimension().location().toString().equals(cfg.journeyDimension)) {
            return;
        }
        PlayerProgress p = Progression.progress(player);
        if (!Progression.mayJourney(p)) {
            event.setCanceled(true);
            tellJourney(player, p);
        }
    }

    private static boolean cooledDown(ServerPlayer player, long ticks) {
        long now = player.server.overworld().getGameTime();
        Long last = LAST_MESSAGE.get(player.getUUID());
        if (last != null && now - last < ticks && now >= last) {
            return false;
        }
        LAST_MESSAGE.put(player.getUUID(), now);
        return true;
    }

    /** The dragon died near this player: becomes Maitre if they agreed at the door. */
    static void onFinalKill(ServerPlayer player, Cond cond) {
        PaliersConfig cfg = PaliersConfig.get();
        if (cond.tier != cfg.endTier) {
            return;
        }
        PlayerProgress p = Progression.progress(player);
        if (p.tier == cfg.endTier - 1 && p.endConsent && Progression.conditionsMet(p, cfg.endTier, false)) {
            Progression.setTier(player, cfg.endTier, true);
        }
    }

    // ------------------------------------------------------------------ arrivals

    @SubscribeEvent
    public static void onChangedDimension(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        PaliersConfig cfg = PaliersConfig.get();
        PlayerProgress p = Progression.progress(player);
        String dim = event.getTo().location().toString();
        boolean isNew = false;
        if (cfg.countsDimension(dim) && p.dims.add(dim)) {
            isNew = true;
            PaliersData.get(player.server).setDirty();
        }
        long now = player.server.overworld().getGameTime();
        int mode = -1;
        if (isNew && cfg.newDimensionMenu) {
            mode = MenuPacket.MODE_NEW_DIMENSION;
        } else if (cfg.readyPromptMinutes > 0 && Progression.readyForMenu(p)
                && now - p.lastReadyPrompt >= cfg.readyPromptMinutes * 1200L) {
            mode = MenuPacket.MODE_READY;
        }
        if (mode < 0) {
            return;
        }
        if (Progression.readyForMenu(p)) {
            p.lastReadyPrompt = now;
        }
        int finalMode = mode;
        UUID id = player.getUUID();
        MinecraftServer server = player.server;
        Scheduler.later(cfg.menuDelayTicks, () -> {
            ServerPlayer online = server.getPlayerList().getPlayer(id);
            if (online != null) {
                Menus.send(online, finalMode, dim);
            }
        });
    }

    // ------------------------------------------------------------------ Lunar Seals

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative()) {
            return;
        }
        PaliersConfig cfg = PaliersConfig.get();
        if (cfg.advancedSeals.isEmpty() || !cfg.advancedSeals.matches(Ids.of(event.getItemStack().getItem()))) {
            return;
        }
        if (Progression.tier(player) < cfg.moonRequiredTier) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            player.displayClientMessage(Component.translatable("paliers.msg.seal_locked", Tier.name(cfg.moonRequiredTier))
                    .withStyle(ChatFormatting.DARK_PURPLE), true);
        }
    }

    // ------------------------------------------------------------------ the seals of the great bosses

    /** The Golden Warden's seal (goldenwarden:sanctuary_seal) stays silent below the Master tier. */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onUseBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.isCreative()) {
            return;
        }
        PaliersConfig cfg = PaliersConfig.get();
        if (cfg.bossSeals.isEmpty() || !cfg.bossSeals.matches(Ids.of(event.getLevel().getBlockState(event.getPos()).getBlock()))) {
            return;
        }
        if (Progression.tier(player) >= cfg.bossSealTier) {
            return;
        }
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.FAIL);
        player.displayClientMessage(Component.translatable("paliers.msg.boss_seal_locked", Tier.name(cfg.bossSealTier))
                .withStyle(ChatFormatting.GOLD), true);
        player.playNotifySound(net.minecraft.sounds.SoundEvents.SCULK_SHRIEKER_STEP, net.minecraft.sounds.SoundSource.BLOCKS, 1.0F, 0.6F);
    }

    static void clear() {
        LAST_MESSAGE.clear();
    }
}
