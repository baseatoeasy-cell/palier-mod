package dev.behemoon.paliers.logic;

import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.compat.Behemoth;
import dev.behemoon.paliers.compat.Reflect;
import dev.behemoon.paliers.config.PaliersConfig;
import dev.behemoon.paliers.net.LevelPacket;
import dev.behemoon.paliers.net.Net;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.common.Tags;
import net.minecraftforge.event.entity.EntityJoinLevelEvent;
import net.minecraftforge.event.entity.living.AnimalTameEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingExperienceDropEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import javax.annotation.Nullable;
import java.util.UUID;

/**
 * Mob levels: every hostile mob (plus the dwarves, the recruits and every tamed / owned creature) gets a
 * level drawn in the band of a tier, with real bonuses (health, damage, experience). Bosses get the boss
 * scaling instead. Wild mobs take the tier of the nearest player; owned ones take their owner's tier.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID)
public final class MobLevels {

    public static final String TAG_LEVEL = "paliers.level";
    public static final String TAG_TIER = "paliers.tier";
    public static final String TAG_DONE = "paliers.done";
    public static final String TAG_BOSS = "paliers.boss";
    public static final String TAG_BOSS_BONUS = "paliers.bossBonus";
    /** Share of the damage taken that is ignored (0.1 = 10 %). */
    public static final String TAG_RESISTANCE = "paliers.resistance";
    /** Never more than this, whatever the config says. */
    private static final float MAX_RESISTANCE = 0.8F;

    private static final UUID HEALTH_ID = UUID.fromString("5b0f8a4e-2d0b-4f3e-9b6a-6a1f0c7d3e01");
    private static final UUID DAMAGE_ID = UUID.fromString("5b0f8a4e-2d0b-4f3e-9b6a-6a1f0c7d3e02");
    private static final UUID BOSS_HEALTH_ID = UUID.fromString("5b0f8a4e-2d0b-4f3e-9b6a-6a1f0c7d3e03");
    private static final UUID BOSS_DAMAGE_ID = UUID.fromString("5b0f8a4e-2d0b-4f3e-9b6a-6a1f0c7d3e04");

    private MobLevels() {
    }

    // ------------------------------------------------------------------ spawning

    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onJoin(EntityJoinLevelEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level) || !(event.getEntity() instanceof Mob mob)) {
            return;
        }
        try {
            PaliersConfig cfg = PaliersConfig.get();
            CompoundTag data = mob.getPersistentData();

            // Behemoth Moon placing a mob near a player who is not allowed the advanced moons yet: not added.
            if (!data.contains(TAG_DONE) && Behemoth.isSpawning()) {
                Player nearest = level.getNearestPlayer(mob.getX(), mob.getY(), mob.getZ(), 160.0, EntitySelector.NO_SPECTATORS);
                if (nearest instanceof ServerPlayer sp && Progression.tier(sp) < cfg.moonRequiredTier) {
                    event.setCanceled(true);
                    return;
                }
            }

            String id = Ids.of(mob);
            if (isBoss(mob, id)) {
                if (!data.contains(TAG_BOSS) || heldBack(level, mob, data.getInt(TAG_BOSS)) && mob.getHealth() >= mob.getMaxHealth()) {
                    scaleBoss(level, mob);
                }
                return;
            }

            if (data.getBoolean(TAG_DONE)) {
                // Owned creatures follow their owner's tier: re-rolled if the owner changed tier.
                if (cfg.ownedFollowOwner) {
                    UUID owner = Reflect.owner(mob);
                    if (owner != null) {
                        int ownerTier = Progression.tierOf(level.getServer(), owner);
                        if (ownerTier >= 0 && effectiveTier(level, ownerTier) != data.getInt(TAG_TIER)) {
                            assign(mob, ownerTier, false);
                        }
                        return;
                    }
                }
                // 1.5.2: a wild creature of Behemoon levelled below the astral bands (an older version, or a player
                // still Légende when it appeared) or below the nearest player's tier is re-rolled when it loads
                if (onBehemoon(level) && Reflect.owner(mob) == null) {
                    int want = effectiveTier(level, Math.max(nearestTier(level, mob), Tier.ASCENDANT));
                    if (data.getInt(TAG_TIER) < want) {
                        assign(mob, want, false);
                    }
                } else if (Reflect.owner(mob) == null && data.getInt(TAG_LEVEL) > 0 && heldBack(level, mob, data.getInt(TAG_TIER))) {
                    assign(mob, nearestTier(level, mob), false);
                }
                return;
            }

            if (cfg.excludedEntities.matches(id)) {
                data.putBoolean(TAG_DONE, true);
                return;
            }
            UUID owner = cfg.ownedFollowOwner ? Reflect.owner(mob) : null;
            int ownerTier = owner == null ? -1 : Progression.tierOf(level.getServer(), owner);
            // 1.5.1: every creature of Behemoth Moon, and every mob on Behemoon, gets a level too (not only the hostile ones)
            boolean eligible = ownerTier >= 0 || isHostile(mob) || cfg.extraEntities.matches(id)
                    || id.startsWith("behemothmoon:") || onBehemoon(level);
            if (!eligible) {
                return; // not marked: a wild animal tamed later gets its level then
            }
            int tier = ownerTier >= 0 ? ownerTier : nearestTier(level, mob);
            if (tier < 0 && onBehemoon(level)) {
                tier = Tier.ASCENDANT; // generated with no one around: Behemoon's own band
            }
            if (tier < 0) {
                return; // no player in this dimension: decided when it loads again near someone
            }
            assign(mob, tier, true);
        } catch (Throwable t) {
            Paliers.LOGGER.error("[Paliers] Mob level failed for {}", mob, t);
        }
    }

    public static boolean isHostile(Entity entity) {
        return entity instanceof Enemy || entity.getType().getCategory() == MobCategory.MONSTER;
    }

    public static boolean isBoss(Entity entity, String id) {
        PaliersConfig cfg = PaliersConfig.get();
        if (cfg.bossUseForgeTag && entity.getType().is(Tags.EntityTypes.BOSSES)) {
            return true;
        }
        if (cfg.bossEntities.matches(id)) {
            return true;
        }
        CompoundTag data = entity.getPersistentData();
        for (String key : cfg.bossPersistentTags) {
            if (data.contains(key)) {
                return true;
            }
        }
        return false;
    }

    /** Tier of the nearest player (within the radius if any, else anywhere in the dimension), -1 if none. */
    static int nearestTier(ServerLevel level, Entity entity) {
        PaliersConfig cfg = PaliersConfig.get();
        Player nearest = level.getNearestPlayer(entity.getX(), entity.getY(), entity.getZ(), cfg.playerRadius, EntitySelector.NO_SPECTATORS);
        if (nearest == null) {
            nearest = level.getNearestPlayer(entity.getX(), entity.getY(), entity.getZ(), -1.0, EntitySelector.NO_SPECTATORS);
        }
        return nearest instanceof ServerPlayer sp ? Progression.tier(sp) : -1;
    }

    public static boolean onBehemoon(net.minecraft.world.level.Level level) {
        return level.dimension().location().toString().equals("behemothmoon:behemoon");
    }

    /**
     * 1.13.0 (Alexandre): the two astral tiers (41-50, 51-70) count in every dimension, bosses included - before, an
     * Ascendant or an Astral Hero met the Legend band again as soon as they left Behemoon.
     */
    static int effectiveTier(net.minecraft.world.level.Level level, int tier) {
        if (onBehemoon(level)) {
            // 1.5.2: on Behemoon everything is at least Ascendant (41-50), Héros astral near a Héros astral (51-70)
            return Math.max(tier, Tier.ASCENDANT);
        }
        return tier;
    }

    /** 1.13.0: a creature the older versions stopped at the Legend band, met again by someone who is past it. */
    private static boolean heldBack(ServerLevel level, Mob mob, int tier) {
        return tier == Tier.LEGENDE && nearestTier(level, mob) >= Tier.ASCENDANT;
    }

    /** Draws a level in the tier's band and applies it. */
    static void assign(Mob mob, int tier, boolean fresh) {
        tier = effectiveTier(mob.level(), tier);
        PaliersConfig cfg = PaliersConfig.get();
        int[] band = cfg.band(tier);
        int level = band[0] + mob.getRandom().nextInt(band[1] - band[0] + 1);
        CompoundTag data = mob.getPersistentData();
        float ratio = mob.getMaxHealth() > 0 ? mob.getHealth() / mob.getMaxHealth() : 1.0F;
        setModifier(mob, Attributes.MAX_HEALTH, HEALTH_ID, cfg.atLevel(cfg.health, tier, level));
        setModifier(mob, Attributes.ATTACK_DAMAGE, DAMAGE_ID, cfg.atLevel(cfg.damage, tier, level));
        data.putFloat(TAG_RESISTANCE, (float) cfg.atLevel(cfg.resistance, tier, level));
        mob.setHealth(Math.max(1.0F, (fresh ? 1.0F : ratio) * mob.getMaxHealth()));
        data.putInt(TAG_LEVEL, level);
        data.putInt(TAG_TIER, tier);
        data.putBoolean(TAG_DONE, true);
        if (!fresh) {
            Net.toTracking(mob, new LevelPacket(mob.getId(), level, tier));
        }
    }

    private static void scaleBoss(ServerLevel level, Mob mob) {
        PaliersConfig cfg = PaliersConfig.get();
        int highest = -1;
        int players = 0;
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.distanceToSqr(mob) > (double) cfg.bossRadius * cfg.bossRadius) {
                continue;
            }
            players++;
            highest = Math.max(highest, Progression.tier(player));
        }
        if (players == 0) {
            int nearest = nearestTier(level, mob);
            if (nearest < 0) {
                return; // decided when a player is around
            }
            highest = nearest;
            players = 1;
        }
        highest = effectiveTier(level, highest);
        double health = cfg.bossHealth[highest] + cfg.bossPerExtraPlayer * (players - 1);
        double damage = cfg.bossDamage[highest];
        setModifier(mob, Attributes.MAX_HEALTH, BOSS_HEALTH_ID, health);
        setModifier(mob, Attributes.ATTACK_DAMAGE, BOSS_DAMAGE_ID, damage);
        mob.setHealth(mob.getMaxHealth());
        mob.getPersistentData().putInt(TAG_BOSS, highest);
        mob.getPersistentData().putInt(TAG_BOSS_BONUS, (int) Math.round(health * 100.0));
        mob.getPersistentData().putFloat(TAG_RESISTANCE, (float) cfg.bossResistance[highest]);
    }

    private static void setModifier(LivingEntity entity, Attribute attribute, UUID id, double amount) {
        AttributeInstance instance = entity.getAttribute(attribute);
        if (instance == null) {
            return;
        }
        instance.removeModifier(id);
        if (amount > 0.0001 || amount < -0.0001) {
            instance.addPermanentModifier(new AttributeModifier(id, "Paliers", amount, AttributeModifier.Operation.MULTIPLY_BASE));
        }
    }

    // ------------------------------------------------------------------ owned creatures

    /** A creature just tamed: it takes its new owner's tier (next tick, once the owner is set). */
    @SubscribeEvent
    public static void onTame(AnimalTameEvent event) {
        Mob animal = event.getAnimal();
        if (animal.level().isClientSide() || !PaliersConfig.get().ownedFollowOwner) {
            return;
        }
        Scheduler.later(1, () -> {
            if (!animal.isAlive() || !(animal.level() instanceof ServerLevel level)) {
                return;
            }
            UUID owner = Reflect.owner(animal);
            int tier = owner == null ? -1 : Progression.tierOf(level.getServer(), owner);
            if (tier >= 0 && !isBoss(animal, Ids.of(animal))) {
                assign(animal, tier, false);
            }
        });
    }

    /**
     * Owned creatures near a player get (or update) their owner's level, whatever the way they were tamed,
     * adopted or hatched (some mods tame without Forge's event). Called every 10 s per player.
     */
    public static void syncOwnedAround(ServerPlayer player) {
        PaliersConfig cfg = PaliersConfig.get();
        if (!cfg.ownedFollowOwner) {
            return;
        }
        for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48.0))) {
            UUID owner = Reflect.owner(mob);
            if (owner == null) {
                continue;
            }
            String id = Ids.of(mob);
            if (cfg.excludedEntities.matches(id) || isBoss(mob, id)) {
                continue;
            }
            int tier = Progression.tierOf(player.server, owner);
            if (tier < 0) {
                continue;
            }
            CompoundTag data = mob.getPersistentData();
            if (data.getInt(TAG_LEVEL) <= 0 || data.getInt(TAG_TIER) != effectiveTier(mob.level(), tier)) {
                assign(mob, tier, false);
            }
        }
    }

    /** After a tier change: the player's loaded creatures follow. */
    public static void refreshOwned(MinecraftServer server, UUID owner) {
        if (!PaliersConfig.get().ownedFollowOwner) {
            return;
        }
        int tier = Progression.tierOf(server, owner);
        if (tier < 0) {
            return;
        }
        for (ServerLevel level : server.getAllLevels()) {
            for (Entity entity : level.getAllEntities()) {
                if (entity instanceof Mob mob && owner.equals(Reflect.owner(mob))
                        && mob.getPersistentData().getInt(TAG_TIER) != effectiveTier(mob.level(), tier) && !isBoss(mob, Ids.of(mob))) {
                    assign(mob, tier, false);
                }
            }
        }
    }

    // ------------------------------------------------------------------ resistance

    /** Leveled mobs and bosses ignore part of the damage they take (after their armor). */
    @SubscribeEvent(priority = EventPriority.LOW)
    public static void onDamage(LivingDamageEvent event) {
        LivingEntity entity = event.getEntity();
        if (entity.level().isClientSide() || entity instanceof Player) {
            return;
        }
        float resistance = entity.getPersistentData().getFloat(TAG_RESISTANCE);
        if (resistance <= 0.0F || event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return;
        }
        event.setAmount(event.getAmount() * (1.0F - Math.min(MAX_RESISTANCE, resistance)));
    }

    // ------------------------------------------------------------------ experience and display

    @SubscribeEvent
    public static void onExperience(LivingExperienceDropEvent event) {
        LivingEntity entity = event.getEntity();
        int level = entity.getPersistentData().getInt(TAG_LEVEL);
        if (level > 1) {
            double mult = 1.0 + (level - 1) * PaliersConfig.get().xpPerLevel;
            event.setDroppedExperience((int) Math.round(event.getDroppedExperience() * mult));
        }
    }

    @SubscribeEvent
    public static void onStartTracking(PlayerEvent.StartTracking event) {
        Entity target = event.getTarget();
        if (event.getEntity() instanceof ServerPlayer player && target instanceof LivingEntity) {
            CompoundTag data = target.getPersistentData();
            int level = data.getInt(TAG_LEVEL);
            if (level > 0) {
                Net.toPlayer(player, new LevelPacket(target.getId(), level, data.getInt(TAG_TIER)));
            }
        }
    }

    @Nullable
    static Integer levelOf(Entity entity) {
        int level = entity.getPersistentData().getInt(TAG_LEVEL);
        return level > 0 ? level : null;
    }
}
