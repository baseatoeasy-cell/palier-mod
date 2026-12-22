package dev.behemoon.paliers.client;

import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.net.ActionPacket;
import dev.behemoon.paliers.net.MenuPacket;
import dev.behemoon.paliers.net.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * The tier menu: one slide per tier over its own pixel-art scene (from a sunny valley to a shattered moon),
 * with the BEHEMOON logo in the tier's style. Shows what changes, the mob levels and the player's progress.
 * "I am ready" appears on the next tier's slide once every condition is met (two clicks: no going back).
 * The "?" button (top left of the screen) opens the help page.
 */
public final class PaliersScreen extends Screen {

    private static final int ROW = 11;

    private record Row(FormattedCharSequence text, int color, String right, int indent, String mark, int markColor, float bar) {

        Row(FormattedCharSequence text, int color, String right, int indent, String mark, int markColor) {
            this(text, color, right, indent, mark, markColor, -1F);
        }
    }

    private final MenuPacket data;
    private int slide;
    private int scroll = 0;
    private int maxScroll = 0;
    private boolean confirming = false;
    private boolean actionSent = false;
    private boolean keepOpenForHelp = false;

    private float scale;
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int logoH;
    private int nameY;
    private int statusY;
    private int boxTop;
    private int boxBottom;
    private final List<Row> rows = new ArrayList<>();

    public PaliersScreen(MenuPacket data) {
        this(data, -1);
    }

    PaliersScreen(MenuPacket data, int slide) {
        super(Component.translatable("paliers.menu.title"));
        this.data = data;
        if (slide >= 0) {
            this.slide = slide;
        } else if (data.mode == MenuPacket.MODE_VIEW || data.mode == MenuPacket.MODE_PROMOTED) {
            this.slide = data.tier; // the key opens on the player's own tier
        } else {
            this.slide = Math.min(Tier.MAX, data.tier + 1);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    // ------------------------------------------------------------------ layout

    @Override
    protected void init() {
        scale = MenuArt.scale(width, height);
        panelW = Math.round(MenuArt.PANEL_W * scale);
        panelH = Math.round(MenuArt.PANEL_H * scale);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        logoH = Math.round(MenuArt.LOGO_H / 2.0F * scale);
        nameY = top + 4 + logoH + 2;
        statusY = nameY + 17;
        boxTop = statusY + 14;
        boxBottom = top + panelH - 28;

        addRenderableWidget(Button.builder(Component.literal("<"), b -> go(-1)).bounds(left + 6, nameY - 2, 16, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> go(1)).bounds(left + panelW - 22, nameY - 2, 16, 16).build());

        Button help = Button.builder(Component.literal("?"), b -> openHelp()).bounds(5, 5, 20, 20).build();
        help.setTooltip(Tooltip.create(Component.translatable("paliers.menu.help_tooltip")));
        addRenderableWidget(help);

        List<Button> bottom = new ArrayList<>();
        boolean isNext = slide == data.tier + 1;
        MenuPacket.TierView view = tierView(slide);
        boolean lockedSlide = view == null || view.locked();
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
            b.setPosition(x, top + panelH - 24);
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

    private int accent() {
        return MenuArt.ACCENT[MenuArt.clampTier(slide)];
    }

    // ------------------------------------------------------------------ rows

    private void buildRows() {
        rows.clear();
        int textWidth = panelW - 40;
        MenuPacket.TierView view = tierView(slide);

        if (view == null || view.locked()) {
            addWrapped(Component.translatable("paliers.change." + Tier.id(slide)), MenuArt.TEXT, textWidth);
            finishRows();
            return;
        }
        addStats(view, textWidth);
        rows.add(new Row(FormattedCharSequence.EMPTY, MenuArt.TEXT, "", 0, "", 0));
        addWrapped(Component.translatable("paliers.change." + Tier.id(slide)), MenuArt.TEXT, textWidth);
        if (slide == data.tier) {
            addNextTierHint(textWidth);
        }
        if (slide == 0) {
            finishRows();
            return;
        }
        if (Tier.isEvent(slide)) {
            // 1.5.0: the journey itself gives this tier (1.6.0: with conditions for Ascendant)
            rows.add(new Row(FormattedCharSequence.EMPTY, MenuArt.TEXT, "", 0, "", 0));
            addWrapped(Component.translatable(slide <= data.tier ? "paliers.event.done" : "paliers.event." + Tier.id(slide)),
                    accent(), textWidth);
            if (view.conds().isEmpty()) {
                finishRows();
                return;
            }
        }
        rows.add(new Row(FormattedCharSequence.EMPTY, MenuArt.TEXT, "", 0, "", 0));
        rows.add(new Row(Component.translatable(slide <= data.tier ? "paliers.menu.conditions_done" : "paliers.menu.conditions")
                .getVisualOrderText(), accent(), "", 0, "", 0));
        if (slide == data.tier + 1) {
            int done = 0;
            for (MenuPacket.CondView c : view.conds()) {
                if (c.done()) {
                    done++;
                }
            }
            addBar(done, view.conds().size());
        }
        for (MenuPacket.CondView cond : view.conds()) {
            MutableComponent label = Component.translatableWithFallback(cond.key(), cond.fallback(), cond.target());
            if (cond.isFinal()) {
                label = Component.translatable("paliers.menu.final_prefix").append(label);
            }
            String right = cond.target() > 1 ? cond.cur() + "/" + cond.target() : "";
            int rightWidth = right.isEmpty() ? 0 : font.width(right) + 6;
            List<FormattedCharSequence> lines = font.split(label, textWidth - 12 - rightWidth);
            for (int i = 0; i < lines.size(); i++) {
                rows.add(new Row(lines.get(i), cond.done() ? MenuArt.DIM : MenuArt.TEXT, i == 0 ? right : "", 12,
                        i == 0 ? (cond.done() ? "✔" : "✘") : "", cond.done() ? MenuArt.DONE : MenuArt.TODO));
            }
            for (MenuPacket.Detail d : cond.details()) {
                MutableComponent name = Component.translatableWithFallback(d.key(), d.fallback());
                String dRight = "";
                if (d.target() > 0) {
                    dRight = d.unit().isEmpty() ? d.cur() + "/" + d.target()
                            : Component.translatable(d.unit(), d.cur(), d.target()).getString();
                }
                rows.add(new Row(name.getVisualOrderText(), MenuArt.DIM, dRight, 26, d.done() ? "✔" : "•",
                        d.done() ? MenuArt.DONE : MenuArt.DIM));
            }
        }
        if (slide == data.tier + 1) {
            rows.add(new Row(FormattedCharSequence.EMPTY, MenuArt.TEXT, "", 0, "", 0));
            String hint;
            if (slide == data.endTier) {
                hint = data.endConsent ? "paliers.menu.hint_dragon" : data.doorOpen ? "paliers.menu.hint_door" : "paliers.menu.hint_end";
            } else {
                hint = data.ready ? "paliers.menu.hint_ready" : "paliers.menu.hint_progress";
            }
            addWrapped(Component.translatable(hint), accent(), textWidth);
        }
        finishRows();
    }

    /** Mob bonuses of the tier (from its lowest to its highest level), bosses and the skill cap. */
    private void addStats(MenuPacket.TierView view, int textWidth) {
        addWrapped(Component.translatable("paliers.menu.stats",
                MenuArt.range(view.hpMin(), view.hpMax()), MenuArt.range(view.dmgMin(), view.dmgMax()),
                MenuArt.range(view.resMin(), view.resMax())), accent(), textWidth);
        if (view.bossBonus() > 0 || view.bossDamage() > 0 || view.bossRes() > 0) {
            addWrapped(Component.translatable("paliers.menu.boss_stats", view.bossBonus(), view.bossDamage(), view.bossRes()),
                    MenuArt.DIM, textWidth);
        } else {
            addWrapped(Component.translatable("paliers.menu.boss_none"), MenuArt.DIM, textWidth);
        }
        if (data.jlf) {
            addWrapped(Component.translatable("paliers.menu.jlf_cap", view.jlfCap()), MenuArt.DIM, textWidth);
        }
        if (data.gear || data.jlf) {
            addWrapped(MenuArt.gear(view.jlfCap()), MenuArt.DIM, textWidth);
        }
    }

    /** On the player's own tier: a word about the next one, and the arrow to see it. */
    private void addNextTierHint(int textWidth) {
        MenuPacket.TierView next = tierView(slide + 1);
        rows.add(new Row(FormattedCharSequence.EMPTY, MenuArt.TEXT, "", 0, "", 0));
        if (next == null || next.locked()) {
            addWrapped(Component.translatable("paliers.menu.next_none"), accent(), textWidth);
            return;
        }
        if (Tier.isEvent(slide + 1)) {
            addWrapped(Component.translatable("paliers.event." + Tier.id(slide + 1)), accent(), textWidth);
            if (next.conds().isEmpty()) {
                return;
            }
        }
        int done = 0;
        for (MenuPacket.CondView c : next.conds()) {
            if (c.done()) {
                done++;
            }
        }
        addWrapped(Component.translatable(data.ready ? "paliers.menu.next_ready" : "paliers.menu.next_hint",
                Tier.name(slide + 1), done, next.conds().size()), accent(), textWidth);
        // 1.7.0: no bar here - this page asks for nothing, the bar is on the page of the next tier
    }

    /** Progress bar row: conditions met / total. */
    private void addBar(int done, int total) {
        if (total <= 0) {
            return;
        }
        rows.add(new Row(FormattedCharSequence.EMPTY, MenuArt.TEXT, done + " / " + total, 0, "", 0, done / (float) total));
    }

    private void addWrapped(Component text, int color, int width) {
        for (FormattedCharSequence line : font.split(text, width)) {
            rows.add(new Row(line, color, "", 0, "", 0));
        }
    }

    private void finishRows() {
        maxScroll = Math.max(0, rows.size() * ROW + 4 - (boxBottom - boxTop));
    }

    // ------------------------------------------------------------------ drawing

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int t = MenuArt.clampTier(slide);
        int right = left + panelW;
        int bottom = top + panelH;
        int cx = left + panelW / 2;

        MenuArt.background(g, t, left, top, panelW, panelH);
        MenuArt.frame(g, left - 1, top - 1, right + 1, bottom + 1, 0xFF000000);
        MenuArt.frame(g, left, top, right, bottom, MenuArt.BORDER[t]);
        MenuArt.logo(g, t, cx, top + 4, scale);

        MenuPacket.TierView view = tierView(slide);
        boolean locked = view == null || view.locked();
        if (locked) {
            MenuArt.unknownTitle(g, cx, nameY - 4, Math.round(26 * scale));
        } else {
            Component name = Component.translatable(Tier.langKey(slide));
            int w = Math.round(font.width(name) * 1.5F);
            g.fill(cx - w / 2 - 8, nameY - 2, cx + w / 2 + 8, nameY + 14, 0x90000000);
            g.pose().pushPose();
            g.pose().translate(cx, nameY, 0);
            g.pose().scale(1.5F, 1.5F, 1.0F);
            g.drawString(font, name, -font.width(name) / 2, 0, accent(), true);
            g.pose().popPose();

            MutableComponent status = Component.translatable(statusKey());
            status.append("  •  ").append(Component.translatable("paliers.menu.levels", view.bandMin(), view.bandMax()));
            MenuArt.textBand(g, font, status, cx, statusY, MenuArt.TEXT, 0x90000000);
        }

        // conditions box
        int x0 = left + 10;
        int x1 = right - 10;
        g.fill(x0, boxTop, x1, boxBottom, MenuArt.BOX[t]);
        MenuArt.frame(g, x0, boxTop, x1, boxBottom, (MenuArt.BORDER[t] & 0x00FFFFFF) | 0xA0000000);
        Component banner = banner();
        int listTop = boxTop + 4;
        if (banner != null) {
            g.fill(x0 + 1, boxTop + 1, x1 - 1, boxTop + 13, 0x60000000);
            g.drawCenteredString(font, banner, cx, boxTop + 3, accent());
            listTop = boxTop + 16;
        }
        g.enableScissor(x0 + 1, listTop, x1 - 1, boxBottom - 1);
        int y = listTop - scroll;
        for (Row row : rows) {
            if (y > listTop - ROW && y < boxBottom) {
                int x = x0 + 8 + row.indent();
                if (row.bar() >= 0) {
                    drawBar(g, x, y + 1, x1 - 10, row.bar(), row.right());
                    y += ROW;
                    continue;
                }
                if (!row.mark().isEmpty()) {
                    g.drawString(font, row.mark(), x - 10, y, row.markColor(), true);
                }
                g.drawString(font, row.text(), x, y, row.color(), true);
                if (!row.right().isEmpty()) {
                    g.drawString(font, row.right(), x1 - 8 - font.width(row.right()), y, row.color(), true);
                }
            }
            y += ROW;
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int trackH = boxBottom - listTop;
            int barH = Math.max(12, trackH * trackH / (trackH + maxScroll));
            int barY = listTop + (trackH - barH) * scroll / maxScroll;
            g.fill(x1 - 4, barY, x1 - 2, barY + barH, accent());
        }

        // slide dots
        for (int i = 0; i <= Tier.MAX; i++) {
            int color = i == slide ? accent() : (i <= data.tier ? MenuArt.DIM : 0x80404040);
            g.fill(left + 10 + i * 7, bottom - 13, left + 14 + i * 7, bottom - 9, 0xFF000000);
            g.fill(left + 10 + i * 7, bottom - 14, left + 14 + i * 7, bottom - 10, color);
        }

        MenuArt.signature(g, font, width, height);
        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Bar in the tier's color, with "7 / 11" in the middle. */
    private void drawBar(GuiGraphics g, int x0, int y, int x1, float progress, String label) {
        int accent = accent();
        int dark = 0xFF000000 | ((accent >> 2) & 0x3F3F3F);
        g.fill(x0 - 1, y - 1, x1 + 1, y + 9, 0xFF000000);
        g.fill(x0, y, x1, y + 8, 0xFF1A1420);
        int fill = x0 + Math.round((x1 - x0) * Math.max(0F, Math.min(1F, progress)));
        if (fill > x0) {
            g.fillGradient(x0, y, fill, y + 8, 0xFF000000 | accent, dark);
            // moving shine
            long time = net.minecraft.Util.getMillis() / 25;
            int span = fill - x0;
            int shine = x0 + (int) (time % Math.max(1, span + 30)) - 15;
            g.fill(Math.max(x0, shine), y, Math.min(fill, shine + 6), y + 8, 0x40FFFFFF);
        }
        g.drawCenteredString(font, label, (x0 + x1) / 2, y, 0xFFFFFFFF);
    }

    private String statusKey() {
        if (slide == data.tier) {
            return "paliers.menu.status_current";
        } else if (slide < data.tier) {
            return "paliers.menu.status_reached";
        } else if (slide == data.tier + 1) {
            return data.ready ? "paliers.menu.status_ready" : "paliers.menu.status_next";
        }
        return "paliers.menu.status_later";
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

    private void openHelp() {
        keepOpenForHelp = true;
        if (minecraft != null) {
            minecraft.setScreen(new PaliersHelpScreen(data, slide));
        }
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
        // going to the help page keeps the menu "open" for the server (End consent waits)
        if (!actionSent && !keepOpenForHelp) {
            actionSent = true;
            Net.CHANNEL.sendToServer(new ActionPacket(ActionPacket.CLOSE));
        }
        super.removed();
    }
}
