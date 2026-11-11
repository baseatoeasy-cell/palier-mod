package dev.behemoon.paliers.client;

import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.net.ActionPacket;
import dev.behemoon.paliers.net.MenuPacket;
import dev.behemoon.paliers.net.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The tier menu: one slide per tier, darker and darker. It shows what changes, the mob levels, and the
 * player's progress on each condition. "I am ready" appears on the next tier's slide once every condition
 * is met (two clicks: there is no going back).
 */
public final class PaliersScreen extends Screen {

    // bgTop, bgBottom, border, accent, text, dim text, done, not done, moon
    private static final int[][] PALETTE = {
            {0xF2EADFC2, 0xF2D8C59A, 0xFF7A5C2E, 0xFF3F7A2E, 0xFF3A2C18, 0xFF6E5A3A, 0xFF2E7D32, 0xFFB03A2E, 0xFFF6F2DE},
            {0xF23A2E1C, 0xF2251B10, 0xFFB7862F, 0xFFF0C060, 0xFFF2E6CC, 0xFFB8A27A, 0xFF7CCB6A, 0xFFE06A55, 0xFFF2D49A},
            {0xF22C2638, 0xF2181420, 0xFF7E68A8, 0xFFC8A0F0, 0xFFE8E0F4, 0xFF9C90B0, 0xFF7CCB6A, 0xFFE06A6A, 0xFFD8B8F0},
            {0xF2121A33, 0xF2090D1A, 0xFF8A2A2A, 0xFFFF5A5A, 0xFFDDE4F5, 0xFF8890A8, 0xFF6CC46A, 0xFFFF6A6A, 0xFFFF8A7A},
            {0xF20E0710, 0xF2040205, 0xFF7A1840, 0xFFE0306A, 0xFFEADDE6, 0xFF8E7A88, 0xFF6CC46A, 0xFFFF4A70, 0xFFE0306A},
            {0xF2000000, 0xF2000000, 0xFF2A2A2A, 0xFF8A8A8A, 0xFFBDBDBD, 0xFF6A6A6A, 0xFF6A9A6A, 0xFF9A5A5A, 0xFF2E2E2E},
    };
    private static final int ROW = 11;

    private record Row(FormattedCharSequence text, int color, String right, int indent, String mark, int markColor) {
    }

    private final MenuPacket data;
    private int slide;
    private int scroll = 0;
    private int maxScroll = 0;
    private boolean confirming = false;
    private boolean actionSent = false;
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int contentTop;
    private int contentBottom;
    private final List<Row> rows = new ArrayList<>();

    public PaliersScreen(MenuPacket data) {
        super(Component.translatable("paliers.menu.title"));
        this.data = data;
        this.slide = data.mode == MenuPacket.MODE_PROMOTED ? data.tier : Math.min(Tier.MAX, data.tier + 1);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected void init() {
        panelW = Math.min(width - 16, 380);
        panelH = Math.min(height - 16, 256);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        contentTop = top + 74;
        contentBottom = top + panelH - 30;

        addRenderableWidget(Button.builder(Component.literal("<"), b -> go(-1)).bounds(left + 6, top + 6, 18, 18).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> go(1)).bounds(left + panelW - 24, top + 6, 18, 18).build());

        List<Button> bottom = new ArrayList<>();
        boolean isNext = slide == data.tier + 1;
        boolean lockedSlide = tierView(slide) == null || tierView(slide).locked();
        if (isNext && data.ready && !lockedSlide) {
            Component label = confirming ? Component.translatable("paliers.menu.confirm") : Component.translatable("paliers.menu.ready");
            bottom.add(Button.builder(label, b -> onReady()).bounds(0, 0, confirming ? 170 : 120, 20).build());
            bottom.add(Button.builder(Component.translatable("paliers.menu.not_ready"), b -> onClose()).bounds(0, 0, 90, 20).build());
        } else if (isNext && slide == data.endTier && data.mode == MenuPacket.MODE_END_CONSENT && data.doorOpen && !data.endConsent) {
            bottom.add(Button.builder(Component.translatable("paliers.menu.enter_end"), b -> onEnterEnd()).bounds(0, 0, 150, 20).build());
            bottom.add(Button.builder(Component.translatable("paliers.menu.not_ready"), b -> onClose()).bounds(0, 0, 90, 20).build());
        } else {
            Component label = data.mode == MenuPacket.MODE_NEW_DIMENSION
                    ? Component.translatable("paliers.menu.continue") : Component.translatable("paliers.menu.close");
            bottom.add(Button.builder(label, b -> onClose()).bounds(0, 0, 100, 20).build());
        }
        int total = -6;
        for (Button b : bottom) {
            total += b.getWidth() + 6;
        }
        int x = left + (panelW - total) / 2;
        for (Button b : bottom) {
            b.setPosition(x, top + panelH - 25);
            addRenderableWidget(b);
            x += b.getWidth() + 6;
        }
        buildRows();
    }

    private void go(int delta) {
        slide = Mth.clamp(slide + delta, 0, Tier.MAX);
        scroll = 0;
        confirming = false;
        clearWidgets();
        init();
    }

    private MenuPacket.TierView tierView(int tier) {
        for (MenuPacket.TierView view : data.tiers) {
            if (view.tier() == tier) {
                return view;
            }
        }
        return null;
    }

    private int[] colors() {
        return PALETTE[Mth.clamp(slide, 0, PALETTE.length - 1)];
    }

    // ------------------------------------------------------------------ rows

    private void buildRows() {
        rows.clear();
        int[] c = colors();
        int textWidth = panelW - 28;
        MenuPacket.TierView view = tierView(slide);

        if (view == null || view.locked()) {
            addWrapped(Component.translatable("paliers.change.mystere"), c[4], 0, textWidth);
            maxScroll = Math.max(0, rows.size() * ROW - (contentBottom - contentTop));
            return;
        }
        addWrapped(Component.translatable("paliers.change." + Tier.id(slide)), c[4], 0, textWidth);
        if (slide == 0) {
            maxScroll = Math.max(0, rows.size() * ROW - (contentBottom - contentTop));
            return;
        }
        rows.add(new Row(FormattedCharSequence.EMPTY, c[4], "", 0, "", 0));
        rows.add(new Row(Component.translatable(slide <= data.tier ? "paliers.menu.conditions_done" : "paliers.menu.conditions")
                .getVisualOrderText(), c[3], "", 0, "", 0));
        for (MenuPacket.CondView cond : view.conds()) {
            MutableComponent label = Component.translatableWithFallback(cond.key(), cond.fallback(), cond.target());
            if (cond.isFinal()) {
                label = Component.translatable("paliers.menu.final_prefix").append(label);
            }
            String right = cond.target() > 1 ? cond.cur() + "/" + cond.target() : "";
            int rightWidth = right.isEmpty() ? 0 : font.width(right) + 6;
            List<FormattedCharSequence> lines = font.split(label, textWidth - 12 - rightWidth);
            for (int i = 0; i < lines.size(); i++) {
                rows.add(new Row(lines.get(i), cond.done() ? c[5] : c[4], i == 0 ? right : "", 12,
                        i == 0 ? (cond.done() ? "✔" : "✘") : "", cond.done() ? c[6] : c[7]));
            }
            for (MenuPacket.Detail d : cond.details()) {
                MutableComponent name = Component.translatableWithFallback(d.key(), d.fallback());
                String dRight = d.target() > 0 ? d.cur() + "/" + d.target() : "";
                rows.add(new Row(name.getVisualOrderText(), c[5], dRight, 26, d.done() ? "✔" : "•",
                        d.done() ? c[6] : c[5]));
            }
        }
        if (slide == data.tier + 1) {
            rows.add(new Row(FormattedCharSequence.EMPTY, c[4], "", 0, "", 0));
            String hint;
            if (slide == data.endTier) {
                hint = data.endConsent ? "paliers.menu.hint_dragon" : data.doorOpen ? "paliers.menu.hint_door" : "paliers.menu.hint_end";
            } else {
                hint = data.ready ? "paliers.menu.hint_ready" : "paliers.menu.hint_progress";
            }
            addWrapped(Component.translatable(hint), c[3], 0, textWidth);
        }
        maxScroll = Math.max(0, rows.size() * ROW - (contentBottom - contentTop));
    }

    private void addWrapped(Component text, int color, int indent, int width) {
        for (FormattedCharSequence line : font.split(text, width - indent)) {
            rows.add(new Row(line, color, "", indent, "", 0));
        }
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int[] c = colors();
        int right = left + panelW;
        int bottom = top + panelH;

        g.fillGradient(left, top, right, bottom, c[0], c[1]);
        g.fill(left, top, right, top + 1, c[2]);
        g.fill(left, bottom - 1, right, bottom, c[2]);
        g.fill(left, top, left + 1, bottom, c[2]);
        g.fill(right - 1, top, right, bottom, c[2]);
        g.fill(left + 3, top + 3, right - 3, top + 4, c[2] & 0x60FFFFFF);
        g.fill(left + 3, bottom - 4, right - 3, bottom - 3, c[2] & 0x60FFFFFF);

        int cx = left + panelW / 2;
        drawCentered(g, Component.translatable("paliers.menu.brand"), cx, top + 7, c[3]);

        // tier name, bigger
        Component name = Component.translatable(Tier.langKey(slide));
        if (tierView(slide) != null && tierView(slide).locked()) {
            name = Component.literal("???");
        }
        g.pose().pushPose();
        g.pose().translate(cx, top + 19, 0);
        g.pose().scale(1.6F, 1.6F, 1.0F);
        int nameWidth = font.width(name);
        g.drawString(font, name, -nameWidth / 2, 0, c[4], slide != 0);
        g.pose().popPose();

        drawMoon(g, left + 38, top + 30, 5 + slide * 2, c[8]);
        drawMoon(g, right - 38, top + 30, 5 + slide * 2, c[8]);

        // status and numbers
        String statusKey;
        if (slide == data.tier) {
            statusKey = "paliers.menu.status_current";
        } else if (slide < data.tier) {
            statusKey = "paliers.menu.status_reached";
        } else if (slide == data.tier + 1) {
            statusKey = data.ready ? "paliers.menu.status_ready" : "paliers.menu.status_next";
        } else {
            statusKey = "paliers.menu.status_later";
        }
        drawCentered(g, Component.translatable("paliers.menu.slide", slide + 1, Tier.COUNT)
                .append(" • ").append(Component.translatable(statusKey)), cx, top + 36, c[5]);
        MenuPacket.TierView view = tierView(slide);
        if (view != null && !view.locked()) {
            MutableComponent line = Component.translatable("paliers.menu.levels", view.bandMin(), view.bandMax());
            if (view.bossBonus() > 0) {
                line.append(" • ").append(Component.translatable("paliers.menu.boss", view.bossBonus()));
            }
            drawCentered(g, line, cx, top + 47, c[4]);
        }
        Component banner = banner();
        if (banner != null) {
            drawCentered(g, banner, cx, top + 59, c[3]);
        }

        // content
        g.fill(left + 8, contentTop - 3, right - 8, contentTop - 2, c[2] & 0x80FFFFFF);
        g.enableScissor(left + 6, contentTop, right - 6, contentBottom);
        int y = contentTop + 2 - scroll;
        for (Row row : rows) {
            if (y > contentTop - ROW && y < contentBottom) {
                int x = left + 12 + row.indent();
                if (!row.mark().isEmpty()) {
                    g.drawString(font, row.mark(), x - 10, y, row.markColor(), false);
                }
                g.drawString(font, row.text(), x, y, row.color(), false);
                if (!row.right().isEmpty()) {
                    g.drawString(font, row.right(), right - 14 - font.width(row.right()), y, row.color(), false);
                }
            }
            y += ROW;
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int trackH = contentBottom - contentTop;
            int barH = Math.max(12, trackH * trackH / (trackH + maxScroll));
            int barY = contentTop + (trackH - barH) * scroll / maxScroll;
            g.fill(right - 6, barY, right - 4, barY + barH, c[2]);
        }

        // slide dots
        int dotsX = left + 10;
        for (int i = 0; i <= Tier.MAX; i++) {
            int color = i == slide ? c[3] : (i <= data.tier ? c[5] : c[2] & 0x80FFFFFF);
            g.fill(dotsX + i * 7, bottom - 14, dotsX + i * 7 + 4, bottom - 10, color);
        }

        super.render(g, mouseX, mouseY, partialTick);
    }

    private Component banner() {
        return switch (data.mode) {
            case MenuPacket.MODE_NEW_DIMENSION -> Component.translatable("paliers.menu.banner_dimension",
                    Component.translatableWithFallback(dimensionKey(data.dimension), prettyId(data.dimension)),
                    data.dimsVisited, data.dimsTotal);
            case MenuPacket.MODE_READY -> Component.translatable("paliers.menu.banner_ready");
            case MenuPacket.MODE_END_CONSENT -> Component.translatable("paliers.menu.banner_end");
            case MenuPacket.MODE_PROMOTED -> Component.translatable("paliers.menu.banner_promoted");
            default -> null;
        };
    }

    private void drawCentered(GuiGraphics g, Component text, int cx, int y, int color) {
        g.drawString(font, text, cx - font.width(text) / 2, y, color, slide != 0);
    }

    /** A filled disc (the moon grows and reddens with the tiers). */
    private static void drawMoon(GuiGraphics g, int cx, int cy, int radius, int color) {
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.round(Math.sqrt((double) radius * radius - dy * dy));
            g.fill(cx - half, cy + dy, cx + half + 1, cy + dy + 1, color);
        }
        // a darker crescent shadow on the right side
        for (int dy = -radius; dy <= radius; dy++) {
            int half = (int) Math.round(Math.sqrt((double) radius * radius - dy * dy));
            g.fill(cx + half / 3, cy + dy, cx + half + 1, cy + dy + 1, 0x55000000);
        }
    }

    static String dimensionKey(String dim) {
        return "paliers.dim." + dim.replace(':', '.');
    }

    static String prettyId(String id) {
        String path = id.contains(":") ? id.substring(id.indexOf(':') + 1) : id;
        path = path.replace('_', ' ');
        return path.isEmpty() ? id : Character.toUpperCase(path.charAt(0)) + path.substring(1);
    }

    // ------------------------------------------------------------------ input

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        if (maxScroll > 0) {
            scroll = Mth.clamp(scroll - (int) Math.round(delta * ROW * 2), 0, maxScroll);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, delta);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_LEFT) {
            go(-1);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_RIGHT) {
            go(1);
            return true;
        }
        if (ClientHooks.OPEN_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    private void onReady() {
        if (!confirming) {
            confirming = true;
            clearWidgets();
            init();
            return;
        }
        actionSent = true;
        Net.CHANNEL.sendToServer(new ActionPacket(ActionPacket.READY));
    }

    private void onEnterEnd() {
        actionSent = true;
        Net.CHANNEL.sendToServer(new ActionPacket(ActionPacket.END_CONSENT));
        onClose();
    }

    @Override
    public void removed() {
        if (!actionSent) {
            actionSent = true;
            Net.CHANNEL.sendToServer(new ActionPacket(ActionPacket.CLOSE));
        }
        super.removed();
    }
}
