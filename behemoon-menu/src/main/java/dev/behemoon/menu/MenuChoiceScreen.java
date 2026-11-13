package dev.behemoon.menu;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Behemoon version of Cumulus' "Choose a Main Menu" screen: the animated territories behind, a dark panel with
 * the three-colour edge, one row per menu (icon + name), the current one marked. Same result as Cumulus' screen.
 */
public class MenuChoiceScreen extends Screen {

    private static final int PANEL_W = 220;
    private static final int ROW_H = 24;
    private static final int VISIBLE_ROWS = 6;

    private final Screen parent;
    private final MenuScene scene = new MenuScene();
    private List<CumulusCompat.MenuInfo> menus = List.of();
    private int selected = -1;
    private int scroll;
    private long lastClick;
    private BehemoonButton launch;

    public MenuChoiceScreen(Screen parent) {
        super(Component.translatable("gui.cumulus_menus.title.menu_selection"));
        this.parent = parent;
    }

    @Override
    public void added() {
        scene.reset();
    }

    private int panelH() {
        return 30 + VISIBLE_ROWS * ROW_H + 36;
    }

    private int px() {
        return (this.width - PANEL_W) / 2;
    }

    private int py() {
        return (this.height - panelH()) / 2;
    }

    @Override
    protected void init() {
        menus = CumulusCompat.menus();
        String active = CumulusCompat.activeMenuId();
        if (selected < 0) {
            for (int i = 0; i < menus.size(); i++) {
                if (menus.get(i).id().equals(active)) {
                    selected = i;
                    scroll = Mth.clamp(i - VISIBLE_ROWS / 2, 0, Math.max(0, menus.size() - VISIBLE_ROWS));
                }
            }
        }
        int y = py() + panelH() - 28;
        launch = new BehemoonButton(px() + 12, y, 96, 20, Component.translatable("gui.cumulus_menus.button.menu_launch"), b -> launchSelected());
        launch.active = selected >= 0;
        this.addRenderableWidget(launch);
        this.addRenderableWidget(new BehemoonButton(px() + PANEL_W - 108, y, 96, 20, Component.translatable("gui.back"), b -> onClose()));
    }

    private void launchSelected() {
        if (selected >= 0 && selected < menus.size()) {
            CumulusCompat.launch(menus.get(selected));
        }
    }

    @Override
    public void onClose() {
        Minecraft.getInstance().setScreen(parent);
    }

    @Nullable
    private Integer rowAt(double mouseX, double mouseY) {
        int x0 = px() + 10;
        int y0 = py() + 30;
        if (mouseX < x0 || mouseX > x0 + PANEL_W - 20 || mouseY < y0 || mouseY >= y0 + VISIBLE_ROWS * ROW_H) {
            return null;
        }
        int i = scroll + (int) ((mouseY - y0) / ROW_H);
        return i < menus.size() ? i : null;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Integer row = rowAt(mouseX, mouseY);
        if (row != null && button == 0) {
            long now = Util.getMillis();
            boolean twice = row == selected && now - lastClick < 350;
            selected = row;
            lastClick = now;
            launch.active = true;
            if (twice) {
                launchSelected();
            }
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double delta) {
        scroll = Mth.clamp(scroll - (int) Math.signum(delta), 0, Math.max(0, menus.size() - VISIBLE_ROWS));
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        scene.render(g, this.width, this.height, mouseX, mouseY);
        g.fill(0, 0, this.width, this.height, 0x88000000);

        int x0 = px();
        int y0 = py();
        int h = panelH();
        // panel: dark body, three-colour edge, soft halo
        for (int i = 0; i < 3; i++) {
            g.fill(x0 - 3 + i, y0 - 3 + i, x0 + PANEL_W + 3 - i, y0 + h + 3 - i, BehemoonButton.argb(0.10F + 0.08F * i, 0x8A5CC8));
        }
        g.fill(x0, y0, x0 + PANEL_W, y0 + h, 0xE6120A1C);
        g.fillGradient(x0 + 1, y0 + 1, x0 + PANEL_W - 1, y0 + 26, 0x30FFFFFF, 0x00FFFFFF);
        edge(g, x0, y0, PANEL_W, h, true);
        g.drawCenteredString(this.font, this.title, this.width / 2, y0 + 10, 0xFFF0E6FF);

        // rows
        int listX = x0 + 10;
        int listY = y0 + 30;
        int listW = PANEL_W - 20;
        g.fill(listX - 1, listY - 1, listX + listW + 1, listY + VISIBLE_ROWS * ROW_H + 1, 0xAA05030A);
        String active = CumulusCompat.activeMenuId();
        Integer hover = rowAt(mouseX, mouseY);
        for (int r = 0; r < VISIBLE_ROWS; r++) {
            int i = scroll + r;
            if (i >= menus.size()) {
                break;
            }
            CumulusCompat.MenuInfo menu = menus.get(i);
            int ry = listY + r * ROW_H;
            boolean isSelected = i == selected;
            boolean isHover = hover != null && hover == i;
            int body = isSelected ? 0xFF2E1240 : isHover ? 0xFF22142E : 0xFF160D20;
            g.fill(listX + 1, ry + 1, listX + listW - 1, ry + ROW_H - 1, body);
            if (isSelected) {
                edge(g, listX + 1, ry + 1, listW - 2, ROW_H - 2, true);
            }
            RenderSystem.enableBlend();
            g.blit(menu.icon(), listX + 5, ry + 4, 0, 0, 16, 16, 16, 16);
            int color = isSelected ? 0xFFFFF2F8 : isHover ? 0xFFEADCF6 : 0xFFC8B8D8;
            g.drawString(this.font, menu.name(), listX + 27, ry + 8, color, true);
            if (menu.id().equals(active)) {
                Component mark = Component.translatable("behemoon_menu.choice.current");
                g.drawString(this.font, mark, listX + listW - 6 - this.font.width(mark), ry + 8, 0xFF8CE6C8, true);
            }
        }
        // scroll bar
        if (menus.size() > VISIBLE_ROWS) {
            int barH = VISIBLE_ROWS * ROW_H;
            int knob = Math.max(12, barH * VISIBLE_ROWS / menus.size());
            int ky = listY + (barH - knob) * scroll / Math.max(1, menus.size() - VISIBLE_ROWS);
            g.fill(listX + listW + 3, listY, listX + listW + 5, listY + barH, 0x60FFFFFF);
            g.fill(listX + listW + 3, ky, listX + listW + 5, ky + knob, 0xFFC89BFF);
        }
        super.render(g, mouseX, mouseY, partialTick);
    }

    /** Edge of a box: turquoise on the left, violet in the middle, red on the right. */
    private static void edge(GuiGraphics g, int x, int y, int w, int h, boolean bright) {
        int segs = Math.max(1, w / 4);
        for (int i = 0; i < segs; i++) {
            int c = 0xFF000000 | BehemoonButton.tri((i + 0.5F) / segs, bright);
            int x0 = x + i * w / segs;
            int x1 = x + (i + 1) * w / segs;
            g.fill(x0, y, x1, y + 1, c);
            g.fill(x0, y + h - 1, x1, y + h, c);
        }
        g.fill(x, y, x + 1, y + h, 0xFF000000 | BehemoonButton.tri(0F, bright));
        g.fill(x + w - 1, y, x + w, y + h, 0xFF000000 | BehemoonButton.tri(1F, bright));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
