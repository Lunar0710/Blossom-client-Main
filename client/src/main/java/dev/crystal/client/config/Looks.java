package dev.crystal.client.config;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.JsonPrimitive;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.Setting;
import dev.crystal.client.util.CrystalPaths;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.zip.DeflaterOutputStream;
import java.util.zip.InflaterInputStream;

/**
 * Looks: sky, light, colours and effects of the whole game in one click. A look
 * only touches the modules in {@link #PARTS}; how those were before the first
 * look is kept, and comes back when the look is switched off. Looks of one's
 * own are the same thing taken from the current settings, and travel as a code.
 */
public final class Looks {

    /** {@code top} and {@code bottom}: the colours of its picture while there is no other. */
    public record Look(String name, String id, String line, int top, int bottom, JsonObject modules) {
        public boolean own() { return id == null; }
    }

    /** What belongs to a look; for a module with a list only those settings, the rest of it stays the player's. */
    private static final Map<String, List<String>> PARTS = Map.ofEntries(
            Map.entry("Himmel", List.of()), Map.entry("Blossom-Shader", List.of()), Map.entry("ColorSaturation", List.of()),
            Map.entry("FogCustomizer", List.of()), Map.entry("SkyColor", List.of()), Map.entry("WeatherChanger", List.of()),
            Map.entry("TimeChanger", List.of()), Map.entry("Trail", List.of()), Map.entry("KillEffect", List.of()),
            Map.entry("TargetRing", List.of()), Map.entry("JumpRings", List.of()), Map.entry("BlockOutline", List.of()),
            Map.entry("HitColor", List.of()), Map.entry("Totem-Geist", List.of()),
            Map.entry("BlossomMenu", List.of("Akzentfarbe")));

    /** Two moods at once make none: a look without one of these switches it off. */
    private static final Set<String> MOOD = Set.of("Himmel", "Blossom-Shader", "ColorSaturation", "FogCustomizer", "SkyColor", "WeatherChanger", "TimeChanger");

    public static final int MAX_OWN = 24, MAX_NAME = 20;
    private static final String CODE = "BLOOK-";
    private static final int LARGEST = 64 * 1024;
    private static final Gson GSON = new Gson();

    private static final List<Look> READY = new ArrayList<>();
    static {
        ready("Kirschblüte", "sakura", "Rosa Wolken, Blütenspur, weiches Licht", 0xFFFF9CCB, 0xFFFFE6F1, "Pink",
                sky("Kino-Wolken", 0xFFF283B8, 0xFFFFE3F0), light("Schön"), grade("Sakura"), time("Noon"), "fog", "Sakura",
                "Trail", Map.of("Stil", "Kirschblüten"), "KillEffect", Map.of("Stil", "Kirschblüten"));
        ready("Polarnacht", "polar", "Grünes Polarlicht über dunklem Wasser", 0xFF0B1E3A, 0xFF1AFF73, "Türkis",
                sky("Polarlicht", 0, 0), light("Schön"), grade("Eiskalt"), time("Midnight"), "fog", "Nordlicht");
        ready("Galaxie", "galaxy", "Sterne und lila Nebel, alles leuchtet", 0xFF14082E, 0xFFB43CE0, "Lila",
                sky("Galaxie", 0, 0), light("Kino"), grade("Neon"), time("Midnight"), "fog", "Mitternacht");
        ready("Goldene Stunde", "gold", "Tiefe Sonne, lange Strahlen", 0xFF6A3FA0, 0xFFFFB36B, "Gold",
                sky("Abendrot", 0, 0), light("Kino"), grade("Goldene Stunde"), time("Sunset"), "fog", "Abendrot");
        ready("Kinofilm", "movie", "Große Wolken, kräftige Schatten", 0xFF1F57D9, 0xFFBFE0FF, "Blau",
                sky("Kino-Wolken", 0, 0), light("Kino"), grade("Kino"), time("Day"), "fog", "Ozean");
        ready("Glasbruch", "glass", "Der Himmel ist gesprungen", 0xFF0B3FE0, 0xFF66E6FF, "Türkis",
                sky("Glashimmel", 0, 0), light("Kino"), grade("Neon"), time("Midnight"), "fog", "Lavendel");
        ready("Spiegelwelt", "mirror", "Deine Welt hängt kopfüber", 0xFF4D8FFA, 0xFF7FD08A, "Blau",
                sky("Spiegelwelt", 0, 0), light("Schön"), grade("Lebendig"), time("Noon"), "fog", "Ozean");
        ready("Gewittersturm", "storm", "Schwarze Wolken, Blitze, Regen", 0xFF1C212E, 0xFF5C6375, "Weiß",
                sky("Gewitter", 0, 0), light("Schön"), grade("Kino"), time("Day"), "fog", "Mitternacht", "WeatherChanger", Map.of("Weather", "Rain"));
        ready("Blutmond", "blood", "Alles rot, nichts für Angsthasen", 0xFF2B0206, 0xFFE5383D, "Rot",
                sky("Polarlicht", 0xFFFF1424, 0xFFFF4A1A), light("Kino"), grade("Neon"), time("Midnight"), "fog", "Abendrot",
                "KillEffect", Map.of("Stil", "Seelen"));
        ready("Klar für PvP", "clear", "Kein Nebel, klare Farben, keine FPS-Fresser", 0xFF62A8FF, 0xFFDDF0FF, "Weiß",
                "ColorSaturation", Map.of("Look", "Klare Sicht"), time("Noon"),
                "FogCustomizer", Map.of("Custom Color", false, "Himmel mitfärben", false, "Disable Fog", true, "Kein Nebel im Wasser", true, "Kein Nebel in Lava", true),
                "WeatherChanger", Map.of("Weather", "Clear"));
    }

    private static final List<Look> OWN = new ArrayList<>();
    /** Name of the look in use, or null, and how its modules were before the first one. */
    private static String active;
    private static JsonObject before;
    private static boolean read;

    private Looks() {}

    // ------------------------------------------------------------ the ready ones

    private record Part(String module, Map<String, ?> settings) {}

    private static Part sky(String style, int first, int second) {
        return new Part("Himmel", first == 0 ? Map.of("Himmel", style, "Eigene Farben", false)
                : Map.of("Himmel", style, "Eigene Farben", true, "Farbe 1", first, "Farbe 2", second));
    }
    private static Part light(String preset) { return new Part("Blossom-Shader", Map.of("Vorlage", preset)); }
    private static Part grade(String look) { return new Part("ColorSaturation", Map.of("Look", look)); }
    private static Part time(String time) { return new Part("TimeChanger", Map.of("Time", time)); }

    /** {@code parts}: a {@link Part}, or a module's name and its settings; "fog" is for versions without the painted skies. */
    private static void ready(String name, String id, String line, int top, int bottom, String accent, Object... parts) {
        JsonObject modules = new JsonObject();
        for (int i = 0; i < parts.length; i++) {
            if (parts[i] instanceof Part p) modules.add(p.module, module(p.settings));
            //? if <1.21.6 {
            /*else if (parts[i].equals("fog")) modules.add("FogCustomizer", module(Map.of("Custom Color", true, "Disable Fog", false, "Farben", parts[++i])));
            *///?} else {
            else if (parts[i].equals("fog")) i++;
            //?}
            else modules.add((String) parts[i], module((Map<?, ?>) parts[++i]));
        }
        int color = java.util.Optional.ofNullable(dev.crystal.client.module.misc.CrystalMenu.accentNamed(accent)).orElse(0xFFFF4FAB);
        modules.add("BlockOutline", module(Map.of("Color", color, "Zweite Farbe", bottom | 0xFF000000, "Verlauf", true, "Farbsatz", "Eigene Farben", "Drei Farben", false, "Rainbow", false)));
        for (String quiet : new String[]{"HitColor", "TargetRing", "JumpRings", "Totem-Geist"}) {
            // Only their colours: whether they are on is the player's business.
            JsonObject its = module(switch (quiet) {
                case "HitColor" -> Map.of("Color", color, "Zweite Farbe", bottom, "Rainbow", false);
                case "TargetRing" -> Map.of("Farbe 1", color, "Farbe 2", bottom);
                case "JumpRings" -> Map.of("Farbe", color, "Farbe am Rand", bottom);
                default -> Map.of("Farbe", color, "Regenbogen", false);
            });
            its.remove("enabled");
            modules.add(quiet, its);
        }
        JsonObject menu = module(Map.of("Akzentfarbe", accent));
        menu.remove("enabled");
        modules.add("BlossomMenu", menu);
        READY.add(new Look(name, id, line, top, bottom, modules));
    }

    private static JsonObject module(Map<?, ?> settings) {
        JsonObject its = new JsonObject(), out = new JsonObject();
        settings.forEach((k, v) -> its.add((String) k, v instanceof Boolean b ? new JsonPrimitive(b) : v instanceof Number n ? new JsonPrimitive(n) : new JsonPrimitive((String) v)));
        out.addProperty("enabled", true);
        out.add("settings", its);
        return out;
    }

    // ------------------------------------------------------------ files

    /** Shared by all instances: the looks of one's own. */
    private static Path ownFile() { return CrystalPaths.root().resolve("looks.json"); }
    /** Of this instance: which look is on, and what was there before. */
    private static Path stateFile() { return CrystalPaths.inGame().resolve("config").resolve("look.json"); }

    private static JsonObject json(Path file) {
        if (!Files.exists(file)) return new JsonObject();
        try {
            return JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (IOException | RuntimeException e) {
            CrystalClient.LOGGER.warn("[Blossom] {} nicht lesbar: {}", file.getFileName(), e.toString());
            return new JsonObject();
        }
    }

    private static void write(Path file, JsonObject what) {
        Path tmp = file.resolveSibling(file.getFileName() + "." + ProcessHandle.current().pid() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            Files.writeString(tmp, GSON.toJson(what), StandardCharsets.UTF_8);
            Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException e) {
            CrystalClient.LOGGER.warn("[Blossom] {} nicht gespeichert: {}", file.getFileName(), e.toString());
        }
    }

    private static void readOwn() {
        OWN.clear();
        for (var e : json(ownFile()).entrySet()) {
            if (e.getValue().isJsonObject() && OWN.size() < MAX_OWN) OWN.add(own(e.getKey(), e.getValue().getAsJsonObject()));
        }
    }

    private static void saveOwn() {
        JsonObject all = new JsonObject();
        for (Look look : OWN) all.add(look.name, look.modules);
        write(ownFile(), all);
    }

    private static void saveState() {
        JsonObject state = new JsonObject();
        if (active != null) state.addProperty("active", active);
        if (before != null) state.add("before", before);
        write(stateFile(), state);
    }

    /** Reads the files again; another instance may have saved a look in the meantime. */
    public static void open() {
        readOwn();
        if (read) return;
        read = true;
        JsonObject state = json(stateFile());
        active = state.has("active") ? state.get("active").getAsString() : null;
        before = state.has("before") && state.get("before").isJsonObject() ? state.getAsJsonObject("before") : null;
    }

    // ------------------------------------------------------------ using them

    public static List<Look> ready() { return READY; }
    public static List<Look> own() { return List.copyOf(OWN); }

    /** What this version can show: without the painted skies the other parts are left. */
    public static String active() { return active; }

    public static void apply(Look look) {
        open();
        if (before == null) before = take();
        else put(before);
        for (String name : MOOD) if (!look.modules.has(name)) find(name).ifPresent(m -> m.setEnabled(false));
        put(look.modules);
        active = look.name;
        saveState();
        CrystalClient.getInstance().getConfigManager().save();
    }

    /** Back to how it was before the first look. */
    public static void off() {
        open();
        if (before != null) put(before);
        else for (String name : MOOD) find(name).ifPresent(m -> m.setEnabled(false));
        forget();
        CrystalClient.getInstance().getConfigManager().save();
    }

    /** Something else has set the modules (a profile): the look is over, and there is nothing to go back to. */
    public static void forget() {
        open();
        if (active == null && before == null) return;
        active = null;
        before = null;
        saveState();
    }

    private static Optional<Module> find(String name) { return CrystalClient.getInstance().getModuleManager().getModuleByName(name); }

    private static boolean belongs(String module, String setting) {
        List<String> only = PARTS.get(module);
        return only != null && (only.isEmpty() || only.contains(setting));
    }

    private static JsonObject take() {
        JsonObject modules = new JsonObject();
        for (String name : new java.util.TreeSet<>(PARTS.keySet())) find(name).ifPresent(m -> {
            JsonObject its = new JsonObject(), settings = new JsonObject();
            if (PARTS.get(name).isEmpty()) its.addProperty("enabled", m.isSwitchedOn());
            for (Setting<?> s : m.settings()) if (belongs(name, s.getName()) && s.getType() != dev.crystal.client.module.SettingType.ACTION && s.getType() != dev.crystal.client.module.SettingType.KEYBIND) settings.add(s.getName(), s.toJson());
            its.add("settings", settings);
            modules.add(name, its);
        });
        return modules;
    }

    /** Only modules and settings a look may touch, whatever else {@code modules} holds. */
    private static void put(JsonObject modules) {
        for (var e : modules.entrySet()) {
            if (!PARTS.containsKey(e.getKey()) || !e.getValue().isJsonObject()) continue;
            JsonObject its = e.getValue().getAsJsonObject();
            find(e.getKey()).ifPresent(m -> {
                if (its.has("settings") && its.get("settings").isJsonObject()) {
                    JsonObject settings = its.getAsJsonObject("settings");
                    for (Setting<?> s : m.settings()) {
                        if (!settings.has(s.getName()) || !belongs(e.getKey(), s.getName())) continue;
                        try {
                            s.fromJson(settings.get(s.getName()));
                        } catch (RuntimeException bad) {
                            CrystalClient.LOGGER.warn("[Blossom] Look: {} von {} passt nicht", s.getName(), m.getName());
                        }
                    }
                }
                JsonElement on = its.get("enabled");
                if (on != null && on.isJsonPrimitive() && on.getAsJsonPrimitive().isBoolean() && PARTS.get(e.getKey()).isEmpty()) m.setEnabled(on.getAsBoolean());
            });
        }
    }

    // ------------------------------------------------------------ one's own

    private static Look own(String name, JsonObject modules) {
        int top = 0xFF2A2430, bottom = 0xFFFF93CC;
        try {
            JsonObject sky = modules.getAsJsonObject("Himmel");
            boolean painted = sky != null && sky.get("enabled").getAsBoolean();
            JsonObject from = painted ? sky.getAsJsonObject("settings") : modules.getAsJsonObject("FogCustomizer").getAsJsonObject("settings");
            Look same = null;
            if (painted && !from.get("Eigene Farben").getAsBoolean()) for (Look l : READY) {
                JsonObject its = l.modules.getAsJsonObject("Himmel");
                if (its != null && its.getAsJsonObject("settings").get("Himmel").equals(from.get("Himmel"))) same = l;
            }
            top = same != null ? same.top : from.get(painted ? "Farbe 1" : "Himmelsfarbe").getAsInt() | 0xFF000000;
            bottom = same != null ? same.bottom : from.get(painted ? "Farbe 2" : "Color").getAsInt() | 0xFF000000;
        } catch (RuntimeException ignored) {
            // From another version or by hand: the plain colours.
        }
        return new Look(name, null, "Dein Look", top, bottom, modules);
    }

    private static String free(String wanted) {
        String base = wanted.replaceAll("\\p{Cntrl}|\u00a7", "").trim();
        if (base.isEmpty()) base = "Mein Look";
        if (base.length() > MAX_NAME) base = base.substring(0, MAX_NAME).trim();
        String name = base;
        for (int n = 2; named(name) != null; n++) name = base + " " + n;
        return name;
    }

    private static Look named(String name) {
        for (Look l : READY) if (l.name.equalsIgnoreCase(name)) return l;
        for (Look l : OWN) if (l.name.equalsIgnoreCase(name)) return l;
        return null;
    }

    /** The current settings as a look of one's own; null when there is no room for more. */
    public static Look save(String name) {
        open();
        if (OWN.size() >= MAX_OWN) return null;
        Look look = own(free(name), take());
        OWN.add(look);
        saveOwn();
        return look;
    }

    public static boolean rename(Look look, String to) {
        int at = OWN.indexOf(look);
        if (at < 0 || to.isBlank()) return false;
        Look other = named(to.trim());
        if (other != null && other != look) return false;
        Look renamed = own(to.trim(), look.modules);
        OWN.set(at, renamed);
        saveOwn();
        if (look.name.equals(active)) {
            active = renamed.name;
            saveState();
        }
        return true;
    }

    public static void delete(Look look) {
        OWN.remove(look);
        saveOwn();
    }

    /** A look as text to send to someone. */
    public static String code(Look look) {
        JsonObject root = new JsonObject();
        root.addProperty("name", look.name);
        root.add("modules", look.modules);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (DeflaterOutputStream z = new DeflaterOutputStream(out)) {
            z.write(GSON.toJson(root).getBytes(StandardCharsets.UTF_8));
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return CODE + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
    }

    /** Adds the look behind a code; null when it isn't one. It comes from a stranger: only names, numbers and switches of {@link #PARTS} get in. */
    public static Look fromCode(String text) {
        open();
        String code = text == null ? "" : text.trim();
        if (!code.startsWith(CODE) || code.length() > LARGEST || OWN.size() >= MAX_OWN) return null;
        try (InflaterInputStream z = new InflaterInputStream(new ByteArrayInputStream(Base64.getUrlDecoder().decode(code.substring(CODE.length()))))) {
            byte[] bytes = z.readNBytes(LARGEST + 1);
            if (bytes.length > LARGEST) return null;
            JsonObject root = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8)).getAsJsonObject(), clean = new JsonObject();
            for (var e : root.getAsJsonObject("modules").entrySet()) {
                if (!PARTS.containsKey(e.getKey())) continue;
                JsonObject its = e.getValue().getAsJsonObject(), settings = new JsonObject(), kept = new JsonObject();
                if (its.has("enabled")) kept.addProperty("enabled", its.get("enabled").getAsBoolean());
                if (its.has("settings")) for (var s : its.getAsJsonObject("settings").entrySet()) if (belongs(e.getKey(), s.getKey()) && s.getValue().isJsonPrimitive()) settings.add(s.getKey(), s.getValue());
                kept.add("settings", settings);
                clean.add(e.getKey(), kept);
            }
            if (clean.size() == 0) return null;
            Look look = own(free(root.get("name").getAsString()), clean);
            OWN.add(look);
            saveOwn();
            return look;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    /** For the world test: whether everything a look may touch is as it was. */
    public static JsonObject stateForTest() { return take(); }
}
