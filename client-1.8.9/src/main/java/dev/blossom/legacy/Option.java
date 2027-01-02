package dev.blossom.legacy;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import org.lwjgl.input.Keyboard;

/** Something about a module that can be changed in the menu. The names are the keys in the saved file. */
public abstract class Option {
    public final String name;

    Option(String name) { this.name = name; }

    abstract JsonElement save();

    abstract void load(JsonElement from);

    /** Back to how it comes. */
    public abstract void reset();

    public static final class Toggle extends Option {
        public boolean on;
        private final boolean usual;

        Toggle(String name, boolean on) { super(name); this.on = usual = on; }

        @Override JsonElement save() { return new JsonPrimitive(on); }
        @Override void load(JsonElement from) { on = from.getAsBoolean(); }
        @Override public void reset() { on = usual; }
    }

    public static final class Slider extends Option {
        public final float min, max, step;
        public final String unit;
        public float value;
        private final float usual;

        Slider(String name, float min, float max, float step, float value, String unit) {
            super(name);
            this.min = min;
            this.max = max;
            this.step = step;
            this.unit = unit;
            this.value = usual = value;
        }

        public void set(float to) { value = Math.max(min, Math.min(max, Math.round(to / step) * step)); }

        public String shown() {
            return (step >= 1f ? String.valueOf(Math.round(value)) : String.format(java.util.Locale.ROOT, step >= 0.1f ? "%.1f" : "%.2f", value)) + unit;
        }

        @Override JsonElement save() { return new JsonPrimitive(value); }
        @Override void load(JsonElement from) { set(from.getAsFloat()); }
        @Override public void reset() { value = usual; }
    }

    public static final class Choice extends Option {
        public final String[] all;
        public int at;
        private final int usual;

        Choice(String name, int at, String... all) { super(name); this.at = usual = at; this.all = all; }

        public String value() { return all[at]; }

        public void turn(int by) { at = (at + by + all.length) % all.length; }

        @Override JsonElement save() { return new JsonPrimitive(value()); }
        @Override void load(JsonElement from) { for (int i = 0; i < all.length; i++) if (all[i].equals(from.getAsString())) at = i; }
        @Override public void reset() { at = usual; }
    }

    public static final class Tint extends Option {
        public static final int[] PALETTE = {0xFFFFFF, 0xFF4FA3, 0xE5333F, 0xFF8A3D, 0xFFD23F, 0x3DDC84, 0x35C9E8, 0x4F7DFF, 0xA45CFF};
        public int value;
        private final int usual;

        Tint(String name, int value) { super(name); this.value = usual = value; }

        @Override JsonElement save() { return new JsonPrimitive(String.format("#%06X", value)); }
        @Override void load(JsonElement from) { value = Integer.parseInt(from.getAsString().substring(1), 16); }
        @Override public void reset() { value = usual; }
    }

    /** A key; 0 is none. */
    public static final class Key extends Option {
        public int code;
        private final int usual;

        Key(String name, int code) { super(name); this.code = usual = code; }

        public boolean held() { return code > 0 && Keyboard.isKeyDown(code); }

        public String shown() {
            String known = code > 0 ? Keyboard.getKeyName(code) : null;
            return known == null ? "None" : known.length() < 2 ? known : known.charAt(0) + known.substring(1).toLowerCase(java.util.Locale.ROOT);
        }

        @Override JsonElement save() { return new JsonPrimitive(code); }
        @Override void load(JsonElement from) { code = from.getAsInt(); }
        @Override public void reset() { code = usual; }
    }
}
