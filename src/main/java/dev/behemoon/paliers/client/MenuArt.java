package dev.behemoon.paliers.client;

import com.mojang.blaze3d.systems.RenderSystem;
import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.Locale;

/** Textures, colors and shared drawing of the tier menu and its help page. */
final class MenuArt {

    static final int BG_W = 240;
    static final int BG_H = 160;
    static final int LOGO_W = 497;
    static final int LOGO_H = 89;
    static final int UNKNOWN_W = 193;
    static final int UNKNOWN_H = 89;

    /** Preferred panel size in GUI pixels (backgrounds at 1.5x). */
    static final int PANEL_W = 360;
    static final int PANEL_H = 240;

    private static final ResourceLocation[] BACKGROUNDS = new ResourceLocation[Tier.COUNT];
    private static final ResourceLocation[] LOGOS = new ResourceLocation[Tier.COUNT];
    static final ResourceLocation UNKNOWN = new ResourceLocation(Paliers.MODID, "textures/gui/unknown.png");

    static {
        for (int i = 0; i < Tier.COUNT; i++) {
            BACKGROUNDS[i] = new ResourceLocation(Paliers.MODID, "textures/gui/bg_" + i + ".png");
            LOGOS[i] = new ResourceLocation(Paliers.MODID, "textures/gui/logo_" + i + ".png");
        }
    }

    /** Accent color of each tier (titles, highlights). */
    static final int[] ACCENT = {0xFF9BE07A, 0xFFF0C060, 0xFFC8A0F0, 0xFFFF6060, 0xFFFF4A80, 0xFFB48CFF, 0xFFF5C85A};
    /** Tint of the translucent boxes over the art. */
    static final int[] BOX = {0xB0141A10, 0xB01C140C, 0xB0140F1C, 0xB80C0A16, 0xC00C0408, 0xC8080614, 0xC80C0812};
    static final int[] BORDER = {0xFF6B8A4A, 0xFFB7862F, 0xFF7E68A8, 0xFF8A2A2A, 0xFF7A1840, 0xFF6A3AAA, 0xFFB08A30};
    static final int TEXT = 0xFFF0EEEA;
    static final int DIM = 0xFFB4B0B8;
    static final int DONE = 0xFF7CDB6A;
    static final int TODO = 0xFFFF6A6A;

    private MenuArt() {
    }

    static int clampTier(int tier) {
        return Mth.clamp(tier, 0, Tier.COUNT - 1);
    }

    /** Panel scale: 1 when the screen is big enough, smaller otherwise. */
    static float scale(int width, int height) {
        return Math.min(1.0F, Math.min((width - 12) / (float) PANEL_W, (height - 12) / (float) PANEL_H));
    }

    static void background(GuiGraphics g, int tier, int x, int y, int w, int h) {
        RenderSystem.enableBlend();
        g.blit(BACKGROUNDS[clampTier(tier)], x, y, w, h, 0, 0, BG_W, BG_H, BG_W, BG_H);
        RenderSystem.disableBlend();
    }

    /** The BEHEMOON logo of the tier, centered on cx, drawn at half its texture size times scale. */
    static int logo(GuiGraphics g, int tier, int cx, int y, float scale) {
        int w = Math.round(LOGO_W / 2.0F * scale);
        int h = Math.round(LOGO_H / 2.0F * scale);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(LOGOS[clampTier(tier)], cx - w / 2, y, w, h, 0, 0, LOGO_W, LOGO_H, LOGO_W, LOGO_H);
        RenderSystem.disableBlend();
        return h;
    }

    static void unknownTitle(GuiGraphics g, int cx, int y, int h) {
        int w = Math.round(UNKNOWN_W * h / (float) UNKNOWN_H);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.blit(UNKNOWN, cx - w / 2, y, w, h, 0, 0, UNKNOWN_W, UNKNOWN_H, UNKNOWN_W, UNKNOWN_H);
        RenderSystem.disableBlend();
    }

    static void frame(GuiGraphics g, int x0, int y0, int x1, int y1, int color) {
        g.fill(x0, y0, x1, y0 + 1, color);
        g.fill(x0, y1 - 1, x1, y1, color);
        g.fill(x0, y0, x0 + 1, y1, color);
        g.fill(x1 - 1, y0, x1, y1, color);
    }

    /** A translucent band behind a line of text, so it reads over the art. */
    static void textBand(GuiGraphics g, Font font, Component text, int cx, int y, int color, int bandColor) {
        int w = font.width(text);
        g.fill(cx - w / 2 - 5, y - 2, cx + w / 2 + 5, y + 10, bandColor);
        g.drawString(font, text, cx - w / 2, y, color, true);
    }

    /** "made by Artha", discreet, bottom right of the screen. */
    static void signature(GuiGraphics g, Font font, int width, int height) {
        Component text = Component.translatable("paliers.menu.signature");
        g.drawString(font, text, width - font.width(text) - 5, height - 12, 0xB8C8C0D0, true);
    }

    /** "12,5→35" (percent of a min/max ratio pair), or a single value when both are equal. */
    static String range(float min, float max) {
        String a = pct(min);
        String b = pct(max);
        return a.equals(b) ? a : a + "→" + b;
    }

    /** Percent, French style (comma) when the game is in French. */
    static String pct(double ratio) {
        double value = Math.round(ratio * 1000.0) / 10.0;
        String text = value == Math.floor(value) ? String.valueOf((long) value) : String.format(Locale.ROOT, "%.1f", value);
        String lang = Minecraft.getInstance().getLanguageManager().getSelected();
        return lang != null && lang.startsWith("fr") ? text.replace('.', ',') : text;
    }

    /** "Équipement : jusqu'au niveau du diamant" for a skill cap (8 iron, 16 diamond, 24 Netherite, above: all). */
    static net.minecraft.network.chat.Component gear(int cap) {
        if (cap >= 32) {
            return net.minecraft.network.chat.Component.translatable("paliers.menu.gear_all");
        }
        String level = cap >= 24 ? "netherite" : cap >= 16 ? "diamond" : "iron";
        return net.minecraft.network.chat.Component.translatable("paliers.menu.gear",
                net.minecraft.network.chat.Component.translatable("paliers.gear." + level));
    }
}
