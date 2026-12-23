package dev.behemoon.paliers.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** 1.12.0 - the search of the quest book: the bar, the answers under it, the book still visible behind. */
final class QuestSearchScreen extends Screen {

    private static final int ROW = 22;
    private static String last = "";

    private final Screen parent;
    private final Object book;
    private final List<QuestSearch.Entry> all;
    private List<QuestSearch.Entry> found = List.of();
    private EditBox box;
    private int chosen;
    private double scroll;
    private boolean dragging;
    private int left;
    private int top;
    private int panelW;
    private int panelH;

    QuestSearchScreen(Screen parent, Object book, List<QuestSearch.Entry> all) {
        super(Component.translatable("paliers.search.hint"));
        this.parent = parent;
        this.book = book;
        this.all = all;
    }

    void ask(String text) {
        box.setValue(text);
    }

    @Override
    public boolean isPauseScreen() {
        return parent != null && parent.isPauseScreen();
    }

    @Override
    protected void init() {
        panelW = Math.min(300, width - 16);
        left = (width - panelW) / 2;
        top = QuestSearch.BAR_Y + QuestSearch.BAR_H + 6;
        panelH = Math.min(ROW * 11 + 16, height - top - 14);
        String text = box == null ? last : box.getValue();
        box = new EditBox(font, left + 16, QuestSearch.BAR_Y + 4, panelW - 36, 10, getTitle());
        box.setBordered(false);
        box.setMaxLength(60);
        box.setTextColor(0xFFFFFFFF);
        box.setValue(text);
        box.moveCursorToEnd();
        box.setHighlightPos(0);
        box.setResponder(t -> refresh());
        addRenderableWidget(box);
        setInitialFocus(box);
        refresh();
    }

    private void refresh() {
        last = box.getValue();
        found = QuestSearch.find(all, last);
        chosen = 0;
        scroll = 0;
    }

    @Override
    public void tick() {
        box.tick();
    }

    private int listTop() {
        return top + 14;
    }

    private int listH() {
        return panelH - 16;
    }

    private double maxScroll() {
        return Math.max(0, found.size() * ROW - listH());
    }

    private int rowAt(double x, double y) {
        if (x < left + 2 || x >= left + panelW - 8 || y < listTop() || y >= listTop() + listH()) {
            return -1;
        }
        int row = (int) ((y - listTop() + scroll) / ROW);
        return row < found.size() ? row : -1;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        if (parent != null) {
            g.pose().pushPose();
            g.pose().translate(0F, 0F, -400F);
            parent.render(g, -1000, -1000, partial);
            g.pose().popPose();
        }
        g.pose().pushPose();
        g.pose().translate(0F, 0F, 400F);
        g.fill(0, 0, width, height, 0xA0080512);
        QuestSearch.bar(g, left, QuestSearch.BAR_Y, panelW, QuestSearch.BAR_H, true);
        if (box.getValue().isEmpty()) {
            g.drawString(font, getTitle(), left + 20, QuestSearch.BAR_Y + 4, 0xFF8A78B0, false);
        } else {
            g.drawString(font, "✕", left + panelW - 12, QuestSearch.BAR_Y + 4, overCross(mouseX, mouseY) ? 0xFFFF7A7A : 0xFF8A78B0, false);
        }
        g.fill(left - 1, top - 1, left + panelW + 1, top + panelH + 1, 0xFF6A3F8F);
        g.fillGradient(left, top, left + panelW, top + panelH, 0xF5190F2A, 0xF50C0716);
        Component count = box.getValue().isBlank() ? Component.translatable("paliers.search.all", found.size())
                : found.isEmpty() ? Component.translatable("paliers.search.none") : Component.translatable(found.size() == 1 ? "paliers.search.one" : "paliers.search.count", found.size());
        g.drawString(font, count, left + 6, top + 3, 0xFFB9A7E0, false);

        int over = rowAt(mouseX, mouseY);
        g.enableScissor(left, listTop(), left + panelW, listTop() + listH());
        for (int i = Math.max(0, (int) (scroll / ROW)); i < found.size() && i * ROW - scroll < listH(); i++) {
            row(g, found.get(i), left + 3, listTop() + i * ROW - (int) scroll, panelW - 12, i == over, i == chosen);
        }
        g.disableScissor();
        if (maxScroll() > 0) {
            int size = Math.max(14, listH() * listH() / (found.size() * ROW));
            int at = listTop() + (int) ((listH() - size) * scroll / maxScroll());
            g.fill(left + panelW - 6, listTop(), left + panelW - 3, listTop() + listH(), 0x40FFFFFF);
            g.fill(left + panelW - 6, at, left + panelW - 3, at + size, 0xFFB57BFF);
        }
        super.render(g, mouseX, mouseY, partial);
        g.pose().popPose();
    }

    private void row(GuiGraphics g, QuestSearch.Entry e, int x, int y, int w, boolean over, boolean picked) {
        if (over || picked) {
            g.fill(x, y, x + w, y + ROW - 1, over ? 0x60B57BFF : 0x38B57BFF);
        }
        g.fill(x, y, x + 2, y + ROW - 1, e.color);
        QuestSearch.icon(g, e, x + 6, y + 2);
        g.pose().pushPose();
        g.pose().translate(0F, 0F, 5F);
        boolean page = e.kind == QuestSearch.Kind.PAGE || e.kind == QuestSearch.Kind.MOD;
        int percent = QuestSearch.percent(e);
        String side = percent >= 100 ? "✔" : percent > 0 ? percent + "%" : "";
        int room = w - 32 - font.width(side);
        Component title = Component.literal(e.title).withStyle(s -> s.withBold(page));
        String cut = font.width(title) > room ? font.plainSubstrByWidth(e.title, room - (page ? e.title.length() : 0) - 8) + "…" : e.title;
        g.drawString(font, Component.literal(cut).withStyle(s -> s.withBold(page)), x + 26, y + 3, e.color, false);
        if (!side.isEmpty()) {
            g.drawString(font, side, x + w - 4 - font.width(side), y + 7, percent >= 100 ? 0xFF5BE38A : 0xFF9A86B4, false);
        }
        String kind = switch (e.kind) {
            case PAGE -> e.where;
            case MOD -> net.minecraft.client.resources.language.I18n.get("paliers.search.in", e.where);
            case FRAME -> net.minecraft.client.resources.language.I18n.get("paliers.search.frame", e.where);
            case QUEST -> net.minecraft.client.resources.language.I18n.get("paliers.search.quest", e.where);
            case ALONE -> e.where;
        };
        g.pose().translate(x + 26, y + 13F, 0F);
        g.pose().scale(0.75F, 0.75F, 1F);
        g.drawString(font, font.plainSubstrByWidth(kind, (int) (room / 0.75F)), 0, 0, 0xFF9A8FB0, false);
        g.pose().popPose();
    }

    private boolean overCross(double x, double y) {
        return x >= left + panelW - 16 && x < left + panelW && y >= QuestSearch.BAR_Y && y < QuestSearch.BAR_Y + QuestSearch.BAR_H;
    }

    private void go(int row) {
        if (row >= 0 && row < found.size() && found.get(row).kind != QuestSearch.Kind.ALONE) {
            QuestSearch.go(book, found.get(row));
        }
    }

    @Override
    public boolean mouseClicked(double x, double y, int button) {
        if (button == 0) {
            if (overCross(x, y)) {
                box.setValue("");
                return true;
            }
            if (maxScroll() > 0 && x >= left + panelW - 8 && x < left + panelW && y >= listTop() && y < listTop() + listH()) {
                dragging = true;
                return true;
            }
            int row = rowAt(x, y);
            if (row >= 0) {
                go(row);
                return true;
            }
            if (y > QuestSearch.BAR_Y + QuestSearch.BAR_H && (x < left || x >= left + panelW || y >= top + panelH)) {
                onClose();
                return true;
            }
        }
        return super.mouseClicked(x, y, button);
    }

    @Override
    public boolean mouseDragged(double x, double y, int button, double dx, double dy) {
        if (dragging) {
            scroll = Mth.clamp((y - listTop()) / listH() * maxScroll(), 0, maxScroll());
            return true;
        }
        return super.mouseDragged(x, y, button, dx, dy);
    }

    @Override
    public boolean mouseReleased(double x, double y, int button) {
        dragging = false;
        return super.mouseReleased(x, y, button);
    }

    @Override
    public boolean mouseScrolled(double x, double y, double amount) {
        scroll = Mth.clamp(scroll - amount * ROW * 2, 0, maxScroll());
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        int step = switch (key) {
            case GLFW.GLFW_KEY_DOWN -> 1;
            case GLFW.GLFW_KEY_UP -> -1;
            case GLFW.GLFW_KEY_PAGE_DOWN -> 8;
            case GLFW.GLFW_KEY_PAGE_UP -> -8;
            default -> 0;
        };
        if (step != 0 && !found.isEmpty()) {
            chosen = Mth.clamp(chosen + step, 0, found.size() - 1);
            scroll = Mth.clamp(scroll, Math.max(0, (chosen + 1) * ROW - listH()), Math.max(0, chosen * ROW));
            return true;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            go(chosen);
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }
}
