package dev.crystal.client.packs;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.util.CrystalPaths;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.PackRepository;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Blossom Packs: take the crystal from one resource pack and the totem from
 * another. The selection, the saved sets and the packs they use live in the
 * launcher's folder, not in the game folder, so every instance shares them;
 * each instance only holds the mix written from them.
 */
public final class Packs {

    /** What packs/settings.json holds. */
    static final class Saved {
        /** Slot id -> pack file name. */
        Map<String, String> choices = new LinkedHashMap<>();
        /** Set name -> (slot id -> pack file name). */
        Map<String, Map<String, String>> sets = new LinkedHashMap<>();
        /** The well-known packs were fetched once; ones deleted since stay deleted. */
        boolean fetched;
        /** File names of the packs with a star. */
        Set<String> stars = new java.util.LinkedHashSet<>();
    }

    public record Info(String id, String title, String author) {}

    /** Search for the well-known packs, and how many hits of it to take. */
    private static final Map<String, Integer> KNOWN = new LinkedHashMap<>();
    static {
        KNOWN.put("k1rbe", 3);
        KNOWN.put("itzrealme", 3);
        KNOWN.put("marlowww", 3);
        KNOWN.put("crystal pvp", 6);
        KNOWN.put("pvp", 8);
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    /** Copies, scans and writes, one after the other. */
    private static final ExecutorService WORKER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Blossom Packs");
        t.setDaemon(true);
        return t;
    });

    private static Saved saved = new Saved();
    private static volatile List<PackFiles> packs = List.of();
    private static final Map<String, Info> INDEX = new ConcurrentHashMap<>();
    /** What this instance's mix was written from. */
    private static volatile String applied = "";
    private static volatile boolean applying, fetching;
    private static volatile int fetchDone, fetchTotal;

    private Packs() {}

    // ------------------------------------------------------------ files

    private static Path folder() { return CrystalPaths.root().resolve("packs"); }
    private static Path library() { return folder().resolve("library"); }
    private static Path settingsFile() { return folder().resolve("settings.json"); }
    private static Path indexFile() { return folder().resolve("index.json"); }

    /** Several instances may run at once: a file is only ever replaced whole. */
    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Path tmp = file.resolveSibling(file.getFileName() + "." + ProcessHandle.current().pid() + ".tmp");
        Files.writeString(tmp, text, StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    private static Saved read(Path file) {
        try {
            Saved read = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), Saved.class);
            if (read == null) return null;
            if (read.choices == null) read.choices = new LinkedHashMap<>();
            if (read.sets == null) read.sets = new LinkedHashMap<>();
            read.sets.values().removeIf(java.util.Objects::isNull);
            if (read.stars == null) read.stars = new java.util.LinkedHashSet<>();
            return read;
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] {} nicht lesbar: {}", file.getFileName(), e.toString());
            return null;
        }
    }

    private static void readIndex(Path file) {
        if (!Files.exists(file)) return;
        try {
            Map<String, Info> read = GSON.fromJson(Files.readString(file, StandardCharsets.UTF_8), new TypeToken<Map<String, Info>>() {}.getType());
            if (read != null) read.forEach(INDEX::putIfAbsent);
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] Pack-Liste nicht lesbar: {}", e.toString());
        }
    }

    private static void save() {
        try {
            write(settingsFile(), GSON.toJson(saved));
        } catch (IOException e) {
            CrystalClient.LOGGER.warn("[Blossom] Pack-Auswahl nicht gespeichert: {}", e.toString());
        }
    }

    // ------------------------------------------------------------ start

    /** Once per game start: brings this instance's mix in line with the shared selection. */
    public static void start(Minecraft mc) {
        load();
        Map<String, String> choices = Map.copyOf(saved.choices);
        WORKER.execute(() -> {
            applied = MixWriter.written(mc.getResourcePackDirectory());
            if (choices.isEmpty() ? applied.isEmpty() : applied.equals(MixWriter.mark(choices))) return;
            mc.execute(() -> apply(m -> CrystalClient.LOGGER.info("[Blossom] Packs: {}", m)));
        });
    }

    /** Reads the shared selection again, as another instance may have changed it, and looks for packs. */
    public static void open() {
        load();
        scan();
        if (!saved.fetched && System.getProperty("crystal.smoke.screenshot") == null) fetchKnown();
    }

    private static void load() {
        if (Files.exists(settingsFile())) {
            Saved read = read(settingsFile());
            if (read != null) saved = read;
        } else importLunarPacks();
        readIndex(indexFile());
    }

    /** Takes over what the Lunar Packs mod had, from this game folder or the usual .minecraft. */
    private static void importLunarPacks() {
        for (Path game : new Path[]{FabricLoader.getInstance().getGameDir(), minecraftFolder()}) {
            Path old = game.resolve("config").resolve("lunar-packs.json");
            Saved read = Files.exists(old) ? read(old) : null;
            if (read == null) continue;
            try {
                // That mod called the sets "presets".
                Map<String, Map<String, String>> presets = GSON.fromJson(
                        com.google.gson.JsonParser.parseString(Files.readString(old, StandardCharsets.UTF_8)).getAsJsonObject().get("presets"),
                        new TypeToken<LinkedHashMap<String, LinkedHashMap<String, String>>>() {}.getType());
                if (presets != null) read.sets.putAll(presets);
            } catch (Exception ignored) {
                // The selection alone, then.
            }
            Path fetched = game.resolve("config").resolve("lunar-packs").resolve("pro");
            readIndex(fetched.resolve("index.json"));
            read.fetched = !INDEX.isEmpty();
            saved = read;
            save();
            Set<String> used = used();
            WORKER.execute(() -> {
                saveIndex();
                for (PackFiles p : PackFiles.scan(fetched)) share(p);
                for (PackFiles p : PackFiles.scan(game.resolve("resourcepacks"))) if (used.contains(p.name)) share(p);
                CrystalClient.LOGGER.info("[Blossom] Lunar Packs übernommen");
            });
            return;
        }
    }

    private static Path minecraftFolder() {
        String home = System.getProperty("user.home"), os = System.getProperty("os.name").toLowerCase(java.util.Locale.ROOT), appData = System.getenv("APPDATA");
        if (os.contains("win") && appData != null) return Path.of(appData, ".minecraft");
        return os.contains("mac") ? Path.of(home, "Library", "Application Support", "minecraft") : Path.of(home, ".minecraft");
    }

    // ------------------------------------------------------------ packs

    /** Every pack there is to pick from: the shared ones, then this instance's own. */
    public static List<PackFiles> all() { return packs; }

    public static Info info(PackFiles pack) { return INDEX.get(pack.name); }

    public static boolean have(String projectId) { return fromProject(projectId) != null; }

    public static boolean shared(PackFiles pack) { return pack.path.startsWith(library()); }

    private static void scan() { WORKER.execute(Packs::scanNow); }

    private static List<PackFiles> scanNow() {
        List<PackFiles> found = PackFiles.scan(library());
        Set<String> names = new HashSet<>();
        for (PackFiles p : found) names.add(p.name);
        for (PackFiles p : PackFiles.scan(Minecraft.getInstance().getResourcePackDirectory())) if (names.add(p.name)) found.add(p);
        release();
        packs = found;
        return found;
    }

    /** Closes every pack file that is still open. */
    public static void release() { packs.forEach(PackFiles::release); }

    /** Copies a pack into the shared folder, so that the other instances have it as well. */
    private static void share(PackFiles pack) {
        Path target = library().resolve(pack.name);
        if (shared(pack) || Files.exists(target)) return;
        Path part = library().resolve(pack.name + "." + ProcessHandle.current().pid() + ".part");
        try {
            Files.createDirectories(library());
            List<Path> all;
            try (Stream<Path> walk = Files.walk(pack.path)) {
                all = walk.toList();
            }
            for (Path p : all) Files.copy(p, part.resolve(pack.path.relativize(p).toString()), StandardCopyOption.REPLACE_EXISTING);
            Files.move(part, target);
        } catch (IOException e) {
            CrystalClient.LOGGER.warn("[Blossom] Pack nicht geteilt: {}", e.toString());
        }
    }

    /** Deletes a shared pack; false while the selection or a set needs it. */
    public static boolean delete(PackFiles pack) {
        if (used().contains(pack.name)) return false;
        WORKER.execute(() -> {
            pack.release();
            try (Stream<Path> walk = Files.walk(pack.path)) {
                for (Path p : walk.sorted(java.util.Comparator.reverseOrder()).toList()) Files.delete(p);
            } catch (IOException e) {
                CrystalClient.LOGGER.warn("[Blossom] Pack nicht gelöscht: {}", e.toString());
            }
            scanNow();
        });
        return true;
    }

    private static Set<String> used() {
        Set<String> names = new HashSet<>(saved.choices.values());
        for (Map<String, String> set : saved.sets.values()) names.addAll(set.values());
        return names;
    }

    // ------------------------------------------------------------ Modrinth

    private static synchronized void saveIndex() {
        try {
            write(indexFile(), GSON.toJson(INDEX));
        } catch (IOException e) {
            CrystalClient.LOGGER.warn("[Blossom] Pack-Liste nicht gespeichert: {}", e.toString());
        }
    }

    public static CompletableFuture<String> add(Modrinth.Hit hit) {
        try {
            Files.createDirectories(library());
        } catch (IOException e) {
            return CompletableFuture.failedFuture(e);
        }
        return Modrinth.download(hit, library()).thenApply(file -> {
            INDEX.put(file, new Info(hit.id(), hit.title(), hit.author()));
            saveIndex();
            scan();
            return file;
        });
    }

    /** "3/23" while the well-known packs are being fetched, else null. */
    public static String fetching() { return fetching ? fetchDone + "/" + fetchTotal : null; }

    /** Fetches the well-known PvP packs, one after another. They are only offered, never switched on. */
    private static void fetchKnown() {
        if (fetching) return;
        fetching = true;
        Thread t = new Thread(() -> {
            try {
                Map<String, Modrinth.Hit> wanted = new LinkedHashMap<>();
                for (var q : KNOWN.entrySet()) {
                    int n = 0;
                    for (Modrinth.Hit h : Modrinth.search(q.getKey()).get()) if (n < q.getValue() && wanted.putIfAbsent(h.id(), h) == null) n++;
                }
                fetchDone = 0;
                fetchTotal = wanted.size();
                for (Modrinth.Hit h : wanted.values()) {
                    try {
                        if (!have(h.id())) add(h).get();
                    } catch (java.util.concurrent.ExecutionException e) {
                        CrystalClient.LOGGER.info("[Blossom] Pack {} übersprungen: {}", h.title(), e.getCause().getMessage());
                    }
                    fetchDone++;
                }
                Minecraft.getInstance().execute(() -> { saved.fetched = true; save(); });
            } catch (Exception e) {
                CrystalClient.LOGGER.warn("[Blossom] Bekannte Packs nicht geladen: {}", e.toString());
            } finally {
                fetching = false;
            }
        }, "Blossom Packs download");
        t.setDaemon(true);
        t.start();
    }

    // ------------------------------------------------------------ selection

    /** The chosen pack's file name; null: as in your other packs. */
    public static String choice(Slot slot) { return saved.choices.get(slot.id()); }

    public static int chosen() { return saved.choices.size(); }

    /** Earlier selections of this session, the latest first. */
    private static final java.util.ArrayDeque<Map<String, String>> BEFORE = new java.util.ArrayDeque<>();

    private static void remember() {
        BEFORE.push(new LinkedHashMap<>(saved.choices));
        if (BEFORE.size() > 30) BEFORE.removeLast();
    }

    public static boolean canUndo() { return !BEFORE.isEmpty(); }

    /** Back to the selection before the last change. */
    public static void undo() {
        if (BEFORE.isEmpty()) return;
        saved.choices = BEFORE.pop();
        save();
    }

    public static boolean starred(PackFiles pack) { return saved.stars.contains(pack.name); }

    public static void star(PackFiles pack) {
        if (!saved.stars.remove(pack.name)) saved.stars.add(pack.name);
        save();
    }

    /**
     * A random mix of items, weapons and armour; the look of menus, sky and sounds stays.
     * With two or more starred packs only those are drawn from, wherever they have the part.
     */
    public static void shuffle() {
        remember();
        java.util.Random random = new java.util.Random();
        Set<PackFiles> used = new HashSet<>();
        List<PackFiles> stars = packs.stream().filter(Packs::starred).toList();
        for (Slot slot : Slot.ALL) {
            if (slot.group().equals("Optik")) continue;
            List<PackFiles> from = (stars.size() >= 2 ? stars : packs).stream().filter(p -> p.covers(slot)).toList();
            if (from.isEmpty()) from = packs.stream().filter(p -> p.covers(slot)).toList();
            if (from.isEmpty()) continue;
            PackFiles pick = from.get(random.nextInt(from.size()));
            saved.choices.put(slot.id(), pick.name);
            used.add(pick);
        }
        save();
        WORKER.execute(() -> used.forEach(Packs::share));
    }

    /** The pack that came from this Modrinth project, or null. */
    public static PackFiles fromProject(String projectId) {
        for (PackFiles p : packs) {
            Info i = INDEX.get(p.name);
            if (i != null && i.id().equals(projectId)) return p;
        }
        return null;
    }

    public static void choose(Slot slot, PackFiles pack) {
        remember();
        if (pack == null) saved.choices.remove(slot.id());
        else saved.choices.put(slot.id(), pack.name);
        save();
        if (pack != null) WORKER.execute(() -> share(pack));
    }

    /** Takes everything the pack changes from it; returns how many slots that were. */
    public static int chooseEverywhere(PackFiles pack) {
        remember();
        int n = 0;
        for (Slot slot : Slot.ALL) if (pack.covers(slot)) { saved.choices.put(slot.id(), pack.name); n++; }
        save();
        WORKER.execute(() -> share(pack));
        return n;
    }

    /** Takes nothing from the pack any more. */
    public static void dropEverywhere(PackFiles pack) {
        remember();
        saved.choices.values().removeIf(pack.name::equals);
        save();
    }

    public static void clear() {
        remember();
        saved.choices.clear();
        save();
    }

    public static List<String> sets() { return new ArrayList<>(saved.sets.keySet()); }

    /** Saves the selection as a new set and returns its name. */
    public static String saveSet() {
        int n = 1;
        while (saved.sets.containsKey("Set " + n)) n++;
        saved.sets.put("Set " + n, new LinkedHashMap<>(saved.choices));
        save();
        return "Set " + n;
    }

    public static void deleteSet(String name) {
        saved.sets.remove(name);
        save();
    }

    public static boolean renameSet(String from, String to) {
        if (to.isBlank() || saved.sets.containsKey(to) || !saved.sets.containsKey(from)) return false;
        Map<String, Map<String, String>> renamed = new LinkedHashMap<>();
        saved.sets.forEach((k, v) -> renamed.put(k.equals(from) ? to : k, v));
        saved.sets = renamed;
        save();
        return true;
    }

    public static void loadSet(String name) {
        remember();
        saved.choices = new LinkedHashMap<>(saved.sets.getOrDefault(name, Map.of()));
        save();
    }

    /** The selection as slot -> Modrinth project; parts from packs that aren't from there are left out. */
    public static Map<String, String> projects() {
        Map<String, String> out = new LinkedHashMap<>();
        saved.choices.forEach((slot, file) -> {
            Info info = INDEX.get(file);
            if (info != null && info.id().matches("[A-Za-z0-9]{8}")) out.put(slot, info.id());
        });
        return out;
    }

    /** Selects the parts of a combo whose packs are all here. */
    public static void take(Combos.Combo combo) {
        Map<String, String> files = new LinkedHashMap<>();
        INDEX.forEach((file, info) -> { if (Files.exists(library().resolve(file))) files.putIfAbsent(info.id(), file); });
        Map<String, String> choices = new LinkedHashMap<>();
        combo.parts().forEach((slot, project) -> { if (files.containsKey(project)) choices.put(slot, files.get(project)); });
        remember();
        saved.choices = choices;
        save();
    }

    public static boolean isActive(String set) { return saved.choices.equals(saved.sets.get(set)); }

    /** Whether the selection differs from what this instance shows. */
    public static boolean pending() {
        return saved.choices.isEmpty() ? !applied.isEmpty() : !applied.equals(MixWriter.mark(saved.choices));
    }

    public static boolean applying() { return applying; }

    /** Writes the mix, puts it above every other pack and reloads. {@code done} gets a line for the player. */
    public static void apply(Consumer<String> done) {
        if (applying) return;
        applying = true;
        Minecraft mc = Minecraft.getInstance();
        Map<String, String> choices = Map.copyOf(saved.choices);
        WORKER.execute(() -> {
            String message;
            boolean written = false;
            try {
                int files = MixWriter.write(mc.getResourcePackDirectory(), choices, scanNow());
                applied = MixWriter.written(mc.getResourcePackDirectory());
                message = choices.isEmpty() ? "Alles wieder wie in deinen Packs" : "Angewendet: " + files + " Dateien";
                written = true;
            } catch (Exception e) {
                CrystalClient.LOGGER.warn("[Blossom] Packs nicht angewendet", e);
                message = "Hat nicht geklappt: " + e.getMessage();
            }
            release();
            boolean reload = written;
            String line = message;
            mc.execute(() -> {
                applying = false;
                if (reload) switchOn(mc, !choices.isEmpty());
                done.accept(line);
            });
        });
    }

    private static void switchOn(Minecraft mc, boolean on) {
        String id = "file/" + MixWriter.FOLDER;
        PackRepository repo = mc.getResourcePackRepository();
        repo.reload();
        List<String> selected = new ArrayList<>(repo.getSelectedIds());
        selected.remove(id);
        if (on) selected.add(id); // last = on top
        repo.setSelected(selected);
        List<String> before = List.copyOf(mc.options.resourcePacks);
        mc.options.updateResourcePacks(repo); // reloads by itself when the list changed
        if (before.equals(mc.options.resourcePacks)) mc.reloadResourcePacks();
    }
}
