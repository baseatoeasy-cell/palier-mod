package dev.behemoon.paliers.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.config.PatternList;
import dev.behemoon.paliers.logic.Menus;
import dev.behemoon.paliers.logic.MobLevels;
import dev.behemoon.paliers.logic.Progression;
import dev.behemoon.paliers.net.MenuPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.attributes.DefaultAttributes;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * /paliers                     your tier and what the next one asks
 * /paliers menu                opens the tier menu
 * /paliers info &lt;player&gt;       (op) another player's tier
 * /paliers set &lt;player&gt; &lt;0-5&gt;  (op) sets a tier, and every Just Leveling skill at its level
 * /paliers verifier            (op) ids of the config that match nothing in this pack
 * /paliers candidats           (op) strong mobs (150+ health) not treated as bosses
 * /paliers jlf                 (op) checks Just Leveling's lock list and recomputes the modded gear per tier
 * /paliers reload              (op) reads config/paliers/paliers.json again
 */
public final class PaliersCommand {

    private PaliersCommand() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("paliers")
                .executes(ctx -> info(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                .then(Commands.literal("menu").executes(ctx -> {
                    Menus.send(ctx.getSource().getPlayerOrException(), MenuPacket.MODE_VIEW, "");
                    return 1;
                }))
                .then(Commands.literal("info")
                        .executes(ctx -> info(ctx.getSource(), ctx.getSource().getPlayerOrException()))
                        .then(Commands.argument("player", EntityArgument.player()).requires(s -> s.hasPermission(2))
                                .executes(ctx -> info(ctx.getSource(), EntityArgument.getPlayer(ctx, "player")))))
                .then(Commands.literal("set").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("palier", IntegerArgumentType.integer(0, Tier.MAX))
                                        .executes(PaliersCommand::set))))
                .then(Commands.literal("valider").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("condition", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests(PaliersCommand::suggestConditions).executes(ctx -> force(ctx, true)))))
                .then(Commands.literal("annuler").requires(s -> s.hasPermission(2))
                        .then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("condition", com.mojang.brigadier.arguments.StringArgumentType.word())
                                        .suggests(PaliersCommand::suggestConditions).executes(ctx -> force(ctx, false)))))
                .then(Commands.literal("verifier").requires(s -> s.hasPermission(2)).executes(ctx -> verify(ctx.getSource())))
                .then(Commands.literal("quetes").requires(s -> s.hasPermission(2)).executes(ctx -> QuestCheck.run(ctx.getSource())))
                .then(Commands.literal("exporter").requires(s -> s.hasPermission(2)).executes(ctx -> Export.run(ctx.getSource())))
                .then(Commands.literal("candidats").requires(s -> s.hasPermission(2)).executes(ctx -> candidates(ctx.getSource())))
                .then(Commands.literal("jlf").requires(s -> s.hasPermission(2)).executes(ctx -> jlf(ctx.getSource())))
                .then(Commands.literal("reload").requires(s -> s.hasPermission(2)).executes(ctx -> {
                    String result = PaliersConfig.reload();
                    dev.behemoon.paliers.logic.Tracking.clear();
                    dev.behemoon.paliers.logic.Availability.check(ctx.getSource().getServer());
                    dev.behemoon.paliers.logic.GearGate.rebuild(PaliersConfig.get().jlfAutoFix);
                    dev.behemoon.paliers.logic.GearGate.syncAll(ctx.getSource().getServer());
                    dev.behemoon.paliers.display.TierBadges.refreshAll();
                    ctx.getSource().sendSuccess(() -> Component.translatable("paliers.cmd.reload", result), true);
                    return 1;
                })));
    }

    private static int info(CommandSourceStack source, ServerPlayer player) {
        for (Component line : Progression.describe(player)) {
            source.sendSuccess(() -> line, false);
        }
        return 1;
    }

    private static int set(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
        int tier = IntegerArgumentType.getInteger(ctx, "palier");
        if (tier < Tier.ASCENDANT) {
            // the journey can be made again: a Legend with every condition met would become Ascendant at once otherwise
            Progression.progress(player).arrivedBehemoon = false;
        }
        // conditions validated by hand for the tiers above are taken back: the climb can be tested again
        for (int above = tier + 1; above <= Tier.MAX; above++) {
            for (Cond c : PaliersConfig.get().conditions(above)) {
                Progression.progress(player).forced.remove(c.id);
            }
        }
        Progression.setTier(player, tier, true);
        ctx.getSource().sendSuccess(() -> Component.translatable("paliers.cmd.set", player.getDisplayName(), Tier.name(tier)), true);
        // the skills follow, or the gear of the tier would stay locked
        int skills = dev.behemoon.paliers.compat.JustLeveling.levelAll(player, tier);
        if (skills > 0) {
            ctx.getSource().sendSuccess(() -> Component.translatable("paliers.cmd.set_skills", skills), false);
        }
        return 1;
    }

    /** Conditions of the tier after the player's own, and "tout" for all of them. */
    private static java.util.concurrent.CompletableFuture<com.mojang.brigadier.suggestion.Suggestions> suggestConditions(
            CommandContext<CommandSourceStack> ctx, com.mojang.brigadier.suggestion.SuggestionsBuilder builder) {
        List<String> ids = new ArrayList<>();
        ids.add("tout");
        for (Cond c : PaliersConfig.get().allConditions()) {
            ids.add(c.id);
        }
        return net.minecraft.commands.SharedSuggestionProvider.suggest(ids, builder);
    }

    /** /paliers valider | annuler: marks a condition as met by hand (tests, or a player stuck), or takes it back. */
    private static int force(CommandContext<CommandSourceStack> ctx, boolean on) throws CommandSyntaxException {
        ServerPlayer player = EntityArgument.getPlayer(ctx, "player");
        String which = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "condition");
        dev.behemoon.paliers.data.PlayerProgress p = Progression.progress(player);
        List<Cond> conds = new ArrayList<>();
        if (which.equals("tout")) {
            // everything the next tier asks, except what must truly be lived: the final dragon and the journey
            for (Cond c : PaliersConfig.get().conditions(p.tier + 1)) {
                if (!c.isFinal && c.type != Cond.Type.ARRIVAL) {
                    conds.add(c);
                }
            }
        } else {
            for (Cond c : PaliersConfig.get().allConditions()) {
                if (c.id.equals(which)) {
                    conds.add(c);
                }
            }
        }
        if (conds.isEmpty()) {
            ctx.getSource().sendFailure(Component.translatable("paliers.cmd.force_unknown", which));
            return 0;
        }
        for (Cond c : conds) {
            if (on) {
                p.forced.add(c.id);
            } else {
                p.forced.remove(c.id);
            }
        }
        Progression.data(player.server).setDirty();
        ctx.getSource().sendSuccess(() -> Component.translatable(on ? "paliers.cmd.forced" : "paliers.cmd.unforced", conds.size(),
                player.getDisplayName()), true);
        return conds.size();
    }

    // ------------------------------------------------------------------ Just Leveling

    private static int jlf(CommandSourceStack source) {
        dev.behemoon.paliers.logic.GearGate.Report report = dev.behemoon.paliers.logic.GearGate.rebuild(true);
        dev.behemoon.paliers.logic.GearGate.syncAll(source.getServer());
        dev.behemoon.paliers.compat.JustLeveling.Prep jlf = report.jlf();
        if (!jlf.ok()) {
            source.sendFailure(Component.translatable("paliers.cmd.jlf_error", jlf.error()));
        } else {
            source.sendSuccess(() -> Component.translatable("paliers.cmd.jlf_list_ok", jlf.after(),
                            dev.behemoon.paliers.compat.JustLeveling.CLIENT_LIMIT)
                    .withStyle(ChatFormatting.GREEN), true);
            if (jlf.legacyRemoved() > 0 || jlf.lowered() > 0 || jlf.trimmed() > 0) {
                source.sendSuccess(() -> Component.translatable("paliers.cmd.jlf_fixed", jlf.before(), jlf.after(),
                                jlf.legacyRemoved(), jlf.lowered(), jlf.trimmed())
                        .withStyle(ChatFormatting.YELLOW), false);
            }
        }
        net.minecraft.network.chat.MutableComponent tiers = Component.empty();
        for (int t = 0; t < report.byTier().length; t++) {
            if (report.byTier()[t] > 0) {
                tiers.append("  ").append(Tier.name(t)).append(" : " + report.byTier()[t]);
            }
        }
        source.sendSuccess(() -> Component.translatable("paliers.cmd.gear_done", report.scanned(), report.gated(), tiers)
                .withStyle(ChatFormatting.GREEN), false);
        if (report.jlfItems() > 0) {
            source.sendSuccess(() -> Component.translatable("paliers.cmd.gear_jlf", report.jlfItems())
                    .withStyle(ChatFormatting.GREEN), false);
        }
        if (report.listFile() != null) {
            source.sendSuccess(() -> Component.translatable("paliers.cmd.gear_list", "config/paliers/" + report.listFile().getFileName())
                    .withStyle(ChatFormatting.GRAY), false);
        }
        return report.gated();
    }

    // ------------------------------------------------------------------ verifier

    private static int verify(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        PaliersConfig cfg = PaliersConfig.get();
        Set<String> items = ForgeRegistries.ITEMS.getKeys().stream().map(ResourceLocation::toString).collect(Collectors.toSet());
        Set<String> blocks = ForgeRegistries.BLOCKS.getKeys().stream().map(ResourceLocation::toString).collect(Collectors.toSet());
        Set<String> entities = ForgeRegistries.ENTITY_TYPES.getKeys().stream().map(ResourceLocation::toString).collect(Collectors.toSet());
        Set<String> biomes = server.registryAccess().registryOrThrow(Registries.BIOME).keySet().stream()
                .map(ResourceLocation::toString).collect(Collectors.toSet());
        Set<String> dims = new java.util.HashSet<>();
        for (ResourceKey<Level> key : server.levelKeys()) {
            dims.add(key.location().toString());
        }
        List<Component> problems = new ArrayList<>();

        dev.behemoon.paliers.logic.Availability.check(server);
        for (Cond c : cfg.writtenConditions()) {
            switch (c.type) {
                case KILL, TAMED, BRED, TRADED, PET_VALUE, RIDDEN -> check(problems, c.id, "entity", c.patterns, entities);
                case CRAFTED, VARIANTS -> check(problems, c.id, "item", c.patterns, items);
                case PROFESSIONS -> {
                    java.util.List<String> asked = dev.behemoon.paliers.logic.Trades.requiredProfessions(c);
                    source.sendSuccess(() -> Component.translatable("paliers.cmd.verify_professions", asked.size(), String.join(", ", asked))
                            .withStyle(ChatFormatting.GRAY), false);
                    java.util.List<String> none = dev.behemoon.paliers.logic.Trades.professionsWithoutTrades();
                    if (!none.isEmpty()) {
                        source.sendSuccess(() -> Component.translatable("paliers.cmd.verify_professions_none", String.join(", ", none))
                                .withStyle(ChatFormatting.GRAY), false);
                    }
                }
                case BIOME -> check(problems, c.id, "biome", c.patterns, biomes);
                case ITEMS -> {
                    for (List<PatternList> set : c.sets) {
                        for (PatternList part : set) {
                            check(problems, c.id, "item", part, items);
                        }
                    }
                }
                case PLACED -> {
                    for (PatternList group : c.groups) {
                        Set<String> both = new java.util.HashSet<>(items);
                        both.addAll(blocks);
                        check(problems, c.id, "item", group, both);
                    }
                }
                case KILL_EACH -> {
                    for (PatternList group : c.groups) {
                        check(problems, c.id, "entity", group, entities);
                    }
                }
                case MASTERS -> {
                    if (dev.behemoon.paliers.logic.Trades.listedProfessions(c).isEmpty()) {
                        problems.add(problem(c.id, "profession", String.join(", ", c.patterns.sources())));
                    }
                }
                case NEARBY_BLOCKS -> {
                    for (PatternList group : c.groups) {
                        check(problems, c.id, "block", group, blocks);
                    }
                }
                case GOLEM -> {
                    if (!entities.contains(c.entity)) {
                        problems.add(problem(c.id, "entity", c.entity));
                    }
                }
                case ADVANCEMENT -> {
                    for (ResourceLocation id : c.advancements) {
                        if (server.getAdvancements().getAdvancement(id) == null) {
                            problems.add(problem(c.id, "advancement", id.toString()));
                        }
                    }
                }
                case DIMENSIONS -> {
                    for (String dim : c.required) {
                        if (!dims.contains(dim)) {
                            problems.add(problem(c.id, "dimension", dim));
                        }
                    }
                }
                case FISHED -> {
                    for (String dim : c.perDimension.keySet()) {
                        if (!dims.contains(dim)) {
                            problems.add(problem(c.id, "dimension", dim));
                        }
                    }
                }
                default -> {
                }
            }
        }
        for (String dim : cfg.countedDimensions) {
            if (!dims.contains(dim)) {
                problems.add(problem("dimensions.counted", "dimension", dim));
            }
        }
        check(problems, "bosses.entities", "entity", cfg.bossEntities, entities);
        check(problems, "levels.extra_entities", "entity", cfg.extraEntities, entities);
        check(problems, "levels.excluded_entities", "entity", cfg.excludedEntities, entities);
        check(problems, "moons.advanced_seals", "item", cfg.advancedSeals, items);
        check(problems, "boss_seals.blocks", "block", cfg.bossSeals, blocks);

        int asked = cfg.allConditions().size();
        if (cfg.impossible().isEmpty()) {
            source.sendSuccess(() -> Component.translatable("paliers.cmd.verify_all_possible", asked).withStyle(ChatFormatting.GREEN), false);
        } else {
            source.sendSuccess(() -> Component.translatable("paliers.cmd.verify_impossible", cfg.impossible().size(), String.join(", ", cfg.impossible()))
                    .withStyle(ChatFormatting.RED), false);
        }

        if (problems.isEmpty()) {
            source.sendSuccess(() -> Component.translatable("paliers.cmd.verify_ok").withStyle(ChatFormatting.GREEN), false);
        } else {
            source.sendSuccess(() -> Component.translatable("paliers.cmd.verify_problems", problems.size()).withStyle(ChatFormatting.GOLD), false);
            for (Component line : problems) {
                source.sendSuccess(() -> line, false);
            }
        }
        // Dimensions of the pack that are neither counted nor excluded: they count for the "N dimensions" conditions.
        for (String dim : dims) {
            if (cfg.countsDimension(dim) && !cfg.countedDimensions.contains(dim)) {
                source.sendSuccess(() -> Component.translatable("paliers.cmd.verify_extra_dim", dim).withStyle(ChatFormatting.GRAY), false);
            }
        }
        return problems.size();
    }

    private static void check(List<Component> problems, String where, String kind, PatternList patterns, Collection<String> ids) {
        for (PatternList single : patterns.split()) {
            boolean found = false;
            for (String id : ids) {
                if (single.matches(id)) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                problems.add(problem(where, kind, single.sources().get(0)));
            }
        }
    }

    private static Component problem(String where, String kind, String id) {
        return Component.literal(" ✘ ").withStyle(ChatFormatting.RED)
                .append(Component.literal(id).withStyle(ChatFormatting.WHITE))
                .append(Component.literal("  (" + kind + ", " + where + ")").withStyle(ChatFormatting.DARK_GRAY));
    }

    // ------------------------------------------------------------------ candidats

    @SuppressWarnings("unchecked")
    private static int candidates(CommandSourceStack source) {
        List<String> lines = new ArrayList<>();
        for (EntityType<?> type : ForgeRegistries.ENTITY_TYPES.getValues()) {
            try {
                if (!DefaultAttributes.hasSupplier(type)) {
                    continue;
                }
                AttributeSupplier supplier = DefaultAttributes.getSupplier((EntityType<? extends LivingEntity>) type);
                double health = supplier.getBaseValue(Attributes.MAX_HEALTH);
                if (health < 150.0) {
                    continue;
                }
                String id = String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(type));
                boolean boss = type.is(net.minecraftforge.common.Tags.EntityTypes.BOSSES) || PaliersConfig.get().bossEntities.matches(id);
                if (!boss) {
                    lines.add(String.format("%s (%.0f)", id, health));
                }
            } catch (Throwable ignored) {
                // no health attribute
            }
        }
        lines.sort(String::compareTo);
        source.sendSuccess(() -> Component.translatable("paliers.cmd.candidates", lines.size()).withStyle(ChatFormatting.GOLD), false);
        // the whole list goes to a file (too long for the chat)
        try {
            java.nio.file.Path file = net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("paliers").resolve("candidats.txt");
            java.nio.file.Files.createDirectories(file.getParent());
            List<String> out = new ArrayList<>();
            out.add("Mobs de 150 PV ou plus qui ne sont pas traites en boss (" + lines.size() + "). Entre parentheses : PV de base.");
            out.add("Pour en faire des boss : les ajouter a \"bosses\" > \"entities\" dans paliers.json.");
            out.add("");
            out.addAll(lines);
            java.nio.file.Files.write(file, out, java.nio.charset.StandardCharsets.UTF_8);
            source.sendSuccess(() -> Component.translatable("paliers.cmd.candidates_file", "config/paliers/candidats.txt")
                    .withStyle(ChatFormatting.GREEN), false);
        } catch (Exception e) {
            source.sendFailure(Component.literal(e.toString()));
        }
        for (int i = 0; i < Math.min(15, lines.size()); i++) {
            String line = lines.get(i);
            source.sendSuccess(() -> Component.literal(" - " + line).withStyle(ChatFormatting.GRAY), false);
        }
        return lines.size();
    }

    @SuppressWarnings("unused")
    private static boolean isBoss(LivingEntity entity) {
        return MobLevels.isBoss(entity, String.valueOf(ForgeRegistries.ENTITY_TYPES.getKey(entity.getType())));
    }
}
