package com.dwurdy.dungeonworld;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Parses the {@code biomes.extraBiomes} config list. Each entry is a biome id ({@code modid:biome})
 * or a biome tag ({@code #modid:tag}). Kept free of Minecraft classes so it can be unit tested.
 */
public final class ExtraBiomeEntries {
    private static final Pattern ID = Pattern.compile("[a-z0-9_.-]+:[a-z0-9_./-]+");

    private ExtraBiomeEntries() {
    }

    public record Entry(String namespace, String path, boolean tag) {
        @Override
        public String toString() {
            return (tag ? "#" : "") + namespace + ":" + path;
        }
    }

    public record Parsed(List<Entry> entries, List<String> invalid) {
    }

    /** Lenient on purpose: one bad line is reported and skipped instead of failing the whole list. */
    public static Parsed parse(List<?> raw) {
        List<Entry> entries = new ArrayList<>();
        List<String> invalid = new ArrayList<>();
        for (Object item : raw) {
            String text = String.valueOf(item).trim();
            if (text.isEmpty()) {
                continue;
            }
            boolean tag = text.startsWith("#");
            String id = tag ? text.substring(1) : text;
            if (!ID.matcher(id).matches()) {
                invalid.add(text);
                continue;
            }
            int colon = id.indexOf(':');
            Entry entry = new Entry(id.substring(0, colon), id.substring(colon + 1), tag);
            if (!entries.contains(entry)) {
                entries.add(entry);
            }
        }
        return new Parsed(List.copyOf(entries), List.copyOf(invalid));
    }

    /** Config validator: accept any string so a typo never resets the whole list to its default. */
    public static boolean isString(Object value) {
        return value instanceof String;
    }
}
