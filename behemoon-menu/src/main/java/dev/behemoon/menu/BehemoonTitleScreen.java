package dev.behemoon.menu;

import com.mojang.math.Axis;
import net.minecraft.SharedConstants;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.LanguageSelectScreen;
import net.minecraft.client.gui.screens.OptionsScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.SafetyScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraftforge.client.gui.ModListScreen;
import net.minecraftforge.fml.ModList;

import java.util.Random;

/**
 * The Behemoon title screen. Same button places as the vanilla one (so the buttons other mods add next to them
 * stay in place), everything else is ours: the animated scene, the BEHEMOON logo, a themed splash, the buttons.
 */
public class BehemoonTitleScreen extends TitleScreen {

    static final ResourceLocation LOGO = new ResourceLocation(BehemoonMenu.MODID, "textures/gui/logo.png");
    private static final int LOGO_W = 497;
    private static final int LOGO_H = 89;
    private static final int SPLASHES = 24;

    private final MenuScene scene = new MenuScene();
    private String splashKey = "behemoon_menu.splash.0";

    public BehemoonTitleScreen() {
        super(false);
    }

    @Override
    public void added() {
        scene.reset();
        splashKey = "behemoon_menu.splash." + new Random().nextInt(SPLASHES);
    }

    @Override
    protected void init() {
        int row = this.height / 4 + 48;
        int cx = this.width / 2;

        this.addRenderableWidget(new BehemoonButton(cx - 100, row, 200, 20, Component.translatable("menu.singleplayer"),
                b -> this.minecraft.setScreen(new SelectWorldScreen(this))));

        BehemoonButton multi = new BehemoonButton(cx - 100, row + 24, 200, 20, Component.translatable("menu.multiplayer"),
                b -> this.minecraft.setScreen(this.minecraft.options.skipMultiplayerWarning
                        ? new JoinMultiplayerScreen(this) : new SafetyScreen(this)));
        multi.active = this.minecraft.allowsMultiplayer();
        this.addRenderableWidget(multi);

        this.addRenderableWidget(new BehemoonButton(cx - 100, row + 48, 200, 20, Component.translatable("fml.menu.mods"),
                b -> this.minecraft.setScreen(new ModListScreen(this))));

        this.addRenderableWidget(new BehemoonButton(cx - 100, row + 84, 98, 20, Component.translatable("menu.options"),
                b -> this.minecraft.setScreen(new OptionsScreen(this, this.minecraft.options))));
        this.addRenderableWidget(new BehemoonButton(cx + 2, row + 84, 98, 20, Component.translatable("menu.quit"),
                b -> this.minecraft.stop()));

        this.addRenderableWidget(new BehemoonButton(cx - 124, row + 84, 20, 20, Component.translatable("narrator.button.language"),
                b -> this.minecraft.setScreen(new LanguageSelectScreen(this, this.minecraft.options, this.minecraft.getLanguageManager())), 0));
        this.addRenderableWidget(new BehemoonButton(cx + 104, row + 84, 20, 20, Component.translatable("narrator.button.accessibility"),
                b -> this.minecraft.setScreen(new AccessibilityOptionsScreen(this, this.minecraft.options)), 1));
    }

    @Override
    public void tick() {
    }

    @Override
    public void removed() {
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        for (GuiEventListener listener : this.children()) {
            if (listener.mouseClicked(mouseX, mouseY, button)) {
                this.setFocused(listener);
                if (button == 0) {
                    this.setDragging(true);
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        scene.render(g, this.width, this.height, mouseX, mouseY);
        float t = scene.time();

        // logo: drops in, then floats, with a breathing glow behind
        float intro = ease(Mth.clamp((t - 0.2F) / 1.3F, 0F, 1F));
        int logoW = Math.min(300, this.width - 40);
        float logoH = logoW * LOGO_H / (float) LOGO_W;
        float logoX = (this.width - logoW) / 2F;
        float logoY = Math.max(6, this.height / 4 + 48 - 16 - logoH) - (1 - intro) * 24 + Mth.sin(t * 0.9F) * 1.5F;
        // one glow per territory behind its letters: turquoise, violet, red
        float glowA = intro * (0.32F + 0.12F * Mth.sin(t * 1.3F));
        float gs = logoH * 2.2F;
        MenuScene.glow(g, logoX + logoW * 0.13F, logoY + logoH / 2, gs, 0.35F, 1F, 0.85F, glowA);
        MenuScene.glow(g, logoX + logoW * 0.45F, logoY + logoH / 2, gs * 1.15F, 0.7F, 0.42F, 1F, glowA);
        MenuScene.glow(g, logoX + logoW * 0.8F, logoY + logoH / 2, gs * 1.1F, 1F, 0.3F, 0.15F, glowA);
        g.setColor(1F, 1F, 1F, intro);
        MenuScene.blitF(g, LOGO, logoX, logoY, logoW, logoH, LOGO_W, LOGO_H);
        g.setColor(1F, 1F, 1F, 1F);

        float ui = Mth.clamp((t - 0.7F) / 0.8F, 0F, 1F);
        if (ui > 0.03F) {
            renderSplash(g, logoX + logoW - 24, logoY + logoH - 4, ui);
        }

        for (GuiEventListener listener : this.children()) {
            if (listener instanceof AbstractWidget widget) {
                widget.setAlpha(ui);
            }
            if (listener instanceof Renderable renderable) {
                renderable.render(g, mouseX, mouseY, partialTick);
            }
        }

        if (ui > 0.03F) {
            int a = Mth.clamp((int) (ui * 255), 4, 255) << 24;
            Component version = Component.translatable("behemoon_menu.version", MenuConfig.PACK_VERSION.get(),
                    SharedConstants.getCurrentVersion().getName(), ModList.get().size());
            g.drawString(this.font, version, 3, this.height - 10, 0xC8B4D8 | a, true);
            Component copyright = Component.literal("Copyright Mojang AB. Do not distribute!");
            g.drawString(this.font, copyright, this.width - this.font.width(copyright) - 3, this.height - 10, 0xC8B4D8 | a, true);
            Component signature = Component.translatable("behemoon_menu.made_by");
            g.drawString(this.font, signature, this.width - this.font.width(signature) - 3, this.height - 21, 0xFF8CC8 | a, true);
        }

        // fade in from black
        float fade = 1F - Mth.clamp(t / 1.2F, 0F, 1F);
        if (fade > 0) {
            g.fill(0, 0, this.width, this.height, BehemoonButton.argb(fade, 0x000000));
        }
    }

    private void renderSplash(GuiGraphics g, float x, float y, float alpha) {
        Component splash = Component.translatable(splashKey);
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().mulPose(Axis.ZP.rotationDegrees(-18F));
        float pulse = 1.8F - Mth.abs(Mth.sin((Util.getMillis() % 1000L) / 1000F * (float) Math.PI * 2F) * 0.1F);
        pulse = pulse * 100F / (this.font.width(splash) + 32);
        g.pose().scale(pulse, pulse, pulse);
        int a = Mth.clamp((int) (alpha * 255), 4, 255) << 24;
        g.drawCenteredString(this.font, splash, 0, -8, 0xFFDCB453 & 0xFFFFFF | a);
        g.pose().popPose();
    }

    private static float ease(float x) {
        return 1F - (1F - x) * (1F - x) * (1F - x);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean shouldCloseOnEsc() {
        return false;
    }

    /** Back here from the screens it opens. */
    public Screen self() {
        return this;
    }
}
