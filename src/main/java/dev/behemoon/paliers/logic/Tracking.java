package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.compat.Majrusz;
import dev.behemoon.paliers.compat.Reflect;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.config.PatternList;
import dev.behemoon.paliers.data.PaliersData;
import dev.behemoon.paliers.data.PlayerProgress;
import net.minecraft.advancements.Advancement;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.Stats;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.level.biome.Biome;
import net.minecraftforge.common.ToolActions;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.BabyEntitySpawnEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AdvancementEvent;
import net.minecraftforge.event.entity.player.ItemFishedEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.entity.player.TradeWithVillagerEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Fills each player's journal: everything the conditions look at, from day 1, in any order. */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class Tracking {

    private static final int SCAN_INTERVAL = 40;
    private static final EquipmentSlot[] SLOTS = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private record PendingVillager(Villager villager, UUID player, long until) {
    }

    private static final List<PendingVillager> VILLAGERS = new ArrayList<>();

    private Tracking() {
    }

    static boolean isRealPlayer(Entity entity) {
        return entity instanceof ServerPlayer && !(entity instanceof FakePlayer);
    }

    // ------------------------------------------------------------------ login

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        Paliers.safely("progress", () -> greet(player));
    }

    private static void greet(ServerPlayer player) {
        PlayerProgress p = Progression.progress(player);
        boolean first = !p.initialized;
        if (first) {
            p.initialized = true;
            p.tier = Tier.DEBUTANT;
            PaliersData.get(player.server).setDirty();
        }
        if (p.arrivedBehemoon && p.tier < Tier.ASCENDANT && !Progression.mayJourney(p)) {
            p.arrivedBehemoon = false;      // 1.10.0: a journey made before the other trials has to be made again
            PaliersData.get(player.server).setDirty();
        }
        Arrival.begin(player, first);
        UUID id = player.getUUID();
        MinecraftServer server = player.server;
        Scheduler.later(20, () -> {
            ServerPlayer online = server.getPlayerList().getPlayer(id);
            if (online != null) {
                Majrusz.sync(online, Progression.tier(online));
            }
        });
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        Menus.forget(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ periodic scan

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        if ((player.tickCount + (player.getUUID().hashCode() & 31)) % SCAN_INTERVAL != 0) {
            return;
        }
        try {
            scan(player, (player.tickCount / SCAN_INTERVAL) % 5 == 0);
        } catch (Throwable t) {
            Paliers.LOGGER.error("[Paliers] Scan failed for {}", player.getGameProfile().getName(), t);
        }
    }

    static void scan(ServerPlayer player, boolean slow) {
        PaliersConfig cfg = PaliersConfig.get();
        PlayerProgress p = Progression.progress(player);
        boolean changed = false;

        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty()) {
                changed |= see(p, cfg, stack);
            }
        }

        String dim = player.level().dimension().location().toString();
        Optional<ResourceKey<Biome>> biome = player.level().getBiome(player.blockPosition()).unwrapKey();
        String biomeId = biome.map(k -> k.location().toString()).orElse("");

        // Fish: counted on each catch; the vanilla statistic catches the hooks that do not post the event.
        int stat = player.getStats().getValue(Stats.CUSTOM.get(Stats.FISH_CAUGHT));
        if (p.lastFishStat < 0) {
            p.lastFishStat = stat;
            changed = true;
        } else if (stat != p.lastFishStat) {
            int extra = stat - p.lastFishStat - p.fishEventsSinceScan;
            if (extra > 0) {
                p.fish.merge(dim, extra, Integer::sum);
            }
            p.lastFishStat = stat;
            changed = true;
        }
        p.fishEventsSinceScan = 0;

        for (Cond c : cfg.allConditions()) {
            switch (c.type) {
                case BIOME -> {
                    if (c.count > 1) {
                        if (p.distinctCount(c.id) < c.count && c.patterns.matches(biomeId)) {
                            changed |= p.addDistinct(c.id, biomeId);
                        }
                    } else if (p.counter(c.id) < 1 && c.patterns.matches(biomeId)) {
                        p.atLeast(c.id, 1);
                        changed = true;
                    }
                }
                case ADVANCEMENT -> {
                    if (p.counter(c.id) < 1) {
                        for (net.minecraft.resources.ResourceLocation id : c.advancements) {
                            Advancement adv = player.server.getAdvancements().getAdvancement(id);
                            if (adv != null && player.getAdvancements().getOrStartProgress(adv).isDone()) {
                                p.atLeast(c.id, 1);
                                changed = true;
                            }
                        }
                    }
                }
                case CRAFTED -> {
                    if (p.counter(c.id) < c.count) {
                        int crafted = 0;
                        for (net.minecraft.world.item.Item item : craftedItems(c)) {
                            crafted += player.getStats().getValue(net.minecraft.stats.Stats.ITEM_CRAFTED.get(item));
                        }
                        if (crafted > p.counter(c.id)) {
                            p.atLeast(c.id, Math.min(crafted, c.count));
                            changed = true;
                        }
                    }
                }
                case TRADED -> {
                    if (p.counter(c.id) < 1) {
                        for (String type : p.traded) {
                            if (c.patterns.matches(type)) {
                                p.atLeast(c.id, 1);
                                changed = true;
                                break;
                            }
                        }
                    }
                }
                case TAMED -> {
                    if (slow && p.counter(c.id) < c.count) {
                        int owned = countOwnedNearby(player, c.patterns);
                        if (owned == 0 && c.rideOk && player.getVehicle() != null && c.patterns.matches(Ids.of(player.getVehicle()))) {
                            owned = 1;
                        }
                        if (owned > p.counter(c.id)) {
                            p.atLeast(c.id, owned);
                            changed = true;
                        }
                    }
                }
                case KILL -> {
                    // kills made before the condition existed: the game's own statistics (not for the final dragon,
                    // whose death must come after the End door, nor for the dragons of a given age)
                    if (slow && !c.isFinal && c.minStage <= 0 && p.counter(c.id) < c.count) {
                        int killed = 0;
                        for (net.minecraft.world.entity.EntityType<?> type : entityTypes(c)) {
                            killed += player.getStats().getValue(Stats.ENTITY_KILLED.get(type));
                        }
                        if (killed > p.counter(c.id)) {
                            p.atLeast(c.id, killed);
                            changed = true;
                        }
                    }
                }
                case KILL_EACH -> {
                    // the ones killed before the condition existed
                    if (slow) {
                        for (Prey prey : preys(c)) {
                            for (net.minecraft.world.entity.EntityType<?> type : prey.types()) {
                                if (player.getStats().getValue(Stats.ENTITY_KILLED.get(type)) > 0) {
                                    changed |= p.addDistinct(c.id, prey.key());
                                }
                            }
                        }
                    }
                }
                case STAT -> {
                    int value = c.stat == null || !net.minecraft.core.registries.BuiltInRegistries.CUSTOM_STAT.containsKey(c.stat) ? 0
                            : player.getStats().getValue(Stats.CUSTOM.get(net.minecraft.core.registries.BuiltInRegistries.CUSTOM_STAT.get(c.stat)));
                    if (value > p.counter(c.id)) {
                        p.atLeast(c.id, value);
                        changed = true;
                    }
                }
                case STRUCTURES -> {
                    if (p.distinctCount(c.id) < c.count) {
                        changed |= Places.structures(player, p, c);
                    }
                }
                case NEARBY_BLOCKS -> {
                    if (slow && p.counter(c.id) < 1 && Places.near(player, c)) {
                        p.atLeast(c.id, 1);
                        changed = true;
                    }
                }
                case VARIANTS -> {
                    if (p.distinctCount(c.id) < c.count) {
                        for (int i = 0; i < inventory.getContainerSize(); i++) {
                            changed |= variants(p, c, inventory.getItem(i));
                        }
                        ItemStack carried = player.containerMenu.getCarried();
                        changed |= variants(p, c, carried);
                    }
                }
                case PET_VALUE -> {
                    if (slow && p.counter(c.id) < c.count) {
                        for (Entity pet : player.level().getEntities(player, player.getBoundingBox().inflate(48.0), e -> c.patterns.matches(Ids.of(e)))) {
                            int value = Reflect.number(pet, c.getter, 0);
                            if (value > p.counter(c.id) && Reflect.ownedBy(pet, player.getUUID())) {
                                p.atLeast(c.id, value);
                                changed = true;
                            }
                        }
                    }
                }
                case RIDDEN -> {
                    Entity mount = p.counter(c.id) < 1 ? player.getVehicle() : null;
                    if (mount != null && c.patterns.matches(Ids.of(mount)) && Reflect.number(mount, "getDragonStage", c.minStage) >= c.minStage
                            && Reflect.ownedBy(mount, player.getUUID())) {
                        p.atLeast(c.id, 1);
                        changed = true;
                    }
                }
                default -> {
                }
            }
        }

        if (slow) {
            MobLevels.syncOwnedAround(player);
        }
        if (changed) {
            PaliersData.get(player.server).setDirty();
        }
        Progression.refresh(player);
    }

    /** The text a stack holds at the condition's path ("data_model.id"), also for the ones kept inside it (a Deep Learner). */
    static boolean variants(PlayerProgress p, Cond c, ItemStack stack) {
        if (stack.isEmpty() || !stack.hasTag()) {
            return false;
        }
        String id = Ids.of(stack.getItem());
        if (c.patterns.matches(id)) {
            String value = textAt(stack.getTag(), c.nbt);
            return !value.isEmpty() && p.addDistinct(c.id, value);
        }
        // a holder of the same mod: the stacks written in its data
        for (String source : c.patterns.sources()) {
            if (Ids.namespace(source).equals(Ids.namespace(id))) {
                return inside(p, c, stack.getTag(), 0);
            }
        }
        return false;
    }

    private static boolean inside(PlayerProgress p, Cond c, net.minecraft.nbt.Tag tag, int depth) {
        if (depth > 6) {
            return false;
        }
        boolean changed = false;
        if (tag instanceof net.minecraft.nbt.CompoundTag compound) {
            if (c.patterns.matches(compound.getString("id"))) {
                String value = textAt(compound.getCompound("tag"), c.nbt);
                return !value.isEmpty() && p.addDistinct(c.id, value);
            }
            for (String key : compound.getAllKeys()) {
                changed |= inside(p, c, compound.get(key), depth + 1);
            }
        } else if (tag instanceof net.minecraft.nbt.ListTag list) {
            for (net.minecraft.nbt.Tag t : list) {
                changed |= inside(p, c, t, depth + 1);
            }
        }
        return changed;
    }

    private static String textAt(@javax.annotation.Nullable net.minecraft.nbt.CompoundTag tag, String path) {
        String[] parts = path.split("\\.");
        for (int i = 0; i < parts.length - 1 && tag != null; i++) {
            tag = tag.getCompound(parts[i]);
        }
        return tag == null ? "" : tag.getString(parts[parts.length - 1]);
    }

    /** Remembers what a carried stack brings: watched item, armor points, enchanted category. */
    static boolean see(PlayerProgress p, PaliersConfig cfg, ItemStack stack) {
        boolean changed = false;
        if (cfg.isWatched(stack.getItem()) && p.seen.add(Ids.of(stack.getItem()))) {
            changed = true;
        }
        if (stack.getItem() instanceof ArmorItem armor) {
            EquipmentSlot slot = armor.getEquipmentSlot();
            for (int i = 0; i < 4; i++) {
                if (SLOTS[i] == slot) {
                    int value = armorPoints(stack, armor, slot);
                    if (value > p.armor[i]) {
                        p.armor[i] = value;
                        changed = true;
                    }
                    if (stack.isEnchanted()) {
                        changed |= p.enchanted.add(new String[]{"helmet", "chestplate", "leggings", "boots"}[i]);
                    }
                }
            }
        } else if (stack.isEnchanted()) {
            if (stack.getItem() instanceof SwordItem || stack.canPerformAction(ToolActions.SWORD_SWEEP)) {
                changed |= p.enchanted.add("sword");
            }
            if (stack.canPerformAction(ToolActions.PICKAXE_DIG)) {
                changed |= p.enchanted.add("pickaxe");
            }
        }
        return changed;
    }

    private static int armorPoints(ItemStack stack, ArmorItem armor, EquipmentSlot slot) {
        double total = 0;
        try {
            for (AttributeModifier modifier : stack.getAttributeModifiers(slot).get(Attributes.ARMOR)) {
                if (modifier.getOperation() == AttributeModifier.Operation.ADDITION) {
                    total += modifier.getAmount();
                }
            }
        } catch (Throwable ignored) {
            // some mods compute modifiers lazily
        }
        return Math.max(armor.getDefense(), (int) Math.floor(total + 0.0001));
    }

    private static int countOwnedNearby(ServerPlayer player, PatternList types) {
        int count = 0;
        UUID id = player.getUUID();
        for (Entity entity : player.level().getEntities(player, player.getBoundingBox().inflate(32.0), e -> types.matches(Ids.of(e)))) {
            if (entity instanceof LivingEntity && entity.isAlive() && Reflect.ownedBy(entity, id)) {
                count++;
            }
        }
        return count;
    }

    // ------------------------------------------------------------------ kills

    @SubscribeEvent
    public static void onDeath(LivingDeathEvent event) {
        LivingEntity victim = event.getEntity();
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }
        PaliersConfig cfg = PaliersConfig.get();
        PaliersData data = PaliersData.get(level.getServer());
        Entity killer = event.getSource().getEntity();
        if (isRealPlayer(killer) && MobLevels.isHostile(victim)) {
            data.of(killer.getUUID()).kills++;
            data.setDirty();
        }
        String id = Ids.of(victim);
        for (Cond c : cfg.allConditions()) {
            if (c.type == Cond.Type.KILL_EACH) {
                for (Prey prey : preys(c)) {
                    if (prey.types().contains(victim.getType())) {
                        for (ServerPlayer player : creditedPlayers(level, victim, killer, c.radius)) {
                            data.of(player.getUUID()).addDistinct(c.id, prey.key());
                            data.setDirty();
                        }
                    }
                }
                continue;
            }
            if (c.type != Cond.Type.KILL || !(c.patterns.matches(id) || c.illagers && isWildIllager(victim))) {
                continue;
            }
            if (c.minStage > 0 && Reflect.number(victim, "getDragonStage", 0) < c.minStage) {
                continue;
            }
            int radius = c.isFinal ? Math.max(c.radius, cfg.endFinalRadius) : c.radius;
            for (ServerPlayer player : creditedPlayers(level, victim, killer, radius)) {
                PlayerProgress p = data.of(player.getUUID());
                p.add(c.id, 1);
                data.setDirty();
                if (c.isFinal) {
                    Gates.onFinalKill(player, c);
                }
            }
        }
    }

    /** Any illager, whatever its mod, but not one that serves somebody (Goety's servants). */
    private static boolean isWildIllager(LivingEntity victim) {
        return (victim.getMobType() == net.minecraft.world.entity.MobType.ILLAGER
                || victim instanceof net.minecraft.world.entity.monster.AbstractIllager) && Reflect.owner(victim) == null;
    }

    /** The killer, plus every player within the radius in the same dimension. */
    static List<ServerPlayer> creditedPlayers(ServerLevel level, Entity center, Entity killer, int radius) {
        List<ServerPlayer> out = new ArrayList<>();
        if (isRealPlayer(killer) && killer.level() == level) {
            out.add((ServerPlayer) killer);
        }
        if (radius > 0) {
            double max = (double) radius * radius;
            for (ServerPlayer player : level.players()) {
                if (!out.contains(player) && !(player instanceof FakePlayer) && !player.isSpectator() && player.distanceToSqr(center) <= max) {
                    out.add(player);
                }
            }
        }
        return out;
    }

    // ------------------------------------------------------------------ fishing, breeding, trading

    @SubscribeEvent
    public static void onFished(ItemFishedEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && !(player instanceof FakePlayer)) {
            PlayerProgress p = Progression.progress(player);
            p.fish.merge(player.level().dimension().location().toString(), 1, Integer::sum);
            p.fishEventsSinceScan++;
            PaliersData.get(player.server).setDirty();
        }
    }

    @SubscribeEvent
    public static void onBaby(BabyEntitySpawnEvent event) {
        Player cause = event.getCausedByPlayer();
        if (!(cause instanceof ServerPlayer player) || player instanceof FakePlayer || event.getParentA() == null) {
            return;
        }
        String id = Ids.of(event.getParentA());
        PaliersData data = PaliersData.get(player.server);
        for (Cond c : PaliersConfig.get().allConditions()) {
            if (c.type == Cond.Type.BRED && c.patterns.matches(id)) {
                data.of(player.getUUID()).add(c.id, 1);
                data.setDirty();
            }
        }
    }

    @SubscribeEvent
    public static void onTrade(TradeWithVillagerEvent event) {
        if (event.getEntity() instanceof ServerPlayer player && event.getAbstractVillager() != null) {
            Trades.record(player, event.getAbstractVillager());
        }
        if (event.getEntity() instanceof ServerPlayer player && event.getAbstractVillager() instanceof Villager villager) {
            if (!checkVillager(player.server, villager, player.getUUID())) {
                VILLAGERS.add(new PendingVillager(villager, player.getUUID(), player.server.overworld().getGameTime() + 300L));
            }
        }
    }

    /** The villager reaches master level a little after the trade: checked again for 15 s. */
    private static boolean checkVillager(MinecraftServer server, Villager villager, UUID player) {
        if (villager.getVillagerData().getLevel() < 5) {
            return false;
        }
        PaliersData data = PaliersData.get(server);
        for (Cond c : PaliersConfig.get().allConditions()) {
            if (c.type == Cond.Type.VILLAGER_MASTER) {
                data.of(player).atLeast(c.id, 1);
                data.setDirty();
            } else if (c.type == Cond.Type.MASTERS) {
                net.minecraft.resources.ResourceLocation prof = net.minecraftforge.registries.ForgeRegistries.VILLAGER_PROFESSIONS
                        .getKey(villager.getVillagerData().getProfession());
                if (prof != null && c.patterns.matches(prof)) {
                    data.of(player).addDistinct(c.id, prof.toString());
                    data.setDirty();
                }
            }
        }
        return true;
    }

    // ------------------------------------------------------------------ golems

    @SubscribeEvent
    public static void onJoin(EntityJoinLevelEvent event) {
        if (event.loadedFromDisk() || !(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        Entity entity = event.getEntity();
        String id = Ids.of(entity);
        List<Cond> golems = new ArrayList<>();
        for (Cond c : PaliersConfig.get().allConditions()) {
            if (c.type == Cond.Type.GOLEM && c.entity.equals(id)) {
                golems.add(c);
            }
        }
        if (golems.isEmpty()) {
            return;
        }
        Scheduler.later(1, () -> {
            String material = Reflect.golemMaterial(entity);
            if (material == null) {
                return;
            }
            PaliersData data = PaliersData.get(level.getServer());
            for (Cond c : golems) {
                if (!c.materials.isEmpty() && !c.materials.matches(material)) {
                    continue;
                }
                for (ServerPlayer player : creditedPlayers(level, entity, null, c.radius)) {
                    data.of(player.getUUID()).add(c.id, 1);
                    data.setDirty();
                }
            }
        });
    }

    // ------------------------------------------------------------------ placing (ME system...)

    @SubscribeEvent
    public static void onPlace(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer) {
            return;
        }
        recordPlaced(player, Ids.of(event.getPlacedBlock().getBlock()));
    }

    /** Parts (terminals...) are not blocks: counted when used on a block of their own mod (a cable). */
    @SubscribeEvent
    public static void onUseOnBlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player instanceof FakePlayer || event.getItemStack().isEmpty()) {
            return;
        }
        String item = Ids.of(event.getItemStack().getItem());
        String block = Ids.of(event.getLevel().getBlockState(event.getPos()).getBlock());
        if (Ids.namespace(item).equals(Ids.namespace(block))) {
            recordPlaced(player, item);
        }
    }

    private static void recordPlaced(ServerPlayer player, String id) {
        for (Cond c : PaliersConfig.get().allConditions()) {
            if (c.type != Cond.Type.PLACED) {
                continue;
            }
            for (PatternList group : c.groups) {
                if (group.matches(id)) {
                    if (Progression.progress(player).placed.add(id)) {
                        PaliersData.get(player.server).setDirty();
                    }
                    return;
                }
            }
        }
    }

    // ------------------------------------------------------------------ advancements

    @SubscribeEvent
    public static void onAdvancement(AdvancementEvent.AdvancementEarnEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        for (Cond c : PaliersConfig.get().allConditions()) {
            if (c.type == Cond.Type.ADVANCEMENT && c.advancements.contains(event.getAdvancement().getId())) {
                Progression.progress(player).atLeast(c.id, 1);
                PaliersData.get(player.server).setDirty();
            }
        }
    }

    // ------------------------------------------------------------------ server tick

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Scheduler.tick();
        MinecraftServer server = net.minecraftforge.server.ServerLifecycleHooks.getCurrentServer();
        if (server == null || VILLAGERS.isEmpty() || server.getTickCount() % 20 != 0) {
            return;
        }
        long now = server.overworld().getGameTime();
        Iterator<PendingVillager> it = VILLAGERS.iterator();
        while (it.hasNext()) {
            PendingVillager pending = it.next();
            if (pending.villager().isRemoved() || now > pending.until() || checkVillager(server, pending.villager(), pending.player())) {
                it.remove();
            }
        }
    }

    /** Items matching a CRAFTED condition (computed once). */
    private static final java.util.Map<String, java.util.List<net.minecraft.world.item.Item>> CRAFTED_ITEMS = new java.util.HashMap<>();

    static java.util.List<net.minecraft.world.item.Item> craftedItems(Cond c) {
        return CRAFTED_ITEMS.computeIfAbsent(c.id, k -> {
            java.util.List<net.minecraft.world.item.Item> list = new java.util.ArrayList<>();
            for (var e : net.minecraftforge.registries.ForgeRegistries.ITEMS.getEntries()) {
                if (c.patterns.matches(e.getKey().location())) {
                    list.add(e.getValue());
                }
            }
            return list;
        });
    }

    /** Mobs matching a KILL condition (computed once). */
    private static final java.util.Map<String, java.util.List<net.minecraft.world.entity.EntityType<?>>> KILL_TYPES = new java.util.HashMap<>();

    static java.util.List<net.minecraft.world.entity.EntityType<?>> entityTypes(Cond c) {
        return KILL_TYPES.computeIfAbsent(c.id, k -> {
            java.util.List<net.minecraft.world.entity.EntityType<?>> list = new java.util.ArrayList<>();
            for (net.minecraft.world.entity.EntityType<?> type : net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValues()) {
                if (c.patterns.matches(Ids.of(type))) {
                    list.add(type);
                }
            }
            return list;
        });
    }

    /** One line of a KILL_EACH condition: the mobs that tick it (male, female...), and its name. */
    record Prey(String key, java.util.Set<net.minecraft.world.entity.EntityType<?>> types, String nameKey) {
    }

    private static final java.util.Map<String, java.util.List<Prey>> PREYS = new java.util.concurrent.ConcurrentHashMap<>();

    static java.util.List<Prey> preys(Cond c) {
        return PREYS.computeIfAbsent(c.id, k -> {
            java.util.List<Prey> list = new java.util.ArrayList<>();
            for (dev.behemoon.paliers.config.PatternList group : c.groups) {
                java.util.Set<net.minecraft.world.entity.EntityType<?>> types = new java.util.LinkedHashSet<>();
                String name = null;
                for (net.minecraft.world.entity.EntityType<?> type : net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValues()) {
                    String id = Ids.of(type);
                    if (group.matches(id)) {
                        types.add(type);
                        // the plain name when the group starts with it ("Valcorne", not "Valcorne femelle")
                        if (name == null || id.equals(group.sources().get(0))) {
                            name = type.getDescriptionId();
                        }
                    }
                }
                if (!types.isEmpty()) {
                    list.add(new Prey(group.sources().get(0), types, name));
                }
            }
            return list;
        });
    }

    public static void clear() {
        PREYS.clear();
        VILLAGERS.clear();
        CRAFTED_ITEMS.clear();
        KILL_TYPES.clear();
        Places.clear();
        Harvest.clear();
        Trades.clear();
    }
}
