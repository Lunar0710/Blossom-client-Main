package dev.crystal.client.module.misc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.config.ConfigManager;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.HiddenTextSetting;
import dev.crystal.client.module.KeybindSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Consumer;

/**
 * Module profiles: every module with its settings under a name ("PvP", "Bauen").
 * They are made and switched on their own page of the menu (gui.ProfilesScreen).
 *
 * The active profile follows along: what you change belongs to it, and it is
 * saved when you switch to another one. The menu key, the accent and this
 * module itself stay as they are.
 *
 * Works while switched off too: the module being on only matters for the key
 * that goes through the profiles.
 */
public class Profiles extends Module {

    public static final int SLOTS = 10;

    /** Slot of the profile in use, 0 for none. */
    private int active = 0;
    private int cycleKey = GLFW.GLFW_KEY_UNKNOWN;
    private boolean wasPressed = false;

    private final Consumer<TickEvent> tickListener = this::onTick;

    public Profiles() {
        super("Profiles", "Alle Module und Einstellungen als Profil speichern und mit einer Taste wechseln", ModuleCategory.MISC);
    }

    private static ConfigManager config() {
        return CrystalClient.getInstance().getConfigManager();
    }

    public int active() { return active; }

    /** Makes the current settings a new profile in the first free slot; 0 when all are taken. */
    public int create() {
        saveActive();
        for (int i = 1; i <= SLOTS; i++) {
            if (config().profileName(i) != null) continue;
            if (!config().saveProfile(i, "Profil " + i)) return 0;
            active = i;
            config().save();
            return i;
        }
        return 0;
    }

    public boolean load(int slot) {
        if (config().profileName(slot) == null) return false;
        if (slot != active) saveActive();
        if (!config().loadProfile(slot)) return false;
        active = slot;
        config().save();
        return true;
    }

    public void delete(int slot) {
        config().deleteProfile(slot);
        if (active == slot) active = 0;
        config().save();
    }

    /** Writes what has changed since into the profile in use. */
    public void saveActive() {
        String name = active == 0 ? null : config().profileName(active);
        if (name != null) config().saveProfile(active, name, config().profileServer(active));
    }

    /** Loads the next saved profile. */
    private void cycle() {
        for (int step = 1; step <= SLOTS; step++) {
            int next = (active - 1 + step + SLOTS) % SLOTS + 1;
            if (next == active || config().profileName(next) == null) continue;
            if (load(next)) tell("Profil \"" + config().profileName(next) + "\" geladen");
            return;
        }
        tell(active == 0 ? "Noch kein Profil gespeichert" : "Nur ein Profil gespeichert");
    }

    /**
     * On joining a server: loads the profile set for its address (the address or
     * its end, so "hypixel.net" also matches "mc.hypixel.net"). Works with the
     * module switched off too.
     */
    public static void onJoin() {
        var server = Minecraft.getInstance().getCurrentServer();
        Profiles profiles = CrystalClient.getInstance().getModuleManager().get(Profiles.class);
        if (server == null || server.ip == null || profiles == null) return;
        String ip = server.ip.toLowerCase(java.util.Locale.ROOT).replaceFirst(":\\d+$", "");
        for (int i = 1; i <= SLOTS; i++) {
            String wanted = config().profileServer(i);
            if (wanted == null || wanted.isBlank()) continue;
            String w = wanted.replaceFirst(":\\d+$", "");
            if (!ip.equals(w) && !ip.endsWith("." + w)) continue;
            if (i != profiles.active && profiles.load(i)) profiles.tell("Profil \"" + config().profileName(i) + "\" für " + wanted + " geladen");
            return;
        }
    }

    private void tell(String message) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null) mc.player.displayClientMessage(Component.literal(message), true);
    }

    @Override
    public void onEnable() {
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
    }

    private void onTick(TickEvent event) {
        Minecraft mc = event.getClient();
        if (cycleKey == GLFW.GLFW_KEY_UNKNOWN || mc.screen != null) {
            wasPressed = false;
            return;
        }
        boolean pressed = InputConstants.isKeyDown(mc.getWindow(), cycleKey);
        if (pressed && !wasPressed) cycle();
        wasPressed = pressed;
    }

    private static int number(String text) {
        try { return Math.max(0, Math.min(SLOTS, Integer.parseInt(text.trim()))); } catch (NumberFormatException e) { return 0; }
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new HiddenTextSetting("Aktiv", () -> String.valueOf(active), v -> active = number(v)),
                new ButtonSetting("Profile", () -> "Öffnen", () -> Minecraft.getInstance().setScreen(new dev.crystal.client.gui.ProfilesScreen())),
                new KeybindSetting("Profil wechseln", () -> cycleKey, v -> cycleKey = v));
    }
}
