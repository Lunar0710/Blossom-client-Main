package dev.crystal.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonNull;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.emote.Emote;
import dev.crystal.client.emote.EmotePlayer;
import dev.crystal.client.render.CosmeticPictures;
import dev.crystal.client.util.CosmeticLoadout;
import dev.crystal.client.util.CrystalPaths;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * The in-game Cosmetics menu: the launcher's catalog in a grid by category,
 * your own player turning in a 3D preview, colour variants, outfits, search
 * and an emote tab. Equipping here works without the launcher: the menu
 * writes loadout.json (which the game and CrystalNet already follow) and
 * selection.json, which the launcher takes over the next time it looks, so
 * both stay in step.
 *
 * The catalog (cosmetics/catalog.json) is written by the launcher with every
 * item already resolved to what the game draws, so this screen never needs
 * the launcher's shape code.
 */
public class CosmeticsScreen extends PanelScreen {

    private record Variant(String id, String name, int color, int secondary, JsonObject item) {}
    private record Entry(String id, String name, String slot, boolean locked, boolean isNew, List<Variant> variants) {}
    private record Cape(String id, String name, boolean locked) {}
    private record Tile(int x, int y, int w, int h, int index) {}

    private static final String[] SLOTS = {"cape", "hat", "bandana", "mask", "wings", "backpack", "aura", "pet", "emote"};
    private static final String[] LABELS = {"Capes", "Hüte", "Bandanas", "Masken", "Flügel", "Rucksäcke", "Auren", "Pets", "Emotes"};
    private static final int TILE_W = 74, TILE_H = 76, GAP = 6;
    /** Size of the shipped item pictures (CosmeticPictures), 4:3. */
    private static final int PIC_W = 120, PIC_H = 90;
    /** Size of the shipped cape pictures (CosmeticPictures#cape): the front face, 10:16. */
    private static final int CAPE_PIC_W = 40, CAPE_PIC_H = 64;
    private static final int MAX_OUTFITS = 10;

    private final Map<String, List<Entry>> items = new LinkedHashMap<>();
    private final List<Cape> capes = new ArrayList<>();
    private final List<String[]> emotes = new ArrayList<>();
    private JsonArray outfits = new JsonArray();
    private boolean catalogMissing;

    /** What is worn: slot -> item id (cape -> "builtin:<id>"). */
    private final Map<String, String> worn = new LinkedHashMap<>();
    /** Chosen colour variant per item id. */
    private final Map<String, String> variants = new LinkedHashMap<>();

    private int tab = 1;
    private boolean onlyOwned, onlyFavorites;
    /** Item ids (capes as "builtin:<id>") marked with the star, here or in the launcher. */
    private final java.util.Set<String> favorites = new java.util.LinkedHashSet<>();
    /** What was worn before each change, newest last, for Ctrl+Z. */
    private final java.util.ArrayDeque<Map<String, String>[]> past = new java.util.ArrayDeque<>();
    private float scroll, scrollTarget;
    private float yaw = 200f, pitch = -6f;
    private boolean dragging;
    private boolean spin = true;
    private long lastFrame = System.currentTimeMillis();
    private final List<Tile> tiles = new ArrayList<>();
    private final Map<String, Float> hoverAnim = new HashMap<>(), wornAnim = new HashMap<>();
    private String toast;
    private long toastAt;

    // Where things were drawn last, for the clicks.
    private Box filterBox, favoriteBox, randomBox, takeOffBox, saveBox, figureBox, gridBox;
    private final List<Box> outfitBoxes = new ArrayList<>();

    public CosmeticsScreen() {
        super(dev.crystal.client.util.Lang.literal("Cosmetics"));
    }

    private boolean communityAsked;

    /** Shows the capes, for the world test's picture. */
    public void showCapesForTest() {
        showTab(0);
        scroll = scrollTarget = 9999;
    }

    public long communityCapes() {
        return capes.stream().filter(c -> c.id().startsWith("cc-")).count();
    }

    // ------------------------------------------------------------ data

    private static Path dir() {
        return CrystalPaths.root().resolve("cosmetics");
    }

    private void load() {
        items.clear();
        capes.clear();
        emotes.clear();
        try {
            Path file = dir().resolve("catalog.json");
            if (!Files.exists(file)) { catalogMissing = true; return; }
            JsonObject root = JsonParser.parseString(Files.readString(file)).getAsJsonObject();
            for (JsonElement se : root.getAsJsonArray("slots")) {
                JsonObject s = se.getAsJsonObject();
                List<Entry> list = new ArrayList<>();
                for (JsonElement ie : s.getAsJsonArray("items")) {
                    JsonObject i = ie.getAsJsonObject();
                    List<Variant> vs = new ArrayList<>();
                    for (JsonElement ve : i.getAsJsonArray("variants")) {
                        JsonObject v = ve.getAsJsonObject();
                        vs.add(new Variant(v.get("id").getAsString(), v.get("name").getAsString(),
                                color(v.get("color").getAsString()), color(v.get("secondary").getAsString()), v.getAsJsonObject("item")));
                    }
                    if (vs.isEmpty()) continue;
                    list.add(new Entry(i.get("id").getAsString(), i.get("name").getAsString(), s.get("slot").getAsString(),
                            i.get("locked").getAsBoolean(), i.has("isNew") && i.get("isNew").getAsBoolean(), vs));
                }
                items.put(s.get("slot").getAsString(), list);
            }
            Path cache = dir().resolve("cape-cache");
            if (root.has("capes")) for (JsonElement ce : root.getAsJsonArray("capes")) {
                JsonObject c = ce.getAsJsonObject();
                String id = c.get("id").getAsString();
                // Only capes whose picture the launcher has drawn can be put on here.
                if (Files.exists(cache.resolve(id + ".png"))) capes.add(new Cape(id, c.get("name").getAsString(), c.get("locked").getAsBoolean()));
            }
            if (root.has("emotes")) for (JsonElement ee : root.getAsJsonArray("emotes")) {
                JsonObject e = ee.getAsJsonObject();
                emotes.add(new String[]{e.get("id").getAsString(), e.get("name").getAsString()});
            }
            if (root.has("favorites") && root.get("favorites").isJsonArray()) for (JsonElement f : root.getAsJsonArray("favorites")) favorites.add(f.getAsString());
            if (root.has("outfits") && root.get("outfits").isJsonArray()) outfits = root.getAsJsonArray("outfits");
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] catalog.json nicht lesbar: {}", e.toString());
            catalogMissing = true;
        }
        if (emotes.isEmpty()) for (Emote e : Emote.values()) emotes.add(new String[]{e.name(), e.label()});

        // What's worn now, from the files the game reads.
        try {
            Path loadout = dir().resolve("loadout.json");
            if (Files.exists(loadout)) {
                JsonObject l = JsonParser.parseString(Files.readString(loadout)).getAsJsonObject();
                for (var e : l.entrySet()) {
                    if (!e.getValue().isJsonObject()) continue;
                    JsonObject o = e.getValue().getAsJsonObject();
                    if (!o.has("id")) continue;
                    String id = o.get("id").getAsString();
                    worn.put(e.getKey(), id);
                    if (o.has("vid")) variants.put(id, o.get("vid").getAsString());
                    else if (o.has("skin")) variants.put(id, o.get("skin").getAsString());
                }
            }
            Path equipped = dir().resolve("equipped.json");
            if (Files.exists(equipped)) {
                JsonElement cape = JsonParser.parseString(Files.readString(equipped)).getAsJsonObject().get("cape");
                if (cape != null && cape.isJsonPrimitive()) worn.put("cape", "builtin:" + cape.getAsString());
            }
        } catch (Exception ignored) {
            // Nothing worn yet.
        }
    }

    private static int color(String hex) {
        try {
            return 0xFF000000 | Integer.parseInt(hex.substring(1, 7), 16);
        } catch (RuntimeException e) {
            return 0xFF808080;
        }
    }

    private Entry find(String slot, String id) {
        if (id == null) return null;
        for (Entry e : items.getOrDefault(slot, List.of())) if (e.id().equals(id)) return e;
        return null;
    }

    private Variant variantOf(Entry e) {
        String chosen = variants.get(e.id());
        for (Variant v : e.variants()) if (v.id().equals(chosen)) return v;
        return e.variants().get(0);
    }

    // ------------------------------------------------------------ equipping

    private void equip(String slot, Entry e) {
        if (e != null && e.locked()) {
            toast("Blossom+ benötigt");
            return;
        }
        remember();
        if (e == null || e.id().equals(worn.get(slot))) worn.remove(slot);
        else worn.put(slot, e.id());
        save();
    }

    private void chooseVariant(Entry e, Variant v) {
        if (e.locked()) {
            toast("Blossom+ benötigt");
            return;
        }
        remember();
        variants.put(e.id(), v.id());
        worn.put(e.slot(), e.id());
        save();
    }

    private void equipCape(Cape cape) {
        if (cape != null && cape.locked()) {
            toast("Dieses Cape ist gesperrt");
            return;
        }
        if (cape != null && cape.id().startsWith("cc-") && dev.crystal.client.net.PeerCapes.texture(cape.id()) == null) {
            toast("Das Cape lädt noch");
            return;
        }
        remember();
        String id = cape == null ? null : "builtin:" + cape.id();
        if (id == null || id.equals(worn.get("cape"))) worn.remove("cape");
        else worn.put("cape", id);
        saveCape();
    }

    /** The worn cape as the files the game reads. */
    private void saveCape() {
        try {
            Path png = dir().resolve("equipped_cape.png");
            Files.deleteIfExists(dir().resolve("equipped_cape.json"));
            String capeId = worn.containsKey("cape") ? worn.get("cape").substring("builtin:".length()) : null;
            if (capeId == null) Files.deleteIfExists(png);
            else if (capeId.startsWith("cc-")) {
                if (!dev.crystal.client.net.PeerCapes.writeSheet(capeId, png)) return;
            } else Files.copy(dir().resolve("cape-cache").resolve(capeId + ".png"), png, StandardCopyOption.REPLACE_EXISTING);
            JsonObject equipped = new JsonObject();
            if (capeId == null) equipped.add("cape", JsonNull.INSTANCE); else equipped.addProperty("cape", capeId);
            Files.writeString(dir().resolve("equipped.json"), equipped.toString());
        } catch (Exception ex) {
            CrystalClient.LOGGER.warn("[Blossom] Cape nicht gewechselt: {}", ex.toString());
        }
        writeSelection();
    }

    @SuppressWarnings("unchecked")
    private void remember() {
        past.addLast(new Map[]{new LinkedHashMap<>(worn), new LinkedHashMap<>(variants)});
        if (past.size() > 20) past.removeFirst();
    }

    private void undo() {
        if (past.isEmpty()) {
            toast("Nichts rückgängig zu machen");
            return;
        }
        Map<String, String>[] last = past.removeLast();
        boolean cape = !java.util.Objects.equals(last[0].get("cape"), worn.get("cape"));
        worn.clear();
        worn.putAll(last[0]);
        variants.clear();
        variants.putAll(last[1]);
        save();
        if (cape) saveCape();
        toast("Rückgängig gemacht");
    }

    /** A random outfit from everything that isn't locked. Wings and backpack never together. */
    private void randomOutfit() {
        java.util.Random random = new java.util.Random();
        remember();
        String back = random.nextBoolean() ? "wings" : "backpack";
        Map<String, Double> chances = Map.of("hat", 0.85, back, 0.65, "pet", 0.6, "aura", 0.35, "mask", 0.25, "bandana", 0.2);
        for (String slot : items.keySet()) {
            List<Entry> free = new ArrayList<>();
            for (Entry e : items.get(slot)) if (!e.locked()) free.add(e);
            worn.remove(slot);
            if (free.isEmpty() || random.nextDouble() >= chances.getOrDefault(slot, 0d)) continue;
            Entry e = free.get(random.nextInt(free.size()));
            worn.put(slot, e.id());
            variants.put(e.id(), e.variants().get(random.nextInt(e.variants().size())).id());
        }
        List<Cape> free = new ArrayList<>();
        for (Cape c : capes) if (!c.locked()) free.add(c);
        if (!free.isEmpty()) {
            worn.put("cape", "builtin:" + free.get(random.nextInt(free.size())).id());
            saveCape();
        }
        save();
        toast("Zufälliges Outfit. Strg+Z macht es rückgängig");
    }

    private void toggleFavorite(String id) {
        if (!favorites.remove(id)) favorites.add(id);
        writeSelection();
    }

    /** loadout.json for the game (and the Blossom server), selection.json for the launcher. */
    private void save() {
        JsonObject loadout = new JsonObject();
        for (String slot : items.keySet()) {
            Entry e = find(slot, worn.get(slot));
            if (e == null) continue;
            JsonObject item = variantOf(e).item().deepCopy();
            item.addProperty("vid", variantOf(e).id());
            loadout.add(slot, item);
        }
        try {
            Files.createDirectories(dir());
            Path tmp = dir().resolve("loadout.json.tmp");
            Files.writeString(tmp, loadout.toString());
            Files.move(tmp, dir().resolve("loadout.json"), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (Exception ex) {
            CrystalClient.LOGGER.warn("[Blossom] loadout.json nicht geschrieben: {}", ex.toString());
        }
        // Shows at once, without waiting for the once-a-second file check.
        CosmeticLoadout.apply(CosmeticLoadout.parse(loadout));
        CosmeticLoadout.reloadSoon();
        writeSelection();
    }

    private void writeSelection() {
        JsonObject sel = new JsonObject();
        sel.addProperty("savedAt", System.currentTimeMillis());
        JsonObject l = new JsonObject();
        for (String slot : SLOTS) {
            if (slot.equals("emote")) continue;
            String id = worn.get(slot);
            if (id == null) l.add(slot, JsonNull.INSTANCE); else l.addProperty(slot, id);
        }
        sel.add("loadout", l);
        JsonObject v = new JsonObject();
        variants.forEach(v::addProperty);
        sel.add("variants", v);
        sel.add("outfits", outfits);
        JsonArray stars = new JsonArray();
        favorites.forEach(stars::add);
        sel.add("favorites", stars);
        try {
            Files.writeString(dir().resolve("selection.json"), sel.toString());
        } catch (Exception ex) {
            CrystalClient.LOGGER.warn("[Blossom] selection.json nicht geschrieben: {}", ex.toString());
        }
    }

    private void applyOutfit(JsonObject outfit) {
        JsonObject l = outfit.getAsJsonObject("loadout");
        JsonObject v = outfit.has("variants") && outfit.get("variants").isJsonObject() ? outfit.getAsJsonObject("variants") : new JsonObject();
        int dropped = 0;
        remember();
        for (String slot : items.keySet()) {
            JsonElement id = l == null ? null : l.get(slot);
            Entry e = id == null || !id.isJsonPrimitive() ? null : find(slot, id.getAsString());
            if (e != null && e.locked()) { dropped++; e = null; }
            if (e == null) worn.remove(slot); else worn.put(slot, e.id());
        }
        v.entrySet().forEach(en -> variants.put(en.getKey(), en.getValue().getAsString()));
        save();
        JsonElement cape = l == null ? null : l.get("cape");
        Cape target = null;
        if (cape != null && cape.isJsonPrimitive() && cape.getAsString().startsWith("builtin:")) {
            for (Cape c : capes) if (("builtin:" + c.id()).equals(cape.getAsString())) target = c;
        }
        if (target != null && !target.locked()) {
            worn.put("cape", "builtin:" + target.id());
            saveCape();
        } else if (cape != null && cape.isJsonNull()) {
            // Saved without a cape: it comes off.
            worn.remove("cape");
            saveCape();
        }
        toast(outfit.get("name").getAsString() + (dropped > 0 ? " angelegt, " + dropped + " gesperrt" : " angelegt"));
    }

    private void saveOutfit() {
        if (outfits.size() >= MAX_OUTFITS) {
            toast("Höchstens " + MAX_OUTFITS + " Outfits");
            return;
        }
        int n = outfits.size() + 1;
        String name = "Outfit " + n;
        JsonObject outfit = new JsonObject();
        outfit.addProperty("name", name);
        JsonObject l = new JsonObject();
        for (String slot : SLOTS) {
            if (slot.equals("emote")) continue;
            String id = worn.get(slot);
            if (id == null) l.add(slot, JsonNull.INSTANCE); else l.addProperty(slot, id);
        }
        outfit.add("loadout", l);
        JsonObject v = new JsonObject();
        for (String id : worn.values()) if (variants.containsKey(id)) v.addProperty(id, variants.get(id));
        outfit.add("variants", v);
        outfits.add(outfit);
        writeSelection();
        toast(name + " gespeichert");
    }

    private void toast(String message) {
        toast = message;
        toastAt = System.currentTimeMillis();
    }

    // ------------------------------------------------------------ screen

    @Override
    protected void init() {
        if (items.isEmpty() && !catalogMissing) load();
        if (communityAsked) return;
        communityAsked = true;
        // Capes other players handed in and the team let through.
        dev.crystal.client.net.PeerCapes.community().thenAccept(list -> minecraft.execute(() -> {
            for (var c : list) capes.add(new Cape(c.id(), c.name() + " von " + c.by(), false));
        }));
    }

    @Override
    int railIndex() { return 1; }

    /** The player's column on the right. */
    private int sideX() { return panelX() + panelW() - PAD - Math.min(150, panelW() * 3 / 10); }

    private void showTab(int index) {
        tab = Math.floorMod(index, SLOTS.length);
        onlyFavorites = false;
        search.setLength(0);
        searchFocused = false;
        scroll = scrollTarget = 0;
    }

    /** What the grid shows: item entries, capes or emotes, filtered. */
    private List<Object> visible() {
        String q = search.toString().trim().toLowerCase(Locale.ROOT);
        List<Object> out = new ArrayList<>();
        String slot = SLOTS[tab];
        if (onlyFavorites) {
            for (Cape c : capes) if (favorites.contains("builtin:" + c.id()) && c.name().toLowerCase(Locale.ROOT).contains(q)) out.add(c);
            for (List<Entry> list : items.values()) for (Entry e : list) if (favorites.contains(e.id()) && e.name().toLowerCase(Locale.ROOT).contains(q)) out.add(e);
        } else if (slot.equals("emote")) {
            for (String[] e : emotes) if (q.isEmpty() || e[1].toLowerCase(Locale.ROOT).contains(q)) out.add(e);
        } else if (slot.equals("cape")) {
            for (Cape c : capes) if ((q.isEmpty() || c.name().toLowerCase(Locale.ROOT).contains(q)) && (!onlyOwned || !c.locked())) out.add(c);
        } else if (!q.isEmpty()) {
            // A search looks through every category.
            for (List<Entry> list : items.values()) for (Entry e : list) if (e.name().toLowerCase(Locale.ROOT).contains(q) && (!onlyOwned || !e.locked())) out.add(e);
        } else {
            for (Entry e : items.getOrDefault(slot, List.of())) if (!onlyOwned || !e.locked()) out.add(e);
        }
        return out;
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        if (spin && !dragging) yaw += dt * 28f;
        scroll = GuiRender.approach(scroll, scrollTarget, dt, 16f);

        beginPanel(ctx);
        double[] p = toPanel(mouseX, mouseY);
        int mx = (int) Math.round(p[0]), my = (int) Math.round(p[1]);
        // A search looks through every category except on the capes and the emotes, which stay their own.
        boolean everywhere = onlyFavorites || search.length() > 0 && tab != 0 && tab != SLOTS.length - 1;
        int found = visible().size();
        renderRail(ctx, mx, my);
        renderHeader(ctx, "Cosmetics", found == 1 ? "1 Teil" : found + " Teile", LABELS, null, everywhere ? -1 : tab, mx, my, dt);
        hoverEmote = null;
        renderGrid(ctx, everywhere, mx, my, dt);
        EmotePlayer.preview(hoverEmote);
        renderSide(ctx, mx, my);

        if (toast != null && now - toastAt < 2500) {
            int w = GuiRender.width(toast) + 20, x = (panelX() + sideX() - w) / 2, y = panelY() + panelH() - 28;
            GuiRender.pill(ctx, x, y, x + w, y + 18, 0xF20C050A);
            GuiRender.pillOutline(ctx, x, y, x + w, y + 18, colAccent);
            GuiRender.text(ctx, toast, x + 10, y + 5, GuiRender.INK);
        }
        endPanel(ctx);

        // The figure is drawn in the screen's own pixels: the game renders it into a
        // picture of exactly that size and ignores the panel's scale.
        if (minecraft != null && minecraft.player != null && figureBox != null) {
            float s = panelScale();
            float ox = offset(width, s), oy = offset(height, s);
            int x1 = Math.round(figureBox.x1 * s + ox), x2 = Math.round(figureBox.x2 * s + ox);
            int y1 = Math.round(figureBox.y1 * s + oy), y2 = Math.round(figureBox.y2 * s + oy);
            renderPlayer(ctx, minecraft.player, yaw, pitch, x1, y1, x2, y2, Math.max(20, Math.min((x2 - x1) / 2, (int) ((y2 - y1) / 2.9f))));
        }
    }

    /** Right column: your own figure in a soft glow, the outfits under it. */
    private void renderSide(GuiGraphics ctx, int mx, int my) {
        int x1 = sideX(), x2 = panelX() + panelW() - PAD, bottom = panelY() + panelH() - PAD;
        int rows = Math.max(1, (outfits.size() + 1) / 2);
        int outfitsY = bottom - rows * 17 - 20;
        figureBox = new Box(x1, panelY() + HEADER_H + 4, x2, outfitsY - 14);
        GuiRender.glow(ctx, (x1 + x2) / 2, (figureBox.y1 + figureBox.y2) / 2, Math.min(x2 - x1, figureBox.y2 - figureBox.y1) / 2, colAccent, 0.22f);

        outfitBoxes.clear();
        boolean overOutfit = false;
        int half = (x2 - x1 - 4) / 2;
        for (int i = 0; i < outfits.size(); i++) {
            int bx = x1 + (i % 2) * (half + 4), by = outfitsY + 20 + i / 2 * 17;
            Box box = new Box(bx, by, bx + half, by + 14);
            outfitBoxes.add(box);
            boolean hover = box.contains(mx, my);
            overOutfit |= hover;
            chip(ctx, box, GuiRender.trimToWidth(outfits.get(i).getAsJsonObject().get("name").getAsString(), half - 10), false, hover, colAccent);
        }
        if (outfits.isEmpty()) GuiRender.text(ctx, "Noch kein Outfit", x1, outfitsY + 23, GuiRender.DIM);
        GuiRender.heading(ctx, "Outfits", x1, outfitsY + 3, 1f, colText);
        int saveW = GuiRender.width("Speichern") + 14;
        saveBox = new Box(x2 - saveW, outfitsY, x2, outfitsY + 14);
        chip(ctx, saveBox, "Speichern", true, saveBox.contains(mx, my), colAccent);

        String hint = overOutfit ? "Rechtsklick löscht" : minecraft.player == null ? "Vorschau nur im Spiel" : "Ziehen zum Drehen";
        GuiRender.scaledText(ctx, hint, (x1 + x2 - GuiRender.scaledWidth(hint, 0.85f)) / 2, outfitsY - 11, 0.85f, GuiRender.DIM);
    }

    /** A player, full-bright, turned by {@code yaw} degrees; cosmetics come along through the render layer. */
    static void renderPlayer(GuiGraphics ctx, net.minecraft.client.player.LocalPlayer player, float yaw, float pitch, int x1, int y1, int x2, int y2, int size) {
        Quaternionf camera = new Quaternionf().rotateX(pitch * Mth.DEG_TO_RAD);
        Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI).mul(camera);
        //? if >=1.21.9 {
        var renderer = net.minecraft.client.Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(player);
        var state = renderer.createRenderState(player, 1f);
        state.lightCoords = 0xF000F0;
        state.shadowPieces.clear();
        state.outlineColor = 0;
        if (state instanceof net.minecraft.client.renderer.entity.state.LivingEntityRenderState living) {
            living.bodyRot = 180f + yaw;
            living.yRot = 0f;
            living.xRot = 0f;
            living.boundingBoxWidth /= living.scale;
            living.boundingBoxHeight /= living.scale;
            living.scale = 1f;
        }
        Vector3f offset = new Vector3f(0f, state.boundingBoxHeight / 2f + 0.2f, 0f);
        //? if >=26 {
        /*ctx.entity(state, size, offset, rotation, camera, x1, y1, x2, y2);
        *///?} else {
        ctx.submitEntityRenderState(state, size, offset, rotation, camera, x1, y1, x2, y2);
        //?}
        //?} else {
        /*float body = player.yBodyRot, bodyO = player.yBodyRotO, yRot = player.getYRot(), xRot = player.getXRot();
        float head = player.yHeadRot, headO = player.yHeadRotO;
        player.yBodyRot = 180f + yaw;
        player.yBodyRotO = player.yBodyRot;
        player.setYRot(180f + yaw);
        player.setXRot(0f);
        player.yHeadRot = player.getYRot();
        player.yHeadRotO = player.getYRot();
        Vector3f offset = new Vector3f(0f, player.getBbHeight() / 2f + 0.2f, 0f);
        //? if >=1.21.6 {
        net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventory(ctx, x1, y1, x2, y2, size, offset, rotation, camera, player);
        //?} else {
        net.minecraft.client.gui.screens.inventory.InventoryScreen.renderEntityInInventory(ctx, (x1 + x2) / 2f, (y1 + y2) / 2f, size, offset, rotation, camera, player);
        //?}
        player.yBodyRot = body;
        player.yBodyRotO = bodyO;
        player.setYRot(yRot);
        player.setXRot(xRot);
        player.yHeadRot = head;
        player.yHeadRotO = headO;
        *///?}
    }

    /** The emote under the mouse; the figure on the right shows it. */
    private Emote hoverEmote;

    @Override
    public void removed() {
        EmotePlayer.preview(null);
        super.removed();
    }

    private void renderGrid(GuiGraphics ctx, boolean everywhere, int mx, int my, float dt) {
        tiles.clear();
        int x1 = panelX() + PAD, x2 = sideX() - 14, top = panelY() + HEADER_H + 10;
        int bottom = panelY() + panelH();
        String slot = SLOTS[tab];
        List<Object> list = visible();

        // Heading on the left, the two switches on the right.
        String title = onlyFavorites ? "Favoriten" : everywhere ? "Alle Cosmetics" : LABELS[tab];
        GuiRender.heading(ctx, title, x1, top + 3, 1f, colText);
        GuiRender.text(ctx, String.valueOf(list.size()), x1 + GuiRender.boldWidth(title) + 6, top + 3, colMuted);
        int takeW = GuiRender.width("Ablegen") + 14, filterW = GuiRender.width("Verfügbar") + 14, randomW = GuiRender.width("Zufall") + 14;
        takeOffBox = new Box(x2 - takeW, top, x2, top + 14);
        randomBox = new Box(takeOffBox.x1 - 4 - randomW, top, takeOffBox.x1 - 4, top + 14);
        filterBox = new Box(randomBox.x1 - 4 - filterW, top, randomBox.x1 - 4, top + 14);
        favoriteBox = new Box(filterBox.x1 - 4 - 22, top, filterBox.x1 - 4, top + 14);
        chip(ctx, favoriteBox, "", onlyFavorites, favoriteBox.contains(mx, my), colAccent);
        drawIcon(ctx, ICON_STAR, favoriteBox.x1 + 7, top + 3, onlyFavorites ? GuiRender.onAccent(colAccent) : 0xFFCFC6CB, 1);
        chip(ctx, randomBox, "Zufall", false, randomBox.contains(mx, my), colAccent);
        chip(ctx, filterBox, "Verfügbar", onlyOwned, filterBox.contains(mx, my), colAccent);
        chip(ctx, takeOffBox, "Ablegen", false, takeOffBox.contains(mx, my), colAccent);
        top += 22;

        if (catalogMissing) {
            GuiRender.text(ctx, "Starte den Blossom Launcher einmal,", x1, top + 6, colMuted);
            GuiRender.text(ctx, "dann stehen hier alle Cosmetics.", x1, top + 18, colMuted);
            gridBox = null;
            return;
        }

        // Colours of what's worn in this category: small pictures, the chosen one framed and named.
        Entry wornEntry = slot.equals("cape") || slot.equals("emote") || everywhere ? null : find(slot, worn.get(slot));
        if (wornEntry != null && wornEntry.variants().size() > 1) {
            Variant current = variantOf(wornEntry);
            int x = x1;
            for (int i = 0; i < wornEntry.variants().size() && x + 24 <= x2; i++, x += 27) {
                Variant v = wornEntry.variants().get(i);
                boolean on = v == current, hover = mx >= x && mx < x + 24 && my >= top && my < top + 18;
                GuiRender.roundedRect(ctx, x, top, x + 24, top + 18, 5, GuiRender.tone(colAccent, on ? 0.2f : hover ? 0.12f : 0.06f));
                Identifier pic = CosmeticPictures.thumb(wornEntry.id(), v.id());
                if (pic != null) picture(ctx, pic, x + 2, top + 1, 20, 15, PIC_W, PIC_H);
                else swatch(ctx, x + 6, top + 3, 12, 12, v.color(), v.secondary());
                GuiRender.roundedOutline(ctx, x, top, x + 24, top + 18, 5, on ? colAccent : GuiRender.tone(colAccent, 0.2f));
                tiles.add(new Tile(x, top, 24, 18, -100 - i));
            }
            GuiRender.text(ctx, GuiRender.trimToWidth(current.name(), Math.max(0, x2 - x - 3)), x + 3, top + 6, colMuted);
            top += 24;
        }

        gridBox = new Box(x1, top, x2, bottom - 1);
        int innerW = x2 - x1 - 6;
        int cols = Math.max(2, (innerW + GAP) / (TILE_W + GAP));
        int tileW = (innerW - (cols - 1) * GAP) / cols;
        int rows = (list.size() + cols - 1) / cols;
        int contentH = rows * (TILE_H + GAP) + PAD - GAP;
        float maxScroll = Math.max(0, contentH - (bottom - top));
        scrollTarget = Mth.clamp(scrollTarget, 0, maxScroll);
        scroll = Mth.clamp(scroll, 0, maxScroll);

        ctx.enableScissor(x1, top, x2, bottom - 1);
        for (int i = 0; i < list.size(); i++) {
            int x = x1 + (i % cols) * (tileW + GAP);
            int y = top + (i / cols) * (TILE_H + GAP) - Math.round(scroll);
            if (y + TILE_H < top || y > bottom) continue;
            tiles.add(new Tile(x, y, tileW, TILE_H, i));
            boolean hover = gridBox.contains(mx, my) && mx >= x && mx < x + tileW && my >= y && my < y + TILE_H;
            Object o = list.get(i);
            if (o instanceof Entry e) {
                Variant v = variantOf(e);
                tile(ctx, x, y, tileW, e.id(), e.name(), CosmeticPictures.thumb(e.id(), v.id()), PIC_W, PIC_H, v,
                        e.id().equals(worn.get(e.slot())), e.locked(), e.isNew(), hover, dt, e.variants());
            } else if (o instanceof Cape c) {
                // A tiny shipped picture of the cape's front, never the full
                // (up to 1024x512) cape texture, so the grid costs next to no VRAM.
                Identifier face = c.id().startsWith("cc-") ? dev.crystal.client.net.PeerCapes.texture(c.id()) : CosmeticPictures.cape(c.id());
                tile(ctx, x, y, tileW, "builtin:" + c.id(), c.name(), face, CAPE_PIC_W, CAPE_PIC_H, null,
                        ("builtin:" + c.id()).equals(worn.get("cape")), c.locked(), false, hover, dt, List.of());
            } else if (o instanceof String[] e) {
                if (hover) hoverEmote = Emote.byName(e[0]);
                tile(ctx, x, y, tileW, e[0], e[1], null, 0, 0, null, false, false, false, hover, dt, List.of());
            }
        }
        ctx.disableScissor();
        if (list.isEmpty()) GuiRender.text(ctx, onlyFavorites && search.length() == 0 ? "Klick auf den Stern an einem Cosmetic, dann steht es hier." : "Nichts gefunden.", x1, top + 6, colMuted);
        if (maxScroll > 0) {
            int h = bottom - top - 10, thumb = Math.max(18, h * (bottom - top) / contentH);
            int ty = top + Math.round((h - thumb) * (scroll / maxScroll));
            GuiRender.pill(ctx, x2 - 3, ty, x2, ty + thumb, 0x33FFFFFF);
        }
    }

    /**
     * One tile, built like a module's: the picture on top and a bar across the
     * bottom with the name, which fills with the accent while it is worn.
     * {@code picture} is the item rendered from its model (the same picture as
     * the launcher's tile); an item without one shows its two colours, an emote a figure.
     */
    private void tile(GuiGraphics ctx, int x, int y, int w, String key, String name, Identifier picture, int picW, int picH, Variant colors,
                      boolean selected, boolean locked, boolean isNew, boolean hovered, float dt, List<Variant> all) {
        float hover = GuiRender.approach(hoverAnim.getOrDefault(key, 0f), hovered ? 1f : 0f, dt, 16f);
        float on = GuiRender.approach(wornAnim.getOrDefault(key, selected ? 1f : 0f), selected ? 1f : 0f, dt, 16f);
        hoverAnim.put(key, hover);
        wornAnim.put(key, on);

        int surface = GuiRender.tone(colAccent, 0.06f + 0.04f * hover);
        GuiRender.roundedRect(ctx, x, y, x + w, y + TILE_H, 7, surface);
        GuiRender.roundedOutline(ctx, x, y, x + w, y + TILE_H, 7, GuiRender.tone(colAccent, Math.max(0.14f + 0.12f * hover, 0.48f * on)));

        int barY = y + TILE_H - 19, areaH = barY - y - 7, areaY = y + 5;
        if (picture != null) {
            int ph = areaH, pw = Math.round(ph * picW / (float) picH);
            if (pw > w - 10) { pw = w - 10; ph = Math.round(pw * picH / (float) picW); }
            picture(ctx, picture, x + (w - pw) / 2, areaY + (areaH - ph) / 2, pw, ph, picW, picH);
        } else if (colors != null) {
            swatch(ctx, x + (w - areaH) / 2, areaY, areaH, areaH, colors.color(), colors.secondary());
        } else {
            drawIcon(ctx, ICON_PERSON, x + w / 2 - 16, areaY + areaH / 2 - 16, GuiRender.blend(colMuted, colAccent, hover), 4);
        }
        // Locked items stay recognisable but step back.
        if (locked) ctx.fill(x + 3, y + 3, x + w - 3, barY - 1, GuiRender.withAlpha(surface, 0x99));

        if (isNew) {
            int nw = GuiRender.scaledWidth("Neu", 0.75f) + 8;
            GuiRender.pill(ctx, x + 5, y + 5, x + 5 + nw, y + 15, colAccent);
            GuiRender.scaledText(ctx, "Neu", x + 9, y + 7, 0.75f, GuiRender.onAccent(colAccent));
        }
        // The star: on favourites always, on the others under the mouse. Emotes (no picture, no colours) have none.
        boolean star = favorites.contains(key), starred = star || hovered && (picture != null || colors != null);
        if (starred) drawIcon(ctx, ICON_STAR, x + w - 13, y + 5, star ? colAccent : 0xB0FFFFFF, 1);
        // Its colours as dots, the first four.
        for (int i = 0; all.size() > 1 && i < Math.min(4, all.size()); i++) {
            GuiRender.circle(ctx, x + w - 8, y + (starred ? 19 : 9) + i * 6, 2, all.get(i).color());
        }

        int bar = locked ? GuiRender.withAlpha(COL_PLUS, 0x26) : GuiRender.blend(GuiRender.tone(colAccent, 0.11f), colAccent, on);
        GuiRender.roundedRect(ctx, x + 5, barY, x + w - 5, barY + 14, 4, GuiRender.blend(bar, 0xFFFFFFFF, 0.1f * hover));
        int lock = locked ? 9 : 0;
        String label = GuiRender.trimToWidth(name, Math.round((w - 14 - lock) / 0.85f));
        int lx = x + (w - GuiRender.scaledWidth(label, 0.85f) - lock) / 2;
        if (locked) drawIcon(ctx, ICON_LOCK, lx - 1, barY + 3, COL_PLUS, 1);
        GuiRender.scaledText(ctx, label, lx + lock, barY + 4, 0.85f, locked ? COL_PLUS : on > 0.5f ? GuiRender.onAccent(colAccent) : GuiRender.blend(0xFFCFC6CB, 0xFFFFFFFF, hover));
    }

    /** A shipped picture of texW × texH drawn into w × h. */
    private static void picture(GuiGraphics ctx, Identifier texture, int x, int y, int w, int h, int texW, int texH) {
        // A community cape's texture is the whole sheet: its front lies at 16,16.
        if (texture.getPath().startsWith("peer_cape/cc-")) ctx.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 16f, 16f, w, h, 160, 256, 1024, 512);
        else ctx.blit(RenderPipelines.GUI_TEXTURED, texture, x, y, 0f, 0f, w, h, texW, texH, texW, texH);
    }

    /** A two-colour swatch split along the diagonal, for items without a picture. */
    private static void swatch(GuiGraphics ctx, int x, int y, int w, int h, int a, int b) {
        ctx.fill(x, y, x + w, y + h, b);
        for (int row = 0; row < h; row++) {
            int cut = Math.round(w * (1f - row / (float) h));
            if (cut > 0) ctx.fill(x, y + row, x + cut, y + row + 1, a);
        }
    }

    // ------------------------------------------------------------ input

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double[] p = toPanel(click.x(), click.y());
        double mx = p[0], my = p[1];
        if (closeBox == null) return true; // not drawn yet
        if (closeBox.contains(mx, my) || !insideWindow(mx, my)) {
            onClose();
            return true;
        }
        if (clickRail(mx, my)) return true;
        searchFocused = searchBox.contains(mx, my);
        if (searchFocused) return true;
        for (int i = 0; i < tabBoxes.size(); i++) if (tabBoxes.get(i).contains(mx, my)) { showTab(i); return true; }

        if (filterBox.contains(mx, my)) { onlyOwned = !onlyOwned; return true; }
        if (favoriteBox.contains(mx, my)) { onlyFavorites = !onlyFavorites; scroll = scrollTarget = 0; return true; }
        if (randomBox.contains(mx, my)) { if (!catalogMissing) randomOutfit(); return true; }
        if (takeOffBox.contains(mx, my)) {
            if (catalogMissing) return true;
            remember();
            boolean cape = worn.containsKey("cape");
            worn.clear();
            save();
            if (cape) saveCape();
            toast("Alles abgelegt. Strg+Z macht es rückgängig");
            return true;
        }

        // Outfits.
        if (saveBox.contains(mx, my)) { saveOutfit(); return true; }
        for (int i = 0; i < outfitBoxes.size() && i < outfits.size(); i++) {
            if (!outfitBoxes.get(i).contains(mx, my)) continue;
            if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT) {
                String name = outfits.get(i).getAsJsonObject().get("name").getAsString();
                outfits.remove(i);
                writeSelection();
                toast(name + " gelöscht");
            } else applyOutfit(outfits.get(i).getAsJsonObject());
            return true;
        }

        // The figure: drag to turn, a click stops the spin.
        if (figureBox.contains(mx, my)) {
            dragging = true;
            spin = false;
            return true;
        }

        // Grid tiles and variant swatches.
        List<Object> list = visible();
        for (Tile t : tiles) {
            if (mx < t.x() || mx >= t.x() + t.w() || my < t.y() || my >= t.y() + t.h()) continue;
            if (t.index() <= -100) {
                Entry e = find(SLOTS[tab], worn.get(SLOTS[tab]));
                if (e != null) chooseVariant(e, e.variants().get(-100 - t.index()));
                return true;
            }
            if (!gridBox.contains(mx, my) || t.index() >= list.size()) continue;
            Object o = list.get(t.index());
            if (!(o instanceof String[]) && mx >= t.x() + t.w() - 16 && my < t.y() + 16) {
                toggleFavorite(o instanceof Entry e ? e.id() : "builtin:" + ((Cape) o).id());
                return true;
            }
            if (o instanceof Entry e) {
                // Right click cycles through the item's colours.
                if (click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT && e.variants().size() > 1) {
                    int next = (e.variants().indexOf(variantOf(e)) + 1) % e.variants().size();
                    chooseVariant(e, e.variants().get(next));
                } else equip(e.slot(), e);
            } else if (o instanceof Cape c) {
                equipCape(c);
            } else if (o instanceof String[] e) {
                Emote emote = Emote.byName(e[0]);
                // Emotes are the Emotes module's; it also ends them again.
                var module = CrystalClient.getInstance().getModuleManager().getEnabled(dev.crystal.client.module.player.Emotes.class);
                if (module == null) {
                    toast("Schalte das Emotes-Modul ein");
                } else if (minecraft.level == null) {
                    toast("Emotes gehen nur in einer Welt");
                } else if (emote != null) {
                    onClose();
                    EmotePlayer.play(emote, true);
                }
            }
            return true;
        }
        return true;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double dx, double dy) {
        if (dragging) {
            yaw -= (float) dx * 1.6f;
            pitch = Mth.clamp(pitch + (float) dy * 0.8f, -35f, 35f);
            return true;
        }
        return super.mouseDragged(click, dx, dy);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        dragging = false;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        double[] p = toPanel(mouseX, mouseY);
        if (gridBox == null || !gridBox.contains(p[0], p[1])) return super.mouseScrolled(mouseX, mouseY, horizontal, vertical);
        scrollTarget -= (float) vertical * 30f;
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        char chr = (char) input.codepoint();
        if (!input.isAllowedChatCharacter() || chr < 32 || !searchFocused && chr == ' ') return super.charTyped(input);
        // Typing anywhere starts a search, no click on the field needed.
        searchFocused = true;
        if (search.length() < 32) search.append(chr);
        scroll = scrollTarget = 0;
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        // Z sits on GLFW's Y on a German keyboard, so both count.
        if ((key == GLFW.GLFW_KEY_Z || key == GLFW.GLFW_KEY_Y) && input.hasControlDown()) { undo(); return true; }
        if (searchFocused) {
            if (key == GLFW.GLFW_KEY_BACKSPACE && search.length() > 0) {
                search.deleteCharAt(search.length() - 1);
                scroll = scrollTarget = 0;
            } else if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) searchFocused = false;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        if (key == GLFW.GLFW_KEY_LEFT) { showTab(tab - 1); return true; }
        if (key == GLFW.GLFW_KEY_RIGHT) { showTab(tab + 1); return true; }
        return super.keyPressed(input);
    }
}
