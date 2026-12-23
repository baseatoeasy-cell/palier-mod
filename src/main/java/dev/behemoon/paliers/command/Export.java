package dev.behemoon.paliers.command;

import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.fml.loading.FMLPaths;
import net.minecraftforge.forgespi.language.IModFileInfo;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/**
 * 1.11.0 - /paliers exporter: the text files of the installed mods (recipes, advancements, loot of the creatures and the
 * chests, places, guide books, names in French and English) put together in config/paliers/export_N.zip. The quest book is
 * written from them: no model, no picture, no sound and no code is copied. Nothing is sent anywhere.
 */
public final class Export {
    /** A part stays small enough to be attached to a message. */
    private static final long PART = 20L * 1024 * 1024;
    private static final Pattern WANTED = Pattern.compile(
            "data/[^/]+/(recipes|advancements|loot_tables/(entities|chests|gameplay|archaeology)|worldgen/structure|tags/worldgen/biome|"
                    + "tags/items|patchouli_books|curios|gems|affixes)/.+\\.json|assets/[^/]+/(lang/(en_us|fr_fr)\\.json|patchouli_books/.+\\.json|[a-z0-9_]*guide[a-z0-9_]*/.+\\.md)");
    private static final Predicate<String> USELESS = Pattern.compile("data/[^/]+/advancements/recipes?/").asPredicate();

    private Export() {
    }

    public static boolean wanted(String name) {
        return WANTED.matcher(name).matches() && !USELESS.test(name);
    }

    public static int run(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        source.sendSuccess(() -> Component.translatable("paliers.cmd.export_start").withStyle(ChatFormatting.GRAY), false);
        Util.ioPool().execute(() -> {
            Component answer;
            try {
                Path folder = FMLPaths.CONFIGDIR.get().resolve("paliers");
                Result r = write(folder);
                answer = Component.translatable("paliers.cmd.export_done", r.files, r.mods, "config/paliers/" + String.join(", ", r.parts))
                        .withStyle(ChatFormatting.GREEN);
            } catch (IOException | RuntimeException e) {
                answer = Component.literal(e.toString()).withStyle(ChatFormatting.RED);
            }
            Component said = answer;
            server.execute(() -> source.sendSuccess(() -> said, false));
        });
        return 1;
    }

    public static final class Result {
        public int files, mods;
        public final List<String> parts = new ArrayList<>();
    }

    public static Result write(Path folder) throws IOException {
        Files.createDirectories(folder);
        try (Stream<Path> old = Files.list(folder)) {
            for (Path p : old.filter(p -> p.getFileName().toString().matches("export_\\d+\\.zip")).toList()) {
                Files.delete(p);
            }
        }
        Result result = new Result();
        Set<String> seen = new HashSet<>();
        ZipOutputStream zip = null;
        Path part = null;
        try {
            for (IModFileInfo info : ModList.get().getModFiles()) {
                int before = result.files;
                for (String top : new String[]{"data", "assets"}) {
                    Path root = info.getFile().findResource(top);
                    if (root == null || !Files.isDirectory(root)) {
                        continue;
                    }
                    List<Path> found;
                    try (Stream<Path> walk = Files.walk(root)) {
                        found = walk.filter(Files::isRegularFile).toList();
                    } catch (IOException | RuntimeException e) {
                        continue;                       // a jar that cannot be listed: the others matter
                    }
                    for (Path file : found) {
                        String name = top + "/" + root.relativize(file).toString().replace('\\', '/');
                        if (!wanted(name) || name.startsWith("data/minecraft/recipes") && info.moduleName().equals("minecraft") || !seen.add(name)) {
                            continue;
                        }
                        if (zip == null || Files.size(part) > PART) {
                            if (zip != null) {
                                zip.close();
                            }
                            part = folder.resolve("export_" + (result.parts.size() + 1) + ".zip");
                            result.parts.add(part.getFileName().toString());
                            zip = new ZipOutputStream(Files.newOutputStream(part));
                            zip.setLevel(9);
                        }
                        zip.putNextEntry(new ZipEntry(name));
                        try {
                            Files.copy(file, zip);
                        } finally {
                            zip.closeEntry();
                        }
                        result.files++;
                    }
                }
                if (result.files > before) {
                    result.mods++;
                }
            }
        } finally {
            if (zip != null) {
                zip.close();
            }
        }
        return result;
    }
}
