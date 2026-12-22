package dev.behemoon.paliers.config;

import dev.behemoon.paliers.Paliers;
import net.minecraft.locale.Language;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.registries.ForgeRegistries;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

/** A list of ids, each one plain ("minecraft:wither") or a regular expression ("cataclysm:.*"). */
public final class PatternList {

    public static final PatternList EMPTY = new PatternList(Collections.emptyList());

    private final List<String> sources;
    private final Set<String> exact = new HashSet<>();
    private final List<Pattern> regex = new ArrayList<>();
    /** "somemod:~word|other": what a mod calls by that name, in its id or in its displayed name. */
    private record Named(String namespace, Pattern words) {
    }

    private final List<Named> named = new ArrayList<>();

    public PatternList(Collection<String> sources) {
        this.sources = List.copyOf(sources);
        for (String source : sources) {
            String s = source.trim();
            if (s.isEmpty()) {
                continue;
            }
            if (s.matches("[a-z0-9_\\-/:]+")) {
                exact.add(s);
            } else if (s.matches("[a-z0-9_\\-]+:~.+")) {
                int at = s.indexOf(":~");
                try {
                    named.add(new Named(s.substring(0, at + 1), Pattern.compile(s.substring(at + 2), Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE)));
                } catch (PatternSyntaxException e) {
                    Paliers.LOGGER.warn("[Paliers] Invalid pattern '{}' in the config: {}", s, e.getMessage());
                }
            } else {
                try {
                    regex.add(Pattern.compile(s));
                } catch (PatternSyntaxException e) {
                    Paliers.LOGGER.warn("[Paliers] Invalid pattern '{}' in the config: {}", s, e.getMessage());
                }
            }
        }
    }

    public static PatternList of(String... sources) {
        return new PatternList(List.of(sources));
    }

    public boolean matches(@Nullable String id) {
        if (id == null) {
            return false;
        }
        if (exact.contains(id)) {
            return true;
        }
        for (Pattern pattern : regex) {
            if (pattern.matcher(id).matches()) {
                return true;
            }
        }
        for (Named n : named) {
            if (id.startsWith(n.namespace()) && (n.words().matcher(id.substring(n.namespace().length())).find()
                    || n.words().matcher(displayName(id)).find())) {
                return true;
            }
        }
        return false;
    }

    /** Name of an item, in the language loaded here (English on a dedicated server). */
    private static String displayName(String id) {
        ResourceLocation rl = ResourceLocation.tryParse(id);
        if (rl == null || !ForgeRegistries.ITEMS.containsKey(rl)) {
            return "";
        }
        try {
            return Language.getInstance().getOrDefault(ForgeRegistries.ITEMS.getValue(rl).getDescriptionId());
        } catch (RuntimeException e) {
            return "";
        }
    }

    public boolean matches(@Nullable ResourceLocation id) {
        return id != null && matches(id.toString());
    }

    public boolean isEmpty() {
        return exact.isEmpty() && regex.isEmpty() && named.isEmpty();
    }

    /** The patterns as written in the config. */
    public List<String> sources() {
        return sources;
    }

    /** Single pattern lists, one per source (used to check each pattern on its own). */
    public List<PatternList> split() {
        List<PatternList> out = new ArrayList<>();
        for (String source : sources) {
            out.add(new PatternList(List.of(source)));
        }
        return out;
    }
}
