package dev.behemoon.paliers.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.behemoon.paliers.Paliers;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.client.event.RecipesUpdatedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.Reader;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 1.10.0 (Alexandre: "s'il faut des exemples visuels, tu mets des exemples visuels") - pictures drawn by the game itself inside the
 * quests, with the real objects. A quest names one as an ordinary picture and mixin/QuestPictureMixin hands it over:
 * <ul>
 * <li>paliers:recipe/MOD/OBJECT - the real recipe of an object, as the pack has it;</li>
 * <li>paliers:schema/NAME - a drawing of assets/behemoon/schemas/NAME.json: "build" (a structure put together layer after layer),
 * "plan" (seen from above) or "flow" (objects and machines linked by arrows).</li>
 * </ul>
 * 1.11.0: paliers:title/KEY/RRGGBB - the name of a frame, written in the player's language (a picture of the book cannot be translated).
 * Everything is drawn in a fixed frame ({@link #width} x {@link #height}) then scaled to the place the quest gives it.
 */
@Mod.EventBusSubscriber(modid = Paliers.MODID, value = Dist.CLIENT)
public final class Schema {

    private static final int PANEL = 0xE0140C22;
    private static final int EDGE = 0xFF6A3F8F;
    private static final int SLOT = 0xFF2A1B40;
    private static final int SLOT_EDGE = 0xFF4A3270;
    private static final int LIGHT = 0xFFD7B8FF;
    private static final int GREY = 0xFFB9A7E0;

    private static final Map<String, JsonObject> FILES = new HashMap<>();
    private static final Map<Item, Shown> RECIPES = new HashMap<>();
    private static Map<Item, List<Recipe<?>>> byResult = null;

    /** What a recipe shows: up to 9 ingredients in a square, the machine, the result. */
    private record Shown(List<Ingredient> grid, int columns, ItemStack machine, ItemStack result) {
    }

    private static final Shown NOTHING = new Shown(List.of(), 3, ItemStack.EMPTY, ItemStack.EMPTY);

    private Schema() {
    }

    @SubscribeEvent
    public static void onRecipes(RecipesUpdatedEvent event) {
        forget();
    }

    @SubscribeEvent
    public static void onLeave(ClientPlayerNetworkEvent.LoggingOut event) {
        forget();
    }

    private static void forget() {
        byResult = null;
        RECIPES.clear();
        FILES.clear();
    }

    /** @return false when this picture is not ours (then it is drawn as usual) */
    public static boolean draw(GuiGraphics g, ResourceLocation picture, int x, int y, int w, int h) {
        if (!picture.getNamespace().equals(Paliers.MODID)) {
            return false;
        }
        // FTB Library only makes a picture of a name ending with .png
        String path = picture.getPath().endsWith(".png") ? picture.getPath().substring(0, picture.getPath().length() - 4) : picture.getPath();
        if (path.startsWith("title/")) {
            title(g, path.substring(6), x, y, w, h);
            return true;
        }
        boolean recipe = path.startsWith("recipe/");
        if (!recipe && !path.startsWith("schema/")) {
            return false;
        }
        try {
            JsonObject file = recipe ? null : file(path.substring(7));
            int fw = recipe ? 150 : width(file);
            int fh = recipe ? 62 : height(file);
            float scale = Math.min(w / (float) fw, h / (float) fh);
            g.pose().pushPose();
            g.pose().translate(x + (w - fw * scale) / 2F, y + (h - fh * scale) / 2F, 0);
            g.pose().scale(scale, scale, 1F);
            panel(g, 0, 0, fw, fh);
            if (recipe) {
                recipe(g, path.substring(7));
            } else if (file != null) {
                switch (text(file, "type", "")) {
                    case "build" -> build(g, file, fw, fh);
                    case "plan" -> plan(g, file, fw, fh);
                    case "flow" -> flow(g, file, fw, fh);
                    default -> {
                    }
                }
            }
            g.pose().popPose();
        } catch (Throwable t) {
            if (FILES.put("error:" + path, new JsonObject()) == null) {
                Paliers.LOGGER.warn("[Paliers] Picture {} could not be drawn", path, t);
            }
        }
        return true;
    }

    /** "KEY/RRGGBB": bold letters, as tall as the picture unless the text is too long for it. */
    private static void title(GuiGraphics g, String what, int x, int y, int w, int h) {
        int cut = what.lastIndexOf('/');
        if (cut < 0 || w <= 0 || h <= 0) {
            return;
        }
        int color;
        try {
            color = 0xFF000000 | Integer.parseInt(what.substring(cut + 1), 16);
        } catch (NumberFormatException e) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        Component text = Component.translatable(what.substring(0, cut)).withStyle(net.minecraft.ChatFormatting.BOLD);
        float scale = Math.min(h / 9F, w / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y + (h - 8 * scale) / 2F, 0);
        g.pose().scale(scale, scale, 1F);
        g.drawString(font, text, 0, 0, color, true);
        g.pose().popPose();
    }

    // ------------------------------------------------------------------ files

    private static JsonObject file(String name) {
        return FILES.computeIfAbsent(name, n -> {
            try {
                Resource resource = Minecraft.getInstance().getResourceManager()
                        .getResource(new ResourceLocation("behemoon", "schemas/" + n + ".json")).orElse(null);
                if (resource != null) {
                    try (Reader reader = resource.openAsReader()) {
                        return JsonParser.parseReader(reader).getAsJsonObject();
                    }
                }
            } catch (Exception e) {
                Paliers.LOGGER.warn("[Paliers] Unreadable drawing {}", n, e);
            }
            return new JsonObject();
        });
    }

    private static int width(JsonObject file) {
        return file.has("w") ? file.get("w").getAsInt() : 220;
    }

    private static int height(JsonObject file) {
        return file.has("h") ? file.get("h").getAsInt() : 110;
    }

    private static String text(JsonObject o, String key, String or) {
        return o.has(key) ? o.get(key).getAsString() : or;
    }

    /** "a>b": drawn as a, listed as b ("a>-": not listed). */
    private static ItemStack stack(String full) {
        int as = full.indexOf('>');
        String spec = as < 0 ? full : full.substring(0, as);
        int star = spec.indexOf('*');
        String id = star < 0 ? spec : spec.substring(0, star);
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(id));
        if (item == null || item == Items.AIR) {
            return ItemStack.EMPTY;
        }
        return new ItemStack(item, star < 0 ? 1 : Integer.parseInt(spec.substring(star + 1)));
    }

    // ------------------------------------------------------------------ small parts

    private static void panel(GuiGraphics g, int x, int y, int w, int h) {
        g.fill(x, y, x + w, y + h, PANEL);
        g.renderOutline(x, y, w, h, EDGE);
    }

    private static void slot(GuiGraphics g, int x, int y, ItemStack stack) {
        g.fill(x, y, x + 18, y + 18, SLOT);
        g.renderOutline(x, y, 18, 18, SLOT_EDGE);
        if (!stack.isEmpty()) {
            g.renderItem(stack, x + 1, y + 1);
            g.renderItemDecorations(Minecraft.getInstance().font, stack, x + 1, y + 1);
        }
    }

    private static void arrow(GuiGraphics g, int x, int y, int length) {
        // light running along the arrow
        long step = Util.getMillis() / 90 % (length + 8);
        g.fill(x, y - 1, x + length - 3, y + 1, 0xFF6A3F8F);
        int lit = (int) step;
        g.fill(Math.min(x + lit, x + length - 3), y - 1, Math.min(x + lit + 5, x + length - 3), y + 1, 0xFF4FE0C6);
        for (int i = 0; i < 4; i++) {
            g.fill(x + length - 4 + i, y - 4 + i, x + length - 3 + i, y + 4 - i, 0xFFD7B8FF);
        }
    }

    private static void small(GuiGraphics g, Component text, int x, int y, int maxWidth, int color) {
        Font font = Minecraft.getInstance().font;
        float scale = Math.min(0.75F, maxWidth / (float) Math.max(1, font.width(text)));
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1F);
        g.drawString(font, text, 0, 0, color, false);
        g.pose().popPose();
    }

    private static Component name(ItemStack stack) {
        return stack.getHoverName();
    }

    // ------------------------------------------------------------------ recipes

    private static void recipe(GuiGraphics g, String path) {
        int slash = path.indexOf('/');
        Item item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(path.substring(0, slash), path.substring(slash + 1)));
        if (item == null || item == Items.AIR) {
            return;
        }
        Shown shown = RECIPES.computeIfAbsent(item, Schema::find);
        if (shown == NOTHING) {
            g.pose().pushPose();
            g.pose().translate(8, 15, 0);
            g.pose().scale(2F, 2F, 1F);
            g.renderItem(new ItemStack(item), 0, 0);
            g.pose().popPose();
            Font font = Minecraft.getInstance().font;
            int y = 14;
            for (var line : font.split(Component.translatable("paliers.schema.no_recipe"), 126)) {
                g.pose().pushPose();
                g.pose().translate(48, y, 0);
                g.pose().scale(0.75F, 0.75F, 1F);
                g.drawString(font, line, 0, 0, GREY, false);
                g.pose().popPose();
                y += 8;
            }
            return;
        }
        long beat = Util.getMillis() / 1200;
        for (int i = 0; i < 9; i++) {
            int col = i % 3;
            int row = i / 3;
            int index = col < shown.columns ? row * shown.columns + col : -1;
            ItemStack stack = ItemStack.EMPTY;
            if (index >= 0 && index < shown.grid.size()) {
                ItemStack[] choices = shown.grid.get(index).getItems();
                if (choices.length > 0) {
                    stack = choices[(int) (beat % choices.length)];
                }
            }
            slot(g, 5 + col * 18, 4 + row * 18, stack);
        }
        arrow(g, 66, 34, 26);
        if (!shown.machine.isEmpty()) {
            g.renderItem(shown.machine, 71, 10);
        }
        g.fill(102, 18, 128, 44, SLOT);
        g.renderOutline(102, 18, 26, 26, 0xFFFFC94A);
        g.renderItem(shown.result, 107, 23);
        g.renderItemDecorations(Minecraft.getInstance().font, shown.result, 107, 23);
    }

    private static Shown find(Item item) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return NOTHING;
        }
        RegistryAccess access = mc.level.registryAccess();
        if (byResult == null) {
            byResult = new HashMap<>();
            for (Recipe<?> recipe : mc.level.getRecipeManager().getRecipes()) {
                try {
                    ItemStack out = recipe.getResultItem(access);
                    if (out != null && !out.isEmpty()) {
                        byResult.computeIfAbsent(out.getItem(), k -> new ArrayList<>()).add(recipe);
                    }
                } catch (Throwable ignored) {
                    // a mod's special recipe without a fixed result
                }
            }
        }
        Recipe<?> best = null;
        int bestScore = Integer.MIN_VALUE;
        ResourceLocation id = ForgeRegistries.ITEMS.getKey(item);
        for (Recipe<?> recipe : byResult.getOrDefault(item, List.of())) {
            int score = score(recipe, item, id);
            if (score > bestScore) {
                best = recipe;
                bestScore = score;
            }
        }
        if (best == null || bestScore <= -100) {
            return NOTHING;
        }
        int columns = best instanceof ShapedRecipe shaped ? shaped.getWidth() : 3;
        List<Ingredient> grid = new ArrayList<>(best instanceof SmithingRecipe smithing ? smithing(smithing) : best.getIngredients());
        ItemStack machine = ItemStack.EMPTY;
        try {
            machine = best instanceof CraftingRecipe ? new ItemStack(Items.CRAFTING_TABLE) : best.getToastSymbol();
        } catch (Throwable ignored) {
            // no picture of the machine
        }
        return new Shown(columns > 3 ? grid.subList(0, Math.min(9, grid.size())) : grid, Math.min(3, columns), machine, best.getResultItem(access));
    }

    /** A smithing table recipe does not tell its ingredients: every object is tried in its three slots. */
    private static List<Ingredient> smithing(SmithingRecipe recipe) {
        List<ItemStack> template = new ArrayList<>();
        List<ItemStack> base = new ArrayList<>();
        List<ItemStack> addition = new ArrayList<>();
        for (Item item : ForgeRegistries.ITEMS) {
            ItemStack stack = new ItemStack(item);
            if (recipe.isTemplateIngredient(stack)) {
                template.add(stack);
            }
            if (recipe.isBaseIngredient(stack)) {
                base.add(stack);
            }
            if (recipe.isAdditionIngredient(stack)) {
                addition.add(stack);
            }
        }
        return List.of(Ingredient.of(template.stream()), Ingredient.of(base.stream()), Ingredient.of(addition.stream()));
    }

    /** The recipe a player would follow: a real assembly, not the block unpacked, the old one repainted or recycled. */
    private static int score(Recipe<?> recipe, Item item, ResourceLocation id) {
        if (recipe instanceof SmithingRecipe) {
            return 25;
        }
        int real = 0;
        int score = recipe instanceof CraftingRecipe ? 20 : 10;
        java.util.Set<Item> kinds = new java.util.HashSet<>();
        for (Ingredient ingredient : recipe.getIngredients()) {
            ItemStack[] choices = ingredient.getItems();
            if (choices.length == 0) {
                if (!ingredient.isEmpty()) {
                    score -= 60;
                }
                continue;
            }
            real++;
            kinds.add(choices[0].getItem());
            if (choices[0].getItem() == item) {
                score -= 80;
            }
        }
        if (real == 0) {
            return -1000;
        }
        if (kinds.size() == 1 && recipe instanceof CraftingRecipe) {
            ResourceLocation only = ForgeRegistries.ITEMS.getKey(kinds.iterator().next());
            if (only != null && id != null && (only.getPath().contains("block") || only.getPath().contains("nugget"))) {
                score -= 40;
            }
        }
        String path = recipe.getId().getPath();
        if (id != null && (path.equals(id.getPath()) || path.endsWith("/" + id.getPath()))) {
            score += 15;
        }
        if (path.contains("recycl") || path.contains("uncraft") || path.contains("salvag") || path.contains("reprocess") || path.contains("dye")) {
            score -= 50;
        }
        return score + Math.min(9, kinds.size() * 2);
    }

    // ------------------------------------------------------------------ structures

    /** A structure, one layer more every second, then whole for a while; on the right, what it takes. */
    private static void build(GuiGraphics g, JsonObject file, int w, int h) {
        JsonArray layers = file.getAsJsonArray("layers");
        JsonObject key = file.getAsJsonObject("key");
        int count = layers.size();
        long beat = Util.getMillis() / 900 % (count + 3);
        int shown = (int) Math.min(count, beat + 1);
        int rows = 0;
        int cols = 0;
        for (JsonElement layer : layers) {
            rows = Math.max(rows, layer.getAsJsonArray().size());
            for (JsonElement row : layer.getAsJsonArray()) {
                cols = Math.max(cols, row.getAsString().length());
            }
        }
        // a block drawn as an item is a cube seen from a corner: 7.07 across, 3.54 down, 8.66 up
        float bw = (cols + rows) * 7.07F + 3;
        float bh = (cols + rows) * 3.54F + count * 8.66F + 3;
        float room = w - 92;
        float scale = Math.min(2F, Math.min(room / bw, (h - 10) / bh));
        g.pose().pushPose();
        g.pose().translate(4 + room / 2F, h / 2F, 0);
        g.pose().scale(scale, scale, 1F);
        // centre of the drawing = middle of the structure
        float ox = -(cols - rows) * 7.07F / 2F;
        float oy = -(cols + rows - 2) * 3.54F / 2F + (count - 1) * 8.66F / 2F;
        Map<String, Integer> needed = new LinkedHashMap<>();
        for (int l = 0; l < count; l++) {
            JsonArray layer = layers.get(l).getAsJsonArray();
            for (int r = 0; r < layer.size(); r++) {
                String row = layer.get(r).getAsString();
                for (int c = 0; c < row.length(); c++) {
                    String sign = row.substring(c, c + 1);
                    if (sign.equals(" ") || !key.has(sign)) {
                        continue;
                    }
                    String spec = key.get(sign).getAsString();
                    needed.merge(spec, 1, Integer::sum);
                    if (l < shown) {
                        g.pose().pushPose();
                        g.pose().translate(ox + (c - r) * 7.07F - 8, oy + (c + r) * 3.54F - l * 8.66F - 8, (l * 40 + (c + r)) * 1.5F);
                        g.renderItem(stack(spec), 0, 0);
                        g.pose().popPose();
                    }
                }
            }
        }
        g.pose().popPose();
        g.pose().pushPose();
        g.pose().translate(0, 0, 400);
        legend(g, needed, w - 86, 6, 82, h - 8);
        Component step = Component.translatable("paliers.schema.layer", shown, count);
        small(g, step, 5, h - 9, 60, GREY);
        g.pose().popPose();
    }

    private static void legend(GuiGraphics g, Map<String, Integer> needed, int x, int y, int w, int h) {
        needed.keySet().removeIf(k -> k.endsWith(">-"));
        int each = Math.min(18, h / Math.max(1, needed.size()));
        float s = Math.min(1F, each / 17F);
        int i = 0;
        for (Map.Entry<String, Integer> e : needed.entrySet()) {
            ItemStack stack = stack(e.getKey().substring(e.getKey().indexOf('>') + 1));
            g.pose().pushPose();
            g.pose().translate(x, y + i * each, 0);
            g.pose().scale(s, s, 1F);
            g.renderItem(stack, 0, 0);
            g.pose().popPose();
            small(g, Component.literal(e.getValue() + " x ").append(name(stack)), x + 18, y + i * each + 5, w - 18, LIGHT);
            i++;
        }
    }

    /** Seen from above: one square per block. */
    private static void plan(GuiGraphics g, JsonObject file, int w, int h) {
        JsonArray rows = file.getAsJsonArray("rows");
        JsonObject key = file.getAsJsonObject("key");
        int cols = 0;
        for (JsonElement row : rows) {
            cols = Math.max(cols, row.getAsString().length());
        }
        float room = w - 92;
        float scale = Math.min(1F, Math.min(room / (cols * 18F), (h - 8) / (rows.size() * 18F)));
        Map<String, Integer> needed = new LinkedHashMap<>();
        g.pose().pushPose();
        g.pose().translate(4 + (room - cols * 18F * scale) / 2F, (h - rows.size() * 18F * scale) / 2F, 0);
        g.pose().scale(scale, scale, 1F);
        for (int r = 0; r < rows.size(); r++) {
            String row = rows.get(r).getAsString();
            for (int c = 0; c < cols; c++) {
                String sign = c < row.length() ? row.substring(c, c + 1) : " ";
                g.fill(c * 18, r * 18, c * 18 + 17, r * 18 + 17, 0xFF1C1230);
                if (key.has(sign)) {
                    String spec = key.get(sign).getAsString();
                    needed.merge(spec, 1, Integer::sum);
                    g.renderItem(stack(spec), c * 18, r * 18);
                }
            }
        }
        g.pose().popPose();
        legend(g, needed, w - 86, 6, 82, h - 8);
    }

    /** Rows of objects linked by arrows: [["a", "b*3"], "machine", ["c"]] - a lone name is a machine, framed in gold. */
    private static void flow(GuiGraphics g, JsonObject file, int w, int h) {
        JsonArray rows = file.getAsJsonArray("rows");
        int each = (h - 6) / Math.max(1, rows.size());
        for (int r = 0; r < rows.size(); r++) {
            JsonArray cells = rows.get(r).getAsJsonArray();
            int used = 0;
            for (JsonElement cell : cells) {
                used += cell.isJsonArray() ? cell.getAsJsonArray().size() * 18 : 24;
            }
            int gaps = Math.max(1, cells.size() - 1);
            int gap = Math.min(30, Math.max(12, (w - 12 - used) / gaps));
            int x = Math.max(4, (w - used - gap * (cells.size() - 1)) / 2);
            int mid = 3 + r * each + each / 2;
            for (int c = 0; c < cells.size(); c++) {
                JsonElement cell = cells.get(c);
                if (cell.isJsonArray()) {
                    for (JsonElement e : cell.getAsJsonArray()) {
                        slot(g, x, mid - 9, stack(e.getAsString()));
                        x += 18;
                    }
                } else {
                    g.fill(x, mid - 12, x + 24, mid + 12, SLOT);
                    g.renderOutline(x, mid - 12, 24, 24, 0xFFFFC94A);
                    g.renderItem(stack(cell.getAsString()), x + 4, mid - 8);
                    x += 24;
                }
                if (c < cells.size() - 1) {
                    arrow(g, x + 2, mid, gap - 4);
                    x += gap;
                }
            }
        }
    }
}
