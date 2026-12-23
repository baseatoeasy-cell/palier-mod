package dev.behemoon.paliers.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.math.Axis;
import dev.behemoon.paliers.Paliers;
import dev.behemoon.paliers.Tier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;

import java.util.Random;

/**
 * 1.10.0 (Alexandre) - the opening scene played when entering the world: a black moon rises, the name of the world is
 * revealed, and the player's eyes open on a world that is already loaded. It lasts long enough to be seen, waits for the
 * land around the player, and can be skipped with any key once that land is there.
 */
public final class IntroScreen extends Screen {

    private static final float FULL = 9.0F;       // seconds, first arrival in a world
    private static final float SHORT = 5.0F;      // seconds, next times
    private static final float LONGEST = 35.0F;   // never waits more than this for the land
    private static final float OUTRO = 1.8F;
    private static final int RADIUS = 6;          // chunks waited for

    private final boolean first;
    private final int tier;
    private final long start = Util.getMillis();
    private long outro = -1;
    private boolean skip = false;
    private float land = 0;
    private int soundStep = 0;
    private boolean over = false;

    public IntroScreen(boolean first, int tier) {
        super(Component.literal("Behemoon"));
        this.first = first;
        this.tier = tier;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        skip = true;
        return true;
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        skip = true;
        return true;
    }

    @Override
    public void removed() {
        if (!over) {
            over = true;
            ClientArrival.finished();
        }
    }

    // ------------------------------------------------------------------ time

    private float seconds() {
        return (Util.getMillis() - start) / 1000F;
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0F, 1F);
        return t * t * (3F - 2F * t);
    }

    @Override
    public void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level != null && mc.player != null) {
            ChunkPos at = mc.player.chunkPosition();
            int radius = Math.min(RADIUS, Math.max(2, mc.options.getEffectiveRenderDistance() - 1));
            int total = 0;
            int there = 0;
            for (int x = -radius; x <= radius; x++) {
                for (int z = -radius; z <= radius; z++) {
                    total++;
                    if (mc.level.getChunkSource().hasChunk(at.x + x, at.z + z)) {
                        there++;
                    }
                }
            }
            land = Math.max(land, there / (float) total);
        }
        float t = seconds();
        sounds(t);
        boolean ready = land >= 0.98F;
        float wanted = first ? FULL : SHORT;
        if (outro < 0 && (ready && (t >= wanted || skip && t > 1F) || t >= LONGEST)) {
            outro = Util.getMillis();
            play(SoundEvents.BEACON_POWER_SELECT, 0.8F, 0.5F);
        }
        if (outro >= 0 && Util.getMillis() - outro >= OUTRO * 1000F) {
            onClose();
        }
    }

    private void sounds(float t) {
        if (soundStep == 0 && t > 0.3F) {
            soundStep++;
            play(SoundEvents.BEACON_AMBIENT, 0.5F, 0.9F);
        } else if (soundStep == 1 && t > 1.0F) {
            soundStep++;
            play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.6F, 0.8F);
        } else if (soundStep == 2 && t > reveal()) {
            soundStep++;
            play(SoundEvents.BELL_RESONATE, 0.7F, 0.9F);
        } else if (soundStep == 3 && t > reveal() + 0.5F) {
            soundStep++;
            play(SoundEvents.AMETHYST_BLOCK_CHIME, 0.9F, 1.0F);
        } else if (soundStep == 4 && t > reveal() + 1.1F) {
            soundStep++;
            play(SoundEvents.AMETHYST_BLOCK_CHIME, 1.3F, 1.0F);
        }
    }

    private static void play(SoundEvent sound, float pitch, float volume) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(sound, pitch, volume));
    }

    /** When the name of the world appears. */
    private float reveal() {
        return first ? 2.4F : 1.2F;
    }

    /** 0 = eyes closed, 1 = open. */
    float opening() {
        return outro < 0 ? 0F : Mth.clamp((Util.getMillis() - outro) / (OUTRO * 1000F), 0F, 1F);
    }

    // ------------------------------------------------------------------ picture

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        scene(g, seconds(), opening());
    }

    /** t = seconds since the beginning, open = 0 (eyes closed) to 1 (the world). Also used by the pictures of the tests. */
    void scene(GuiGraphics g, float t, float open) {
        float lids = ease(open);
        int half = Math.round(height / 2F * (1F - lids));
        if (half > 0) {
            g.enableScissor(0, 0, width, half);
            backdrop(g, t);
            g.disableScissor();
            g.enableScissor(0, height - half, width, height);
            backdrop(g, t);
            g.disableScissor();
            if (open > 0) {     // the edge of the eyelids
                g.fillGradient(0, half - 6, width, half, 0x00FFFFFF, 0x30B57BFF);
                g.fillGradient(0, height - half, width, height - half + 6, 0x30B57BFF, 0x00FFFFFF);
            }
        }
        float alpha = 1F - ease(open * 1.6F);
        if (alpha > 0.02F) {
            RenderSystem.enableBlend();
            title(g, t, alpha);
            RenderSystem.disableBlend();
        }
        g.setColor(1F, 1F, 1F, 1F);
    }

    private void backdrop(GuiGraphics g, float t) {
        g.fillGradient(0, 0, width, height, 0xFF04020A, 0xFF170B2C);
        Random random = new Random(77);
        for (int i = 0; i < 170; i++) {
            int x = (int) (random.nextFloat() * width);
            int y = (int) (random.nextFloat() * height * 0.86F);
            float phase = random.nextFloat() * 6.28F;
            float light = (0.35F + 0.65F * Math.abs(Mth.sin(t * (0.5F + random.nextFloat()) + phase))) * ease(t * 1.2F - i / 170F);
            int tint = i % 7 == 0 ? 0x4FE0C6 : i % 11 == 0 ? 0xFF8A70 : 0xE8E4FF;
            int size = i % 13 == 0 ? 2 : 1;
            g.fill(x, y, x + size, y + size, (Mth.clamp((int) (light * 230), 4, 255) << 24) | tint);
        }
        // the three lands of the main menu, at the bottom, rising out of the dark
        float rise = 1F - ease(t / 4F);
        RenderSystem.enableBlend();
        int farH = Math.round(width * 130F / 520F);
        g.setColor(0.42F, 0.38F, 0.55F, ease(t / 3F));
        g.blit(tex("far"), 0, height - farH + Math.round(rise * 40), width, farH, 0F, 0F, 520, 130, 520, 130);
        int frontH = Math.round(width * 70F / 520F);
        g.setColor(0.30F, 0.27F, 0.40F, ease(t / 3F));
        g.blit(tex("front"), 0, height - frontH + 6 + Math.round(rise * 70), width, frontH, 0F, 0F, 520, 70, 520, 70);
        g.setColor(1F, 1F, 1F, 1F);
        RenderSystem.disableBlend();
    }

    private void title(GuiGraphics g, float t, float alpha) {
        int cx = width / 2;
        float in = ease((t - 0.4F) / 2.2F);
        int moonY = Math.round(height * 0.31F + (1F - in) * height * 0.22F);
        float moon = Math.min(height * 0.36F, 130F);
        // light, rays, circle of signs, eclipse
        sprite(g, "glow_white", cx, moonY, moon * 2.6F, 0F, 0.62F, 0.35F, 0.95F, alpha * in * 0.55F);
        sprite(g, "rays", cx, moonY, moon * 2.1F, t * 5F, 1F, 0.75F, 0.62F, alpha * in * 0.45F);
        sprite(g, "rays", cx, moonY, moon * 1.7F, -t * 8F, 0.55F, 0.9F, 0.9F, alpha * in * 0.30F);
        sprite(g, "glyph_ring", cx, moonY, moon * 1.45F, -t * 6F, 1F, 1F, 1F, alpha * ease((t - 1.2F) / 1.5F) * 0.8F);
        sprite(g, "eclipse", cx, moonY, moon * (0.92F + 0.02F * Mth.sin(t * 1.7F)), 0F, 1F, 1F, 1F, alpha * in);

        // the name, opened from its middle
        float name = ease((t - reveal()) / 1.3F);
        int logoW = Math.min(Math.round(width * 0.72F), 420);
        int logoH = Math.round(logoW * 89F / 497F);
        int logoY = Math.round(height * 0.60F) - logoH / 2;
        if (name > 0) {
            int shown = Math.round(logoW / 2F * name);
            float u = 497F * (0.5F - name / 2F);
            g.setColor(1F, 1F, 1F, alpha);
            g.blit(tex("logo"), cx - shown, logoY, shown * 2, logoH, u, 0F, Math.max(1, Math.round(497F * name)), 89, 497, 89);
            g.setColor(1F, 1F, 1F, 1F);
            if (name < 1F) {
                int a = (int) (alpha * (1F - name) * 255) << 24;
                g.fill(cx - shown - 1, logoY - 4, cx - shown + 1, logoY + logoH + 4, a | 0xFFFFFF);
                g.fill(cx + shown - 1, logoY - 4, cx + shown + 1, logoY + logoH + 4, a | 0xFFFFFF);
            }
        }

        // the words
        String who = Minecraft.getInstance().getUser().getName();
        Component line1 = Component.translatable(first ? "paliers.intro.first" : "paliers.intro.back", who);
        Component line2 = first ? Component.translatable("paliers.intro.first2")
                : Component.translatable("paliers.intro.back2", Component.translatable("paliers.tier." + Tier.id(tier)));
        float words = t - reveal() - 1.4F;
        text(g, line1, cx, logoY + logoH + 12, 0xF2EAFF, alpha * ease(words / 0.8F));
        text(g, line2, cx, logoY + logoH + 26, 0xB9A7E0, alpha * ease((words - 0.9F) / 0.8F));

        // the land being loaded
        int barW = 150;
        int barY = height - 26;
        float bar = alpha * ease((t - 0.8F) / 0.8F);
        int a = (int) (bar * 255);
        if (a > 8) {
            g.fill(cx - barW / 2 - 1, barY - 1, cx + barW / 2 + 1, barY + 3, (a / 3) << 24 | 0xB57BFF);
            g.fill(cx - barW / 2, barY, cx - barW / 2 + Math.round(barW * land), barY + 2, a << 24 | 0x4FE0C6);
            boolean ready = land >= 0.98F;
            Component state = ready ? Component.translatable("paliers.intro.ready") : Component.translatable("paliers.intro.loading", Math.round(land * 100));
            text(g, state, cx, barY - 12, ready ? 0x8FE9D6 : 0x9A8FB5, bar * (ready ? 0.65F + 0.35F * Mth.sin(t * 3F) : 1F));
        }
    }

    private void text(GuiGraphics g, Component text, int x, int y, int rgb, float alpha) {
        int a = (int) (Mth.clamp(alpha, 0F, 1F) * 255);
        if (a > 8) {
            g.drawCenteredString(font, text, x, y, a << 24 | rgb);
        }
    }

    private static void sprite(GuiGraphics g, String name, int x, int y, float size, float degrees, float r, float gr, float b, float alpha) {
        if (alpha <= 0.01F || size < 2F) {
            return;
        }
        int s = Math.round(size);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        if (degrees != 0F) {
            g.pose().mulPose(Axis.ZP.rotationDegrees(degrees));
        }
        g.setColor(r, gr, b, Mth.clamp(alpha, 0F, 1F));
        g.blit(tex(name), -s / 2, -s / 2, s, s, 0F, 0F, 64, 64, 64, 64);
        g.setColor(1F, 1F, 1F, 1F);
        g.pose().popPose();
    }

    private static ResourceLocation tex(String name) {
        return new ResourceLocation(Paliers.MODID, "textures/intro/" + name + ".png");
    }
}
