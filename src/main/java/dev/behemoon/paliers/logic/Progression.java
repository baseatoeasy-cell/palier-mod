package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.compat.Majrusz;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.config.PatternList;
import dev.behemoon.paliers.data.PaliersData;
import dev.behemoon.paliers.data.PlayerProgress;
import dev.behemoon.paliers.net.MenuPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** Reading the journal: condition progress, readiness, and tier changes. */
public final class Progression {

    private static final String[] SLOT_KEYS = {"head", "chest", "legs", "feet"};
    private static final Map<String, String> ITEM_NAME_CACHE = new HashMap<>();

    private Progression() {
    }

    // ------------------------------------------------------------------ access

    public static PaliersData data(MinecraftServer server) {
        return PaliersData.get(server);
    }

    public static PlayerProgress progress(ServerPlayer player) {
        return PaliersData.get(player.server).of(player.getUUID());
    }

    public static int tier(ServerPlayer player) {
        return progress(player).tier;
    }

    /** Tier of any player, online or not (-1 if unknown). */
    public static int tierOf(MinecraftServer server, UUID id) {
        PlayerProgress p = PaliersData.get(server).peek(id);
        return p == null ? -1 : p.tier;
    }

    public static boolean anyOnlineAtLeast(MinecraftServer server, int tier) {
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (tier(player) >= tier) {
                return true;
            }
        }
        return false;
    }

    // ------------------------------------------------------------------ conditions

    public static MenuPacket.CondView view(PlayerProgress p, Cond c) {
        MenuPacket.CondView v = read(p, c);
        if (v.done() || !p.forced.contains(c.id)) {
            return v;
        }
        // validated by an operator
        List<MenuPacket.Detail> details = new ArrayList<>();
        for (MenuPacket.Detail d : v.details()) {
            details.add(new MenuPacket.Detail(d.key(), d.fallback(), d.target(), d.target(), true, d.unit()));
        }
        return new MenuPacket.CondView(v.id(), v.key(), v.fallback(), v.target(), v.target(), true, v.isFinal(), details);
    }

    private static MenuPacket.CondView read(PlayerProgress p, Cond c) {
        PaliersConfig cfg = PaliersConfig.get();
        List<MenuPacket.Detail> details = new ArrayList<>();
        int cur;
        int target;
        boolean done;
        switch (c.type) {
            case KILLS -> {
                cur = (int) Math.min(p.kills, Integer.MAX_VALUE);
                target = c.count;
                done = cur >= target;
            }
            case KILL, TAMED, GOLEM, BRED, STAT, PET_VALUE, HARVESTED -> {
                cur = Math.min(p.counter(c.id), c.count);
                target = c.count;
                done = cur >= target;
            }
            case CRAFTED -> {
                cur = Math.min(p.counter(c.id), c.count);
                if (c.orCarried && anyMatch(p.seen, c.patterns)) {
                    cur = c.count;
                }
                target = c.count;
                done = cur >= target;
            }
            case STRUCTURES, VARIANTS -> {
                cur = Math.min(p.distinctCount(c.id), c.count);
                target = c.count;
                done = cur >= target;
            }
            case ARRIVAL -> {
                cur = p.arrivedBehemoon ? 1 : 0;
                target = 1;
                done = p.arrivedBehemoon;
            }
            case TRADED -> {
                cur = Math.min(1, p.counter(c.id));
                target = 1;
                done = cur >= 1;
            }
            case PROFESSIONS -> {
                List<String> asked = Trades.requiredProfessions(c);
                cur = 0;
                for (String prof : asked) {
                    boolean ok = p.professions.contains(prof);
                    if (ok) {
                        cur++;
                    }
                    String path = prof.substring(prof.indexOf(':') + 1);
                    details.add(new MenuPacket.Detail(Trades.professionKey(prof), path, 0, 0, ok, ""));
                }
                target = Math.max(1, asked.size());
                done = !asked.isEmpty() && cur >= asked.size();
            }
            case MASTERS -> {
                List<String> asked = Trades.listedProfessions(c);
                java.util.Set<String> met = p.distinct.getOrDefault(c.id, java.util.Set.of());
                cur = 0;
                for (String prof : asked) {
                    boolean ok = met.contains(prof);
                    if (ok) {
                        cur++;
                    }
                    details.add(new MenuPacket.Detail(Trades.professionKey(prof), prof.substring(prof.indexOf(':') + 1), 0, 0, ok, ""));
                }
                target = Math.max(1, asked.size());
                done = !asked.isEmpty() && cur >= asked.size();
            }
            case KILL_EACH -> {
                java.util.Set<String> met = p.distinct.getOrDefault(c.id, java.util.Set.of());
                cur = 0;
                target = 0;
                for (Tracking.Prey prey : Tracking.preys(c)) {
                    boolean ok = met.contains(prey.key());
                    if (ok) {
                        cur++;
                    }
                    target++;
                    details.add(new MenuPacket.Detail(prey.nameKey(), prey.key(), 0, 0, ok, ""));
                }
                done = target > 0 && cur >= target;
                target = Math.max(1, target);
            }
            case ADVANCEMENT, VILLAGER_MASTER, BIOME, NEARBY_BLOCKS, RIDDEN -> {
                boolean several = c.type == Cond.Type.BIOME && c.count > 1;
                target = several ? c.count : 1;
                cur = Math.min(target, several ? p.distinctCount(c.id) : p.counter(c.id));
                done = cur >= target;
            }
            case ARMOR -> {
                cur = 0;
                target = 4;
                for (int i = 0; i < 4; i++) {
                    boolean ok = p.armor[i] >= c.minDefense[i];
                    if (ok) {
                        cur++;
                    }
                    details.add(new MenuPacket.Detail("paliers.slot." + SLOT_KEYS[i], SLOT_KEYS[i],
                            Math.min(p.armor[i], c.minDefense[i]), c.minDefense[i], ok, "paliers.menu.armor_points"));
                }
                done = cur >= 4;
            }
            case ITEMS -> {
                int bestIndex = 0;
                int bestMet = 0;
                double bestRatio = -1;
                for (int s = 0; s < c.sets.size(); s++) {
                    int met = 0;
                    for (PatternList part : c.sets.get(s)) {
                        if (anyMatch(p.seen, part)) {
                            met++;
                        }
                    }
                    double ratio = met / (double) c.sets.get(s).size();
                    if (ratio > bestRatio) {
                        bestRatio = ratio;
                        bestIndex = s;
                        bestMet = met;
                    }
                }
                List<PatternList> set = c.sets.isEmpty() ? List.of() : c.sets.get(bestIndex);
                cur = bestMet;
                target = Math.max(1, set.size());
                done = !set.isEmpty() && bestMet >= set.size();
                if (set.size() > 1) {
                    for (int i = 0; i < set.size(); i++) {
                        PatternList part = set.get(i);
                        details.add(new MenuPacket.Detail(partName(c, i, set.size(), part), part.sources().get(0), 0, 0, anyMatch(p.seen, part), ""));
                    }
                }
            }
            case DIMENSIONS -> {
                int visited = 0;
                for (String dim : p.dims) {
                    if (cfg.countsDimension(dim)) {
                        visited++;
                    }
                }
                boolean requiredOk = true;
                if (c.all) {
                    cur = 0;
                    for (String dim : cfg.countedDimensions) {
                        boolean ok = p.dims.contains(dim);
                        if (ok) {
                            cur++;
                        }
                        details.add(dimensionDetail(dim, ok));
                    }
                    target = cfg.countedDimensions.size();
                    done = cur >= target;
                } else {
                    for (String dim : c.required) {
                        boolean ok = p.dims.contains(dim);
                        requiredOk &= ok;
                        details.add(dimensionDetail(dim, ok));
                    }
                    target = c.count;
                    cur = Math.min(visited, target);
                    done = visited >= target && requiredOk;
                }
            }
            case ENCHANTED -> {
                cur = 0;
                target = c.categories.size();
                for (String cat : c.categories) {
                    boolean ok = p.enchanted.contains(cat);
                    if (ok) {
                        cur++;
                    }
                    details.add(new MenuPacket.Detail("paliers.category." + cat, cat, 0, 0, ok, ""));
                }
                done = cur >= target;
            }
            case FISHED -> {
                cur = 0;
                target = 0;
                done = true;
                for (Map.Entry<String, Integer> e : c.perDimension.entrySet()) {
                    int caught = p.fish.getOrDefault(e.getKey(), 0);
                    int need = e.getValue();
                    cur += Math.min(caught, need);
                    target += need;
                    done &= caught >= need;
                    MenuPacket.Detail dim = dimensionDetail(e.getKey(), caught >= need);
                    details.add(new MenuPacket.Detail(dim.key(), dim.fallback(), Math.min(caught, need), need, caught >= need, "paliers.menu.fish_count"));
                }
            }
            case PLACED -> {
                cur = 0;
                target = c.groups.size();
                for (PatternList group : c.groups) {
                    boolean ok = anyMatch(p.placed, group);
                    if (ok) {
                        cur++;
                    }
                    details.add(new MenuPacket.Detail(partName(c, details.size(), c.groups.size(), group), group.sources().isEmpty() ? "?" : group.sources().get(0), 0, 0, ok, ""));
                }
                done = cur >= target;
            }
            default -> {
                cur = 0;
                target = 1;
                done = false;
            }
        }
        String fallback = c.label != null ? c.label : c.id;
        return new MenuPacket.CondView(c.id, c.labelKey(), fallback, cur, target, done, c.isFinal, details);
    }

    public static boolean isDone(PlayerProgress p, Cond c) {
        return view(p, c).done();
    }

    /** Every condition of the tier is met (the final one only if includeFinal). */
    public static boolean conditionsMet(PlayerProgress p, int tier, boolean includeFinal) {
        for (Cond c : PaliersConfig.get().conditions(tier)) {
            if (c.isFinal && !includeFinal) {
                continue;
            }
            if (!isDone(p, c)) {
                return false;
            }
        }
        return true;
    }

    /** 1.10.0: {met, asked} of the Ascendant tier, the journey to Behemoon left out (it is the last step). */
    public static int[] beforeJourney(PlayerProgress p) {
        int met = 0;
        int asked = 0;
        for (Cond c : PaliersConfig.get().conditions(Tier.ASCENDANT)) {
            if (c.type == Cond.Type.ARRIVAL) {
                continue;
            }
            asked++;
            if (isDone(p, c)) {
                met++;
            }
        }
        return new int[]{met, asked};
    }

    /** 1.10.0 (Alexandre): a Legend may only leave for Behemoon once every other trial of the Ascendant is behind them. */
    public static boolean mayJourney(PlayerProgress p) {
        if (p.tier >= Tier.ASCENDANT) {
            return true;
        }
        int[] count = beforeJourney(p);
        return p.tier == Tier.LEGENDE && count[0] >= count[1];
    }

    /** The "I am ready" button can be used for the next tier. */
    public static boolean readyForMenu(PlayerProgress p) {
        PaliersConfig cfg = PaliersConfig.get();
        int next = p.tier + 1;
        if (next > Tier.MAX || cfg.isLocked(next) || next == cfg.endTier || Tier.isEvent(next)) {
            return false;
        }
        return conditionsMet(p, next, true);
    }

    /** The End door is open: the player is just below the door tier and met all its other conditions. */
    public static boolean doorOpen(PlayerProgress p) {
        PaliersConfig cfg = PaliersConfig.get();
        return p.tier == cfg.endTier - 1 && conditionsMet(p, cfg.endTier, false);
    }

    static boolean anyMatch(Iterable<String> ids, PatternList patterns) {
        for (String id : ids) {
            if (patterns.matches(id)) {
                return true;
            }
        }
        return false;
    }

    private static String partName(Cond c, int index, int parts, PatternList patterns) {
        return c.names.size() == parts ? c.names.get(index) : itemNameKey(patterns);
    }

    /** Translation key of the first registered item matching the pattern (its in-game name). */
    static String itemNameKey(PatternList patterns) {
        String source = patterns.sources().isEmpty() ? "" : patterns.sources().get(0);
        synchronized (ITEM_NAME_CACHE) {
            return ITEM_NAME_CACHE.computeIfAbsent(source, s -> {
                for (Map.Entry<net.minecraft.resources.ResourceKey<Item>, Item> e : ForgeRegistries.ITEMS.getEntries()) {
                    if (patterns.matches(e.getKey().location())) {
                        return e.getValue().getDescriptionId();
                    }
                }
                return "paliers.unknown";
            });
        }
    }

    static MenuPacket.Detail dimensionDetail(String dim, boolean ok) {
        return new MenuPacket.Detail(dimensionKey(dim), prettyId(dim), 0, 0, ok, "");
    }

    public static String dimensionKey(String dim) {
        return "paliers.dim." + dim.replace(':', '.');
    }

    public static String prettyId(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        path = path.replace('_', ' ').replace('/', ' ');
        return path.isEmpty() ? id : Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }

    // ------------------------------------------------------------------ changes

    /** Checks readiness and tells the player once per tier. */
    public static void refresh(ServerPlayer player) {
        PlayerProgress p = progress(player);
        int next = p.tier + 1;
        noticeConditions(player, p, next);
        if (AstralTiers.tryAscend(player, p) || AstralTiers.tryHero(player, p)) {
            return;
        }
        if (p.readyNotified == next) {
            return;
        }
        if (readyForMenu(p)) {
            p.readyNotified = next;
            data(player.server).setDirty();
            player.sendSystemMessage(Component.translatable("paliers.msg.ready", Tier.name(next),
                    Component.keybind("key.paliers.open").withStyle(ChatFormatting.YELLOW)));
            player.playNotifySound(SoundEvents.PLAYER_LEVELUP, SoundSource.MASTER, 0.8F, 0.8F);
        } else if (doorOpen(p)) {
            p.readyNotified = next;
            data(player.server).setDirty();
            player.sendSystemMessage(Component.translatable("paliers.msg.door_open", Tier.name(next)));
            player.playNotifySound(SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.MASTER, 1.0F, 0.7F);
        }
    }

    /** Sets the player's tier (menu, End door, or command) and applies everything that follows. */
    public static void setTier(ServerPlayer player, int tier, boolean announce) {
        PlayerProgress p = progress(player);
        int old = p.tier;
        p.tier = Tier.clamp(tier);
        p.readyNotified = -1;
        if (p.tier < PaliersConfig.get().endTier) {
            p.endConsent = p.endConsent && p.tier == PaliersConfig.get().endTier - 1;
        }
        data(player.server).setDirty();
        Majrusz.sync(player, p.tier);
        MobLevels.refreshOwned(player.server, player.getUUID());
        GearGate.sync(player, false);
        dev.behemoon.paliers.display.TierBadges.refresh(player);
        dev.behemoon.paliers.display.TierAdvancements.sync(player);
        dev.behemoon.paliers.display.ConditionAdvancements.sync(player, p, true);
        p.noticedTier = -1;
        if (announce && p.tier > old) {
            Component name = Tier.name(p.tier);
            // 1.5.3: the chat line comes from the tier's advancement (display/TierAnnounce)
            player.connection.send(new ClientboundSetTitlesAnimationPacket(10, 70, 20));
            player.connection.send(new ClientboundSetTitleTextPacket(name.copy().withStyle(ChatFormatting.BOLD)));
            player.connection.send(new ClientboundSetSubtitleTextPacket(Component.translatable("paliers.msg.promoted_subtitle")));
            if (PaliersConfig.get().celebration) {
                dev.behemoon.paliers.display.Celebration.play(player, p.tier);
            } else {
                player.playNotifySound(SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.MASTER, 1.0F, 1.0F);
            }
            // no menu here: the fanfare plays in full (the menu stays on the P key)
        }
    }

    /**
     * Action bar notice when a condition of the next tier gets met: "✔ Condition remplie : ... (7/11)".
     * The first check after a login or a tier change only remembers what is already done.
     */
    static void noticeConditions(ServerPlayer player, PlayerProgress p, int next) {
        PaliersConfig cfg = PaliersConfig.get();
        if (next > Tier.MAX || cfg.isLocked(next)) {
            return;
        }
        List<Cond> conds = cfg.conditions(next);
        if (conds.isEmpty()) {
            return;
        }
        java.util.Set<String> done = new java.util.HashSet<>();
        MenuPacket.CondView newest = null;
        for (Cond c : conds) {
            MenuPacket.CondView v = view(p, c);
            if (v.done()) {
                done.add(c.id);
                dev.behemoon.paliers.display.ConditionAdvancements.award(player, c.id);
                if (p.noticedTier == next && !p.noticed.contains(c.id)) {
                    newest = v;
                }
            }
        }
        boolean first = p.noticedTier != next;
        p.noticedTier = next;
        p.noticed.clear();
        p.noticed.addAll(done);
        if (first || newest == null || !cfg.conditionNotices) {
            return;
        }
        Component label = Component.translatableWithFallback(newest.key(), newest.fallback(), newest.target());
        player.displayClientMessage(Component.translatable("paliers.msg.condition_done", label, done.size(), conds.size(),
                Tier.name(next)).withStyle(ChatFormatting.GREEN), true);
        player.playNotifySound(SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.MASTER, 1.0F, 1.4F);
    }

    /** Text summary for /paliers info. */
    public static List<Component> describe(ServerPlayer player) {
        PlayerProgress p = progress(player);
        List<Component> lines = new ArrayList<>();
        lines.add(Component.translatable("paliers.info.header", player.getDisplayName(), Tier.name(p.tier)));
        int next = p.tier + 1;
        PaliersConfig cfg = PaliersConfig.get();
        if (next > Tier.MAX || cfg.isLocked(next)) {
            lines.add(Component.translatable("paliers.info.none"));
            return lines;
        }
        if (Tier.isEvent(next)) {
            lines.add(Component.translatable("paliers.info.next", Tier.name(next)));
            lines.add(Component.translatable("paliers.event." + Tier.id(next)).withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("paliers.info.next", Tier.name(next)));
        }
        for (Cond c : cfg.conditions(next)) {
            MenuPacket.CondView v = view(p, c);
            lines.add(Component.literal(v.done() ? " ✔ " : " ✘ ").withStyle(v.done() ? ChatFormatting.GREEN : ChatFormatting.RED)
                    .append(Component.translatableWithFallback(v.key(), v.fallback(), v.target()).withStyle(ChatFormatting.GRAY))
                    .append(Component.literal("  " + v.cur() + "/" + v.target()).withStyle(ChatFormatting.DARK_GRAY)));
        }
        return lines;
    }

    static String lower(String s) {
        return s.toLowerCase(Locale.ROOT);
    }

    static ResourceLocation rl(String s) {
        return ResourceLocation.tryParse(s);
    }
}
