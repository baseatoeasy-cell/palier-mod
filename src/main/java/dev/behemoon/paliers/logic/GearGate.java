package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.compat.JustLeveling;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.config.PatternList;
import dev.behemoon.paliers.net.GearPacket;
import dev.behemoon.paliers.net.Net;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingEntityUseItemEvent;
import net.minecraftforge.event.entity.living.LivingEquipmentChangeEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.UUID;

/**
 * Modded gear reserved to its tier, from its stats (like diamond = Aventurier, like netherite = Expert, above =
 * Maître), with the Just Leveling skill levels too when JLF is there (Defense 16...). Computed at every server
 * start for every item of every mod: a mod added later is handled without doing anything, and there is no count
 * limit (unlike JLF's lock list, which its clients refuse above 1024 entries). Vanilla gear stays JLF's job.
 * <p>
 * A reserved item can be carried (it counts for the conditions) but not worn, swung, used or mined with.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class GearGate {

    /**
     * Tier and skill levels needed for an item. jlf: the item is in Just Leveling's own list (vanilla gear...):
     * JLF already blocks its use and shows its requirements; Paliers adds the tier, and stops the armor from being
     * worn (JLF lets locked armor be put on from the inventory).
     */
    public record Gate(int tier, String[] aptitudes, int[] levels, boolean jlf) {
    }

    public record Report(JustLeveling.Prep jlf, int scanned, int gated, int[] byTier, int jlfItems, @Nullable Path listFile) {
    }

    /** Server side: item -> gate (tier and/or skill levels). */
    private static Map<Item, Gate> serverGates = new IdentityHashMap<>();
    /** Client side, received from the server. */
    private static Map<Item, Gate> clientGates = new IdentityHashMap<>();
    private static int clientTier = 0;

    private static final Map<UUID, Long> LAST_MESSAGE = new HashMap<>();
    private static final EquipmentSlot[] ARMOR = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private GearGate() {
    }

    // ------------------------------------------------------------------ table

    /**
     * Checks JLF's lock list (if fixJlf) and recomputes the table from the item stats. Server start,
     * /paliers reload and /paliers jlf. Never throws.
     */
    public static Report rebuild(boolean fixJlf) {
        PaliersConfig cfg = PaliersConfig.get();
        int[] byTier = new int[Tier.COUNT];
        Map<String, Integer> caps;
        try {
            caps = conditionCaps();
        } catch (Throwable t) {
            Paliers.LOGGER.error("[Paliers] Could not read the condition items", t);
            caps = new HashMap<>();
        }
        JustLeveling.Prep prep = JustLeveling.prepare(caps, fixJlf);

        Map<Item, Gate> map = new IdentityHashMap<>();
        Map<Integer, List<String>> lines = new TreeMap<>();
        int scanned = 0;
        if (cfg.gearEnabled) {
            for (Map.Entry<ResourceKey<Item>, Item> entry : ForgeRegistries.ITEMS.getEntries()) {
                ResourceLocation key = entry.getKey().location();
                String id = key.toString();
                String ns = key.getNamespace();
                if (ns.equals("minecraft") || ns.equals("justlevelingfork") || cfg.gearIgnored.matches(key)
                        || JustLeveling.lockedIds().contains(id)) {
                    continue; // vanilla gear and items of JLF's list are JLF's job
                }
                scanned++;
                List<GearLevels.Requirement> reqs;
                try {
                    reqs = GearLevels.requirements(entry.getValue());
                } catch (Throwable t) {
                    continue;
                }
                Integer cap = caps.get(id);
                List<String> names = new ArrayList<>();
                List<Integer> levels = new ArrayList<>();
                int max = 0;
                for (GearLevels.Requirement r : reqs) {
                    int level = cap == null ? r.level() : Math.min(r.level(), cap);
                    if (level < 2) {
                        continue;
                    }
                    names.add(r.aptitude());
                    levels.add(level);
                    max = Math.max(max, level);
                }
                int tier = tierFor(cfg, max);
                if (max < 2 || (tier == 0 && !JustLeveling.loaded())) {
                    continue; // Débutant gear only asks for a skill level, and only with Just Leveling
                }
                Gate gate = new Gate(tier, names.toArray(new String[0]), levels.stream().mapToInt(Integer::intValue).toArray(), false);
                map.put(entry.getValue(), gate);
                byTier[tier]++;
                StringBuilder line = new StringBuilder(id).append(" :");
                for (int i = 0; i < gate.aptitudes().length; i++) {
                    line.append(' ').append(gate.aptitudes()[i]).append(' ').append(gate.levels()[i]);
                }
                if (cap != null) {
                    line.append("   (objet d'une condition de palier)");
                }
                lines.computeIfAbsent(tier, k -> new ArrayList<>()).add(line.toString());
            }
        }
        // Just Leveling's own list (vanilla gear, anvils...): same tiers, from JLF's levels
        int jlfItems = 0;
        if (cfg.gearEnabled) {
            for (Map.Entry<String, List<GearLevels.Requirement>> entry : JustLeveling.lockedRequirements().entrySet()) {
                ResourceLocation key = ResourceLocation.tryParse(entry.getKey());
                Item item = key == null ? null : ForgeRegistries.ITEMS.getValue(key);
                if (item == null || item == net.minecraft.world.item.Items.AIR || entry.getValue().isEmpty()) {
                    continue;
                }
                String[] names = new String[entry.getValue().size()];
                int[] levels = new int[names.length];
                int max = 0;
                for (int i = 0; i < names.length; i++) {
                    names[i] = entry.getValue().get(i).aptitude();
                    levels[i] = entry.getValue().get(i).level();
                    max = Math.max(max, levels[i]);
                }
                map.put(item, new Gate(tierFor(cfg, max), names, levels, true));
                jlfItems++;
            }
        }
        serverGates = map;

        Path listFile = null;
        try {
            listFile = FMLPaths.CONFIGDIR.get().resolve("paliers").resolve("equipement_par_palier.txt");
            Files.createDirectories(listFile.getParent());
            List<String> out = new ArrayList<>();
            out.add("Equipement modde reserve par palier (calcule a chaque demarrage d'apres les stats, rien a modifier ici).");
            out.add("Pour laisser un objet ou un mod libre : \"gear\" > \"ignored\" dans paliers.json (ex : \"monmod:.*\").");
            out.add("");
            for (Map.Entry<Integer, List<String>> e : lines.entrySet()) {
                e.getValue().sort(String::compareTo);
                out.add("== " + Tier.id(e.getKey()) + " (" + e.getValue().size() + ") ==");
                out.addAll(e.getValue());
                out.add("");
            }
            Files.write(listFile, out, StandardCharsets.UTF_8);
        } catch (Exception e) {
            Paliers.LOGGER.warn("[Paliers] Could not write the gear list: {}", e.toString());
            listFile = null;
        }
        Paliers.LOGGER.info("[Paliers] Modded gear reserved by tier: {} items (of {} modded items)", map.size(), scanned);
        return new Report(prep, scanned, map.size() - jlfItems, byTier, jlfItems, listFile);
    }

    /** Lowest tier whose skill cap reaches the level. */
    static int tierFor(PaliersConfig cfg, int level) {
        if (level <= 0) {
            return 0;
        }
        for (int t = 0; t <= Tier.MAX; t++) {
            if (cfg.jlfCap(t) >= level) {
                return t;
            }
        }
        return Tier.MAX;
    }

    public static int count() {
        return serverGates.size();
    }

    /**
     * Items a tier's conditions ask for stay usable one tier earlier (Imperium armor, asked for Maître, is usable
     * in Expert); End crystals and eyes follow the End door. Values are skill levels (cap of the tier below).
     */
    public static Map<String, Integer> conditionCaps() {
        PaliersConfig cfg = PaliersConfig.get();
        Map<String, Integer> caps = new HashMap<>();
        List<PatternList> patterns = new ArrayList<>();
        List<Integer> limits = new ArrayList<>();
        for (Cond c : cfg.allConditions()) {
            if (c.type != Cond.Type.ITEMS || c.tier < 1) {
                continue;
            }
            for (List<PatternList> set : c.sets) {
                for (PatternList part : set) {
                    patterns.add(part);
                    limits.add(cfg.jlfCap(c.tier - 1));
                }
            }
        }
        patterns.add(PatternList.of("minecraft:end_crystal", "minecraft:ender_eye"));
        limits.add(cfg.jlfCap(cfg.endTier - 1));
        for (Map.Entry<ResourceKey<Item>, Item> entry : ForgeRegistries.ITEMS.getEntries()) {
            String id = entry.getKey().location().toString();
            for (int i = 0; i < patterns.size(); i++) {
                if (patterns.get(i).matches(id)) {
                    caps.merge(id, limits.get(i), Math::min);
                }
            }
        }
        return caps;
    }

    // ------------------------------------------------------------------ sync

    public static void syncAll(@Nullable MinecraftServer server) {
        if (server == null) {
            return;
        }
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            sync(player, true);
        }
    }

    /** Sends the player's tier (and the whole table if full, in parts) to their client. */
    public static void sync(ServerPlayer player, boolean full) {
        if (player instanceof FakePlayer || player.connection == null) {
            return;
        }
        int tier = Progression.tier(player);
        if (!full) {
            Net.toPlayer(player, new GearPacket(tier, false, false, List.of()));
            return;
        }
        List<GearPacket.Entry> all = new ArrayList<>();
        serverGates.forEach((item, gate) -> all.add(new GearPacket.Entry(Ids.of(item), gate.tier(), gate.aptitudes(), gate.levels(), gate.jlf())));
        if (all.isEmpty()) {
            Net.toPlayer(player, new GearPacket(tier, true, true, List.of()));
            return;
        }
        for (int from = 0; from < all.size(); from += GearPacket.PART) {
            List<GearPacket.Entry> part = new ArrayList<>(all.subList(from, Math.min(all.size(), from + GearPacket.PART)));
            Net.toPlayer(player, new GearPacket(tier, true, from == 0, part));
        }
    }

    /** Client side (packet, main thread). */
    public static void receive(GearPacket packet) {
        clientTier = packet.tier;
        if (!packet.table) {
            return;
        }
        Map<Item, Gate> map = packet.reset ? new IdentityHashMap<>() : clientGates;
        for (GearPacket.Entry e : packet.entries) {
            ResourceLocation id = ResourceLocation.tryParse(e.id());
            Item item = id == null ? null : ForgeRegistries.ITEMS.getValue(id);
            if (item != null) {
                map.put(item, new Gate(e.tier(), e.aptitudes(), e.levels(), e.jlf()));
            }
        }
        clientGates = map;
    }

    public static void clearClient() {
        clientGates = new IdentityHashMap<>();
        clientTier = 0;
    }

    /** For the tooltip (client side). */
    @Nullable
    public static Gate clientGate(Item item) {
        return clientGates.get(item);
    }

    public static int clientTier() {
        return clientTier;
    }

    // ------------------------------------------------------------------ checks

    @Nullable
    static Component denial(Player player, ItemStack stack) {
        return denial(player, stack, false);
    }

    /**
     * Null if the player can use the stack; otherwise why not. Same answer on both sides. Items of JLF's list:
     * JLF checks the skills itself, except for armor worn (JLF lets it be put on), checked here.
     */
    @Nullable
    static Component denial(Player player, ItemStack stack, boolean worn) {
        if (stack.isEmpty() || player.isCreative() || player.isSpectator() || player instanceof FakePlayer) {
            return null;
        }
        boolean client = player.level().isClientSide();
        Gate gate = (client ? clientGates : serverGates).get(stack.getItem());
        if (gate == null) {
            return null;
        }
        int tier;
        if (client) {
            tier = clientTier;
        } else if (player instanceof ServerPlayer sp) {
            tier = Progression.tier(sp);
        } else {
            return null;
        }
        if (tier < gate.tier()) {
            return Component.translatable("paliers.msg.gear_locked", stack.getHoverName(), Tier.name(gate.tier()));
        }
        if (gate.jlf() && !worn) {
            return null;
        }
        for (int i = 0; i < gate.aptitudes().length; i++) {
            String aptitude = gate.aptitudes()[i];
            int level = client ? JustLeveling.clientLevel(aptitude)
                    : JustLeveling.level((ServerPlayer) player, aptitude);
            if (level >= 0 && level < gate.levels()[i]) {
                return Component.translatable("paliers.msg.gear_skill", stack.getHoverName(),
                        Component.translatable(JustLeveling.aptitudeKey(aptitude)), gate.levels()[i], level);
            }
        }
        return null;
    }

    private static void tell(Player player, Component why) {
        if (!(player instanceof ServerPlayer sp)) {
            return;
        }
        long now = sp.server.overworld().getGameTime();
        Long last = LAST_MESSAGE.get(sp.getUUID());
        if (last != null && now - last < 40 && now >= last) {
            return;
        }
        LAST_MESSAGE.put(sp.getUUID(), now);
        sp.displayClientMessage(why.copy().withStyle(ChatFormatting.RED), true);
    }

    /** Puts reserved armor back in the inventory (or drops it if full). */
    private static void checkArmor(ServerPlayer player) {
        if (!player.isAlive() || serverGates.isEmpty()) {
            return;
        }
        for (EquipmentSlot slot : ARMOR) {
            ItemStack worn = player.getItemBySlot(slot);
            Component why = denial(player, worn, true);
            if (why == null) {
                continue;
            }
            ItemStack moved = worn.copy();
            player.setItemSlot(slot, ItemStack.EMPTY);
            if (!player.getInventory().add(moved)) {
                player.drop(moved, false);
            }
            tell(player, why);
        }
    }

    // ------------------------------------------------------------------ enforcement

    @SubscribeEvent
    public static void onEquip(LivingEquipmentChangeEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getSlot().getType() == EquipmentSlot.Type.ARMOR
                && denial(player, event.getTo(), true) != null) {
            Scheduler.later(1, () -> checkArmor(player));
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase == TickEvent.Phase.END && event.player instanceof ServerPlayer player && player.tickCount % 20 == 7) {
            checkArmor(player);
        }
    }

    @SubscribeEvent
    public static void onAttack(AttackEntityEvent event) {
        Player player = event.getEntity();
        Component why = denial(player, player.getMainHandItem());
        if (why != null) {
            event.setCanceled(true);
            tell(player, why);
        }
    }

    /** Hits that do not go through the vanilla attack (combat mods). */
    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player && event.getSource().getDirectEntity() == player) {
            Component why = denial(player, player.getMainHandItem());
            if (why != null) {
                event.setCanceled(true);
                tell(player, why);
            }
        }
    }

    /** Like Just Leveling: a reserved tool does not mine at all. */
    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        Component why = denial(event.getEntity(), event.getItemStack());
        if (why != null) {
            event.setCanceled(true);
            tell(event.getEntity(), why);
        }
    }

    @SubscribeEvent
    public static void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        if (denial(event.getEntity(), event.getEntity().getMainHandItem()) != null) {
            event.setNewSpeed(Math.min(event.getNewSpeed(), 1.0F));
        }
    }

    @SubscribeEvent
    public static void onHarvestCheck(PlayerEvent.HarvestCheck event) {
        if (event.getTargetBlock().requiresCorrectToolForDrops() && denial(event.getEntity(), event.getEntity().getMainHandItem()) != null) {
            event.setCanHarvest(false);
        }
    }

    @SubscribeEvent
    public static void onUseItem(PlayerInteractEvent.RightClickItem event) {
        Component why = denial(event.getEntity(), event.getItemStack());
        if (why != null) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            tell(event.getEntity(), why);
        }
    }

    /** The block itself stays usable (chests, doors...), not the item. */
    @SubscribeEvent
    public static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        if (denial(event.getEntity(), event.getItemStack()) != null) {
            event.setUseItem(Event.Result.DENY);
        }
    }

    @SubscribeEvent
    public static void onUseOnEntity(PlayerInteractEvent.EntityInteract event) {
        Component why = denial(event.getEntity(), event.getItemStack());
        if (why != null) {
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.FAIL);
            tell(event.getEntity(), why);
        }
    }

    /** Bows drawn, shields raised... */
    @SubscribeEvent
    public static void onStartUsing(LivingEntityUseItemEvent.Start event) {
        if (event.getEntity() instanceof Player player) {
            Component why = denial(player, event.getItem());
            if (why != null) {
                event.setCanceled(true);
                tell(player, why);
            }
        }
    }

    // ------------------------------------------------------------------ login

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            Paliers.safely("gear", () -> sync(player, true));
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        LAST_MESSAGE.remove(event.getEntity().getUUID());
    }
}
