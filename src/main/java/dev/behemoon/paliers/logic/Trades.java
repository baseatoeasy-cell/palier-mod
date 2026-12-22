package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.data.PaliersData;
import dev.behemoon.paliers.data.PlayerProgress;
import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.trading.Merchant;
import net.minecraft.world.item.trading.MerchantOffer;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Trades: with whom (entity types: villagers, dwarves, any merchant) and with which villager professions.
 * Villagers are seen through Forge's trade event; any other merchant using the trading screen is seen by
 * watching its offers being used while the screen is open.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class Trades {

    /** Per player: id of the open trading screen and the total uses of its offers. */
    private static final Map<UUID, int[]> OPEN = new HashMap<>();

    @Nullable
    private static List<String> professions;
    private static final List<String> NO_TRADES = new ArrayList<>();

    private Trades() {
    }

    /** A trade was made with this merchant. */
    public static void record(ServerPlayer player, Entity merchant) {
        PaliersData data = PaliersData.get(player.server);
        PlayerProgress p = data.of(player.getUUID());
        boolean changed = p.traded.add(EntityType.getKey(merchant.getType()).toString());
        if (merchant instanceof Villager villager) {
            ResourceLocation id = ForgeRegistries.VILLAGER_PROFESSIONS.getKey(villager.getVillagerData().getProfession());
            if (id != null) {
                changed |= p.professions.add(id.toString());
            }
        }
        if (changed) {
            data.setDirty();
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer player)
                || player instanceof FakePlayer || player.tickCount % 5 != 0) {
            return;
        }
        if (!(player.containerMenu instanceof MerchantMenu menu)) {
            if (!shop(player)) {
                OPEN.remove(player.getUUID());
            }
            return;
        }
        int uses = 0;
        for (MerchantOffer offer : menu.getOffers()) {
            uses += offer.getUses();
        }
        int[] last = OPEN.put(player.getUUID(), new int[]{menu.containerId, uses});
        if (last != null && last[0] == menu.containerId && uses > last[1]) {
            Entity merchant = findMerchant(player);
            if (merchant != null) {
                record(player, merchant);
            }
        }
    }

    /**
     * Shops with their own screen (Dwarf's Tyranny: reputation instead of emeralds). Their menu counts purchase
     * results ("feedback sequence", code 1 or 2 = bought) and knows the seller. Read by reflection.
     */
    private static boolean shop(ServerPlayer player) {
        Object menu = player.containerMenu;
        java.lang.reflect.Method[] m = SHOPS.computeIfAbsent(menu.getClass(), type -> {
            try {
                return new java.lang.reflect.Method[]{type.getMethod("getPurchaseFeedbackSequence"),
                        type.getMethod("getPurchaseFeedbackCode"), type.getMethod("getSeller")};
            } catch (Throwable t) {
                return new java.lang.reflect.Method[0];
            }
        });
        if (m.length == 0) {
            return false;
        }
        try {
            int sequence = (Integer) m[0].invoke(menu);
            int id = player.containerMenu.containerId;
            int[] last = OPEN.put(player.getUUID(), new int[]{id, sequence});
            if (last != null && last[0] == id && sequence != last[1]) {
                int code = (Integer) m[1].invoke(menu);
                if ((code == 1 || code == 2) && m[2].invoke(menu) instanceof Entity seller) {
                    record(player, seller);
                }
            }
            return true;
        } catch (Throwable t) {
            return false;
        }
    }

    /** Menu class -> its purchase methods (empty: not a shop). */
    private static final Map<Class<?>, java.lang.reflect.Method[]> SHOPS = new java.util.concurrent.ConcurrentHashMap<>();

    @Nullable
    private static Entity findMerchant(ServerPlayer player) {
        for (Entity e : player.level().getEntities(player, player.getBoundingBox().inflate(12))) {
            if (e instanceof Merchant merchant && merchant.getTradingPlayer() == player) {
                return e;
            }
        }
        return null;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        OPEN.remove(event.getEntity().getUUID());
    }

    // ------------------------------------------------------------------ professions

    /** Professions asked for: every profession that has trades, except none / nitwit / the excluded ones. */
    public static List<String> requiredProfessions(Cond c) {
        if (professions == null) {
            List<String> list = new ArrayList<>();
            NO_TRADES.clear();
            for (Map.Entry<net.minecraft.resources.ResourceKey<VillagerProfession>, VillagerProfession> e
                    : ForgeRegistries.VILLAGER_PROFESSIONS.getEntries()) {
                VillagerProfession prof = e.getValue();
                String id = e.getKey().location().toString();
                if (prof == VillagerProfession.NONE || prof == VillagerProfession.NITWIT) {
                    continue;
                }
                if (!hasTrades(prof)) {
                    NO_TRADES.add(id);
                    continue;
                }
                list.add(id);
            }
            list.sort(String::compareTo);
            professions = list;
        }
        List<String> out = new ArrayList<>();
        for (String id : professions) {
            if (!c.excluded.matches(id)) {
                out.add(id);
            }
        }
        return out;
    }

    /** MASTERS: the professions with trades that the condition lists. */
    public static List<String> listedProfessions(Cond c) {
        List<String> out = new ArrayList<>();
        for (String id : requiredProfessions(c)) {
            if (c.patterns.matches(id)) {
                out.add(id);
            }
        }
        return out;
    }

    /** Professions left aside because nobody can trade with them (for /paliers verifier). */
    public static List<String> professionsWithoutTrades() {
        return NO_TRADES;
    }

    private static boolean hasTrades(VillagerProfession prof) {
        Int2ObjectMap<VillagerTrades.ItemListing[]> trades = VillagerTrades.TRADES.get(prof);
        if (trades == null) {
            return false;
        }
        for (VillagerTrades.ItemListing[] level : trades.values()) {
            if (level != null && level.length > 0) {
                return true;
            }
        }
        return false;
    }

    /** "entity.minecraft.villager.farmer", "entity.minecraft.villager.sentinelles.gunsmith"... */
    public static String professionKey(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null) {
            return id;
        }
        return "entity.minecraft.villager." + (rl.getNamespace().equals("minecraft") ? "" : rl.getNamespace() + ".") + rl.getPath();
    }

    public static void clear() {
        professions = null;
        OPEN.clear();
    }
}
