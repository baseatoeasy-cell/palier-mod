package dev.behemoon.paliers.command;

import io.netty.buffer.Unpooled;
import net.minecraft.ChatFormatting;
import net.minecraft.advancements.Advancement;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.registries.ForgeRegistries;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * 1.8.0 - /paliers quetes: every object, mob, dimension and advancement written in the quest book is looked for in the
 * running game. The answer goes to config/paliers/quetes_verif.txt; the ids of the pack go to config/paliers/ids_du_pack.txt
 * (what the quest writer needs to name the right things).
 */
public final class QuestCheck {

    /** Kind of thing -> how it is written in the quest files (SNBT, one value per line). */
    private static final Map<String, Pattern> USES = new LinkedHashMap<>();

    static {
        USES.put("item", Pattern.compile("(?:\\bid: |\\bitem: |\\bicon: )\"([a-z0-9_.-]+:[a-z0-9_./-]+)\"|item:([a-z0-9_.-]+:[a-z0-9_./-]+)"));
        USES.put("entity", Pattern.compile("\\bentity: \"([a-z0-9_.-]+:[a-z0-9_./-]+)\""));
        USES.put("dimension", Pattern.compile("\\bdimension: \"([a-z0-9_.-]+:[a-z0-9_./-]+)\""));
        USES.put("biome", Pattern.compile("\\bbiome: \"([a-z0-9_.-]+:[a-z0-9_./-]+)\""));
        USES.put("advancement", Pattern.compile("\\badvancement: \"([a-z0-9_.-]+:[a-z0-9_./-]+)\""));
    }

    private QuestCheck() {
    }

    static int run(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        Map<String, Set<String>> known = known(server);
        Path config = FMLPaths.CONFIGDIR.get();
        Path quests = config.resolve("ftbquests").resolve("quests");
        List<String> missing = new ArrayList<>();
        Set<String> absentMods = new TreeSet<>();
        int[] seen = {0, 0};
        int size = weight();
        try {
            if (!Files.isDirectory(quests)) {
                source.sendFailure(Component.translatable("paliers.cmd.quests_none", "config/ftbquests/quests"));
                return 0;
            }
            try (Stream<Path> files = Files.walk(quests)) {
                for (Path file : files.filter(f -> f.toString().endsWith(".snbt")).sorted().toList()) {
                    seen[0]++;
                    for (Map.Entry<String, String> use : uses(Files.readString(file, StandardCharsets.UTF_8))) {
                        seen[1]++;
                        String id = use.getKey();
                        String kind = use.getValue();
                        if (known.get(kind).contains(id)) {
                            continue;
                        }
                        String mod = id.substring(0, id.indexOf(':'));
                        boolean here = mod.equals("minecraft") || ModList.get().isLoaded(mod);
                        if (!here) {
                            absentMods.add(mod);
                        }
                        String line = String.format("%-22s %-12s %s%s", file.getFileName().toString().replace(".snbt", ""), kind, id,
                                here ? "" : "   (mod absent)");
                        if (!missing.contains(line)) {
                            missing.add(line);
                        }
                    }
                }
            }
            Path folder = config.resolve("paliers");
            Files.createDirectories(folder);
            List<String> out = new ArrayList<>();
            out.add("Quetes : " + seen[0] + " fichiers, " + seen[1] + " references, " + missing.size() + " introuvables dans ce jeu.");
            out.add("Mods absents : " + (absentMods.isEmpty() ? "aucun" : String.join(", ", absentMods)));
            out.add("Poids du livre envoye a chaque joueur : " + (size < 0 ? "inconnu" : size / 1024 + " Ko sur 8192"));
            out.add("");
            out.addAll(missing);
            Files.write(folder.resolve("quetes_verif.txt"), out, StandardCharsets.UTF_8);
            Files.write(folder.resolve("ids_du_pack.txt"), dump(server, known), StandardCharsets.UTF_8);
        } catch (IOException e) {
            source.sendFailure(Component.literal(e.toString()));
            return 0;
        }
        int bad = missing.size();
        source.sendSuccess(() -> Component.translatable(bad == 0 ? "paliers.cmd.quests_ok" : "paliers.cmd.quests_bad", seen[1], bad)
                .withStyle(bad == 0 ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        for (int i = 0; i < Math.min(12, bad); i++) {
            String line = missing.get(i).replaceAll(" +", " ");
            source.sendSuccess(() -> Component.literal(" - " + line).withStyle(ChatFormatting.GRAY), false);
        }
        if (size >= 0) {
            source.sendSuccess(() -> Component.translatable("paliers.cmd.quests_size", size / 1024)
                    .withStyle(size < 7000 * 1024 ? ChatFormatting.GREEN : ChatFormatting.RED), false);
        }
        source.sendSuccess(() -> Component.translatable("paliers.cmd.quests_files", "config/paliers/quetes_verif.txt",
                "config/paliers/ids_du_pack.txt").withStyle(ChatFormatting.AQUA), false);
        return bad;
    }

    /**
     * 1.9.0 - FTB Quests sends its whole book in a single message, and the game refuses messages over 1 MiB: the only way
     * to know the exact size is to have the book written. -1 when FTB Quests is absent or does not answer as expected.
     */
    private static int weight() {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            Object file = Class.forName("dev.ftb.mods.ftbquests.quest.ServerQuestFile").getField("INSTANCE").get(null);
            if (file == null) {
                return -1;
            }
            file.getClass().getMethod("writeNetDataFull", FriendlyByteBuf.class).invoke(file, buffer);
            return buffer.writerIndex();
        } catch (Throwable t) {
            return -1;
        } finally {
            buffer.release();
        }
    }

    /** Every (id, kind) named in a quest file. */
    public static List<Map.Entry<String, String>> uses(String text) {
        // the data of an object (which mob a data model holds...) names something else than an object
        String snbt = text.replaceAll("data_model: \\{\\s*id: \"[^\"]*\"\\s*\\}", "");
        List<Map.Entry<String, String>> out = new ArrayList<>();
        USES.forEach((kind, pattern) -> {
            Matcher m = pattern.matcher(snbt);
            while (m.find()) {
                String id = m.group(1) != null ? m.group(1) : m.group(2);
                // our own pictures and FTB Quests' own icons are not game objects
                if (id != null && !id.startsWith("behemoon:")) {
                    out.add(Map.entry(id, kind));
                }
            }
        });
        return out;
    }

    private static Map<String, Set<String>> known(MinecraftServer server) {
        Map<String, Set<String>> known = new LinkedHashMap<>();
        known.put("item", names(ForgeRegistries.ITEMS.getKeys()));
        known.put("entity", names(ForgeRegistries.ENTITY_TYPES.getKeys()));
        Set<String> dims = new HashSet<>();
        for (ResourceKey<Level> key : server.levelKeys()) {
            dims.add(key.location().toString());
        }
        known.put("dimension", dims);
        known.put("biome", names(server.registryAccess().registryOrThrow(Registries.BIOME).keySet()));
        Set<String> advancements = new HashSet<>();
        for (Advancement a : server.getAdvancements().getAllAdvancements()) {
            advancements.add(a.getId().toString());
        }
        known.put("advancement", advancements);
        return known;
    }

    private static Set<String> names(Iterable<ResourceLocation> ids) {
        Set<String> out = new HashSet<>();
        for (ResourceLocation id : ids) {
            out.add(id.toString());
        }
        return out;
    }

    private static List<String> dump(MinecraftServer server, Map<String, Set<String>> known) {
        List<String> out = new ArrayList<>();
        out.add("# mods");
        ModList.get().getMods().stream().map(m -> m.getModId() + " " + m.getVersion() + " " + m.getDisplayName()).sorted().forEach(out::add);
        known.forEach((kind, ids) -> {
            out.add("");
            out.add("# " + kind);
            for (String id : new TreeSet<>(ids)) {
                if (kind.equals("item")) {
                    out.add(id + " = " + itemName(id));
                } else if (!id.contains("recipes/")) {
                    out.add(id);
                }
            }
        });
        out.add("");
        out.add("# structure");
        server.registryAccess().registryOrThrow(Registries.STRUCTURE).keySet().stream().map(ResourceLocation::toString).sorted().forEach(out::add);
        return out;
    }

    private static String itemName(String id) {
        try {
            return new ItemStack(ForgeRegistries.ITEMS.getValue(new ResourceLocation(id))).getHoverName().getString();
        } catch (Throwable t) {
            return "?"; // an object whose name needs data it does not have here
        }
    }
}
