package dev.behemoon.paliers.client;

import dev.behemoon.paliers.Tier;
import dev.behemoon.paliers.net.MenuPacket;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;

/** "?" page: everything the tiers change, in detail (levels, bosses, moons, waves, Majrusz, the End, help). */
public final class PaliersHelpScreen extends Screen {

    private static final int ROW = 11;
    private static final int SECTIONS = 10;

    private record Row(FormattedCharSequence text, int color, boolean header) {
    }

    private final MenuPacket data;
    private final int slide;
    private final List<Row> rows = new ArrayList<>();
    private int scroll = 0;
    private int maxScroll = 0;
    private float scale;
    private int left;
    private int top;
    private int panelW;
    private int panelH;
    private int boxTop;
    private int boxBottom;

    PaliersHelpScreen(MenuPacket data, int slide) {
        super(Component.translatable("paliers.help.title"));
        this.data = data;
        this.slide = MenuArt.clampTier(slide);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }

    @Override
    protected void init() {
        scale = MenuArt.scale(width, height);
        panelW = Math.round(MenuArt.PANEL_W * scale);
        panelH = Math.round(MenuArt.PANEL_H * scale);
        left = (width - panelW) / 2;
        top = (height - panelH) / 2;
        int logoH = Math.round(MenuArt.LOGO_H / 2.0F * scale * 0.7F);
        boxTop = top + 6 + logoH + 18;
        boxBottom = top + panelH - 28;
        addRenderableWidget(Button.builder(Component.translatable("paliers.help.back"), b -> onClose())
                .bounds(left + panelW / 2 - 50, top + panelH - 24, 100, 20).build());
        buildRows();
    }

    private void buildRows() {
        rows.clear();
        int width = panelW - 40;
        int accent = MenuArt.ACCENT[slide];
        for (int i = 1; i <= SECTIONS; i++) {
            if (i > 1) {
                rows.add(new Row(FormattedCharSequence.EMPTY, MenuArt.TEXT, false));
            }
            rows.add(new Row(Component.translatable("paliers.help." + i + ".title").getVisualOrderText(), accent, true));
            addParagraphs(body(i), MenuArt.TEXT, width);
            switch (i) {
                case 2 -> {
                    for (Component line : levelLines()) {
                        addParagraphs(line, MenuArt.DIM, width);
                    }
                    addParagraphs(Component.translatable("paliers.help.2.more", MenuArt.pct(data.xpPerLevel)), MenuArt.TEXT, width);
                }
                case 3 -> {
                    for (Component line : bossLines()) {
                        addParagraphs(line, MenuArt.DIM, width);
                    }
                    addParagraphs(Component.translatable("paliers.help.3.more"), MenuArt.TEXT, width);
                }
                case 4 -> {
                    if (data.jlf || data.gear) {
                        for (Component line : capLines()) {
                            addParagraphs(line, MenuArt.DIM, width);
                        }
                        addParagraphs(Component.translatable("paliers.help.4.more"), MenuArt.TEXT, width);
                    }
                    if (!data.jlf) {
                        addParagraphs(Component.translatable("paliers.help.4.absent"), MenuArt.DIM, width);
                    }
                }
                default -> {
                }
            }
        }
        maxScroll = Math.max(0, rows.size() * ROW + 6 - (boxBottom - boxTop));
    }

    /** Section bodies, with the numbers of the server's config. */
    private Component body(int i) {
        String key = "paliers.help." + i + ".body";
        return switch (i) {
            case 1 -> Component.translatable(key, Component.keybind("key.paliers.open"));
            case 3 -> Component.translatable(key, data.bossRadius, MenuArt.pct(data.bossExtraPlayer));
            case 5 -> Component.translatable(key, Tier.name(data.moonTier));
            case 8 -> Component.translatable(key, Tier.name(data.endTier), data.endRadius);
            case 9 -> Component.translatable(key, data.bossRadius);
            default -> Component.translatable(key);
        };
    }

    private List<MenuPacket.TierView> shownTiers() {
        List<MenuPacket.TierView> out = new ArrayList<>();
        for (MenuPacket.TierView view : data.tiers) {
            if (!view.locked() && view.tier() <= Tier.LEGENDE) {
                out.add(view);
            }
        }
        return out;
    }

    /** "Débutant (niv. 1-5) : vie +0→10 %, dégâts +0→6 %, résistance 0 %" */
    private List<Component> levelLines() {
        List<Component> out = new ArrayList<>();
        for (MenuPacket.TierView v : shownTiers()) {
            out.add(Component.literal("\u2022 ").append(Tier.name(v.tier())).append(" ")
                    .append(Component.translatable("paliers.help.2.line", v.bandMin(), v.bandMax(),
                            MenuArt.range(v.hpMin(), v.hpMax()), MenuArt.range(v.dmgMin(), v.dmgMax()),
                            MenuArt.range(v.resMin(), v.resMax()))));
        }
        return out;
    }

    private List<Component> bossLines() {
        List<Component> out = new ArrayList<>();
        for (MenuPacket.TierView v : shownTiers()) {
            Component text = v.bossBonus() > 0 || v.bossDamage() > 0 || v.bossRes() > 0
                    ? Component.translatable("paliers.help.3.line", v.bossBonus(), v.bossDamage(), v.bossRes())
                    : Component.translatable("paliers.help.3.none");
            out.add(Component.literal("\u2022 ").append(Tier.name(v.tier())).append(" : ").append(text));
        }
        return out;
    }

    private List<Component> capLines() {
        List<Component> out = new ArrayList<>();
        for (MenuPacket.TierView v : shownTiers()) {
            MutableComponent line = Component.literal("\u2022 ").append(Tier.name(v.tier())).append(" : ");
            if (data.jlf) {
                line.append(Component.translatable("paliers.help.4.line", v.jlfCap())).append(" \u2022 ");
            }
            out.add(line.append(MenuArt.gear(v.jlfCap())));
        }
        return out;
    }

    /** Splits on "\n" (paragraphs) then wraps each paragraph. */
    private void addParagraphs(Component text, int color, int width) {
        String full = text.getString();
        if (!full.contains("\n")) {
            for (FormattedCharSequence line : font.split(text, width)) {
                rows.add(new Row(line, color, false));
            }
            return;
        }
        for (String paragraph : full.split("\n")) {
            for (FormattedCharSequence line : font.split(Component.literal(paragraph), width)) {
                rows.add(new Row(line, color, false));
            }
        }
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        renderBackground(g);
        int right = left + panelW;
        int bottom = top + panelH;
        int cx = left + panelW / 2;
        MenuArt.background(g, slide, left, top, panelW, panelH);
        g.fill(left, top, right, bottom, 0x70000000);
        MenuArt.frame(g, left - 1, top - 1, right + 1, bottom + 1, 0xFF000000);
        MenuArt.frame(g, left, top, right, bottom, MenuArt.BORDER[slide]);
        int logoH = MenuArt.logo(g, slide, cx, top + 6, scale * 0.7F);
        MenuArt.textBand(g, font, Component.translatable("paliers.help.title"), cx, top + 8 + logoH, MenuArt.ACCENT[slide], 0x90000000);

        int x0 = left + 10;
        int x1 = right - 10;
        g.fill(x0, boxTop, x1, boxBottom, MenuArt.BOX[slide] | 0x10000000);
        MenuArt.frame(g, x0, boxTop, x1, boxBottom, (MenuArt.BORDER[slide] & 0x00FFFFFF) | 0xA0000000);
        g.enableScissor(x0 + 1, boxTop + 1, x1 - 1, boxBottom - 1);
        int y = boxTop + 5 - scroll;
        for (Row row : rows) {
            if (y > boxTop - ROW && y < boxBottom) {
                if (row.header()) {
                    g.fill(x0 + 4, y - 2, x1 - 4, y + 9, 0x50000000);
                }
                g.drawString(font, row.text(), x0 + 8, y, row.color(), true);
            }
            y += ROW;
        }
        g.disableScissor();
        if (maxScroll > 0) {
            int trackH = boxBottom - boxTop;
            int barH = Math.max(12, trackH * trackH / (trackH + maxScroll));
            int barY = boxTop + (trackH - barH) * scroll / maxScroll;
            g.fill(x1 - 4, barY, x1 - 2, barY + barH, MenuArt.ACCENT[slide]);
        }
        MenuArt.signature(g, font, width, height);
        super.render(g, mouseX, mouseY, partialTick);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Mth.clamp(scroll - (int) Math.round(delta * ROW * 3), 0, maxScroll);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (ClientHooks.OPEN_KEY.matches(keyCode, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** Back (or Esc) returns to the tier menu, on the same slide. */
    @Override
    public void onClose() {
        if (minecraft != null) {
            minecraft.setScreen(new PaliersScreen(data, slide));
        }
    }
}
