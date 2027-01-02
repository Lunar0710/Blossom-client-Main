package dev.blossom.legacy.wear;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.blossom.legacy.Blossom;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What is put on in the launcher: its files, looked at once a second on a thread of their own. */
public final class Loadout {
    static final String HAT = "hat", BANDANA = "bandana", MASK = "mask", WINGS = "wings", BACKPACK = "backpack", AURA = "aura", PET = "pet";
    private static final String[] SLOTS = {HAT, BANDANA, MASK, WINGS, BACKPACK, AURA, PET};

    static final class Item {
        int color, second;
        String style, model, skin;
        boolean plus;
        List<Box> boxes = new ArrayList<Box>();
    }

    /** A cape picture; one above the other when it moves. */
    static final class CapePicture {
        BufferedImage strip;
        int frames = 1, speed = 10;
    }

    private static volatile Map<String, Item> items = Collections.emptyMap();
    private static volatile boolean perks;
    static volatile CapePicture cape;
    private static final Map<File, Long> seen = new HashMap<File, Long>();

    private Loadout() { }

    /** Items of Blossom+ only while the player has it, as in the big client. */
    static Item get(String slot) {
        Item item = items.get(slot);
        return item == null || item.plus && !perks ? null : item;
    }

    static boolean isEmpty() { return items.isEmpty(); }

    private static File root() {
        String given = System.getProperty("crystal.root");
        if (given != null && !given.trim().isEmpty()) return new File(given);
        File home = new File(System.getProperty("user.home")), old = new File(home, ".crystal");
        return old.isDirectory() ? old : new File(home, ".blossom");
    }

    public static void watch() {
        Thread thread = new Thread("Blossom loadout") {
            @Override public void run() {
                File root = root(), worn = new File(root, "cosmetics/loadout.json"), rank = new File(root, "config/profile.json"),
                        picture = new File(root, "cosmetics/equipped_cape.png"), motion = new File(root, "cosmetics/equipped_cape.json");
                while (true) {
                    try {
                        if (changed(rank)) { JsonObject o = json(rank); perks = o != null && o.has("perks") && o.get("perks").getAsBoolean(); }
                        if (changed(worn)) { JsonObject o = json(worn); items = o == null ? Collections.<String, Item>emptyMap() : parse(o); }
                        if (changed(picture) | changed(motion)) cape = picture.exists() ? cape(picture, json(motion)) : null;
                    } catch (Exception e) {
                        Blossom.LOG.warn("What is worn could not be read: {}", e.toString());
                    }
                    try { Thread.sleep(1000); } catch (InterruptedException e) { return; }
                }
            }
        };
        thread.setDaemon(true);
        thread.start();
    }

    private static boolean changed(File file) {
        Long now = file.lastModified(), before = seen.put(file, now);
        return !now.equals(before);
    }

    private static JsonObject json(File file) throws java.io.IOException {
        return file.exists() ? new JsonParser().parse(new String(Files.readAllBytes(file.toPath()), StandardCharsets.UTF_8)).getAsJsonObject() : null;
    }

    private static CapePicture cape(File file, JsonObject motion) throws java.io.IOException {
        CapePicture out = new CapePicture();
        out.strip = ImageIO.read(file);
        if (out.strip == null) return null;
        if (motion != null && motion.has("frames")) {
            int n = motion.get("frames").getAsInt(), w = out.strip.getWidth(), h = out.strip.getHeight();
            if (n > 1 && n <= 64 && h % n == 0 && w == h / n * 2) {
                out.frames = n;
                if (motion.has("fps")) out.speed = Math.max(1, Math.min(30, motion.get("fps").getAsInt()));
            }
        }
        return out;
    }

    private static Map<String, Item> parse(JsonObject root) {
        Map<String, Item> out = new HashMap<String, Item>();
        for (String slot : SLOTS) {
            JsonElement e = root.get(slot);
            if (e == null || !e.isJsonObject()) continue;
            JsonObject o = e.getAsJsonObject();
            Item item = new Item();
            item.color = color(text(o, "color", "#ffffff"));
            item.second = o.has("secondary") && !o.get("secondary").isJsonNull() ? color(text(o, "secondary", "#ffffff")) : item.color;
            item.style = text(o, "variant", "");
            item.plus = o.has("plusOnly") && o.get("plusOnly").getAsBoolean();
            item.model = text(o, "model", "");
            item.skin = text(o, "skin", "default");
            if (o.has("boxes") && o.get("boxes").isJsonArray()) for (JsonElement b : o.getAsJsonArray("boxes")) {
                if (!b.isJsonObject() || item.boxes.size() >= 64) continue;
                JsonObject box = b.getAsJsonObject();
                item.boxes.add(new Box(number(box, "x"), number(box, "y"), number(box, "z"), number(box, "w"), number(box, "h"), number(box, "d"), number(box, "rz"),
                        color(text(box, "color", "#ffffff")), box.has("glow") && box.get("glow").getAsBoolean()));
            }
            out.put(slot, item);
        }
        return out;
    }

    private static String text(JsonObject o, String key, String otherwise) {
        JsonElement e = o.get(key);
        return e != null && e.isJsonPrimitive() ? e.getAsString() : otherwise;
    }

    private static float number(JsonObject o, String key) { return o.has(key) && o.get(key).isJsonPrimitive() ? o.get(key).getAsFloat() : 0f; }

    private static int color(String hex) { return 0xFF000000 | Integer.parseInt(hex.replace("#", "").substring(0, 6), 16); }
}
