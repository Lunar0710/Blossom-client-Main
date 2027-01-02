package dev.crystal.client.packs;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Writes the mix: a pack folder with, per slot, only the files of the pack
 * chosen for it, plus whatever those files point to inside the same pack
 * (a model's textures, a custom parent model, an animation's .mcmeta).
 */
public final class MixWriter {

    public static final String FOLDER = "Blossom Mix";
    /** Says which selection the folder holds. Written last, so a half-written mix is never taken for a whole one. */
    private static final String MARK = "blossom-mix.txt";

    //? if >=1.21.9 {
    private static final String FORMAT = "\"min_format\": 69, \"max_format\": 999";
    //?} else {
    /*private static final String FORMAT = "\"pack_format\": 46, \"supported_formats\": [46, 68]";
    *///?}

    /** Any quoted resource location in a JSON file ("item/foo", "minecraft:item/foo", "k1rbe:item/totem"). */
    private static final Pattern REF = Pattern.compile("\"(?:([a-z0-9_.-]+):)?([a-z0-9_.-]+(?:/[a-z0-9_.-]+)+)\"");

    /** Textures that lie in a folder of their own since 26.1: where they were, where they are. */
    private static final String[][] MOVED = {
            {"textures/entity/shield_base", "textures/entity/shield/shield_base"},
            {"textures/entity/trident.png", "textures/entity/trident/trident.png"},
            {"textures/entity/trident_riptide.png", "textures/entity/trident/trident_riptide.png"}};
    //? if >=26 {
    /*private static final int OTHER = 0;
    *///?} else {
    private static final int OTHER = 1;
    //?}

    private MixWriter() {}

    /** Where this Minecraft looks for a pack's file, so that a pack made for another version works as well. */
    static String here(String entry) {
        for (String[] m : MOVED) {
            String other = "assets/minecraft/" + m[OTHER];
            if (entry.startsWith(other)) return "assets/minecraft/" + m[1 - OTHER] + entry.substring(other.length());
        }
        return entry;
    }

    /** The line that stands for a selection. */
    static String mark(Map<String, String> choices) {
        return new TreeMap<>(choices).toString();
    }

    /** The selection the folder was written for; empty when there is none. */
    static String written(Path resourcepacks) {
        try {
            return Files.readString(resourcepacks.resolve(FOLDER).resolve(MARK), StandardCharsets.UTF_8);
        } catch (IOException e) {
            return "";
        }
    }

    /**
     * Brings the folder in line with the selection and returns the number of
     * files in it. Written over in place: the game may be holding files of the old mix.
     */
    static int write(Path resourcepacks, Map<String, String> choices, List<PackFiles> packs) throws IOException {
        Path out = resourcepacks.resolve(FOLDER);
        if (choices.isEmpty()) {
            clean(out, Set.of());
            return 0;
        }
        Files.createDirectories(out);
        Files.deleteIfExists(out.resolve(MARK));
        Files.writeString(out.resolve("pack.mcmeta"), "{ \"pack\": { \"description\": \"Blossom Packs\", " + FORMAT + " } }\n", StandardCharsets.UTF_8);
        Set<Path> keep = new HashSet<>();
        keep.add(out.resolve("pack.mcmeta"));
        for (Slot slot : Slot.ALL) {
            String packName = choices.get(slot.id());
            PackFiles pack = packName == null ? null : packs.stream().filter(p -> p.name.equals(packName)).findFirst().orElse(null);
            if (pack == null) continue;
            for (String entry : filesFor(pack, slot)) {
                String place = here(entry);
                // A pack for both versions brings this one's own file.
                if (!place.equals(entry) && pack.has(place)) continue;
                Path target = out.resolve(place).normalize();
                if (!target.startsWith(out)) continue;
                Files.createDirectories(target.getParent());
                Files.write(target, pack.read(entry));
                keep.add(target);
            }
        }
        clean(out, keep);
        Files.writeString(out.resolve(MARK), mark(choices), StandardCharsets.UTF_8);
        return keep.size() - 1;
    }

    /** The slot's files in this pack and, transitively, the pack's own files they reference. */
    static Set<String> filesFor(PackFiles pack, Slot slot) throws IOException {
        Set<String> files = new LinkedHashSet<>();
        Deque<String> todo = new ArrayDeque<>();
        for (String e : pack.entries()) if (slot.matches(e)) todo.add(e);
        while (!todo.isEmpty()) {
            String e = todo.poll();
            if (!files.add(e)) continue;
            String mcmeta = e + ".mcmeta";
            if (e.endsWith(".png") && pack.has(mcmeta)) todo.add(mcmeta);
            if (!e.endsWith(".json")) continue;
            Matcher m = REF.matcher(new String(pack.read(e), StandardCharsets.UTF_8));
            while (m.find()) {
                String base = "assets/" + (m.group(1) == null ? "minecraft" : m.group(1)), ref = m.group(2);
                for (String candidate : new String[]{base + "/textures/" + ref + ".png", base + "/models/" + ref + ".json", base + "/textures/" + ref}) {
                    if (pack.has(candidate) && !files.contains(candidate)) todo.add(candidate);
                }
            }
        }
        return files;
    }

    /**
     * The texture that stands for a slot in this pack: its preview texture if
     * the pack has it, else the first fitting one the slot takes. Null: none.
     */
    static String previewEntry(PackFiles pack, Slot slot) throws IOException {
        String usual = "assets/minecraft/" + slot.preview();
        if (!slot.preview().isEmpty()) for (String e : pack.entries()) if (e.equals(usual) || here(e).equals(here(usual))) return e;
        List<String> pictures = new ArrayList<>();
        for (String f : filesFor(pack, slot)) {
            if (f.endsWith(".png") && f.contains("/textures/") && !fileName(f).matches("(?i)(blank|empty|transparent|invisible|none)[.]png")) pictures.add(f);
        }
        // A texture named after the item beats helper textures (glow, overlay, ...).
        for (String f : pictures) if (fileName(f).startsWith(slot.icon())) return f;
        return pictures.isEmpty() ? null : pictures.get(0);
    }

    private static String fileName(String entry) {
        return entry.substring(entry.lastIndexOf('/') + 1);
    }

    /** Removes everything in the folder but {@code keep}; with nothing to keep, the folder as well. */
    private static void clean(Path dir, Set<Path> keep) throws IOException {
        if (!Files.exists(dir)) return;
        List<Path> all;
        try (Stream<Path> walk = Files.walk(dir)) {
            all = walk.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path p : all) {
            if (keep.contains(p) || Files.isDirectory(p) && keep.stream().anyMatch(k -> k.startsWith(p))) continue;
            Files.deleteIfExists(p);
        }
    }
}
