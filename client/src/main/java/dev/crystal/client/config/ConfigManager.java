package dev.crystal.client.config;

import com.google.gson.*;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.Setting;
import net.fabricmc.loader.api.FabricLoader;

import java.io.*;
import java.nio.file.*;

public class ConfigManager {

    private final Path configDir;
    private final Path configFile;
    private final Gson gson = new GsonBuilder().setPrettyPrinting().create();

    public ConfigManager() {
        configDir = dev.crystal.client.util.CrystalPaths.inGame().resolve("config");
        configFile = configDir.resolve("blossom.json");
        // Up to 2.0 beta 26 it was called crystal.json.
        Path old = configDir.resolve("crystal.json");
        if (!Files.exists(configFile) && Files.exists(old)) {
            try {
                Files.move(old, configFile);
            } catch (IOException e) {
                try { Files.copy(old, configFile); } catch (IOException again) { CrystalClient.LOGGER.error("[Blossom] Old settings not taken over: {}", again.getMessage()); }
            }
        }
    }

    /** Lite and full Blossom have different modules for the frame rate: what the other one saved stays in the file. */
    private static final java.util.Set<String> OTHER_MODE = java.util.Set.of("LiteBoost", "FastFrames", "PerformanceMode", "RenderLimits");
    private final JsonObject absent = new JsonObject();

    public void save() {
        if (CrystalClient.getInstance() == null) return;

        JsonObject root = new JsonObject();
        JsonObject modules = snapshot(m -> true);
        absent.entrySet().forEach(e -> modules.add(e.getKey(), e.getValue()));
        root.add("modules", modules);

        try {
            Files.createDirectories(configDir);
            Files.writeString(configFile, gson.toJson(root));
        } catch (IOException e) {
            CrystalClient.LOGGER.error("Failed to save config: {}", e.getMessage());
        }
    }

    // ------------------------------------------------------------ profiles

    /**
     * Modules a profile leaves alone: the profile switcher itself, and the menu
     * key and accent colour, which are the player's, not the situation's.
     */
    private static boolean inProfile(Module module) {
        return !module.getName().equals("Profiles") && !module.getName().equals("BlossomMenu");
    }

    /**
     * A saved config. Until 1.8 the client was called Nexora, and option names
     * and values carried that name; they are read as the Blossom ones.
     */
    private static JsonObject read(Path file) throws IOException {
        String json = Files.readString(file).replace(" (Nexora+)", "").replace(" (Blossom+)", "").replace("\"NexoraMenu\"", "\"BlossomMenu\"")
                .replaceAll("(\"Look\"\\s*:\\s*)\"Nexora\"", "$1\"Blossom\"");
        JsonObject root = JsonParser.parseString(json).getAsJsonObject();
        if (root.has("modules")) {
            overlaysFromBefore(root.getAsJsonObject("modules"));
            fontFromBefore(root.getAsJsonObject("modules"));
        }
        return root;
    }

    /**
     * The game font's option was "Font" until 2.0 beta 20. Beta 21 called it "Schrift" and switched Blossom's
     * typeface on for everyone; that is taken back once, any other choice stays.
     */
    private static void fontFromBefore(JsonObject modules) {
        JsonObject style = modules.getAsJsonObject("TextStyle");
        if (style == null || !style.has("settings")) return;
        JsonObject settings = style.getAsJsonObject("settings");
        // The launcher carries settings from instance to instance and can bring old names back: they no longer count.
        if (settings.has("Schriftart")) {
            settings.remove("Font");
            settings.remove("Schrift");
            return;
        }
        String old = settings.has("Schrift") ? "Schrift" : "Font";
        if (!settings.has(old)) return;
        String font = settings.remove(old).getAsString();
        if (old.equals("Schrift") && font.equals("Blossom")) style.addProperty("enabled", false);
        settings.addProperty("Schriftart", font.equals("Smooth") ? "Blossom" : font);
    }

    /** Low fire and the glint colour were modules of their own until 2.0 beta 7; Overlays takes over what was set. */
    private static void overlaysFromBefore(JsonObject modules) {
        JsonObject fire = modules.getAsJsonObject("LowFire"), glint = modules.getAsJsonObject("GlintColorizer");
        if (modules.has("Overlays") || fire == null && glint == null) return;
        boolean fireOn = fire != null && fire.get("enabled").getAsBoolean(), glintOn = glint != null && glint.get("enabled").getAsBoolean();
        JsonObject settings = new JsonObject(), overlays = new JsonObject();
        settings.addProperty("Feuer tiefer (%)", fireOn && fire.has("settings") ? fire.getAsJsonObject("settings").get("Tiefer (%)").getAsFloat() : 0f);
        settings.addProperty("Schild tiefer (%)", 0f);
        settings.addProperty("Glanz färben", glintOn);
        if (glint != null && glint.has("settings")) {
            settings.add("Glanzfarbe", glint.getAsJsonObject("settings").get("Color"));
            settings.add("Glanz Stärke", glint.getAsJsonObject("settings").get("Strength"));
        }
        for (String same : new String[] {"Kürbis (%)", "Pulverschnee (%)", "Portal (%)", "Übelkeit (%)"}) settings.addProperty(same, 100f);
        overlays.addProperty("enabled", fireOn || glintOn);
        overlays.addProperty("keybind", -1);
        overlays.add("settings", settings);
        modules.add("Overlays", overlays);
    }

    private Path profileFile(int slot) {
        return configDir.resolve("profiles").resolve("slot" + slot + ".json");
    }

    /** Saves every module's state as profile {@code slot} under {@code name}. */
    public boolean saveProfile(int slot, String name) {
        return saveProfile(slot, name, null);
    }

    /** As above; {@code server} (may be null) is the address the profile loads itself on. */
    public boolean saveProfile(int slot, String name, String server) {
        JsonObject root = new JsonObject();
        root.addProperty("name", name);
        if (server != null && !server.isBlank()) root.addProperty("server", server.trim().toLowerCase(java.util.Locale.ROOT));
        root.add("modules", snapshot(ConfigManager::inProfile));
        try {
            Files.createDirectories(profileFile(slot).getParent());
            Files.writeString(profileFile(slot), gson.toJson(root));
            return true;
        } catch (IOException e) {
            CrystalClient.LOGGER.error("Failed to save profile {}: {}", slot, e.getMessage());
            return false;
        }
    }

    /** Puts profile {@code slot} into effect and keeps it as the current config. */
    public boolean loadProfile(int slot) {
        try {
            JsonObject root = read(profileFile(slot));
            if (!root.has("modules")) return false;
            apply(root.getAsJsonObject("modules"), ConfigManager::inProfile);
            Looks.forget();
            save();
            return true;
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("Profile {} not loaded: {}", slot, e.getMessage());
            return false;
        }
    }

    /** The server address profile {@code slot} loads itself on, or null. */
    public String profileServer(int slot) {
        try {
            JsonObject root = read(profileFile(slot));
            return root.has("server") ? root.get("server").getAsString() : null;
        } catch (Exception e) {
            return null;
        }
    }

    /** Gives profile {@code slot} another name or server and leaves its modules alone. */
    public void renameProfile(int slot, String name, String server) {
        try {
            JsonObject root = read(profileFile(slot));
            root.addProperty("name", name);
            root.remove("server");
            if (server != null && !server.isBlank()) root.addProperty("server", server.trim().toLowerCase(java.util.Locale.ROOT));
            Files.writeString(profileFile(slot), gson.toJson(root));
        } catch (Exception e) {
            CrystalClient.LOGGER.error("Failed to rename profile {}: {}", slot, e.getMessage());
        }
    }

    public void deleteProfile(int slot) {
        try {
            Files.deleteIfExists(profileFile(slot));
        } catch (IOException e) {
            CrystalClient.LOGGER.error("Failed to delete profile {}: {}", slot, e.getMessage());
        }
    }

    /** How many modules profile {@code slot} has switched on. */
    public int profileModulesOn(int slot) {
        try {
            int on = 0;
            for (var entry : read(profileFile(slot)).getAsJsonObject("modules").entrySet()) {
                if (entry.getValue().getAsJsonObject().get("enabled").getAsBoolean()) on++;
            }
            return on;
        } catch (Exception e) {
            return 0;
        }
    }

    /** The names of the modules that are on in profile {@code slot}. */
    public java.util.List<String> profileModuleNames(int slot) {
        java.util.List<String> on = new java.util.ArrayList<>();
        try {
            for (var entry : read(profileFile(slot)).getAsJsonObject("modules").entrySet()) {
                if (entry.getValue().getAsJsonObject().get("enabled").getAsBoolean()) on.add(entry.getKey());
            }
        } catch (Exception ignored) {
            // An empty or broken slot has none.
        }
        return on;
    }

    /** The saved name of profile {@code slot}, or null when the slot is empty. */
    public String profileName(int slot) {
        try {
            JsonObject root = read(profileFile(slot));
            return root.has("name") ? root.get("name").getAsString() : "Profil " + slot;
        } catch (Exception e) {
            return null;
        }
    }

    private JsonObject snapshot(java.util.function.Predicate<Module> include) {
        JsonObject modules = new JsonObject();
        for (Module module : CrystalClient.getInstance().getModuleManager().getModules()) {
            if (!include.test(module)) continue;
            JsonObject mObj = new JsonObject();
            mObj.addProperty("enabled", module.isSwitchedOn());
            mObj.addProperty("keybind", module.getKeybind());
            if (module.isHoldKey()) mObj.addProperty("hold", true);

            if (!module.settings().isEmpty()) {
                JsonObject settingsObj = new JsonObject();
                for (Setting<?> setting : module.settings()) {
                    if (setting.getType() == dev.crystal.client.module.SettingType.ACTION) continue; // buttons hold no value
                    settingsObj.add(setting.getName(), setting.toJson());
                }
                mObj.add("settings", settingsObj);
            }

            modules.add(module.getName(), mObj);
        }
        return modules;
    }

    /** @return true if a saved config existed and was applied — false means every module is still at its constructor default. */
    public boolean load() {
        if (!Files.exists(configFile)) return false;

        try {
            JsonObject root = read(configFile);

            if (!root.has("modules")) return false;
            JsonObject modules = root.getAsJsonObject("modules");
            for (String name : OTHER_MODE) {
                if (modules.has(name) && CrystalClient.getInstance().getModuleManager().getModuleByName(name).isEmpty()) absent.add(name, modules.get(name));
            }
            apply(modules, m -> true);

            CrystalClient.LOGGER.info("[Blossom] Config loaded.");
            return true;
        } catch (Exception e) {
            CrystalClient.LOGGER.error("Failed to load config: {}", e.getMessage());
            return false;
        }
    }

    private void apply(JsonObject modules, java.util.function.Predicate<Module> include) {
        // Until 2.0 beta 23 the zoom was the module being on, switched by its own key; now that key zooms.
        if (modules.has("Zoom") && modules.get("Zoom").isJsonObject()) {
            JsonObject zoom = modules.getAsJsonObject("Zoom");
            JsonObject its = zoom.has("settings") && zoom.get("settings").isJsonObject() ? zoom.getAsJsonObject("settings") : new JsonObject();
            if (!its.has("Zoom-Taste")) {
                if (zoom.has("keybind") && zoom.get("keybind").getAsInt() != -1) its.add("Zoom-Taste", zoom.get("keybind"));
                zoom.add("settings", its);
                zoom.addProperty("keybind", -1);
                zoom.addProperty("enabled", true);
            }
        }
        // Called "Spotify" until 1.8: keep its place, keys and whether it was on.
        // Called "Lighting" until 2.0 beta 22.
        if (modules.has("Lighting") && !modules.has("Fullbright")) modules.add("Fullbright", modules.get("Lighting"));
        if (modules.has("Spotify") && !modules.has("MediaPlayer")) modules.add("MediaPlayer", modules.get("Spotify"));
        // The lyrics were an element of their own until 2.0 beta 26; now they are in the player, which therefore has to be on.
        if (modules.has("Lyrics") && modules.get("Lyrics").isJsonObject() && modules.has("MediaPlayer") && modules.get("MediaPlayer").isJsonObject()) {
            JsonObject old = modules.getAsJsonObject("Lyrics");
            if (old.has("enabled") && old.get("enabled").getAsBoolean()) modules.getAsJsonObject("MediaPlayer").addProperty("enabled", true);
        }
        for (Module module : CrystalClient.getInstance().getModuleManager().getModules()) {
            if (!include.test(module) || !modules.has(module.getName())) continue;
            JsonObject mObj = modules.getAsJsonObject(module.getName());

            // Settings before enabling: a module's onEnable() may read them immediately.
            if (mObj.has("settings") && mObj.get("settings").isJsonObject()) {
                JsonObject settingsObj = mObj.getAsJsonObject("settings");
                for (Setting<?> setting : module.settings()) {
                    if (settingsObj.has(setting.getName())) {
                        try {
                            setting.fromJson(settingsObj.get(setting.getName()));
                        } catch (Exception e) {
                            CrystalClient.LOGGER.warn("Failed to load setting \"{}\" of {}: {}",
                                    setting.getName(), module.getName(), e.getMessage());
                        }
                    }
                }
                module.onSettingsLoaded(settingsObj);
            }

            if (mObj.has("keybind")) {
                module.setKeybind(mObj.get("keybind").getAsInt());
                module.setHoldKey(mObj.has("hold") && mObj.get("hold").getAsBoolean());
            }
            // One that is on while its key is held always starts off.
            boolean byHolding = module.isHoldKey() && module.getKeybind() != -1;
            // One that fails must not take the settings of all after it along.
            try {
                if (mObj.has("enabled")) module.setEnabled(mObj.get("enabled").getAsBoolean() && !byHolding);
            } catch (Exception e) {
                CrystalClient.LOGGER.error("[Blossom] {} could not be switched on", module.getName(), e);
            }
        }
    }

    public void reset() {
        try {
            if (Files.exists(configFile)) Files.delete(configFile);
        } catch (IOException e) {
            CrystalClient.LOGGER.error("Failed to reset config: {}", e.getMessage());
        }
        for (Module module : CrystalClient.getInstance().getModuleManager().getModules()) {
            module.setEnabled(false);
            module.setKeybind(org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN);
            module.setHoldKey(false);
            module.settings().forEach(Setting::resetToDefault);
        }
    }

    /** Resets a single module's settings and keybind without touching any other module. */
    public void resetModule(Module module) {
        module.setKeybind(org.lwjgl.glfw.GLFW.GLFW_KEY_UNKNOWN);
        module.setHoldKey(false);
        module.settings().forEach(Setting::resetToDefault);
    }
}
