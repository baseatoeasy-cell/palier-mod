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

    /** Colour of the three territories along the button (0 = left, 1 = right). */
    static int tri(float f, boolean bright) {
        int turquoise = bright ? 0x6CFFE0 : 0x3A9A8C;
        int violet = bright ? 0xC89BFF : 0x6A44A0;
        int red = bright ? 0xFF5A3A : 0xA83A2C;
        return f < 0.5F ? lerp(turquoise, violet, f * 2F) : lerp(violet, red, (f - 0.5F) * 2F);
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
        int segs = Math.max(1, w / 4);
        if (hover > 0) { // halo in the colours of the three territories
            for (int i = 0; i < segs; i++) {
                int x0 = x - 2 + i * (w + 4) / segs;
                int x1 = x - 2 + (i + 1) * (w + 4) / segs;
                g.fill(x0, y - 2, x1, y + h + 2, argb(a * hover * (0.16F + 0.12F * pulse), tri((i + 0.5F) / segs, true)));
            }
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

        // edge: turquoise (Selenians) -> violet (Crescent) -> red (Legion)
        for (int i = 0; i < segs; i++) {
            float f = (i + 0.5F) / segs;
            int edge = !this.active ? 0x463C50 : lerp(tri(f, false), lerp(tri(f, true), 0xFFFFFF, pulse * 0.25F), hover);
            int ec = argb(a, edge);
            int x0 = x + i * w / segs;
            int x1 = x + (i + 1) * w / segs;
            g.fill(x0, y, x1, y + 1, ec);
            g.fill(x0, y + h - 1, x1, y + h, ec);
        }
        int left = !this.active ? 0x463C50 : lerp(tri(0F, false), tri(0F, true), hover);
        int right = !this.active ? 0x463C50 : lerp(tri(1F, false), tri(1F, true), hover);
        g.fill(x, y, x + 1, y + h, argb(a, left));
        g.fill(x + w - 1, y, x + w, y + h, argb(a, right));
        if (hover > 0.01F) { // small diamonds on the sides
            int cy = y + h / 2;
            g.fill(x - 3, cy - 1, x - 2, cy + 1, argb(a * hover, 0x9CFFEA));
            g.fill(x + w + 2, cy - 1, x + w + 3, cy + 1, argb(a * hover, 0xFF9A7A));
        }

        int textColor = !this.active ? 0x8A8090 : lerp(0xDCCDEB, 0xFFF2F8, hover);
        if (icon >= 0) {
            float r = ((textColor >> 16) & 255) / 255F;
            float gg = ((textColor >> 8) & 255) / 255F;
            float b = (textColor & 255) / 255F;
            g.setColor(r, gg, b, a);
            RenderSystem.enableBlend();
            g.blit(ICONS, x + (w - 12) / 2, y + (h - 12) / 2, icon * 12, 0, 12, 12, 24, 12);
            g.setColor(1F, 1F, 1F, 1F);
        } else if (a > 0.03F) { // (an alpha of 0 would be drawn opaque by the font)
            Font font = Minecraft.getInstance().font;
            this.renderString(g, font, argb(a, textColor));
        }
    }
}
