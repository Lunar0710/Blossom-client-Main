package dev.blossom.legacy;

import java.util.ArrayList;
import java.util.List;

/** Something in the menu that can be switched on and off. */
public class Module {
    public enum Category { HUD, COMBAT, VISUAL, UTILITY;
        public String shown() { return this == HUD ? "HUD" : name().charAt(0) + name().substring(1).toLowerCase(java.util.Locale.ROOT); }
    }

    public final String name, description, icon;
    public final Category category;
    public final List<Option> options = new ArrayList<Option>();
    public boolean enabled;

    public Module(Category category, String icon, String name, String description, boolean enabled) {
        this.category = category;
        this.icon = icon;
        this.name = name;
        this.description = description;
        this.enabled = enabled;
    }

    protected final <T extends Option> T add(T option) { options.add(option); return option; }

    protected final Option.Toggle toggle(String name, boolean on) { return add(new Option.Toggle(name, on)); }

    protected final Option.Slider slider(String name, float min, float max, float step, float value, String unit) {
        return add(new Option.Slider(name, min, max, step, value, unit));
    }

    protected final Option.Choice choice(String name, String... all) { return add(new Option.Choice(name, 0, all)); }

    protected final Option.Tint tint(String name, int color) { return add(new Option.Tint(name, color)); }
}
