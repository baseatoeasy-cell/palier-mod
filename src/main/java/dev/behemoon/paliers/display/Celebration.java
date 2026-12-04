package dev.behemoon.paliers.display;

import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.logic.Scheduler;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import org.joml.Vector3f;

/**
 * Sound and particles when a player reaches a tier, different for each one and stronger as tiers rise
 * (about 3 seconds). Seen and heard by the players around.
 */
public final class Celebration {

    private Celebration() {
    }

    public static void play(ServerPlayer player, int tier) {
        switch (Tier.clamp(tier)) {
            case Tier.AVENTURIER -> adventurer(player);
            case Tier.EXPERT -> expert(player);
            case Tier.MAITRE -> master(player);
            case Tier.LEGENDE -> legend(player);
            case Tier.ASCENDANT -> ascendant(player);
            case Tier.HEROS_ASTRAL -> astralHero(player);
            default -> {
            }
        }
    }

    // ------------------------------------------------------------------ tiers

    /** Bright and cheerful: chime arpeggio, green and gold spiral, firework sparkles. */
    private static void adventurer(ServerPlayer p) {
        DustParticleOptions gold = dust(Tier.COLORS[Tier.AVENTURIER], 1.2F);
        sound(p, SoundEvents.PLAYER_LEVELUP, 0, 0.9F, 1.0F);
        float[] notes = {0.8F, 1.0F, 1.2F, 1.6F};
        for (int i = 0; i < notes.length; i++) {
            sound(p, SoundEvents.NOTE_BLOCK_CHIME.value(), 4 + i * 4, 0.9F, notes[i]);
        }
        spiral(p, gold, ParticleTypes.HAPPY_VILLAGER, 30, 1.0, 2.4, 2);
        burst(p, ParticleTypes.FIREWORK, 32, 2.1, 0.25, 0.35);
        sound(p, SoundEvents.FIREWORK_ROCKET_TWINKLE, 32, 0.8F, 1.1F);
    }

    /** Mystical: amethyst chimes, enchanting runes drawn in, violet double helix, beacon. */
    private static void expert(ServerPlayer p) {
        DustParticleOptions violet = dust(Tier.COLORS[Tier.EXPERT], 1.3F);
        sound(p, SoundEvents.ENCHANTMENT_TABLE_USE, 0, 1.0F, 0.8F);
        float[] notes = {0.6F, 0.8F, 0.9F, 1.2F, 1.5F};
        for (int i = 0; i < notes.length; i++) {
            sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 3 + i * 5, 1.0F, notes[i]);
        }
        for (int t = 0; t < 30; t += 3) {
            int tick = t;
            Scheduler.later(tick, () -> particles(p, ParticleTypes.ENCHANT, 0, 1.2, 0, 1.6, 0.8, 1.6, 0.6, 40));
        }
        spiral(p, violet, ParticleTypes.WITCH, 36, 1.1, 2.6, 2);
        sound(p, SoundEvents.BEACON_ACTIVATE, 34, 1.0F, 1.2F);
        burst(p, ParticleTypes.END_ROD, 36, 1.4, 0.18, 0.12);
    }

    /** Power: heavy chords, soul-fire helix, a fire shock wave on the ground, totem burst. */
    private static void master(ServerPlayer p) {
        DustParticleOptions red = dust(Tier.COLORS[Tier.MAITRE], 1.5F);
        sound(p, SoundEvents.RESPAWN_ANCHOR_CHARGE, 0, 1.0F, 0.7F);
        sound(p, SoundEvents.BEACON_POWER_SELECT, 10, 1.0F, 0.6F);
        spiral(p, red, ParticleTypes.SOUL_FIRE_FLAME, 36, 1.2, 2.8, 3);
        sound(p, SoundEvents.RESPAWN_ANCHOR_CHARGE, 20, 1.0F, 1.0F);
        Scheduler.later(38, () -> {
            ring(p, ParticleTypes.FLAME, 0.15, 0.6, 48, 0.25);
            ring(p, red, 0.15, 1.2, 48, 0.0);
        });
        Scheduler.later(42, () -> ring(p, ParticleTypes.FLAME, 0.15, 2.2, 64, 0.2));
        Scheduler.later(46, () -> ring(p, ParticleTypes.SMALL_FLAME, 0.15, 3.4, 80, 0.15));
        sound(p, SoundEvents.TOTEM_USE, 38, 0.9F, 0.9F);
        burst(p, ParticleTypes.TOTEM_OF_UNDYING, 38, 1.2, 0.5, 0.6);
    }

    /** Epic: dragon roar, crimson vortex, dragon breath column, lightning flash and thunder. */
    private static void legend(ServerPlayer p) {
        DustParticleOptions crimson = dust(Tier.COLORS[Tier.LEGENDE], 1.8F);
        sound(p, SoundEvents.END_PORTAL_SPAWN, 0, 0.7F, 1.2F);
        for (int t = 0; t < 40; t += 2) {
            int tick = t;
            Scheduler.later(tick, () -> particles(p, ParticleTypes.REVERSE_PORTAL, 0, 0.2, 0, 1.4, 0.2, 1.4, 0.05, 30));
        }
        spiral(p, crimson, ParticleTypes.DRAGON_BREATH, 42, 1.4, 3.2, 3);
        sound(p, SoundEvents.ENDER_DRAGON_GROWL, 18, 0.6F, 1.1F);
        Scheduler.later(44, () -> {
            particles(p, ParticleTypes.FLASH, 0, 1.2, 0, 0, 0, 0, 0, 1);
            for (double y = 0; y < 6; y += 0.4) {
                particles(p, ParticleTypes.DRAGON_BREATH, 0, y, 0, 0.15, 0.1, 0.15, 0.01, 4);
            }
            ring(p, crimson, 0.2, 1.5, 60, 0.0);
            ring(p, ParticleTypes.SOUL, 0.2, 2.5, 60, 0.05);
            ring(p, crimson, 0.2, 3.5, 80, 0.0);
        });
        sound(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 44, 0.5F, 1.3F);
        sound(p, SoundEvents.TOTEM_USE, 46, 0.7F, 0.7F);
    }

    /** 1.5.0 - Ascendant: the passage to Behemoon, violet and turquoise light rising. */
    private static void ascendant(ServerPlayer p) {
        DustParticleOptions violet = dust(Tier.COLORS[Tier.ASCENDANT], 1.6F);
        DustParticleOptions turquoise = dust(0x5FE8D6, 1.4F);
        sound(p, SoundEvents.BEACON_ACTIVATE, 0, 0.8F, 1.2F);
        sound(p, SoundEvents.AMETHYST_BLOCK_RESONATE, 10, 1.0F, 0.9F);
        spiral(p, violet, ParticleTypes.END_ROD, 40, 1.3, 3.4, 3);
        Scheduler.later(40, () -> {
            ring(p, turquoise, 0.2, 1.6, 60, 0.0);
            ring(p, violet, 0.2, 2.8, 70, 0.02);
            for (double y = 0; y < 5; y += 0.5) {
                particles(p, turquoise, 0, y, 0, 0.15, 0.1, 0.15, 0.0, 3);
            }
        });
        sound(p, SoundEvents.AMETHYST_BLOCK_CHIME, 42, 1.0F, 1.4F);
        sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 44, 0.8F, 1.0F);
    }

    /** 1.5.0 - Astral Hero: victory and peace, gold and turquoise. */
    private static void astralHero(ServerPlayer p) {
        DustParticleOptions gold = dust(Tier.COLORS[Tier.HEROS_ASTRAL], 1.8F);
        DustParticleOptions turquoise = dust(0x5FE8D6, 1.4F);
        sound(p, SoundEvents.TOTEM_USE, 0, 0.6F, 1.1F);
        spiral(p, gold, ParticleTypes.END_ROD, 44, 1.4, 3.6, 4);
        Scheduler.later(44, () -> {
            particles(p, ParticleTypes.FLASH, 0, 1.2, 0, 0, 0, 0, 0, 1);
            ring(p, gold, 0.2, 1.5, 70, 0.0);
            ring(p, turquoise, 0.2, 2.6, 70, 0.03);
            ring(p, gold, 0.2, 3.6, 90, 0.0);
        });
        sound(p, SoundEvents.BEACON_POWER_SELECT, 44, 1.0F, 1.3F);
        sound(p, SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, 46, 1.0F, 0.9F);
    }

    // ------------------------------------------------------------------ helpers

    private static DustParticleOptions dust(int rgb, float size) {
        return new DustParticleOptions(new Vector3f(((rgb >> 16) & 255) / 255F, ((rgb >> 8) & 255) / 255F, (rgb & 255) / 255F), size);
    }

    private static void sound(ServerPlayer p, SoundEvent sound, int delay, float volume, float pitch) {
        Scheduler.later(delay, () -> {
            if (p.isAlive() && !p.hasDisconnected()) {
                p.level().playSound(null, p.getX(), p.getY(), p.getZ(), sound, SoundSource.PLAYERS, volume, pitch);
            }
        });
    }

    private static void particles(ServerPlayer p, ParticleOptions type, double dx, double dy, double dz,
                                  double sx, double sy, double sz, double speed, int count) {
        if (p.hasDisconnected() || !(p.level() instanceof ServerLevel level)) {
            return;
        }
        level.sendParticles(type, p.getX() + dx, p.getY() + dy, p.getZ() + dz, count, sx, sy, sz, speed);
    }

    /** Two (or three) arms rising around the player over the given ticks. */
    private static void spiral(ServerPlayer p, ParticleOptions main, ParticleOptions trail, int ticks,
                               double radius, double height, int arms) {
        for (int t = 0; t < ticks; t++) {
            int tick = t;
            Scheduler.later(tick, () -> {
                double progress = tick / (double) ticks;
                double r = radius * (1.0 - 0.35 * progress);
                for (int a = 0; a < arms; a++) {
                    double angle = progress * Math.PI * 4 + a * (Math.PI * 2 / arms);
                    double x = Math.cos(angle) * r;
                    double z = Math.sin(angle) * r;
                    double y = 0.1 + progress * height;
                    particles(p, main, x, y, z, 0, 0, 0, 0, 1);
                    if (tick % 2 == 0) {
                        particles(p, trail, x, y, z, 0.02, 0.02, 0.02, 0.0, 1);
                    }
                }
            });
        }
    }

    private static void ring(ServerPlayer p, ParticleOptions type, double y, double radius, int points, double speed) {
        for (int i = 0; i < points; i++) {
            double angle = i * Math.PI * 2 / points;
            particles(p, type, Math.cos(angle) * radius, y, Math.sin(angle) * radius, 0, 0, 0, speed, 1);
        }
    }

    private static void burst(ServerPlayer p, ParticleOptions type, int delay, double y, double spread, double speed) {
        Scheduler.later(delay, () -> particles(p, type, 0, y, 0, spread, spread, spread, speed, 60));
    }
}
