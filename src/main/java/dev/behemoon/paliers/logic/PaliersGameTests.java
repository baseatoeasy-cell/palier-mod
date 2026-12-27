package dev.behemoon.paliers.logic;

import com.google.gson.JsonParser;
import com.mojang.authlib.GameProfile;
import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.compat.Reflect;
import dev.behemoon.paliers.config.Cond;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.config.PatternList;
import dev.behemoon.paliers.data.PlayerProgress;
import dev.behemoon.paliers.net.MenuPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.locale.Language;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Wolf;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CropBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** Run with {@code ./gradlew runGameTestServer} (every push): the rules of the tiers on a real server, without the other mods. */
@GameTestHolder(Paliers.MODID)
@PrefixGameTestTemplate(false)
public final class PaliersGameTests {

    private PaliersGameTests() {
    }

    private static ServerPlayer player(GameTestHelper h, BlockPos at) {
        ServerLevel level = h.getLevel();
        ServerPlayer p = new ServerPlayer(level.getServer(), level, new GameProfile(UUID.randomUUID(), "paliers-test"));
        p.connection = new ServerGamePacketListenerImpl(level.getServer(), new Connection(PacketFlow.SERVERBOUND), p);
        p.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        BlockPos abs = h.absolutePos(at);
        p.moveTo(abs.getX() + 0.5, abs.getY(), abs.getZ() + 0.5, 0, 0);
        return p;
    }

    private static Cond cond(String id) {
        for (Cond c : PaliersConfig.get().writtenConditions()) {
            if (c.id.equals(id)) {
                return c;
            }
        }
        throw new IllegalStateException("no condition " + id);
    }

    private static Cond custom(String json) {
        return Cond.parse(JsonParser.parseString(json).getAsJsonObject(), 1);
    }

    @GameTest(template = "platform")
    public static void everyConditionReadsAndCloses(GameTestHelper h) {
        List<Cond> all = PaliersConfig.get().writtenConditions();
        h.assertTrue(all.size() == 122, "expected 122 conditions, got " + all.size());
        for (Cond c : all) {
            PlayerProgress p = new PlayerProgress();
            h.assertTrue(!Progression.isDone(p, c), c.id + " is met from the start");
            h.assertTrue(Language.getInstance().has(c.labelKey()), "no text for " + c.id);
            h.assertTrue(h.getLevel().getServer().getAdvancements().getAdvancement(
                    dev.behemoon.paliers.display.ConditionAdvancements.id(c.id)) != null, "no advancement for " + c.id);
            p.forced.add(c.id);
            PlayerProgress again = PlayerProgress.load(p.save());
            h.assertTrue(Progression.isDone(again, c), c.id + " cannot be validated");
        }
        h.succeed();
    }

    /** 1.7.0: one mob of every kind; the kinds whose mod is absent are not counted; radius credits companions. */
    @GameTest(template = "platform")
    public static void killEachKind(GameTestHelper h) {
        Cond c = custom("{\"id\":\"test_each\",\"type\":\"kill_each\",\"groups\":[[\"minecraft:cow\",\"minecraft:mooshroom\"],"
                + "[\"minecraft:pig\"],[\"absent:mob\"]]}");
        PlayerProgress p = new PlayerProgress();
        h.assertTrue(Progression.view(p, c).target() == 2, "two kinds exist here, got " + Progression.view(p, c).target());
        p.addDistinct(c.id, "minecraft:cow");
        h.assertTrue(!Progression.isDone(p, c), "one kind is not enough");
        p.addDistinct(c.id, "minecraft:pig");
        h.assertTrue(Progression.isDone(PlayerProgress.load(p.save()), c), "both kinds met");
        h.succeed();
    }

    /** 1.8.0: /paliers quetes reads the quest files the way they are written. */
    @GameTest(template = "platform")
    public static void questFilesAreRead(GameTestHelper h) {
        String snbt = "{\n\ticon: \"minecraft:stone\"\n\timage: \"item:create:cogwheel\"\n\titem: {\n\t\tCount: 1b\n\t\tid: \"ae2:drive\"\n\t}\n"
                + "\tid: \"0123456789ABCDEF\"\n\tentity: \"minecraft:wither\"\n\ttype: \"item\"\n\tadvancement: \"paliers:paliers/expert\"\n}";
        var uses = dev.behemoon.paliers.command.QuestCheck.uses(snbt);
        h.assertTrue(uses.size() == 5, "expected 5 references, got " + uses);
        h.succeed();
    }

    /** 1.7.0: a master of every listed profession. */
    @GameTest(template = "platform")
    public static void mastersOfEveryTrade(GameTestHelper h) {
        Cond c = custom("{\"id\":\"test_masters\",\"type\":\"masters\",\"patterns\":[\"minecraft:(farmer|fisherman)\"]}");
        PlayerProgress p = new PlayerProgress();
        h.assertTrue(Progression.view(p, c).target() == 2, "two trades asked, got " + Progression.view(p, c).target());
        p.addDistinct(c.id, "minecraft:farmer");
        h.assertTrue(!Progression.isDone(p, c), "one trade is not enough");
        p.addDistinct(c.id, "minecraft:fisherman");
        h.assertTrue(Progression.isDone(p, c), "both trades mastered");
        h.succeed();
    }

    /** 1.7.0: Astral Hero needs every condition, then comes by itself; never without Khar'Zuul. */
    @GameTest(template = "platform")
    public static void astralHeroNeedsEverything(GameTestHelper h) {
        ServerPlayer player = player(h, new BlockPos(1, 2, 1));
        PlayerProgress p = Progression.progress(player);
        p.tier = Tier.ASCENDANT;
        h.assertTrue(!AstralTiers.tryHero(player, p) && p.tier == Tier.ASCENDANT, "Astral Hero without the victory");
        h.succeed();
    }

    /** 1.13.0: the levels of the two last tiers, and what they give to the bosses, outside Behemoon too. */
    @GameTest(template = "platform")
    public static void astralLevelsInTheOverworld(GameTestHelper h) {
        PaliersConfig cfg = PaliersConfig.get();
        ServerPlayer player = player(h, new BlockPos(1, 2, 1));
        int before = Progression.progress(player).tier;
        h.getLevel().addNewPlayer(player); // (known to the world: the creatures look for the nearest one)
        for (int tier : new int[]{Tier.LEGENDE, Tier.ASCENDANT, Tier.HEROS_ASTRAL}) {
            Progression.progress(player).tier = tier;
            int low = 999;
            int high = 0;
            for (int i = 0; i < 40; i++) {
                net.minecraft.world.entity.monster.Zombie z = net.minecraft.world.entity.EntityType.ZOMBIE.create(h.getLevel());
                z.moveTo(h.absolutePos(new BlockPos(1, 2, 1)).getCenter());
                h.getLevel().addFreshEntity(z);
                int level = z.getPersistentData().getInt(MobLevels.TAG_LEVEL);
                low = Math.min(low, level);
                high = Math.max(high, level);
                double health = z.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).getBaseValue() * (1 + cfg.atLevel(cfg.health, tier, level));
                h.assertTrue(Math.abs(z.getMaxHealth() - health) < 1.0, "tier " + tier + ", level " + level + ": " + z.getMaxHealth() + " of health, " + health + " expected");
                if (i == 0) {
                    dev.behemoon.paliers.Paliers.LOGGER.info("[test] {}, zombie level {}: {} health, {} damage", Tier.IDS[tier], level, z.getMaxHealth(), z.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE));
                }
                z.discard();
            }
            h.assertTrue(low >= cfg.band(tier)[0] && high <= cfg.band(tier)[1], "tier " + tier + ": levels " + low + " to " + high);
            net.minecraft.world.entity.boss.wither.WitherBoss w = net.minecraft.world.entity.EntityType.WITHER.create(h.getLevel());
            w.moveTo(h.absolutePos(new BlockPos(1, 2, 1)).getCenter());
            w.setNoAi(true);
            h.getLevel().addFreshEntity(w);
            dev.behemoon.paliers.Paliers.LOGGER.info("[test] {}, zombies level {} to {}, the Wither: {} health", Tier.IDS[tier], low, high, w.getMaxHealth());
            h.assertTrue(w.getMaxHealth() >= 300 * (1 + cfg.bossHealth[tier]) - 1, "tier " + tier + ": the Wither has " + w.getMaxHealth());
            w.discard();
        }
        Progression.progress(player).tier = before;
        h.getLevel().removePlayerImmediately(player, net.minecraft.world.entity.Entity.RemovalReason.DISCARDED);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void impossibleConditionsAreNotAsked(GameTestHelper h) {
        PaliersConfig cfg = PaliersConfig.get();
        // the other mods are not here: their conditions are left aside, the game's own stay
        for (String id : List.of("aventurier_navire", "expert_capitaine", "expert_mutant", "maitre_planeur", "legende_reacteur", "ascendant_voyage")) {
            h.assertTrue(cfg.impossible().contains(id), id + " should be impossible without its mod");
        }
        for (String id : List.of("aventurier_monstres", "expert_illageurs", "expert_ocean", "maitre_warden", "maitre_dragon", "maitre_raid",
                "legende_wither", "ascendant_raids", "ascendant_recoltes", "ascendant_peche")) {
            h.assertTrue(!cfg.impossible().contains(id), id + " should be possible");
        }
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void harvest(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 2, 1));
        Cond c = cond("ascendant_recoltes");
        // apart from each other and set without neighbour updates: a fresh test world has no light yet, and wheat dies without it
        for (int x = 2; x <= 6; x += 2) {
            h.getLevel().setBlock(h.absolutePos(new BlockPos(x, 1, 2)), Blocks.FARMLAND.defaultBlockState(), 18);
            h.getLevel().setBlock(h.absolutePos(new BlockPos(x, 2, 2)), Blocks.WHEAT.defaultBlockState().setValue(CropBlock.AGE, x == 6 ? 3 : 7), 18);
        }
        h.getLevel().setBlock(h.absolutePos(new BlockPos(2, 1, 5)), Blocks.GRASS_BLOCK.defaultBlockState(), 18);
        h.getLevel().setBlock(h.absolutePos(new BlockPos(2, 2, 5)), Blocks.SWEET_BERRY_BUSH.defaultBlockState().setValue(SweetBerryBushBlock.AGE, 3), 18);
        for (int x = 2; x <= 6; x += 2) {
            h.assertTrue(h.getBlockState(new BlockPos(x, 2, 2)).is(Blocks.WHEAT), "the wheat of the test is gone at " + x);
            p.gameMode.destroyBlock(h.absolutePos(new BlockPos(x, 2, 2)));
        }
        BlockPos bush = h.absolutePos(new BlockPos(2, 2, 5));
        p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(bush), Direction.UP, bush, false));
        h.runAfterDelay(8, () -> {
            int n = Progression.progress(p).counter(c.id);
            h.assertTrue(n == 3, "2 ripe wheat + 1 berry bush = 3 harvests (not the young wheat), got " + n);
            h.succeed();
        });
    }

    @GameTest(template = "platform")
    public static void bossSealWaitsForMaster(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 2, 1));
        PaliersConfig cfg = PaliersConfig.get();
        h.assertTrue(cfg.bossSeals.matches("goldenwarden:sanctuary_seal") && cfg.bossSealTier == Tier.MAITRE, "the seal of the Golden Warden is not in the config");
        BlockPos lever = new BlockPos(3, 2, 3);
        h.setBlock(lever, Blocks.LEVER.defaultBlockState().setValue(LeverBlock.FACE, net.minecraft.world.level.block.state.properties.AttachFace.FLOOR));
        BlockPos abs = h.absolutePos(lever);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(abs), Direction.UP, abs, false);
        PatternList real = cfg.bossSeals;
        try {
            cfg.bossSeals = PatternList.of("minecraft:lever");
            Progression.progress(p).tier = Tier.EXPERT;
            p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            h.assertTrue(!h.getBlockState(lever).getValue(LeverBlock.POWERED), "the seal answered an Expert");
            Progression.progress(p).tier = Tier.MAITRE;
            p.gameMode.useItemOn(p, h.getLevel(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, hit);
            h.assertTrue(h.getBlockState(lever).getValue(LeverBlock.POWERED), "the seal stayed silent for a Master");
        } finally {
            cfg.bossSeals = real;
        }
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void pastKillsAndRaidsCount(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 2, 1));
        p.getStats().setValue(p, Stats.ENTITY_KILLED.get(EntityType.WARDEN), 1);
        p.getStats().setValue(p, Stats.CUSTOM.get(Stats.RAID_WIN), 10);
        p.getStats().setValue(p, Stats.ENTITY_KILLED.get(EntityType.VINDICATOR), 30);
        p.getStats().setValue(p, Stats.ENTITY_KILLED.get(EntityType.PILLAGER), 20);
        Tracking.scan(p, true);
        PlayerProgress prog = Progression.progress(p);
        for (String id : List.of("maitre_warden", "ascendant_raids", "expert_illageurs")) {
            h.assertTrue(Progression.isDone(prog, cond(id)), id + " did not read the statistics");
        }
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void illagersOfAnyKind(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 2, 1));
        Cond c = cond("expert_illageurs");
        for (EntityType<? extends LivingEntity> type : List.of(EntityType.PILLAGER, EntityType.EVOKER, EntityType.ZOMBIE)) {
            LivingEntity e = h.spawn(type, new BlockPos(3, 2, 3));
            e.hurt(h.getLevel().damageSources().playerAttack(p), 1000F);
        }
        int n = Progression.progress(p).counter(c.id);
        h.assertTrue(n == 2, "a pillager and an evoker, not the zombie: 2, got " + n);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void nestVariantsAndOwners(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 2, 1));
        // a nest: scorched ground and piles of coins at once
        Cond nest = custom("{\"id\":\"test_nest\",\"type\":\"nearby_blocks\",\"groups\":[[\"minecraft:raw_gold_block\"],[\"minecraft:(magma|basalt)_block\",\"minecraft:magma_block\"]],\"count\":2,\"radius\":8}");
        h.setBlock(new BlockPos(3, 2, 3), Blocks.RAW_GOLD_BLOCK);
        h.setBlock(new BlockPos(4, 2, 3), Blocks.RAW_GOLD_BLOCK);
        h.assertTrue(!Places.near(p, nest), "gold alone is not a nest");
        h.setBlock(new BlockPos(3, 2, 4), Blocks.MAGMA_BLOCK);
        h.setBlock(new BlockPos(4, 2, 4), Blocks.MAGMA_BLOCK);
        h.assertTrue(Places.near(p, nest), "the nest was not seen");
        // data models told apart, loose and inside a holder of the same mod
        Cond models = custom("{\"id\":\"test_models\",\"type\":\"variants\",\"patterns\":[\"minecraft:paper\"],\"nbt\":\"data_model.id\",\"count\":3}");
        PlayerProgress prog = new PlayerProgress();
        ItemStack a = model("hostilenetworks:zombie");
        Tracking.variants(prog, models, a);
        Tracking.variants(prog, models, a.copy());
        Tracking.variants(prog, models, model("hostilenetworks:creeper"));
        h.assertTrue(prog.distinctCount("test_models") == 2 && !Progression.isDone(prog, models), "2 different models, got " + prog.distinctCount("test_models"));
        ItemStack learner = new ItemStack(Items.BOOK);
        ListTag list = new ListTag();
        list.add(model("hostilenetworks:blaze").save(new CompoundTag()));
        CompoundTag inv = new CompoundTag();
        inv.put("Items", list);
        learner.getOrCreateTag().put("learner_inv", inv);
        Tracking.variants(prog, models, learner);
        h.assertTrue(Progression.isDone(PlayerProgress.load(prog.save()), models), "the model inside the learner was not seen");
        // owner written in the data only
        Wolf wolf = h.spawn(EntityType.WOLF, new BlockPos(5, 2, 5));
        h.assertTrue(!Reflect.ownedBy(wolf, p.getUUID()), "a wild wolf has no owner");
        wolf.setTame(true);
        wolf.setOwnerUUID(p.getUUID());
        h.assertTrue(Reflect.ownedBy(wolf, p.getUUID()) && !Reflect.ownedBy(wolf, UUID.randomUUID()), "owner of the wolf");
        h.succeed();
    }

    private static ItemStack model(String mob) {
        ItemStack stack = new ItemStack(Items.PAPER);
        stack.getOrCreateTagElement("data_model").putString("id", mob);
        return stack;
    }

    @GameTest(template = "platform")
    public static void ascendant(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 2, 1));
        PlayerProgress prog = Progression.progress(p);
        prog.tier = Tier.LEGENDE;
        AstralTiers.firstSteps(p);
        h.assertTrue(prog.tier == Tier.LEGENDE && !prog.arrivedBehemoon, "a journey made before the other trials must not count");
        h.assertTrue(!Progression.mayJourney(prog), "the light should push back a Legend with trials left");
        for (Cond c : PaliersConfig.get().conditions(Tier.ASCENDANT)) {
            if (c.type != Cond.Type.ARRIVAL) {
                prog.forced.add(c.id);
            }
        }
        Progression.refresh(p);
        h.assertTrue(prog.tier == Tier.LEGENDE, "Ascendant without the journey");
        h.assertTrue(Progression.mayJourney(prog), "every other trial is done: the light should open");
        AstralTiers.firstSteps(p);
        h.assertTrue(prog.tier == Tier.ASCENDANT, "last step made: Ascendant should come by itself, tier " + prog.tier);
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void emptyHands(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 2, 1));
        p.getInventory().add(new ItemStack(Items.WRITTEN_BOOK));
        p.getInventory().add(new ItemStack(Items.APPLE));
        h.assertTrue(Arrival.clear(p.getInventory(), PaliersConfig.get(), false) == 1, "only the books of the mods should go");
        h.assertTrue(p.getInventory().countItem(Items.APPLE) == 1, "the apple should stay");
        h.assertTrue(Arrival.clear(p.getInventory(), PaliersConfig.get(), true) == 1 && p.getInventory().isEmpty(), "a new player starts with empty hands");
        h.succeed();
    }

    /** 1.10.1: a quest book over 1 MiB forbade every world ("Invalid player data"). */
    @GameTest(template = "platform")
    public static void bigBook(GameTestHelper h) throws java.io.IOException {
        var id = new net.minecraft.resources.ResourceLocation("paliers", "probe");
        var sent = new net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket(id, new FriendlyByteBuf(Unpooled.wrappedBuffer(new byte[3_000_000])));
        FriendlyByteBuf wire = new FriendlyByteBuf(Unpooled.buffer());
        sent.write(wire);
        var received = new net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket(wire);
        h.assertTrue(received.getData().readableBytes() == 3_000_000, "a big message should travel whole");

        java.nio.file.Path ftb = java.nio.file.Files.createTempDirectory("paliers");
        java.nio.file.Path chapters = java.nio.file.Files.createDirectories(ftb.resolve("quests/chapters"));
        java.nio.file.Files.writeString(chapters.resolve("v_table.snbt"), "{}");
        java.nio.file.Files.writeString(chapters.resolve("mine.snbt"), "{}");
        h.assertTrue(dev.behemoon.paliers.compat.OldChapters.putAside(ftb) == 0, "without the new book, nothing moves");
        java.nio.file.Files.writeString(chapters.resolve("soif.snbt"), "{}");
        h.assertTrue(dev.behemoon.paliers.compat.OldChapters.putAside(ftb) == 1, "only the old chapter goes");
        h.assertTrue(java.nio.file.Files.exists(chapters.resolve("mine.snbt")) && java.nio.file.Files.exists(ftb.resolve("anciens_chapitres/v_table.snbt")),
                "a chapter made by someone else stays, the old one is kept aside");
        h.succeed();
    }

    /** 1.11.0: the text files of the mods, for the author of the quest book. */
    @GameTest(template = "platform")
    public static void exportWrites(GameTestHelper h) throws java.io.IOException {
        java.nio.file.Path folder = java.nio.file.Files.createTempDirectory("export");
        var r = dev.behemoon.paliers.command.Export.write(folder);
        h.assertTrue(r.files > 100 && r.parts.size() == 1, "the advancements of Paliers should be in it, got " + r.files);
        try (var zip = new java.util.zip.ZipFile(folder.resolve(r.parts.get(0)).toFile())) {
            h.assertTrue(zip.getEntry("assets/paliers/lang/fr_fr.json") != null, "the French names are missing");
            h.assertTrue(zip.stream().noneMatch(e -> e.getName().endsWith(".png") || e.getName().endsWith(".class")), "only texts are copied");
        }
        h.assertTrue(dev.behemoon.paliers.command.Export.wanted("data/a/recipes/b/c.json")
                && !dev.behemoon.paliers.command.Export.wanted("data/a/advancements/recipes/c.json")
                && !dev.behemoon.paliers.command.Export.wanted("data/a/loot_tables/blocks/c.json"), "wrong choice of files");
        h.succeed();
    }

    @GameTest(template = "platform")
    public static void menuTravels(GameTestHelper h) {
        ServerPlayer p = player(h, new BlockPos(1, 2, 1));
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        Menus.build(p, MenuPacket.MODE_VIEW, "").encode(buf);
        MenuPacket read = MenuPacket.decode(buf);
        h.assertTrue(buf.readableBytes() == 0 && read.tiers.size() == Tier.COUNT, "menu packet");
        h.assertTrue(read.tiers.get(Tier.ASCENDANT).conds().size() == PaliersConfig.get().conditions(Tier.ASCENDANT).size(), "the Ascendant page has no conditions");
        h.succeed();
    }
}
