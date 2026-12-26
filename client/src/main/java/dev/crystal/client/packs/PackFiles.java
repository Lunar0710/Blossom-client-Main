package dev.crystal.client.packs;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** One resource pack, a .zip or a folder: which files it has, which slots it changes, and their contents. */
public final class PackFiles {

    /** No single texture, model or sound of a pack is anywhere near this. */
    private static final int LARGEST_FILE = 32 * 1024 * 1024;

    public final Path path;
    public final String name;
    private final Set<String> entries;
    private final Set<String> slots = new HashSet<>();
    /** Kept open between reads (opening a big pack takes longer than reading from it), see {@link #release}. */
    private ZipFile zip;

    private PackFiles(Path path, Set<String> entries) {
        this.path = path;
        this.name = path.getFileName().toString();
        this.entries = entries;
        for (Slot slot : Slot.ALL) for (String e : entries) if (slot.matches(e)) { slots.add(slot.id()); break; }
    }

    /** Every pack in the folder; ones that can't be read are left out, and so are mixes. */
    public static List<PackFiles> scan(Path folder) {
        List<PackFiles> packs = new ArrayList<>();
        if (!Files.isDirectory(folder)) return packs;
        List<Path> found;
        try (Stream<Path> list = Files.list(folder)) {
            found = list.sorted().toList();
        } catch (IOException e) {
            return packs;
        }
        for (Path p : found) {
            String name = p.getFileName().toString();
            if (name.equals(MixWriter.FOLDER) || name.equals("Lunar Mix")) continue;
            try {
                if (Files.isDirectory(p)) {
                    if (Files.exists(p.resolve("pack.mcmeta"))) packs.add(new PackFiles(p, listFolder(p)));
                } else if (name.toLowerCase(Locale.ROOT).endsWith(".zip")) packs.add(new PackFiles(p, listZip(p)));
            } catch (IOException | RuntimeException ignored) {
                // Broken zip: not offered.
            }
        }
        return packs;
    }

    private static Set<String> listZip(Path file) throws IOException {
        Set<String> names = new LinkedHashSet<>();
        try (ZipFile z = new ZipFile(file.toFile())) {
            for (ZipEntry e : (Iterable<ZipEntry>) z.stream().map(e -> (ZipEntry) e)::iterator) {
                // A name that climbs out of the pack never gets written anywhere.
                if (!e.isDirectory() && !e.getName().contains("..") && e.getName().indexOf(92) < 0) names.add(e.getName());
            }
        }
        return names;
    }

    private static Set<String> listFolder(Path dir) throws IOException {
        Set<String> names = new LinkedHashSet<>();
        try (Stream<Path> walk = Files.walk(dir)) {
            walk.filter(Files::isRegularFile).forEach(f -> names.add(dir.relativize(f).toString().replace(java.io.File.separatorChar, '/')));
        }
        return names;
    }

    public Set<String> entries() { return Collections.unmodifiableSet(entries); }

    public boolean has(String entry) { return entries.contains(entry); }

    /** Whether the pack changes anything this slot covers. */
    public boolean covers(Slot slot) { return slots.contains(slot.id()); }

    /** The file name as people read it: no colour codes, no ending. */
    public String title() { return title(name); }

    public static String title(String name) {
        String s = name.replaceAll("(?i)\u00a7.", "").replaceAll("(?i)[.]zip$", "").replace('_', ' ').replaceAll("^[! ]+", "").trim();
        return s.isEmpty() ? name : s;
    }

    public synchronized byte[] read(String entry) throws IOException {
        if (Files.isDirectory(path)) return Files.readAllBytes(path.resolve(entry));
        if (zip == null) zip = new ZipFile(path.toFile());
        ZipEntry e = zip.getEntry(entry);
        if (e == null) throw new IOException("missing " + entry);
        try (InputStream in = zip.getInputStream(e)) {
            byte[] bytes = in.readNBytes(LARGEST_FILE + 1);
            if (bytes.length > LARGEST_FILE) throw new IOException("too large: " + entry);
            return bytes;
        }
    }

    /** Lets go of the file, so that it can be deleted or replaced. The next read opens it again. */
    public synchronized void release() {
        if (zip == null) return;
        try {
            zip.close();
        } catch (IOException ignored) {
            // Only read from.
        }
        zip = null;
    }
}
