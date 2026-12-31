package dev.crystal.client.module.misc;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.KeybindSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.hud.HudRenderable;
import dev.crystal.client.util.CrystalPaths;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Points set with a key, kept per server or world and per dimension in
 * waypoints.json. The HUD line names the nearest with its distance and an
 * arrow that says which way to turn; in the world a beam stands on each
 * ({@link dev.crystal.client.render.WorldRenderHandler}).
 */
public class Waypoints extends Module implements HudRenderable {

    public record Waypoint(String name, int x, int y, int z) {
        double distance(double px, double py, double pz) { return Math.sqrt((x - px) * (x - px) + (y - py) * (y - py) + (z - pz) * (z - pz)); }
        String where() { return x + ", " + y + ", " + z; }
    }

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String DEATH_NAME = "Tod";
    private static final String ARROWS = "↑↗→↘↓↙←↖";

    private Map<String, List<Waypoint>> all;
    private int addKey = GLFW.GLFW_KEY_UNKNOWN, removeKey = GLFW.GLFW_KEY_UNKNOWN, copyKey = GLFW.GLFW_KEY_UNKNOWN;
    private boolean addDown, removeDown, copyDown;
    /** A waypoint where you last died, so the way back to your items is on screen. */
    private boolean deathPoint = true;
    private boolean wasDead = false;
    /** Gone again once you are back at your items. */
    private boolean deathDone = true;
    private boolean beams = true, labels = true;
    private int color = 0xFFFF4FAB, deathColor = 0xFFE5484D;
    private float beamWidth = 0.3f, reach = 0f;
    /** The points of the world you are in, looked up once a tick. */
    private List<Waypoint> current = List.of();

    private int x = 150, y = 84;
    private final Consumer<TickEvent> tickListener = this::onTick;

    public Waypoints() {
        super("Waypoints", "Wegpunkte setzen und wiederfinden, für jeden Server gespeichert", ModuleCategory.MISC);
        setEnabled(true);
    }

    @Override
    public void onEnable() { CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener); }

    @Override
    public void onDisable() { CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener); }

    private static Path file() { return CrystalPaths.inGame().resolve("waypoints.json"); }

    private void load() {
        all = new HashMap<>();
        if (!Files.exists(file())) return;
        try {
            Map<String, List<Waypoint>> read = GSON.fromJson(Files.readString(file()), new TypeToken<HashMap<String, ArrayList<Waypoint>>>() {}.getType());
            if (read != null) read.forEach((k, v) -> { if (v != null) all.put(k, new ArrayList<>(v.stream().filter(w -> w != null && w.name() != null).toList())); });
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] waypoints.json could not be read", e);
        }
    }

    private void save() {
        try {
            Files.createDirectories(file().getParent());
            Files.writeString(file(), GSON.toJson(all));
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] waypoints.json could not be written", e);
        }
    }

    /** The points of this server or world in this dimension. */
    private List<Waypoint> here(Minecraft mc) {
        if (all == null) load();
        var server = mc.getCurrentServer();
        var local = mc.getSingleplayerServer();
        String place = server != null ? server.ip : local != null ? "welt:" + local.getWorldData().getLevelName() : "?";
        return all.computeIfAbsent(place + "|" + mc.level.dimension().identifier(), k -> new ArrayList<>());
    }

    private static Waypoint nearest(Minecraft mc, List<Waypoint> points) {
        var p = mc.player;
        return points.stream().min(Comparator.comparingDouble(w -> w.distance(p.getX(), p.getY(), p.getZ()))).orElse(null);
    }

    private static Waypoint at(Minecraft mc, String name) {
        var pos = mc.player.blockPosition();
        return new Waypoint(name, pos.getX(), pos.getY(), pos.getZ());
    }

    private void onTick(TickEvent event) {
        Minecraft mc = event.getClient();
        if (mc.player == null || mc.level == null) { current = List.of(); return; }
        current = here(mc);
        // The moment of dying: one waypoint there, replacing the previous one.
        boolean dead = mc.player.isDeadOrDying();
        if (dead && !wasDead && deathPoint) {
            Waypoint death = at(mc, DEATH_NAME);
            List<Waypoint> points = here(mc);
            points.removeIf(w -> w.name().equals(DEATH_NAME));
            points.add(death);
            save();
            mc.player.displayClientMessage(dev.crystal.client.util.Lang.literal("§cTodespunkt gesetzt: §f" + death.where()), false);
        }
        wasDead = dead;
        if (!dead && deathDone && current.removeIf(w -> w.name().equals(DEATH_NAME) && w.distance(mc.player.getX(), mc.player.getY(), mc.player.getZ()) < 3)) save();

        boolean free = mc.screen == null;
        boolean add = free && down(mc, addKey), remove = free && down(mc, removeKey), copy = free && down(mc, copyKey);
        if (add && !addDown) {
            List<Waypoint> points = here(mc);
            int number = 1;
            for (Waypoint w : points) if (w.name().matches("Punkt \\d{1,6}")) number = Math.max(number, Integer.parseInt(w.name().substring(6)) + 1);
            Waypoint made = at(mc, "Punkt " + number);
            points.add(made);
            save();
            mc.player.displayClientMessage(dev.crystal.client.util.Lang.literal("§b" + made.name() + " gesetzt: §f" + made.where()), true);
        }
        if (remove && !removeDown) {
            List<Waypoint> points = here(mc);
            Waypoint gone = nearest(mc, points);
            if (gone != null) {
                points.remove(gone);
                save();
            }
            mc.player.displayClientMessage(dev.crystal.client.util.Lang.literal(gone == null ? "Hier gibt es keinen Wegpunkt" : "§b" + gone.name() + " gelöscht: §f" + gone.where()), true);
        }
        if (copy && !copyDown) {
            mc.keyboardHandler.setClipboard(at(mc, "").where());
            mc.player.displayClientMessage(dev.crystal.client.util.Lang.literal("Koordinaten kopiert"), true);
        }
        addDown = add;
        removeDown = remove;
        copyDown = copy;
    }

    public List<Waypoint> beams() { return beams ? current : List.of(); }
    public boolean hasLabels() { return labels; }
    public float getBeamWidth() { return beamWidth; }
    /** How far away a point may be, 0 for any distance. */
    public float getReach() { return reach; }
    public int colorOf(Waypoint point) { return 0xFF000000 | (point.name().equals(DEATH_NAME) ? deathColor : color); }

    /** For the smoke test: a point that is not saved. */
    public void addForTest(String name, int px, int py, int pz) { here(Minecraft.getInstance()).add(new Waypoint(name, px, py, pz)); }

    private static boolean down(Minecraft mc, int key) {
        return key != GLFW.GLFW_KEY_UNKNOWN && dev.crystal.client.util.Keys.down(mc, key);
    }

    @Override
    public String getText() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return "";
        Waypoint near = nearest(mc, here(mc));
        if (near == null) return "";
        double dx = near.x() + 0.5 - mc.player.getX(), dz = near.z() + 0.5 - mc.player.getZ();
        // Yaw 0 looks to +z and grows clockwise.
        float turn = Mth.wrapDegrees((float) Math.toDegrees(Math.atan2(-dx, dz)) - mc.player.getYRot());
        char arrow = ARROWS.charAt(Math.floorMod(Math.round(turn / 45f), 8));
        return String.format("%s: %.0f m %s", near.name(), near.distance(mc.player.getX(), mc.player.getY(), mc.player.getZ()), arrow);
    }

    @Override
    public int getX() { return x; }
    @Override
    public int getY() { return y; }
    public void setPosition(int x, int y) { this.x = x; this.y = y; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new KeybindSetting("Add Waypoint", () -> addKey, v -> addKey = v),
                new KeybindSetting("Nächsten Wegpunkt löschen", () -> removeKey, v -> removeKey = v),
                new KeybindSetting("Koordinaten kopieren", () -> copyKey, v -> copyKey = v),
                new BooleanSetting("Todespunkt setzen", () -> deathPoint, v -> deathPoint = v, true),
                new BooleanSetting("Todespunkt am Ziel löschen", () -> deathDone, v -> deathDone = v, true),
                new BooleanSetting("Säulen in der Welt", () -> beams, v -> beams = v, true),
                new BooleanSetting("Name und Entfernung an der Säule", () -> labels, v -> labels = v, true),
                new ColorSetting("Farbe", () -> color, v -> color = v, 0xFFFF4FAB),
                new ColorSetting("Farbe vom Todespunkt", () -> deathColor, v -> deathColor = v, 0xFFE5484D),
                new SliderSetting("Breite der Säule", () -> beamWidth, v -> beamWidth = v, 0.1f, 1f, 0.05f, 2),
                new SliderSetting("Säulen bis (Blöcke, 0 = immer)", () -> reach, v -> reach = v, 0f, 2000f, 50f, 0));
    }
}
