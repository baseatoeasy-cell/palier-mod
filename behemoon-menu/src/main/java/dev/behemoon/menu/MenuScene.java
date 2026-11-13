package dev.behemoon.menu;

import com.mojang.blaze3d.platform.GlStateManager;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * The three territories of Behemoon, left to right, in one animated panorama (520 x 270 "art pixels", scaled to
 * the screen height):
 * <ul>
 *     <li>the Selenians: day under the gaze of the Dawn Watcher (jade and gold sage, ring of glyphs), white clouds, white towers and temple, trees, a shimmering pond,
 *     floating petals and turquoise fireflies;</li>
 *     <li>the Crescent people: violet night, crescent moon, jagged mountains struck by lightning, the battlefield
 *     where bolts from both sides clash;</li>
 *     <li>the Scarlet Legion: blood sky under the Dusk Watcher (black iron tyrant, eclipsed sun), a smoking volcano, the castle with flickering
 *     windows, flames, embers and ash.</li>
 * </ul>
 * The territories melt into each other (sky, mist, veils, particles changing colour as they cross a border).
 */
final class MenuScene {

    static final int PW = 520;
    static final int PH = 270;
    private static final float B1 = 173;
    private static final float B2 = 347;
    private static final float T = 36;

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(BehemoonMenu.MODID, "textures/gui/" + name + ".png");
    }

    static final ResourceLocation SKY = tex("sky");
    static final ResourceLocation FAR = tex("far");
    static final ResourceLocation FAR_GLOW = tex("far_glow");
    static final ResourceLocation MID = tex("mid");
    static final ResourceLocation MID_GLOW = tex("mid_glow");
    static final ResourceLocation FRONT = tex("front");
    static final ResourceLocation FRONT_GLOW = tex("front_glow");
    static final ResourceLocation MIST = tex("mist");
    static final ResourceLocation RAYS = tex("rays");
    static final ResourceLocation CRESCENT = tex("crescent");
    static final ResourceLocation DAWN = tex("watcher_dawn");
    static final ResourceLocation DAWN_GLOW = tex("watcher_dawn_glow");
    static final ResourceLocation GLYPHS = tex("glyph_ring");
    static final ResourceLocation DUSK = tex("watcher_dusk");
    static final ResourceLocation DUSK_GLOW = tex("watcher_dusk_glow");
    static final ResourceLocation ECLIPSE = tex("eclipse");
    static final ResourceLocation FIRE = tex("fire");
    static final ResourceLocation CLOUDS = tex("clouds");
    static final ResourceLocation VEIL = tex("veil");
    static final ResourceLocation GLOW = tex("glow_white");

    private static final float Y_FAR = 100;
    private static final float Y_MID = 150;
    private static final float Y_FRONT = 200;
    private static final float Y_MIST = 196;
    private static final int[][] FLAMES = {{372, 49}, {398, 48}, {421, 49}, {466, 52}, {489, 52}, {512, 51}, {384, 48}, {452, 50}};
    private static final float VOLCANO_X = 470;
    private static final float VOLCANO_Y = Y_FAR + 45;

    private final Random rng = new Random();
    private long start = Util.getMillis();
    private float last;
    private float parallax;
    private float nextBolt = 2F;
    private float nextLightning = 7F;
    private float lightning;
    private float lightningX;
    private float clash;
    private float clashX;
    private float clashY;
    private int clashColor;
    private float nextSmoke;
    /** How long the mouse has rested on each Presence ("look at him long enough..."). */
    private float gazeDawn;
    private float gazeDusk;

    private final List<float[]> stars = new ArrayList<>();     // x, y, phase, speed, color, big
    private final List<float[]> clouds = new ArrayList<>();    // x, y, speed, variant, scale
    private final List<float[]> petals = new ArrayList<>();    // x, y, vx, vy, age, life, color, seed
    private final List<float[]> flies = new ArrayList<>();     // x, y, phase1, phase2, phase3, color
    private final List<float[]> embers = new ArrayList<>();    // x, y, vx, vy, age, life, color, size
    private final List<float[]> ash = new ArrayList<>();       // x, y, vy, phase
    private final List<float[]> smoke = new ArrayList<>();     // x, y, age, life, variant
    private final List<float[]> bolts = new ArrayList<>();     // x0, y0, x1, y1, age, life, color, side
    private final List<float[]> sparks = new ArrayList<>();    // x, y, vx, vy, age, life, color
    private boolean seeded;

    void reset() {
        start = Util.getMillis();
        last = 0;
        nextBolt = 2F;
        nextLightning = 7F + rng.nextFloat() * 4F;
        nextSmoke = 0;
        lightning = 0;
        clash = 0;
        bolts.clear();
        sparks.clear();
        smoke.clear();
        seeded = false;
    }

    float time() {
        return (Util.getMillis() - start) / 1000F;
    }

    // ------------------------------------------------------------------ territories

    static float smooth(float e0, float e1, float x) {
        float t = Mth.clamp((x - e0) / (e1 - e0), 0F, 1F);
        return t * t * (3 - 2 * t);
    }

    /** Share of the Selenians at this x. */
    static float wl(float x) {
        return 1F - smooth(B1 - T, B1 + T, x);
    }

    /** Share of the Scarlet Legion at this x. */
    static float wr(float x) {
        return smooth(B2 - T, B2 + T, x);
    }

    // ------------------------------------------------------------------ frame

    void render(GuiGraphics g, int width, int height, int mouseX, int mouseY) {
        float t = time();
        float dt = Mth.clamp(t - last, 0F, 0.1F);
        last = t;
        float k = height / (float) PH;
        float wa = width / k;
        float sx = Math.max(1F, wa / 500F);
        float baseX = (wa - PW * sx) / 2F;
        boolean particles = MenuConfig.PARTICLES.get();
        seed();

        float target = MenuConfig.PARALLAX.get() ? (mouseX / (float) Math.max(1, width) - 0.5F) * 2F : 0F;
        parallax += (target - parallax) * Math.min(1F, dt * 2.5F);
        float par = -parallax;

        g.pose().pushPose();
        g.pose().scale(k, k, 1F);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        g.fill(0, 0, (int) Math.ceil(wa) + 1, PH + 1, 0xFF120818);
        g.pose().translate(baseX, 0, 0);
        g.pose().scale(sx, 1F, 1F);

        blitF(g, SKY, 0, 0, PW, PH, PW, PH);
        stars(g, t, par);
        float mx = (mouseX / k - baseX) / sx;
        float my = mouseY / k;
        gazeDawn = gaze(gazeDawn, dt, mx >= 18 && mx <= 158 && my >= 16 && my <= 190);
        gazeDusk = gaze(gazeDusk, dt, mx >= 360 && mx <= 510 && my >= 12 && my <= 190);
        dawnWatcher(g, t, par);
        duskWatcher(g, t, par);
        crescent(g, t, par);
        clouds(g, dt, par);
        lightning(g, t, dt, par);

        layer(g, FAR, Y_FAR, 130, par * 3);
        glowLayer(g, FAR_GLOW, Y_FAR, 130, par * 3, 0.65F + 0.35F * Mth.sin(t * 1.9F));
        smoke(g, t, dt, par * 3, particles);

        g.setColor(1F, 1F, 1F, 0.85F);
        blitF(g, MIST, Mth.sin(t * 0.17F) * 9 + par * 5, Y_MIST, PW, 40, PW, 40);
        g.setColor(1F, 1F, 1F, 1F);

        layer(g, MID, Y_MID, 110, par * 6);
        float flicker = 0.7F + 0.18F * Mth.sin(t * 7.3F) * Mth.sin(t * 3.1F) + 0.12F * Mth.sin(t * 13.7F);
        glowLayer(g, MID_GLOW, Y_MID, 110, par * 6, flicker);

        battle(g, t, dt, par * 7, particles);

        layer(g, FRONT, Y_FRONT, 70, par * 9);
        glowLayer(g, FRONT_GLOW, Y_FRONT, 70, par * 9, 0.6F + 0.3F * Mth.sin(t * 1.4F));
        flames(g, t, par * 9);
        pond(g, t, par * 9);

        if (particles) {
            petals(g, dt, par * 10);
            fireflies(g, t, par * 9);
            embers(g, t, dt, par * 10);
            ash(g, t, dt, par * 10);
        }
        veils(g, t);
        g.pose().popPose();

        // vignette over the whole screen
        g.pose().pushPose();
        g.pose().scale(k, k, 1F);
        int wi = (int) Math.ceil(wa) + 1;
        g.fillGradient(0, 0, wi, 40, 0x80000000, 0x00000000);
        g.fillGradient(0, PH - 36, wi, PH + 1, 0x00000000, 0x90000000);
        for (int i = 0; i < 12; i++) {
            int c = BehemoonButton.argb(0.09F * (12 - i) / 12F, 0x000000);
            g.fill(i, 0, i + 1, PH + 1, c);
            g.fill(wi - 1 - i, 0, wi - i, PH + 1, c);
        }
        g.pose().popPose();
        g.setColor(1F, 1F, 1F, 1F);
        RenderSystem.defaultBlendFunc();
    }

    private void seed() {
        if (seeded) {
            return;
        }
        seeded = true;
        Random r = new Random(1337);
        stars.clear();
        int[] colors = {0xFFFFFF, 0xF0DCFF, 0xFFD6EC, 0xD6C8FF};
        for (int i = 0; i < 150; i++) {
            float x = 130 + r.nextFloat() * (PW - 130);
            float y = (float) Math.pow(r.nextFloat(), 1.5) * 125;
            stars.add(new float[]{x, y, r.nextFloat() * 6.3F, 0.6F + r.nextFloat() * 2.4F, colors[r.nextInt(colors.length)],
                    r.nextFloat() < 0.07F ? 1 : 0});
        }
        clouds.clear();
        for (int i = 0; i < 9; i++) {
            clouds.add(new float[]{-60 + r.nextFloat() * 640, 56 + r.nextFloat() * 44, 2.5F + r.nextFloat() * 4F, r.nextInt(3),
                    0.7F + r.nextFloat() * 0.6F});
        }
        flies.clear();
        for (int i = 0; i < 12; i++) {
            boolean west = i < 8;
            float x = west ? 6 + r.nextFloat() * 160 : 190 + r.nextFloat() * 140;
            flies.add(new float[]{x, 205 + r.nextFloat() * 50, r.nextFloat() * 6.3F, r.nextFloat() * 6.3F, r.nextFloat() * 6.3F,
                    west ? 0x7CFFE6 : 0xC89BFF});
        }
        petals.clear();
        embers.clear();
        ash.clear();
    }

    // ------------------------------------------------------------------ sky

    private void stars(GuiGraphics g, float t, float par) {
        for (float[] s : stars) {
            float vis = (1F - wl(s[0])) * (1F - 0.45F * wr(s[0]));
            if (vis <= 0.02F) {
                continue;
            }
            float a = vis * (0.25F + 0.75F * (0.5F + 0.5F * Mth.sin(t * s[3] + s[2])));
            int c = BehemoonButton.argb(a, (int) s[4]);
            int xi = (int) (s[0] + par);
            int yi = (int) s[1];
            g.fill(xi, yi, xi + 1, yi + 1, c);
            if (s[5] > 0) {
                int c2 = BehemoonButton.argb(a * 0.45F, (int) s[4]);
                g.fill(xi - 1, yi, xi, yi + 1, c2);
                g.fill(xi + 1, yi, xi + 2, yi + 1, c2);
                g.fill(xi, yi - 1, xi + 1, yi, c2);
                g.fill(xi, yi + 1, xi + 1, yi + 2, c2);
            }
        }
    }

    private static float gaze(float value, float dt, boolean looking) {
        return Mth.clamp(looking ? value + dt : value - dt * 0.6F, 0F, 3F);
    }

    /** The Dawn Watcher, far beyond the Selenian hills: crown of light, turning ring of glyphs, staff. */
    private void dawnWatcher(GuiGraphics g, float t, float par) {
        float bob = Mth.sin(t * 0.35F) * 1.5F;
        float ox = 18 + par * 2;
        float oy = 16 + bob;
        float hx = ox + 74;
        float hy = oy + 42;
        float look = Math.min(1F, gazeDawn / 1.5F);
        glow(g, hx, hy - 4, 130 + Mth.sin(t * 0.8F) * 8, 1F, 0.92F, 0.6F, 0.42F + 0.2F * look);
        additive(true);
        g.pose().pushPose();
        g.pose().translate(hx, hy - 8, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(t * 5F));
        g.setColor(1F, 0.95F, 0.75F, 0.35F + 0.25F * look);
        blitF(g, RAYS, -48, -48, 96, 96, 128, 128);
        g.pose().popPose();
        additive(false);
        g.pose().pushPose();
        g.pose().translate(hx, hy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(t * 8F));
        g.setColor(1F, 1F, 1F, 0.9F);
        blitF(g, GLYPHS, -50, -50, 100, 100, 100, 100);
        g.pose().popPose();
        g.setColor(1F, 1F, 1F, 1F);
        blitF(g, DAWN, ox, oy, 140, 190, 140, 190);
        additive(true);
        g.setColor(1F, 1F, 1F, 0.55F + 0.25F * Mth.sin(t * 1.3F) + 0.3F * look);
        blitF(g, DAWN_GLOW, ox, oy, 140, 190, 140, 190);
        additive(false);
        g.setColor(1F, 1F, 1F, 1F);
        glow(g, ox + 14, oy + 9, 22, 0.45F, 1F, 0.92F, 0.5F + 0.3F * Mth.sin(t * 2F));
        if (look > 0.05F) { // his calm eyes open on you
            glow(g, hx - 5, hy - 1, 10, 0.8F, 1F, 1F, look);
            glow(g, hx + 5, hy - 1, 10, 0.8F, 1F, 1F, look);
        }
    }

    /** The Dusk Watcher, beyond the volcano: eclipsed sun, horns, hands on his great sword, burning eyes. */
    private void duskWatcher(GuiGraphics g, float t, float par) {
        float bob = Mth.sin(t * 0.3F + 1F) * 1.5F;
        float ox = 360 + par * 2;
        float oy = 12 + bob;
        float hx = ox + 75;
        float hy = oy + 42;
        float beat = Math.max(0F, Mth.sin(t * 1.6F));
        float look = Math.min(1F, gazeDusk / 1.5F);
        glow(g, hx, hy, 160 + beat * 12, 1F, 0.22F, 0.12F, 0.45F + 0.15F * beat + 0.2F * look);
        g.pose().pushPose();
        g.pose().translate(hx, hy, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(t * 3F));
        float pulse = 1F + 0.04F * beat;
        g.pose().scale(pulse, pulse, 1F);
        blitF(g, ECLIPSE, -48, -48, 96, 96, 96, 96);
        g.pose().popPose();
        blitF(g, DUSK, ox, oy, 150, 190, 150, 190);
        additive(true);
        g.setColor(1F, 1F, 1F, 0.5F + 0.3F * beat + 0.3F * look);
        blitF(g, DUSK_GLOW, ox, oy, 150, 190, 150, 190);
        additive(false);
        g.setColor(1F, 1F, 1F, 1F);
        // hateful eyes: they flare now and then, and when you stare at him
        float eyes = Math.max(Math.max(0F, Mth.sin(t * 0.7F)) * Math.max(0F, Mth.sin(t * 2.3F)), look);
        if (eyes > 0.05F) {
            glow(g, hx - 6, hy, 12, 1F, 0.45F, 0.15F, eyes);
            glow(g, hx + 6, hy, 12, 1F, 0.45F, 0.15F, eyes);
        }
    }

    private void crescent(GuiGraphics g, float t, float par) {
        float x = 300 + par * 1.5F;
        float y = 30 + Mth.sin(t * 0.4F) * 1.5F;
        glow(g, x, y, 76, 0.72F, 0.5F, 1F, 0.45F + 0.15F * Mth.sin(t * 1.3F) + lightning * 0.4F);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(Mth.sin(t * 0.5F) * 4F));
        blitF(g, CRESCENT, -20, -20, 40, 40, 40, 40);
        g.pose().popPose();
    }

    private void clouds(GuiGraphics g, float dt, float par) {
        for (float[] c : clouds) {
            c[0] += c[2] * dt;
            if (c[0] > PW + 70) {
                c[0] = -80;
                c[1] = 56 + rng.nextFloat() * 44;
            }
            float cx = c[0] + 32 * c[4];
            float l = wl(cx);
            float r = wr(cx);
            float m = Math.max(0F, 1F - l - r);
            // white over the Selenians, violet wisps over the Crescent, smoke over the Legion
            g.setColor(l + m * 0.6F + r * 0.34F, l + m * 0.48F + r * 0.12F, l + m * 0.88F + r * 0.12F, l * 0.9F + m * 0.42F + r * 0.75F);
            g.pose().pushPose();
            g.pose().translate(c[0] + par * 2, c[1], 0);
            g.pose().scale(c[4], c[4], 1F);
            RenderSystem.enableBlend();
            g.blit(CLOUDS, 0, 0, 0, 0F, 26F * (int) c[3], 64, 26, 64, 78);
            g.pose().popPose();
        }
        g.setColor(1F, 1F, 1F, 1F);
    }

    /** Violet lightning on the Crescent mountains. */
    private void lightning(GuiGraphics g, float t, float dt, float par) {
        if (t > nextLightning) {
            lightning = 1F;
            lightningX = 205 + rng.nextFloat() * 120;
            nextLightning = t + 9 + rng.nextFloat() * 10;
        }
        if (lightning <= 0) {
            return;
        }
        float a = lightning * (0.7F + 0.3F * Mth.sin(t * 60F));
        glow(g, lightningX + par * 3, 110, 150, 0.75F, 0.5F, 1F, a * 0.6F);
        if (lightning > 0.55F) {
            Random r = new Random((long) (lightningX * 1000));
            float x = lightningX + par * 3;
            int col = BehemoonButton.argb(a, 0xEEDDFF);
            for (int y = 8; y < 118; y += 3) {
                float nx = x + (r.nextFloat() - 0.5F) * 6;
                g.fill((int) Math.min(x, nx), y, (int) Math.max(x, nx) + 1, y + 3, col);
                x = nx;
            }
        }
        lightning = Math.max(0F, lightning - dt * 2.2F);
    }

    // ------------------------------------------------------------------ ground

    private void smoke(GuiGraphics g, float t, float dt, float par, boolean particles) {
        if (particles && t > nextSmoke) {
            smoke.add(new float[]{VOLCANO_X + (rng.nextFloat() - 0.5F) * 6, VOLCANO_Y - 2, 0, 5 + rng.nextFloat() * 3, rng.nextInt(3)});
            nextSmoke = t + 0.5F + rng.nextFloat() * 0.4F;
        }
        for (int i = smoke.size() - 1; i >= 0; i--) {
            float[] s = smoke.get(i);
            s[2] += dt;
            if (s[2] > s[3]) {
                smoke.remove(i);
                continue;
            }
            float f = s[2] / s[3];
            float y = s[1] - s[2] * 9;
            float x = s[0] - s[2] * 3.5F + Mth.sin(s[2] * 1.3F + s[4]) * 2;
            float scale = 0.25F + f * 0.75F;
            float a = Math.min(1F, s[2] / 0.6F) * (1F - f) * 0.75F;
            g.setColor(0.32F - f * 0.12F, 0.12F, 0.12F, a);
            g.pose().pushPose();
            g.pose().translate(x + par - 32 * scale, y - 13 * scale, 0);
            g.pose().scale(scale, scale, 1F);
            RenderSystem.enableBlend();
            g.blit(CLOUDS, 0, 0, 0, 0F, 26F * (int) s[4], 64, 26, 64, 78);
            g.pose().popPose();
        }
        g.setColor(1F, 1F, 1F, 1F);
        glow(g, VOLCANO_X + par, VOLCANO_Y, 40, 1F, 0.45F, 0.15F, 0.45F + 0.25F * Mth.sin(t * 2.2F));
    }

    private void flames(GuiGraphics g, float t, float par) {
        for (int i = 0; i < FLAMES.length; i++) {
            float x = FLAMES[i][0] + par;
            float y = Y_FRONT + FLAMES[i][1];
            int frame = (int) (t * 9 + i * 1.7F) & 3;
            float flick = 0.8F + 0.2F * Mth.sin(t * 11 + i * 2.3F);
            glow(g, x, y - 8, 30, 1F, 0.5F, 0.15F, 0.55F * flick);
            g.pose().pushPose();
            g.pose().translate(x - 6, y - 19 * flick - 1, 0);
            g.pose().scale(1F, flick, 1F);
            RenderSystem.enableBlend();
            g.blit(FIRE, 0, 0, 0, 12F * frame, 0F, 12, 20, 48, 20);
            g.pose().popPose();
        }
    }

    /** Light glinting on the Selenian pond. */
    private void pond(GuiGraphics g, float t, float par) {
        long step = (long) (t * 3);
        Random r = new Random(step * 31L);
        for (int i = 0; i < 7; i++) {
            float u = r.nextFloat() * 2 - 1;
            float v = r.nextFloat() * 2 - 1;
            if (u * u + v * v > 0.8F) {
                continue;
            }
            int x = (int) (52 + u * 28 + par);
            int y = (int) (Y_FRONT + 61 + v * 5);
            float a = 0.5F + 0.5F * Mth.sin(t * 8 + i);
            g.fill(x, y, x + 2, y + 1, BehemoonButton.argb(a, 0xE6FFFF));
        }
    }

    // ------------------------------------------------------------------ battle

    /** Turquoise and red bolts thrown from both sides onto the battlefield, violet clashes. */
    private void battle(GuiGraphics g, float t, float dt, float par, boolean particles) {
        if (particles && t > nextBolt) {
            boolean both = rng.nextFloat() < 0.25F;
            boolean fromLeft = both || rng.nextBoolean();
            float tx = 240 + rng.nextFloat() * 55;
            float ty = Y_MID + 58 + rng.nextFloat() * 10;
            if (fromLeft) {
                bolts.add(new float[]{150 + rng.nextFloat() * 20, Y_MID + 30 + rng.nextFloat() * 14, tx, ty, 0, 0.9F, 0x6CFFE0, 0});
            }
            if (both || !fromLeft) {
                bolts.add(new float[]{352 + rng.nextFloat() * 20, Y_MID + 26 + rng.nextFloat() * 14, tx + (both ? 0 : 6), ty, 0, 0.9F,
                        0xFF4A2A, 1});
            }
            nextBolt = t + 2.5F + rng.nextFloat() * 4F;
        }
        for (int i = bolts.size() - 1; i >= 0; i--) {
            float[] b = bolts.get(i);
            b[4] += dt;
            float f = b[4] / b[5];
            if (f >= 1F) {
                impact(b[2], b[3], (int) b[6]);
                bolts.remove(i);
                continue;
            }
            for (int s = 0; s < 14; s++) {
                float ff = Math.max(0F, f - s * 0.018F);
                float x = Mth.lerp(ff, b[0], b[2]) + par;
                float y = Mth.lerp(ff, b[1], b[3]) - Mth.sin(ff * (float) Math.PI) * 26;
                int color = s < 2 ? 0xFFFFFF : (int) b[6];
                int size = s < 4 ? 2 : 1;
                g.fill((int) x, (int) y, (int) x + size, (int) y + size, BehemoonButton.argb(1F - s / 14F, color));
            }
            float hx = Mth.lerp(f, b[0], b[2]) + par;
            float hy = Mth.lerp(f, b[1], b[3]) - Mth.sin(f * (float) Math.PI) * 26;
            int c = (int) b[6];
            glow(g, hx, hy, 14, ((c >> 16) & 255) / 255F, ((c >> 8) & 255) / 255F, (c & 255) / 255F, 0.9F);
        }
        if (clash > 0) {
            float r = ((clashColor >> 16) & 255) / 255F;
            float gg = ((clashColor >> 8) & 255) / 255F;
            float b = (clashColor & 255) / 255F;
            glow(g, clashX + par, clashY, 40 + (1 - clash) * 30, (r + 0.7F) / 2, (gg + 0.4F) / 2, (b + 1F) / 2, clash * 0.9F);
            clash = Math.max(0F, clash - dt * 1.6F);
        }
        for (int i = sparks.size() - 1; i >= 0; i--) {
            float[] s = sparks.get(i);
            s[4] += dt;
            if (s[4] > s[5]) {
                sparks.remove(i);
                continue;
            }
            s[3] += 60 * dt;
            s[0] += s[2] * dt;
            s[1] += s[3] * dt;
            float a = 1F - s[4] / s[5];
            g.fill((int) (s[0] + par), (int) s[1], (int) (s[0] + par) + 1, (int) s[1] + 1, BehemoonButton.argb(a, (int) s[6]));
        }
    }

    private void impact(float x, float y, int color) {
        clash = 1F;
        clashX = x;
        clashY = y;
        clashColor = color;
        for (int i = 0; i < 16; i++) {
            float ang = rng.nextFloat() * (float) Math.PI * 2;
            float sp = 15 + rng.nextFloat() * 30;
            int c = rng.nextFloat() < 0.5F ? 0xC89BFF : color;
            sparks.add(new float[]{x, y, Mth.cos(ang) * sp, Mth.sin(ang) * sp - 25, 0, 0.5F + rng.nextFloat() * 0.5F, c});
        }
    }

    // ------------------------------------------------------------------ particles

    private void petals(GuiGraphics g, float dt, float par) {
        int[] colors = {0xB8F5B0, 0xFFC4DC, 0xFFFFFF, 0x8CE6C8};
        while (petals.size() < 22) {
            petals.add(new float[]{-10 + rng.nextFloat() * 170, 60 + rng.nextFloat() * 150, 6 + rng.nextFloat() * 9, 2 + rng.nextFloat() * 4,
                    0, 7 + rng.nextFloat() * 6, colors[rng.nextInt(colors.length)], rng.nextFloat() * 6.3F});
        }
        for (int i = petals.size() - 1; i >= 0; i--) {
            float[] p = petals.get(i);
            p[4] += dt;
            p[0] += p[2] * dt;
            p[1] += (p[3] + Mth.sin(p[4] * 2.1F + p[7]) * 6) * dt;
            if (p[4] > p[5] || p[0] > B2 || p[1] > PH) {
                petals.remove(i);
                continue;
            }
            // crossing into the Crescent lands, they turn violet and fade
            float l = wl(p[0]);
            int color = BehemoonButton.lerp(0xC89BFF, (int) p[6], l);
            float a = Math.min(1F, p[4] / 0.8F) * Math.min(1F, (p[5] - p[4]) / 1.2F) * (0.3F + 0.7F * l);
            int x = (int) (p[0] + par);
            int y = (int) p[1];
            g.fill(x, y, x + (Mth.sin(p[4] * 4 + p[7]) > 0 ? 2 : 1), y + 1, BehemoonButton.argb(a, color));
        }
    }

    private void fireflies(GuiGraphics g, float t, float par) {
        for (float[] f : flies) {
            float x = f[0] + Mth.sin(t * 0.45F + f[2]) * 14 + Mth.sin(t * 1.3F + f[4]) * 3 + par;
            float y = f[1] + Mth.sin(t * 0.7F + f[3]) * 6;
            float a = 0.25F + 0.75F * (0.5F + 0.5F * Mth.sin(t * 2.1F + f[4]));
            int c = (int) f[5];
            glow(g, x, y, 10, ((c >> 16) & 255) / 255F, ((c >> 8) & 255) / 255F, (c & 255) / 255F, a * 0.7F);
            g.fill((int) x, (int) y, (int) x + 1, (int) y + 1, BehemoonButton.argb(a, 0xF4FFFF));
        }
    }

    private void embers(GuiGraphics g, float t, float dt, float par) {
        int[] colors = {0xFF8A2A, 0xFFC04A, 0xFF4A2A, 0xFFE08A};
        while (embers.size() < 34) {
            boolean anywhere = t < 0.5F;
            embers.add(new float[]{B2 - 10 + rng.nextFloat() * (PW - B2 + 10), anywhere ? 120 + rng.nextFloat() * 150 : PH + 2,
                    -(2 + rng.nextFloat() * 6), -(9 + rng.nextFloat() * 15), 0, 4 + rng.nextFloat() * 5, colors[rng.nextInt(colors.length)],
                    rng.nextFloat() < 0.2F ? 2 : 1});
        }
        for (int i = embers.size() - 1; i >= 0; i--) {
            float[] e = embers.get(i);
            e[4] += dt;
            e[0] += (e[2] + Mth.sin(e[4] * 1.9F + i) * 3) * dt;
            e[1] += e[3] * dt;
            if (e[4] > e[5] || e[1] < 60) {
                embers.remove(i);
                continue;
            }
            // drifting over the Crescent lands, they turn violet and fade
            float r = wr(e[0]);
            int color = BehemoonButton.lerp(0xC89BFF, (int) e[6], r);
            float a = Math.min(1F, e[4] / 0.5F) * Math.min(1F, (e[5] - e[4]) / 1.2F) * (0.25F + 0.75F * r);
            int size = (int) e[7];
            g.fill((int) (e[0] + par), (int) e[1], (int) (e[0] + par) + size, (int) e[1] + size, BehemoonButton.argb(a, color));
        }
    }

    private void ash(GuiGraphics g, float t, float dt, float par) {
        while (ash.size() < 18) {
            ash.add(new float[]{B2 + rng.nextFloat() * (PW - B2), -5 - rng.nextFloat() * 120, 6 + rng.nextFloat() * 8, rng.nextFloat() * 6.3F});
        }
        for (int i = ash.size() - 1; i >= 0; i--) {
            float[] a = ash.get(i);
            a[1] += a[2] * dt;
            a[0] += Mth.sin(t * 1.2F + a[3]) * 4 * dt;
            if (a[1] > PH) {
                ash.remove(i);
                continue;
            }
            float alpha = 0.5F * wr(a[0]);
            g.fill((int) (a[0] + par), (int) a[1], (int) (a[0] + par) + 1, (int) a[1] + 1, BehemoonButton.argb(alpha, 0x8A7A78));
        }
    }

    /** Soft coloured veils breathing on the two borders. */
    private void veils(GuiGraphics g, float t) {
        additive(true);
        g.setColor(0.45F, 0.95F, 0.85F, 0.06F + 0.03F * Mth.sin(t * 0.8F));
        blitF(g, VEIL, B1 - 40 + Mth.sin(t * 0.3F) * 8, 0, 80, PH, 64, 64);
        g.setColor(1F, 0.35F, 0.45F, 0.06F + 0.03F * Mth.sin(t * 0.7F + 2));
        blitF(g, VEIL, B2 - 40 + Mth.sin(t * 0.27F + 1) * 8, 0, 80, PH, 64, 64);
        additive(false);
        g.setColor(1F, 1F, 1F, 1F);
    }

    // ------------------------------------------------------------------ helpers

    private static void layer(GuiGraphics g, ResourceLocation tex, float y, int h, float dx) {
        blitF(g, tex, dx, y, PW, h, PW, h);
    }

    private static void glowLayer(GuiGraphics g, ResourceLocation tex, float y, int h, float dx, float alpha) {
        additive(true);
        g.setColor(1F, 1F, 1F, Mth.clamp(alpha, 0F, 1F));
        blitF(g, tex, dx, y, PW, h, PW, h);
        g.setColor(1F, 1F, 1F, 1F);
        additive(false);
    }

    /** Coloured soft light (additive). */
    static void glow(GuiGraphics g, float x, float y, float size, float r, float gg, float b, float alpha) {
        if (alpha <= 0.01F) {
            return;
        }
        additive(true);
        g.setColor(r, gg, b, Math.min(1F, alpha));
        blitF(g, GLOW, x - size / 2, y - size / 2, size, size, 128, 128);
        g.setColor(1F, 1F, 1F, 1F);
        additive(false);
    }

    static void additive(boolean on) {
        RenderSystem.enableBlend();
        if (on) {
            RenderSystem.blendFunc(GlStateManager.SourceFactor.SRC_ALPHA, GlStateManager.DestFactor.ONE);
        } else {
            RenderSystem.defaultBlendFunc();
        }
    }

    /** Whole texture stretched over a float rectangle (translate + scale, so movement stays smooth). */
    static void blitF(GuiGraphics g, ResourceLocation tex, float x, float y, float w, float h, int texW, int texH) {
        // plain rectangles (fill) switch blending off when they are drawn: always switch it back on
        RenderSystem.enableBlend();
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(w / texW, h / texH, 1F);
        g.blit(tex, 0, 0, 0, 0F, 0F, texW, texH, texW, texH);
        g.pose().popPose();
    }
}
