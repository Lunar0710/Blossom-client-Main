package dev.blossom.legacy;

import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

/** What is on, how it is set and where it sits, in config/blossom-1.8.9.json. */
final class Config {
    private static final File FILE = new File("config/blossom-1.8.9.json");

    private Config() { }

    static void load() {
        if (!FILE.exists()) return;
        JsonObject all;
        try {
            all = new JsonParser().parse(new String(Files.readAllBytes(FILE.toPath()), StandardCharsets.UTF_8)).getAsJsonObject();
        } catch (Exception e) {
            Blossom.LOG.warn("Settings could not be read, using the defaults", e);
            return;
        }
        for (Module m : Blossom.ALL) {
            if (!all.has(m.name)) continue;
            // One broken value must not cost the others.
            try {
                JsonObject o = all.getAsJsonObject(m.name);
                m.enabled = o.get("enabled").getAsBoolean();
                if (m instanceof HudModule) {
                    ((HudModule) m).fx = o.get("x").getAsFloat();
                    ((HudModule) m).fy = o.get("y").getAsFloat();
                }
                JsonObject options = o.getAsJsonObject("options");
                if (options != null) for (Option option : m.options) if (options.has(option.name)) option.load(options.get(option.name));
            } catch (Exception e) {
                Blossom.LOG.warn("The settings of " + m.name + " could not be read", e);
            }
        }
    }

    static void save() {
        JsonObject all = new JsonObject();
        for (Module m : Blossom.ALL) {
            JsonObject o = new JsonObject(), options = new JsonObject();
            o.addProperty("enabled", m.enabled);
            if (m instanceof HudModule) {
                o.addProperty("x", ((HudModule) m).fx);
                o.addProperty("y", ((HudModule) m).fy);
            }
            for (Option option : m.options) options.add(option.name, option.save());
            o.add("options", options);
            all.add(m.name, o);
        }
        try {
            FILE.getAbsoluteFile().getParentFile().mkdirs();
            Files.write(FILE.toPath(), new GsonBuilder().setPrettyPrinting().create().toJson(all).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            Blossom.LOG.warn("Settings could not be saved", e);
        }
    }
}
