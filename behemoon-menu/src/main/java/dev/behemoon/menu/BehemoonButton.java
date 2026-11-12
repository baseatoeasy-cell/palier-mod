package dev.behemoon.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/** Dark stone button with a violet edge; on hover the edge glows magenta and a shine runs across. */
public class BehemoonButton extends Button {

    static final ResourceLocation ICONS = new ResourceLocation(BehemoonMenu.MODID, "textures/gui/button_icons.png");

    /** -1: text button; 0: globe (language); 1: person (accessibility). */
    private final int icon;
    private float hover; // 0..1, eased

    public BehemoonButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        this(x, y, width, height, message, onPress, -1);
    }

    public BehemoonButton(int x, int y, int width, int height, Component message, OnPress onPress, int icon) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.icon = icon;
    }

    static int argb(float a, int rgb) {
        return (Mth.clamp((int) (a * 255), 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    static int lerp(int c1, int c2, float t) {
        int r = (int) Mth.lerp(t, (c1 >> 16) & 255, (c2 >> 16) & 255);
        int g = (int) Mth.lerp(t, (c1 >> 8) & 255, (c2 >> 8) & 255);
        int b = (int) Mth.lerp(t, c1 & 255, c2 & 255);
        return (r << 16) | (g << 8) | b;
    }

    @Override
    protected void renderWidget(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        boolean hot = this.active && this.isHoveredOrFocused();
        hover = Mth.clamp(hover + (hot ? 0.12F : -0.08F), 0F, 1F);
        float a = this.alpha;
        int x = getX();
        int y = getY();
        int w = this.width;
        int h = this.height;
        float pulse = 0.5F + 0.5F * Mth.sin(Util.getMillis() / 230F);

        RenderSystem.enableBlend();
        if (hover > 0) {
            g.fill(x - 2, y - 2, x + w + 2, y + h + 2, argb(a * hover * (0.16F + 0.12F * pulse), 0xFF5FAE));
        }
        int body = lerp(0x120A1C, 0x2E1240, hover);
        g.fill(x, y, x + w, y + h, argb(a * (0.80F + 0.10F * hover), body));
        g.fillGradient(x + 1, y + 1, x + w - 1, y + h / 2, argb(a * 0.10F, 0xFFFFFF), argb(0F, 0xFFFFFF));
        g.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, argb(a * 0.35F, 0x000000));

        if (hover > 0.01F) { // shine running across
            int span = w + 20;
            int sx = x - 10 + (int) ((Util.getMillis() / 4L) % span);
            g.fill(Math.max(x + 1, sx), y + 1, Math.min(x + w - 1, sx + 4), y + h - 1, argb(a * 0.10F * hover, 0xFFFFFF));
        }

        int edge;
        if (!this.active) {
            edge = 0x463C50;
        } else {
            edge = lerp(0x5B3A7A, lerp(0xFF5FAE, 0xFFC4E4, pulse), hover);
        }
        int ec = argb(a, edge);
        g.fill(x, y, x + w, y + 1, ec);
        g.fill(x, y + h - 1, x + w, y + h, ec);
        g.fill(x, y, x + 1, y + h, ec);
        g.fill(x + w - 1, y, x + w, y + h, ec);
        if (hover > 0.01F) { // small diamonds on the sides
            int cy = y + h / 2;
            int dc = argb(a * hover, 0xFFD0EA);
            g.fill(x - 3, cy - 1, x - 2, cy + 1, dc);
            g.fill(x + w + 2, cy - 1, x + w + 3, cy + 1, dc);
        }

        int textColor = !this.active ? 0x8A8090 : lerp(0xDCCDEB, 0xFFF2F8, hover);
        if (icon >= 0) {
            float r = ((textColor >> 16) & 255) / 255F;
            float gg = ((textColor >> 8) & 255) / 255F;
            float b = (textColor & 255) / 255F;
            g.setColor(r, gg, b, a);
            g.blit(ICONS, x + (w - 12) / 2, y + (h - 12) / 2, icon * 12, 0, 12, 12, 24, 12);
            g.setColor(1F, 1F, 1F, 1F);
        } else if (a > 0.03F) { // (an alpha of 0 would be drawn opaque by the font)
            Font font = Minecraft.getInstance().font;
            this.renderString(g, font, argb(a, textColor));
        }
    }
}
