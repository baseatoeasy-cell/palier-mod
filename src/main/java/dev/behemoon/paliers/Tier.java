package dev.behemoon.paliers;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.TextColor;

/** The tiers ("paliers"), by index. */
public final class Tier {

    public static final int DEBUTANT = 0;
    public static final int AVENTURIER = 1;
    public static final int EXPERT = 2;
    public static final int MAITRE = 3;
    public static final int LEGENDE = 4;
    /** The former hidden tier: its id stays "mystere" (saves, advancements); since 1.5.0 it is Ascendant. */
    public static final int MYSTERE = 5;
    /** 1.5.0: reached on the first arrival on Behemoon (after Legend). */
    public static final int ASCENDANT = 5;
    /** 1.5.0: reached after the first victory over Khar'Zuul (after Ascendant). */
    public static final int HEROS_ASTRAL = 6;
    public static final int MAX = 6;
    public static final int COUNT = 7;

    public static final String[] IDS = {"debutant", "aventurier", "expert", "maitre", "legende", "mystere", "heros_astral"};

    /** Color of each tier (mob level tags, chat). */
    public static final int[] COLORS = {0x7FD36B, 0xE8B54A, 0xC09AF0, 0xFF5A5A, 0xE0306A, 0x9F7CFF, 0xF2C14E};

    private Tier() {
    }

    /**
     * 1.5.0: the astral tiers are reached by the journey itself (arrival, victory), never by the "I am ready" button.
     * 1.6.0: Ascendant also has conditions - it comes by itself once they are all met and Behemoon has been walked on.
     */
    public static boolean isEvent(int tier) {
        return tier >= ASCENDANT;
    }

    public static int clamp(int tier) {
        return Math.max(0, Math.min(MAX, tier));
    }

    public static String id(int tier) {
        return IDS[clamp(tier)];
    }

    public static String langKey(int tier) {
        return "paliers.tier." + id(tier);
    }

    /** Translated name, colored. */
    public static MutableComponent name(int tier) {
        return Component.translatable(langKey(tier)).withStyle(s -> s.withColor(TextColor.fromRgb(COLORS[clamp(tier)])));
    }
}
