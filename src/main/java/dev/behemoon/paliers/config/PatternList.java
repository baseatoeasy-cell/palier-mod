package dev.behemoon.paliers.config;

import dev.behemoon.paliers.Paliers;
import net.minecraft.resources.ResourceLocation;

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

    public PatternList(Collection<String> sources) {
        this.sources = List.copyOf(sources);
        for (String source : sources) {
            String s = source.trim();
            if (s.isEmpty()) {
                continue;
            }
            if (s.matches("[a-z0-9_\\-/:]+")) {
                exact.add(s);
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
        return false;
    }

    public boolean matches(@Nullable ResourceLocation id) {
        return id != null && matches(id.toString());
    }

    public boolean isEmpty() {
        return exact.isEmpty() && regex.isEmpty();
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
