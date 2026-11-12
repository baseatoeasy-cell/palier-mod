package dev.behemoon.menu;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The animated night under the Behemoth Moon, drawn in "art pixels" (a 270-high canvas scaled to the screen):
 * twinkling stars, the pulsing moon, drifting clouds and fog, parallax mountains / hills / ground, the meteor
 * beacon blinking on a peak, glowing crystals, embers, fireflies, shooting stars and Behemoth meteors falling
 * behind the mountains, and now and then a magenta flash.
 */
final class MenuScene {

    static final int ART_H = 270;
    private static final int TILE = 512;

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(BehemoonMenu.MODID, "textures/gui/" + name + ".png");
    }

    static final ResourceLocation MOON = tex("moon");
    static final ResourceLocation MOON_GLOW = tex("moon_glow");
    static final ResourceLocation SOFT_GLOW = tex("logo_glow");
    static final ResourceLocation CLOUDS_FAR = tex("clouds_far");
    static final ResourceLocation CLOUDS_NEAR = tex("clouds_near");
    static final ResourceLocation MOUNTAINS = tex("mountains");
    static final ResourceLocation HILLS = tex("hills");
    static final ResourceLocation FOG = tex("fog");
    static final ResourceLocation GROUND = tex("ground");
    static final ResourceLocation GROUND_GLOW = tex("ground_glow");

    // where things are on the 270-high canvas
    private static final float Y_CLOUDS_FAR = 34;
    private static final float Y_MOUNTAINS = 106;
    private static final float Y_CLOUDS_NEAR = 104;
    private static final float Y_FOG_BACK = 156;
    private static final float Y_HILLS = 140;
    private static final float Y_FOG_FRONT = 188;
    private static final float Y_GROUND = 206;
    private static final int BEACON_X = 102;
    private static final int BEACON_Y = 9;

    private static final int[] EMBER_COLORS = {0xFF5FAE, 0xFF9A5A, 0xDCB453, 0xBE78FF, 0xFFC4E4};

    private final Random rng = new Random();
    private long start = Util.getMillis();
    private float last;
    private float parallax;
    private float flash;
    private float nextFlash = 9;
    private float nextMeteor = 2.5F;
    private float impact;
    private float impactX;
    private int starsFor = -1;

    private final List<float[]> stars = new ArrayList<>(); // x, y, phase, speed, color, big
    private final List<float[]> embers = new ArrayList<>(); // x, y, vx, vy, age, life, color, size, seed
    private final List<float[]> flies = new ArrayList<>();  // x, y, phase1, phase2, phase3
    private final List<float[]> meteors = new ArrayList<>(); // x, y, vx, vy, age, life, big

    void reset() {
        start = Util.getMillis();
        last = 0;
        nextFlash = 9 + rng.nextFloat() * 6;
        nextMeteor = 2.5F;
        meteors.clear();
        embers.clear();
        flies.clear();
        starsFor = -1;
    }

    float time() {
        return (Util.getMillis() - start) / 1000F;
    }

    void render(GuiGraphics g, int width, int height, int mouseX, int mouseY) {
        float t = time();
        float dt = Mth.clamp(t - last, 0F, 0.1F);
        last = t;
        float k = height / (float) ART_H;
        float wa = width / k;
        boolean particles = MenuConfig.PARTICLES.get();
        populate(wa, particles);

        float target = MenuConfig.PARALLAX.get() ? (mouseX / (float) Math.max(1, width) - 0.5F) * 2F : 0F;
        parallax += (target - parallax) * Math.min(1F, dt * 2.5F);
        float par = parallax;

        if (t > nextFlash) {
            flash = 1F;
            nextFlash = t + 14 + rng.nextFloat() * 12;
        }
        flash = Math.max(0F, flash - dt * 1.4F);
        impact = Math.max(0F, impact - dt * 0.9F);

        g.pose().pushPose();
        g.pose().scale(k, k, 1F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        int wi = (int) Math.ceil(wa) + 1;

        // sky
        g.fillGradient(0, 0, wi, 150, 0xFF07030F, 0xFF1E0932);
        g.fillGradient(0, 150, wi, ART_H + 1, 0xFF1E0932, 0xFF5A1446);

        // stars
        for (float[] s : stars) {
            float a = 0.25F + 0.75F * (0.5F + 0.5F * Mth.sin(t * s[3] + s[2]));
            int c = BehemoonButton.argb(a, (int) s[4]);
            int x = (int) (s[0] - par * 2);
            int y = (int) s[1];
            g.fill(x, y, x + 1, y + 1, c);
            if (s[5] > 0) {
                int c2 = BehemoonButton.argb(a * 0.45F, (int) s[4]);
                g.fill(x - 1, y, x, y + 1, c2);
                g.fill(x + 1, y, x + 2, y + 1, c2);
                g.fill(x, y - 1, x + 1, y, c2);
                g.fill(x, y + 1, x + 1, y + 2, c2);
            }
        }

        // the Behemoth Moon
        float mx = wa * 0.80F - par * 3F;
        float my = 72 + Mth.sin(t * 0.25F) * 1.5F;
        float glowSize = 300 * (1F + 0.04F * Mth.sin(t * 0.9F));
        additive(g, MOON_GLOW, mx - glowSize / 2, my - glowSize / 2, glowSize, glowSize, 256, 256,
                0.55F + 0.15F * Mth.sin(t * 1.1F) + flash * 0.5F);
        sprite(g, MOON, mx - 64, my - 64, 128, 128, 128, 128, 1F);

        // shooting stars and meteors (behind the mountains)
        meteors(g, t, dt, wa, particles);
        if (impact > 0) {
            additive(g, MOON_GLOW, impactX - 90, Y_MOUNTAINS + 10 - 50, 180, 100, 256, 256, impact * 0.9F);
        }

        tile(g, CLOUDS_FAR, 96, Y_CLOUDS_FAR, t * 2.5F + par * 4, wa, 0.85F);
        float mountainsScroll = t * 0.6F + par * 6;
        tile(g, MOUNTAINS, 120, Y_MOUNTAINS, mountainsScroll, wa, 1F);
        beacons(g, t, mountainsScroll, wa);
        tile(g, CLOUDS_NEAR, 96, Y_CLOUDS_NEAR, t * 5F + par * 8, wa, 0.9F);
        tile(g, FOG, 48, Y_FOG_BACK, t * 6F + par * 9, wa, 0.75F);
        tile(g, HILLS, 100, Y_HILLS, t * 1.4F + par * 10, wa, 1F);
        tile(g, FOG, 48, Y_FOG_FRONT, -t * 4F + par * 12 + 200, wa, 0.5F);
        float groundScroll = t * 2.2F + par * 16;
        tile(g, GROUND, 64, Y_GROUND, groundScroll, wa, 1F);
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        tile(g, GROUND_GLOW, 64, Y_GROUND, groundScroll, wa, 0.55F + 0.35F * Mth.sin(t * 1.6F));
        RenderSystem.defaultBlendFunc();

        if (particles) {
            fireflies(g, t, wa);
            embers(g, t, dt, wa);
        }

        if (flash > 0) {
            float f = flash * (0.75F + 0.25F * Mth.sin(t * 55F));
            g.fill(0, 0, wi, ART_H + 1, BehemoonButton.argb(f * 0.16F, 0xFF5FAE));
        }

        // vignette
        g.fillGradient(0, 0, wi, 46, 0x90000000, 0x00000000);
        g.fillGradient(0, ART_H - 40, wi, ART_H + 1, 0x00000000, 0x90000000);
        for (int i = 0; i < 14; i++) {
            int c = BehemoonButton.argb(0.045F * (14 - i) / 14F * 2.2F, 0x000000);
            g.fill(i, 0, i + 1, ART_H + 1, c);
            g.fill(wi - 1 - i, 0, wi - i, ART_H + 1, c);
        }
        g.pose().popPose();
        g.setColor(1F, 1F, 1F, 1F);
    }

    // ------------------------------------------------------------------ pieces

    private void populate(float wa, boolean particles) {
        int key = (int) wa;
        if (key != starsFor) {
            starsFor = key;
            stars.clear();
            Random r = new Random(1337);
            int count = (int) (wa * 160 / 480);
            int[] colors = {0xFFFFFF, 0xF0DCFF, 0xFFD6EC, 0xD6C8FF};
            for (int i = 0; i < count; i++) {
                float y = (float) Math.pow(r.nextFloat(), 1.4) * 150;
                stars.add(new float[]{r.nextFloat() * (wa + 8), y, r.nextFloat() * 6.3F, 0.6F + r.nextFloat() * 2.4F,
                        colors[r.nextInt(colors.length)], r.nextFloat() < 0.08F ? 1 : 0});
            }
            flies.clear();
            for (int i = 0; i < 12; i++) {
                flies.add(new float[]{r.nextFloat() * wa, 180 + r.nextFloat() * 70, r.nextFloat() * 6.3F, r.nextFloat() * 6.3F,
                        r.nextFloat() * 6.3F});
            }
        }
        if (particles) {
            while (embers.size() < 46) {
                embers.add(newEmber(wa, true));
            }
        }
    }

    private float[] newEmber(float wa, boolean anywhere) {
        float y = anywhere ? 120 + rng.nextFloat() * 160 : ART_H + 2 + rng.nextFloat() * 8;
        return new float[]{rng.nextFloat() * wa, y, (rng.nextFloat() - 0.5F) * 4F, -(7 + rng.nextFloat() * 13),
                anywhere ? rng.nextFloat() * 3 : 0, 5 + rng.nextFloat() * 6, EMBER_COLORS[rng.nextInt(EMBER_COLORS.length)],
                rng.nextFloat() < 0.2F ? 2 : 1, rng.nextFloat() * 6.3F};
    }

    private void embers(GuiGraphics g, float t, float dt, float wa) {
        for (int i = 0; i < embers.size(); i++) {
            float[] e = embers.get(i);
            e[4] += dt;
            e[0] += (e[2] + Mth.sin(e[4] * 1.7F + e[8]) * 3F) * dt;
            e[1] += e[3] * dt;
            if (e[4] > e[5] || e[1] < 70) {
                embers.set(i, newEmber(wa, false));
                continue;
            }
            float a = Math.min(1F, e[4] / 0.6F) * Math.min(1F, (e[5] - e[4]) / 1.5F) * Mth.clamp((e[1] - 70) / 60F, 0F, 1F);
            int size = (int) e[7];
            g.fill((int) e[0], (int) e[1], (int) e[0] + size, (int) e[1] + size, BehemoonButton.argb(a * 0.9F, (int) e[6]));
        }
    }

    private void fireflies(GuiGraphics g, float t, float wa) {
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        for (float[] f : flies) {
            float x = f[0] + Mth.sin(t * 0.45F + f[2]) * 16 + Mth.sin(t * 1.3F + f[4]) * 3;
            float y = f[1] + Mth.sin(t * 0.7F + f[3]) * 6;
            float a = 0.25F + 0.75F * (0.5F + 0.5F * Mth.sin(t * 2.1F + f[4]));
            g.setColor(0.75F, 0.45F, 1F, a * 0.8F);
            blitF(g, SOFT_GLOW, x - 5, y - 5, 10, 10, 256, 256);
        }
        g.setColor(1F, 1F, 1F, 1F);
        RenderSystem.defaultBlendFunc();
        for (float[] f : flies) {
            float x = f[0] + Mth.sin(t * 0.45F + f[2]) * 16 + Mth.sin(t * 1.3F + f[4]) * 3;
            float y = f[1] + Mth.sin(t * 0.7F + f[3]) * 6;
            float a = 0.25F + 0.75F * (0.5F + 0.5F * Mth.sin(t * 2.1F + f[4]));
            g.fill((int) x, (int) y, (int) x + 1, (int) y + 1, BehemoonButton.argb(a, 0xF0D8FF));
        }
    }

    private void meteors(GuiGraphics g, float t, float dt, float wa, boolean particles) {
        if (particles && t > nextMeteor) {
            boolean big = rng.nextFloat() < 0.3F;
            float x = wa * (0.25F + rng.nextFloat() * 0.8F);
            float y = 4 + rng.nextFloat() * 36;
            float vx = big ? -(55 + rng.nextFloat() * 20) : -(100 + rng.nextFloat() * 60);
            float vy = big ? 34 + rng.nextFloat() * 10 : 40 + rng.nextFloat() * 35;
            float life = big ? (Y_MOUNTAINS + 22 - y) / vy : 0.8F + rng.nextFloat() * 0.6F;
            meteors.add(new float[]{x, y, vx, vy, 0, life, big ? 1 : 0});
            nextMeteor = t + 4 + rng.nextFloat() * 8;
        }
        for (int i = meteors.size() - 1; i >= 0; i--) {
            float[] m = meteors.get(i);
            m[4] += dt;
            if (m[4] >= m[5]) {
                if (m[6] > 0) {
                    impact = 1F;
                    impactX = m[0] + m[2] * m[5];
                }
                meteors.remove(i);
                continue;
            }
            boolean big = m[6] > 0;
            float hx = m[0] + m[2] * m[4];
            float hy = m[1] + m[3] * m[4];
            float life = big ? 1F : Math.min(1F, Math.min(m[4] / 0.15F, (m[5] - m[4]) / 0.35F));
            int n = big ? 34 : 24;
            float step = big ? 0.016F : 0.011F;
            for (int s = 0; s < n; s++) {
                float px = hx - m[2] * s * step;
                float py = hy - m[3] * s * step;
                float f = 1F - s / (float) n;
                int color = s < 3 ? 0xFFF0F8 : s < n / 2 ? 0xFF5FAE : 0x9A4CD8;
                int size = big && s < 8 ? 2 : 1;
                g.fill((int) px, (int) py, (int) px + size, (int) py + size, BehemoonButton.argb(life * f, color));
            }
            additive(g, SOFT_GLOW, hx - (big ? 9 : 5), hy - (big ? 9 : 5), big ? 18 : 10, big ? 18 : 10, 256, 256, life * 0.9F);
        }
    }

    /** The meteor beacon on the highest peak of each mountain tile: a slow pink heartbeat. */
    private void beacons(GuiGraphics g, float t, float scroll, float wa) {
        float a = 0.35F + 0.45F * Math.max(0F, Mth.sin(t * 2.6F));
        float off = -(((scroll % TILE) + TILE) % TILE);
        for (float x = off; x < wa; x += TILE) {
            additive(g, SOFT_GLOW, x + BEACON_X - 7, Y_MOUNTAINS + BEACON_Y - 7, 15, 15, 256, 256, a);
        }
    }

    // ------------------------------------------------------------------ drawing helpers

    private void tile(GuiGraphics g, ResourceLocation tex, int texH, float y, float scroll, float wa, float alpha) {
        float off = -(((scroll % TILE) + TILE) % TILE);
        g.setColor(1F, 1F, 1F, alpha);
        for (float x = off; x < wa; x += TILE) {
            blitF(g, tex, x, y, TILE, texH, TILE, texH);
        }
        g.setColor(1F, 1F, 1F, 1F);
    }

    private static void sprite(GuiGraphics g, ResourceLocation tex, float x, float y, float w, float h, int texW, int texH, float alpha) {
        g.setColor(1F, 1F, 1F, alpha);
        blitF(g, tex, x, y, w, h, texW, texH);
        g.setColor(1F, 1F, 1F, 1F);
    }

    static void additive(GuiGraphics g, ResourceLocation tex, float x, float y, float w, float h, int texW, int texH, float alpha) {
        if (alpha <= 0.002F) {
            return;
        }
        RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        g.setColor(1F, 1F, 1F, Math.min(1F, alpha));
        blitF(g, tex, x, y, w, h, texW, texH);
        g.setColor(1F, 1F, 1F, 1F);
        RenderSystem.defaultBlendFunc();
    }

    /** Whole texture stretched over a float rectangle (translate + scale, so movement stays smooth). */
    static void blitF(GuiGraphics g, ResourceLocation tex, float x, float y, float w, float h, int texW, int texH) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(w / texW, h / texH, 1F);
        g.blit(tex, 0, 0, 0, 0F, 0F, texW, texH, texW, texH);
        g.pose().popPose();
    }
}
