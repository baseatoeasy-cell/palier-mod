package dev.behemoon.paliers.client;

import dev.behemoon.paliers.Paliers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;

/**
 * 1.9.0 - what the quest book lacked: a green tick next to every finished chapter (and group), the percentage of the one
 * under the mouse's eye, and a thin progress bar at the bottom of the open page. Drawn from mixin/Quest*Mixin, reading
 * FTB Quests by reflection (no dependency); the first failure switches it off.
 */
public final class QuestOverlay {

    private static final Map<String, Object> CACHE = new HashMap<>();
    private static boolean off;

    private QuestOverlay() {
    }

    /** At the end of a line of the chapter list. */
    public static void line(Object button, String field, GuiGraphics g, int x, int y, int w, int h) {
        if (off) {
            return;
        }
        try {
            Object object = get(button, field);
            int percent = percent(object);
            if (percent < 0) {
                return;
            }
            Font font = Minecraft.getInstance().font;
            boolean edit = canEdit();
            // the right end of the line belongs to the "+" of the edit mode (groups) and to the reward bell (chapters)
            int right = x + w - (field.equals("group") ? edit ? 18 : 4 : 15);
            if (percent >= 100) {
                g.drawString(font, "✔", right - font.width("✔"), y + (h - 8) / 2, 0xFF5BE38A, true);
            } else if (percent > 0) {
                String text = percent + "%";
                g.pose().pushPose();
                g.pose().translate(right - font.width(text) * 0.5F, y + h / 2F - 2F, 0F);
                g.pose().scale(0.5F, 0.5F, 1F);
                g.drawString(font, text, 0, 0, 0xFF9A86B4, false);
                g.pose().popPose();
            }
        } catch (Throwable t) {
            fail(t);
        }
    }

    /** At the bottom of the page. */
    public static void page(Object panel, GuiGraphics g, int x, int y, int w, int h) {
        if (off) {
            return;
        }
        try {
            Object screen = get(panel, "questScreen");
            Object chapter = get(screen, "selectedChapter");
            if (chapter == null || (boolean) call(screen, "isViewingQuest")) {
                return;
            }
            int percent = percent(chapter);
            if (percent < 0) {
                return;
            }
            Font font = Minecraft.getInstance().font;
            Component title = (Component) call(chapter, "getTitle");
            Component text = Component.empty().append(title).append(Component.literal("  " + percent + " %" + (percent >= 100 ? "  ✔" : "")));
            int width = Math.min(150, w / 3);
            int left = x + (w - width) / 2;
            int top = y + h - (canEdit() ? 20 : 10);
            g.pose().pushPose();
            g.pose().translate(0F, 0F, 300F);
            g.fill(left - 3, top - 9, left + width + 3, top + 6, 0xA0100A18);
            g.fill(left, top, left + width, top + 3, 0xFF2A1C3A);
            int done = Math.round(width * Math.min(100, percent) / 100F);
            for (int i = 0; i < done; i++) {
                g.fill(left + i, top, left + i + 1, top + 3, percent >= 100 ? 0xFF5BE38A : mix(0xFF4FE0C6, 0xFFB57BFF, i / (float) width));
            }
            g.pose().translate(left + width / 2F, top - 7F, 0F);
            g.pose().scale(0.6F, 0.6F, 1F);
            g.drawString(font, text, -font.width(text) / 2, 0, percent >= 100 ? 0xFF5BE38A : 0xFFD7B8FF, false);
            g.pose().popPose();
        } catch (Throwable t) {
            fail(t);
        }
    }

    private static int mix(int a, int b, float t) {
        int out = 0xFF;
        for (int shift = 16; shift >= 0; shift -= 8) {
            int ca = a >> shift & 255;
            int cb = b >> shift & 255;
            out = out << 8 | Math.round(ca + (cb - ca) * t);
        }
        return out;
    }

    // ------------------------------------------------------------------ FTB Quests, by reflection

    private static Object file() throws ReflectiveOperationException {
        return Class.forName("dev.ftb.mods.ftbquests.client.ClientQuestFile").getField("INSTANCE").get(null);
    }

    private static boolean canEdit() throws ReflectiveOperationException {
        return (boolean) call(file(), "canEdit");
    }

    /** For the search: the same, without ever failing. */
    static int percentOf(Object questObject) {
        try {
            return off ? -1 : percent(questObject);
        } catch (ReflectiveOperationException | RuntimeException e) {
            return -1;
        }
    }

    /** 0 to 100, -1 when there is nothing to say. */
    private static int percent(Object questObject) throws ReflectiveOperationException {
        Object file = file();
        Object team = file == null ? null : get(file, "selfTeamData");
        if (team == null || questObject == null) {
            return -1;
        }
        Method m = (Method) CACHE.get("getRelativeProgress");
        if (m == null) {
            for (Method each : team.getClass().getMethods()) {
                if (each.getName().equals("getRelativeProgress") && each.getParameterCount() == 1) {
                    m = each;
                }
            }
            CACHE.put("getRelativeProgress", m);
        }
        return m == null ? -1 : ((Number) m.invoke(team, questObject)).intValue();
    }

    private static Object get(Object owner, String name) throws ReflectiveOperationException {
        String key = owner.getClass().getName() + "#" + name;
        Field f = (Field) CACHE.get(key);
        if (f == null) {
            for (Class<?> c = owner.getClass(); c != null && f == null; c = c.getSuperclass()) {
                try {
                    f = c.getDeclaredField(name);
                } catch (NoSuchFieldException ignored) {
                    // maybe the parent has it
                }
            }
            if (f == null) {
                throw new NoSuchFieldException(key);
            }
            f.setAccessible(true);
            CACHE.put(key, f);
        }
        return f.get(owner);
    }

    private static Object call(Object owner, String name) throws ReflectiveOperationException {
        String key = owner.getClass().getName() + "()" + name;
        Method m = (Method) CACHE.get(key);
        if (m == null) {
            m = owner.getClass().getMethod(name);
            CACHE.put(key, m);
        }
        return m.invoke(owner);
    }

    private static void fail(Throwable t) {
        off = true;
        Paliers.LOGGER.warn("[Paliers] quest book ticks and bar switched off: {}", t.toString());
    }
}
