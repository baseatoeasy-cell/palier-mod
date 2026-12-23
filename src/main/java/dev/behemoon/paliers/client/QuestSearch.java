package dev.behemoon.paliers.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.behemoon.paliers.Paliers;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ScreenEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;
import org.lwjgl.glfw.GLFW;

import java.io.Reader;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * 1.12.0 (Alexandre: "faudra un menu de recherche pour chercher un mod dans les quetes, une barre de recherche dans le
 * theme toujours") - a search bar at the top of the quest book. It finds a mod's page, a mod that lives on another mod's page,
 * a frame or a single quest, in French and in English, accents or not. FTB Quests is read by reflection (no dependency);
 * the pages and frames come from assets/behemoon/search.json, written with the book.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID, value = Dist.CLIENT)
public final class QuestSearch {

    static final int BAR_W = 150;
    static final int BAR_H = 15;
    static final int BAR_Y = 4;

    enum Kind {
        PAGE, MOD, FRAME, QUEST, ALONE
    }

    /** One line of the results. */
    static final class Entry {
        final Kind kind;
        final String title;
        final String where;
        final int color;
        /** Everything it answers to, already simplified: the names first, the long text apart. */
        final List<String> names = new ArrayList<>();
        String text = "";
        /** The page to open, and the frame or the quest on it. */
        long id;
        double x = Double.NaN;
        double y;
        ItemStack item = ItemStack.EMPTY;
        /** An FTB Library Icon, or null. */
        Object icon;
        /** A quest or a chapter of FTB Quests, or null. */
        Object object;

        Entry(Kind kind, String title, String where, int color) {
            this.kind = kind;
            this.title = title;
            this.where = where;
            this.color = color;
        }

        void name(String name) {
            String simple = simple(name);
            if (!simple.isEmpty() && !names.contains(simple)) {
                names.add(simple);
            }
        }
    }

    private static final Pattern KEY = Pattern.compile("\\{([\\w.]+)}");
    private static List<Entry> entries;
    private static Object builtFor;
    private static String builtIn = "";
    private static boolean off;

    private QuestSearch() {
    }

    // ------------------------------------------------------------------ the bar, on the quest book

    /** The quest screen of FTB Quests when it is what the player sees, or null. */
    static Object book(Screen screen) {
        if (off || screen == null || !screen.getClass().getName().equals("dev.ftb.mods.ftblibrary.ui.ScreenWrapper")) {
            return null;
        }
        try {
            Object gui = call(screen, "getGui");
            return gui.getClass().getName().equals("dev.ftb.mods.ftbquests.client.gui.quests.QuestScreen") ? gui : null;
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
            return null;
        }
    }

    private static boolean barShown(Object book) {
        try {
            return !(boolean) call(book, "isViewingQuest");
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
            return false;
        }
    }

    private static boolean onBar(Screen screen, double x, double y) {
        int left = (screen.width - BAR_W) / 2;
        return x >= left && x < left + BAR_W && y >= BAR_Y && y < BAR_Y + BAR_H;
    }

    @SubscribeEvent
    public static void onRender(ScreenEvent.Render.Post event) {
        Object book = book(event.getScreen());
        if (book == null || !barShown(book)) {
            return;
        }
        Screen screen = event.getScreen();
        GuiGraphics g = event.getGuiGraphics();
        Font font = Minecraft.getInstance().font;
        boolean hover = onBar(screen, event.getMouseX(), event.getMouseY());
        int left = (screen.width - BAR_W) / 2;
        g.pose().pushPose();
        g.pose().translate(0F, 0F, 310F);
        bar(g, left, BAR_Y, BAR_W, BAR_H, hover);
        g.drawString(font, Component.translatable("paliers.search.hint"), left + 16, BAR_Y + 4, hover ? 0xFFFFFFFF : 0xFFB9A7E0, false);
        String keys = "Ctrl+F";
        g.pose().translate(left + BAR_W - 5 - font.width(keys) * 0.5F, BAR_Y + 5.5F, 0F);
        g.pose().scale(0.5F, 0.5F, 1F);
        g.drawString(font, keys, 0, 0, 0xFF8A78B0, false);
        g.pose().popPose();
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onClick(ScreenEvent.MouseButtonPressed.Pre event) {
        if (event.getButton() == 0 && onBar(event.getScreen(), event.getMouseX(), event.getMouseY())) {
            Object book = book(event.getScreen());
            if (book != null && barShown(book)) {
                open(event.getScreen(), book);
                event.setCanceled(true);
            }
        }
    }

    /** Ctrl+F, unless the book is being edited: FTB Quests then has its own list. */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onKey(ScreenEvent.KeyPressed.Pre event) {
        if (event.getKeyCode() == GLFW.GLFW_KEY_F && (event.getModifiers() & GLFW.GLFW_MOD_CONTROL) != 0) {
            Object book = book(event.getScreen());
            if (book != null && !editing(book)) {
                open(event.getScreen(), book);
                event.setCanceled(true);
            }
        }
    }

    private static boolean editing(Object book) {
        try {
            return (boolean) call(get(book, "file"), "canEdit");
        } catch (ReflectiveOperationException | RuntimeException e) {
            return false;
        }
    }

    private static void open(Screen parent, Object book) {
        Minecraft.getInstance().setScreen(new QuestSearchScreen(parent, book, entries(book)));
    }

    /** The bar itself, the same on the book and in the search: a dark glass, a violet edge, a small lens. */
    static void bar(GuiGraphics g, int x, int y, int w, int h, boolean lit) {
        int edge = lit ? 0xFF4FE0C6 : 0xFF6A3F8F;
        g.fill(x, y, x + w, y + h, 0xE0140C22);
        g.fill(x + 1, y - 1, x + w - 1, y, edge);
        g.fill(x + 1, y + h, x + w - 1, y + h + 1, edge);
        g.fill(x - 1, y + 1, x, y + h - 1, edge);
        g.fill(x + w, y + 1, x + w + 1, y + h - 1, edge);
        int lx = x + 5;
        int ly = y + h / 2 - 4;
        int c = lit ? 0xFF4FE0C6 : 0xFFD7B8FF;
        g.fill(lx + 1, ly, lx + 4, ly + 1, c);
        g.fill(lx + 1, ly + 4, lx + 4, ly + 5, c);
        g.fill(lx, ly + 1, lx + 1, ly + 4, c);
        g.fill(lx + 4, ly + 1, lx + 5, ly + 4, c);
        g.fill(lx + 4, ly + 4, lx + 6, ly + 6, c);
        g.fill(lx + 5, ly + 5, lx + 7, ly + 7, c);
    }

    // ------------------------------------------------------------------ what can be found

    static List<Entry> entries(Object book) {
        Minecraft mc = Minecraft.getInstance();
        Object file = null;
        try {
            file = book == null ? null : get(book, "file");
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
        }
        String language = mc.getLanguageManager().getSelected();
        if (entries == null || builtFor != file || !builtIn.equals(language)) {
            entries = build(file, language.startsWith("fr") ? 0 : 1);
            builtFor = file;
            builtIn = language;
        }
        return entries;
    }

    private static List<Entry> build(Object file, int lang) {
        List<Entry> out = new ArrayList<>();
        Map<String, Entry> pages = new HashMap<>();
        Set<String> spoken = new HashSet<>();
        try {
            Resource resource = Minecraft.getInstance().getResourceManager().getResource(new ResourceLocation("behemoon", "search.json")).orElse(null);
            if (resource != null) {
                try (Reader reader = resource.openAsReader()) {
                    readIndex(JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("chapters"), lang, out, pages, spoken);
                }
            }
        } catch (java.io.IOException | RuntimeException e) {
            Paliers.LOGGER.warn("[Paliers] search.json could not be read", e);
        }
        if (file != null) {
            try {
                readBook(file, out, pages);
            } catch (ReflectiveOperationException | RuntimeException e) {
                Paliers.LOGGER.warn("[Paliers] the quests could not be listed", e);
            }
        }
        // the mods without a page answer too: they work by themselves
        ModList.get().getMods().forEach(mod -> {
            if (!spoken.contains(mod.getModId()) && !mod.getModId().equals("minecraft") && !mod.getModId().equals("forge")) {
                Entry e = new Entry(Kind.ALONE, mod.getDisplayName(), I18n.get("paliers.search.alone"), 0xFF8A8494);
                e.name(mod.getDisplayName());
                e.name(mod.getModId());
                out.add(e);
            }
        });
        return out;
    }

    private static void readIndex(JsonArray chapters, int lang, List<Entry> out, Map<String, Entry> pages, Set<String> spoken) {
        record Place(Entry page, JsonObject frame, int count) {
        }
        Map<String, Place> home = new HashMap<>();
        for (JsonElement element : chapters) {
            JsonObject c = element.getAsJsonObject();
            JsonArray title = c.getAsJsonArray("t");
            String name = title.get(lang).getAsString();
            int color = 0xFF000000 | Integer.parseInt(c.get("c").getAsString(), 16);
            Entry page = new Entry(Kind.PAGE, name, c.getAsJsonArray("g").get(lang).getAsString(), color);
            title.forEach(t -> page.name(t.getAsString()));
            page.id = Long.parseUnsignedLong(c.get("id").getAsString(), 16);
            page.item = stack(c);
            pages.put(c.get("id").getAsString(), page);
            out.add(page);
            for (Map.Entry<String, JsonElement> m : c.getAsJsonObject("m").entrySet()) {
                int n = m.getValue().getAsInt();
                Place known = home.get(m.getKey());
                if (known == null || n > known.count) {
                    home.put(m.getKey(), new Place(page, c, n));
                }
            }
            for (JsonElement fe : c.getAsJsonArray("f")) {
                JsonObject f = fe.getAsJsonObject();
                JsonArray ft = f.getAsJsonArray("t");
                Entry frame = new Entry(Kind.FRAME, ft.get(lang).getAsString(), name, color);
                ft.forEach(t -> frame.name(t.getAsString()));
                frame.id = page.id;
                frame.x = f.get("x").getAsDouble();
                frame.y = f.get("y").getAsDouble();
                frame.item = stack(f);
                // a frame named like its page says nothing more
                if (!page.names.contains(frame.names.isEmpty() ? "" : frame.names.get(0))) {
                    out.add(frame);
                }
            }
        }
        // each mod leads to the page that speaks of it the most, and there to its own frame
        home.forEach((ns, place) -> {
            String mod = ModList.get().getModContainerById(ns).map(m -> m.getModInfo().getDisplayName()).orElse(ns);
            spoken.add(ns);
            String simple = simple(mod);
            Entry page = place.page;
            String tight = simple.replace(" ", "");
            boolean first = place.frame.getAsJsonObject("m").entrySet().stream().allMatch(m -> m.getValue().getAsInt() <= place.count);
            if (List.copyOf(page.names).stream().map(n -> n.replace(" ", ""))
                    .anyMatch(n -> n.equals(tight) || first && (n.contains(tight) || tight.contains(n)))) {
                page.name(mod);         // the page is this mod's own
                page.name(ns);
                return;
            }
            Entry e = new Entry(Kind.MOD, mod, page.title, page.color);
            e.name(mod);
            e.name(ns);
            e.id = page.id;
            e.item = page.item;
            int best = 0;
            for (JsonElement fe : place.frame.getAsJsonArray("f")) {
                JsonObject f = fe.getAsJsonObject();
                JsonElement n = f.getAsJsonObject("m").get(ns);
                if (n != null && n.getAsInt() > best) {
                    best = n.getAsInt();
                    e.x = f.get("x").getAsDouble();
                    e.y = f.get("y").getAsDouble();
                    ItemStack shown = stack(f);
                    e.item = shown.isEmpty() ? e.item : shown;
                }
            }
            out.add(e);
        });
    }

    private static ItemStack stack(JsonObject o) {
        ResourceLocation id = o.has("i") ? ResourceLocation.tryParse(o.get("i").getAsString()) : null;
        return id == null || !ForgeRegistries.ITEMS.containsKey(id) ? ItemStack.EMPTY : new ItemStack(ForgeRegistries.ITEMS.getValue(id));
    }

    private static void readBook(Object file, List<Entry> out, Map<String, Entry> pages) throws ReflectiveOperationException {
        Object team = get(file, "selfTeamData");
        Map<Long, Entry> byId = new HashMap<>();
        pages.values().forEach(p -> byId.put(p.id, p));
        for (Object chapter : (List<?>) call(file, "getAllChapters")) {
            long id = (long) get(chapter, "id");
            Entry page = byId.get(id);
            if (page == null) {                 // a chapter added by hand
                page = new Entry(Kind.PAGE, plain(chapter), "", 0xFFD7B8FF);
                page.name(page.title);
                page.id = id;
                out.add(page);
            }
            page.object = chapter;
            page.icon = call(chapter, "getIcon");
            for (Object quest : (List<?>) call(chapter, "getQuests")) {
                if (team != null && !(boolean) callWith(quest, "isVisible", team)) {
                    continue;
                }
                Entry e = new Entry(Kind.QUEST, plain(quest), page.title, page.color);
                e.name(e.title);
                e.id = (long) get(quest, "id");
                e.object = quest;
                StringBuilder text = new StringBuilder();
                for (Object line : (List<?>) call(quest, "getRawDescription")) {
                    Matcher m = KEY.matcher((String) line);
                    while (m.find()) {
                        text.append(I18n.exists(m.group(1)) ? I18n.get(m.group(1)) : "").append(' ');
                    }
                }
                e.text = simple(text.toString().replaceAll("\\{image:[^}]*}", " "));
                out.add(e);
            }
        }
    }

    private static String plain(Object questObject) throws ReflectiveOperationException {
        return ((Component) call(questObject, "getTitle")).getString().replaceAll("§.", "");
    }

    /** Small letters, no accents, no punctuation: "Farmer's Delight" and "farmers delight" are the same. */
    static String simple(String text) {
        String s = Normalizer.normalize(text.replaceAll("§.", ""), Normalizer.Form.NFD).toLowerCase(Locale.ROOT);
        StringBuilder out = new StringBuilder(s.length());
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (Character.isLetterOrDigit(c)) {
                out.append(c);
            } else if (c != '\'' && c != '’' && Character.getType(c) != Character.NON_SPACING_MARK && out.length() > 0 && out.charAt(out.length() - 1) != ' ') {
                out.append(' ');
            }
        }
        return out.toString().trim();
    }

    /** @return the best answers first; everything with a page, from A to Z, when nothing is asked */
    static List<Entry> find(List<Entry> all, String asked) {
        String query = simple(asked);
        Comparator<Entry> byName = Comparator.comparing(e -> e.names.isEmpty() ? "" : simple(e.title));
        if (query.isEmpty()) {
            return all.stream().filter(e -> e.kind == Kind.PAGE || e.kind == Kind.MOD).sorted(byName).toList();
        }
        String tight = query.replace(" ", "");
        String[] words = query.split(" ");
        Map<Entry, Integer> score = new HashMap<>();
        for (Entry e : all) {
            int best = 99;
            for (String name : e.names) {
                best = Math.min(best, match(name, query, tight, words));
            }
            if (best == 99 && e.kind == Kind.QUEST && query.length() >= 3 && hasAll(e.text, words)) {
                best = e.text.contains(query) ? 6 : 7;
            }
            if (best < 99) {
                score.put(e, best * 10 + e.kind.ordinal());
            }
        }
        if (score.isEmpty() && tight.length() >= 4) {       // a slip of the finger
            for (Entry e : all) {
                if (e.kind == Kind.PAGE || e.kind == Kind.MOD) {
                    int limit = tight.length() > 7 ? 2 : 1;
                    for (String name : e.names) {
                        boolean near = distance(name.replace(" ", ""), tight) <= limit;
                        for (String word : name.split(" ")) {
                            near |= distance(word, tight) <= limit;
                        }
                        if (near) {
                            score.put(e, e.kind.ordinal());
                        }
                    }
                }
            }
        }
        return score.keySet().stream().sorted(Comparator.<Entry>comparingInt(score::get).thenComparing(byName)).limit(200).toList();
    }

    private static int match(String name, String query, String tight, String[] words) {
        if (name.equals(query)) {
            return 0;
        }
        if (name.startsWith(query)) {
            return 1;
        }
        if ((" " + name).contains(" " + query)) {
            return 2;
        }
        String joined = name.replace(" ", "");
        if (joined.startsWith(tight)) {
            return 2;
        }
        if (tight.length() >= 2 && initials(name).equals(tight)) {
            return 3;
        }
        if (tight.length() >= 3 && joined.contains(tight)) {
            return 4;
        }
        return words.length > 1 && hasAll(name, words) ? 5 : 99;
    }

    private static boolean hasAll(String text, String[] words) {
        for (String word : words) {
            if (!text.contains(word)) {
                return false;
            }
        }
        return true;
    }

    private static String initials(String name) {
        StringBuilder out = new StringBuilder();
        for (String word : name.split(" ")) {
            out.append(word.isEmpty() ? "" : word.charAt(0));
        }
        return out.toString();
    }

    private static int distance(String a, String b) {
        if (Math.abs(a.length() - b.length()) > 2) {
            return 9;
        }
        int[] row = new int[b.length() + 1];
        for (int j = 0; j <= b.length(); j++) {
            row[j] = j;
        }
        for (int i = 1; i <= a.length(); i++) {
            int corner = row[0];
            row[0] = i;
            for (int j = 1; j <= b.length(); j++) {
                int up = row[j];
                row[j] = Math.min(Math.min(row[j], row[j - 1]) + 1, corner + (a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1));
                corner = up;
            }
        }
        return row[b.length()];
    }

    // ------------------------------------------------------------------ going there

    /** Opens the book again where the answer is. */
    static void go(Object book, Entry entry) {
        if (book == null || entry.kind == Kind.ALONE) {
            return;
        }
        try {
            Object file = get(book, "file");
            Object object = null;
            for (Method m : file.getClass().getMethods()) {
                if (m.getName().equals("get") && m.getParameterCount() == 1 && m.getParameterTypes()[0] == long.class) {
                    object = m.invoke(file, entry.id);
                }
            }
            if (object == null) {
                return;
            }
            for (Method m : book.getClass().getMethods()) {
                if (m.getName().equals("open") && m.getParameterCount() == 2) {
                    if (entry.kind != Kind.QUEST) {
                        call(book, "closeQuest");
                    }
                    m.invoke(book, object, true);
                    break;
                }
            }
            if (!Double.isNaN(entry.x)) {
                Object panel = get(book, "questPanel");
                Method scroll = panel.getClass().getMethod("scrollTo", double.class, double.class);
                scroll.setAccessible(true);
                scroll.invoke(panel, entry.x, entry.y);
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
        }
    }

    static int percent(Entry entry) {
        return entry.object == null ? -1 : QuestOverlay.percentOf(entry.object);
    }

    static void icon(GuiGraphics g, Entry entry, int x, int y) {
        try {
            if (entry.icon == null && entry.object != null) {
                entry.icon = call(entry.object, "getIcon");
            }
            if (entry.icon != null) {
                Method draw = CALLS.get("icon");
                if (draw == null) {
                    draw = Class.forName("dev.ftb.mods.ftblibrary.icon.Icon").getMethod("draw", GuiGraphics.class, int.class, int.class, int.class, int.class);
                    CALLS.put("icon", draw);
                }
                draw.invoke(entry.icon, g, x, y, 16, 16);
                return;
            }
        } catch (ReflectiveOperationException | RuntimeException e) {
            entry.object = null;
            entry.icon = null;
        }
        if (!entry.item.isEmpty()) {
            g.renderItem(entry.item, x, y);
        }
    }

    // ------------------------------------------------------------------ reflection

    private static final Map<String, Method> CALLS = new HashMap<>();
    private static final Map<String, Field> FIELDS = new HashMap<>();

    private static Object get(Object owner, String name) throws ReflectiveOperationException {
        String key = owner.getClass().getName() + "#" + name;
        Field f = FIELDS.get(key);
        for (Class<?> c = owner.getClass(); c != null && f == null; c = c.getSuperclass()) {
            try {
                f = c.getDeclaredField(name);
                f.setAccessible(true);
                FIELDS.put(key, f);
            } catch (NoSuchFieldException ignored) {
                // maybe the parent has it
            }
        }
        if (f == null) {
            throw new NoSuchFieldException(key);
        }
        return f.get(owner);
    }

    private static Object call(Object owner, String name) throws ReflectiveOperationException {
        String key = owner.getClass().getName() + "()" + name;
        Method m = CALLS.get(key);
        if (m == null) {
            m = owner.getClass().getMethod(name);
            m.setAccessible(true);
            CALLS.put(key, m);
        }
        return m.invoke(owner);
    }

    private static Object callWith(Object owner, String name, Object argument) throws ReflectiveOperationException {
        String key = owner.getClass().getName() + "(1)" + name;
        Method m = CALLS.get(key);
        if (m == null) {
            for (Method each : owner.getClass().getMethods()) {
                if (each.getName().equals(name) && each.getParameterCount() == 1 && each.getParameterTypes()[0].isInstance(argument)) {
                    m = each;
                }
            }
            if (m == null) {
                throw new NoSuchMethodException(key);
            }
            m.setAccessible(true);
            CALLS.put(key, m);
        }
        return m.invoke(owner, argument);
    }

    private static void fail(Exception e) {
        off = true;
        Paliers.LOGGER.warn("[Paliers] the search bar of the quest book is switched off", e);
    }
}
