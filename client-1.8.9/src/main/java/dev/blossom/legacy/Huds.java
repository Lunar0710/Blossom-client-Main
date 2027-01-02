package dev.blossom.legacy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.PlayerListEntry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.resource.language.I18n;
import net.minecraft.entity.effect.StatusEffect;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import org.lwjgl.input.Keyboard;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/** Everything Blossom shows on the screen. */
final class Huds {
    private Huds() { }

    private static List<String> one(String line) { return Collections.singletonList(line); }

    private static List<String> none() { return Collections.emptyList(); }

    static final class Fps extends TextHud {
        private final Option.Choice look = choice("Text", "60 FPS", "FPS: 60", "60");

        Fps() { super("bar_chart_3", "FPS", "Frames per second", true, 0.005f, 0.01f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            int fps = MinecraftClient.getCurrentFps();
            return one(look.at == 0 ? fps + " FPS" : look.at == 1 ? "FPS: " + fps : String.valueOf(fps));
        }
    }

    static final class Cps extends TextHud {
        private final Option.Choice buttons = choice("Buttons", "Both", "Left", "Right");

        Cps() { super("keyboard", "CPS", "Clicks per second, left and right", true, 0.005f, 0.06f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            int left = Clicks.LEFT.perSecond(), right = Clicks.RIGHT.perSecond();
            return one((buttons.at == 0 ? left + " | " + right : String.valueOf(buttons.at == 1 ? left : right)) + " CPS");
        }
    }

    static final class Ping extends TextHud {
        private final Option.Toggle graded = toggle("Color by ping", true);
        private int ping;

        Ping() { super("globe", "Ping", "Your ping, on servers", true, 0.005f, 0.11f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            PlayerListEntry me = mc.player == null || mc.getNetworkHandler() == null || mc.isInSingleplayer() ? null
                    : mc.getNetworkHandler().getPlayerListEntry(mc.player.getUuid());
            if (me == null && !sample) return none();
            ping = me == null ? 24 : me.getLatency();
            return one(ping + " ms");
        }

        @Override protected void draw(MinecraftClient mc, boolean sample) {
            box(0, 0, width, height);
            line(ping + " ms", 5, 3.5f, !graded.on ? ink() : ping < 80 ? 0xFF5CE08A : ping < 160 ? 0xFFFFD23F : 0xFFFF6B6B);
        }
    }

    static final class ComboHud extends TextHud {
        ComboHud() { super("swords", "Combo", "Hits in a row without being hit", true, 0.5f, 0.62f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            int count = sample ? Math.max(3, Combo.count()) : Combo.count();
            return count < 2 ? none() : one(count + " combo");
        }
    }

    static final class Reach extends TextHud {
        Reach() { super("swords", "Reach", "How far away your last hit was", true, 0.5f, 0.68f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            float reach = Combo.reach();
            if (reach < 0 && !sample) return none();
            return one(String.format(Locale.ROOT, "%.2f blocks", reach < 0 ? 2.94f : reach));
        }
    }

    static final class Coordinates extends TextHud {
        private final Option.Choice look = choice("Layout", "One line", "Lines");
        private final Option.Toggle biome = toggle("Biome", false);

        Coordinates() { super("map_pin", "Coordinates", "Where you are", true, 0.005f, 0.99f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            int x = mc.player == null ? 128 : floor(mc.player.x), y = mc.player == null ? 64 : floor(mc.player.y), z = mc.player == null ? -32 : floor(mc.player.z);
            List<String> out = new ArrayList<String>();
            if (look.at == 0) out.add("X " + x + "  Y " + y + "  Z " + z);
            else Collections.addAll(out, "X " + x, "Y " + y, "Z " + z);
            if (biome.on && mc.world != null && mc.player != null) out.add(mc.world.getBiome(new net.minecraft.util.math.BlockPos(x, y, z)).name);
            return out;
        }

        private static int floor(double v) { return (int) Math.floor(v); }
    }

    static final class Direction extends HudModule {
        private static final String[] WAYS = {"S", "SW", "W", "NW", "N", "NE", "E", "SE"};

        Direction() { super("compass", "Direction", "A compass strip", false, 0.5f, 0.01f); }

        @Override protected boolean measure(MinecraftClient mc, boolean sample) { width = 150; height = 18; return true; }

        @Override protected void draw(MinecraftClient mc, boolean sample) {
            box(0, 0, width, height);
            float yaw = mc.player == null ? 180f : mc.player.yaw;
            for (int i = 0; i < 24; i++) {
                float off = ((i * 15 - yaw) % 360 + 540) % 360 - 180, x = width / 2f + off * 0.9f;
                float near = 1f - Math.abs(x - width / 2f) / (width / 2f - 6f);
                if (near <= 0) continue;
                int see = Math.round(255 * Math.min(1f, near * 2f));
                if (i % 3 != 0) Draw.fill(x - 0.25f, 7, x + 0.25f, 11, Draw.alpha(ink(), see / 2));
                else {
                    String way = WAYS[i / 3];
                    Draw.centered(way, x, way.length() == 1 ? 4.5f : 5.5f, way.length() == 1 ? 1f : 0.75f, Draw.alpha("N".equals(way) ? Draw.accent() : ink(), see));
                }
            }
            Draw.pill(width / 2f - 4, 15, width / 2f + 4, 16.5f, Draw.accent());
        }
    }

    static final class Clock extends TextHud {
        private final Option.Choice look = choice("Format", "24 hours", "12 hours");
        private final Option.Toggle seconds = toggle("Seconds", false);

        Clock() { super("clock", "Clock", "The time where you live", false, 0.995f, 0.01f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            return one(new SimpleDateFormat((look.at == 0 ? "HH:mm" : "h:mm") + (seconds.on ? ":ss" : "") + (look.at == 0 ? "" : " a"), Locale.ENGLISH).format(new Date()));
        }
    }

    static final class Playtime extends TextHud {
        private final long began = System.currentTimeMillis();

        Playtime() { super("clock", "Playtime", "How long the game has been open", false, 0.995f, 0.06f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            long s = (System.currentTimeMillis() - began) / 1000;
            return one(String.format(Locale.ROOT, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60));
        }
    }

    static final class Server extends TextHud {
        Server() { super("globe", "Server address", "Which server you are on", false, 0.5f, 0.09f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            if (mc.getCurrentServerEntry() != null && !mc.isInSingleplayer()) return one(mc.getCurrentServerEntry().address);
            return sample ? one("play.example.net") : none();
        }
    }

    static final class Speed extends TextHud {
        Speed() { super("chevrons_right", "Speed", "How fast you move", false, 0.005f, 0.93f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            double dx = mc.player == null ? 0 : mc.player.x - mc.player.prevX, dz = mc.player == null ? 0 : mc.player.z - mc.player.prevZ;
            return one(String.format(Locale.ROOT, "%.1f m/s", Math.sqrt(dx * dx + dz * dz) * 20));
        }
    }

    static final class Memory extends TextHud {
        Memory() { super("layers", "Memory", "How much memory the game uses", false, 0.995f, 0.11f); }

        @Override protected List<String> lines(MinecraftClient mc, boolean sample) {
            Runtime r = Runtime.getRuntime();
            long used = (r.totalMemory() - r.freeMemory()) >> 20, most = r.maxMemory() >> 20;
            return one(used * 100 / most + "%  " + used + " MB");
        }
    }

    /** How many of something you carry, with its picture. */
    private abstract static class Counter extends HudModule {
        private int count;

        Counter(String icon, String name, String description, float fx, float fy) { super(icon, name, description, false, fx, fy); }

        abstract boolean counts(ItemStack stack);

        abstract ItemStack picture();

        @Override protected boolean measure(MinecraftClient mc, boolean sample) {
            count = 0;
            if (mc.player != null) for (ItemStack s : mc.player.inventory.main) if (s != null && counts(s)) count += s.count;
            if (count == 0 && sample) count = 12;
            width = 25 + (float) Math.ceil(Draw.width(String.valueOf(count)));
            height = 18;
            return count > 0;
        }

        @Override protected void draw(MinecraftClient mc, boolean sample) {
            box(0, 0, width, height);
            Draw.item(picture(), 2, 1);
            Draw.shadowed(String.valueOf(count), 20, 5.5f, 1f, ink());
        }
    }

    static final class Arrows extends Counter {
        private final ItemStack picture = new ItemStack(Items.ARROW);

        Arrows() { super("chevrons_right", "Arrow count", "Arrows left in your inventory", 0.62f, 0.99f); }

        @Override boolean counts(ItemStack s) { return s.getItem() == Items.ARROW; }
        @Override ItemStack picture() { return picture; }
    }

    static final class HealPotions extends Counter {
        private final ItemStack picture = new ItemStack(Items.POTION, 1, 16421);

        HealPotions() { super("heart", "Healing count", "Healing potions and soups left", 0.66f, 0.99f); }

        @Override boolean counts(ItemStack s) {
            Item item = s.getItem();
            // 5 in the lowest four bits is instant health, thrown or drunk.
            return item == Items.MUSHROOM_STEW || item == Items.POTION && (s.getData() & 15) == 5;
        }
        @Override ItemStack picture() { return picture; }
    }

    static final class Apples extends Counter {
        private final ItemStack picture = new ItemStack(Items.GOLDEN_APPLE);

        Apples() { super("heart", "Golden apple count", "Golden apples left", 0.7f, 0.99f); }

        @Override boolean counts(ItemStack s) { return s.getItem() == Items.GOLDEN_APPLE; }
        @Override ItemStack picture() { return picture; }
    }

    static final class Potions extends HudModule {
        private static final class Line { String name, time; int color; }

        private final Option.Toggle blink = toggle("Blink before the end", true);
        private final List<Line> lines = new ArrayList<Line>();
        private final List<Boolean> ending = new ArrayList<Boolean>();

        Potions() { super("sparkles", "Potion effects", "Active effects with their time", true, 0.995f, 0.3f); }

        private void add(String name, String time, int color, boolean soon) {
            Line line = new Line();
            line.name = name;
            line.time = time;
            line.color = color | 0xFF000000;
            lines.add(line);
            ending.add(soon);
        }

        @Override protected boolean measure(MinecraftClient mc, boolean sample) {
            lines.clear();
            ending.clear();
            if (mc.player != null) for (Object each : mc.player.getStatusEffectInstances()) {
                StatusEffectInstance effect = (StatusEffectInstance) each;
                String[] levels = {"", " II", " III", " IV", " V"};
                int level = effect.getAmplifier();
                add(I18n.translate(effect.getTranslationKey()) + (level < 5 && level >= 0 ? levels[level] : " " + (level + 1)), StatusEffect.getFormattedDuration(effect),
                        StatusEffect.STATUS_EFFECTS[effect.getEffectId()].getColor(), effect.getDuration() < 200);
            }
            if (lines.isEmpty() && sample) { add("Speed II", "1:30", 0x7CAFC6, false); add("Strength", "0:45", 0x932423, false); }
            float widest = 0;
            for (Line l : lines) widest = Math.max(widest, Math.max(Draw.width(l.name), Draw.width(l.time, 0.85f)));
            width = (float) Math.ceil(widest) + 16;
            height = lines.size() * 22 + 3;
            return !lines.isEmpty();
        }

        @Override protected void draw(MinecraftClient mc, boolean sample) {
            box(0, 0, width, height);
            for (int i = 0; i < lines.size(); i++) {
                Line l = lines.get(i);
                float y = 3 + i * 22;
                Draw.pill(4, y + 1, 6, y + 18, l.color);
                Draw.shadowed(l.name, 10, y + 1, 1f, ink());
                int see = blink.on && ending.get(i) && System.currentTimeMillis() / 400 % 2 == 0 ? 0x60 : 0xC0;
                Draw.shadowed(l.time, 10, y + 11, 0.85f, Draw.alpha(ink(), see));
            }
        }
    }

    static final class Armor extends HudModule {
        private final Option.Choice layout = choice("Layout", "Column", "Row");
        private final Option.Choice shows = choice("Durability", "Percent", "Number", "Off");
        private final Option.Toggle hand = toggle("Held item", true);
        private final List<ItemStack> items = new ArrayList<ItemStack>();

        Armor() { super("shield", "Armor status", "Your armor and held item with what is left", true, 0.995f, 0.95f); }

        @Override protected boolean measure(MinecraftClient mc, boolean sample) {
            items.clear();
            if (mc.player != null) {
                for (int i = 3; i >= 0; i--) if (mc.player.inventory.armor[i] != null) items.add(mc.player.inventory.armor[i]);
                if (hand.on && mc.player.inventory.getMainHandStack() != null) items.add(mc.player.inventory.getMainHandStack());
            }
            if (items.isEmpty() && sample) Collections.addAll(items, new ItemStack(Items.DIAMOND_HELMET), new ItemStack(Items.DIAMOND_CHESTPLATE), new ItemStack(Items.DIAMOND_SWORD));
            boolean words = shows.at != 2;
            if (layout.at == 0) { width = words ? 46 : 20; height = items.size() * 17 + 3; }
            else { width = items.size() * (words ? 26 : 18) + 2; height = words ? 28 : 20; }
            return !items.isEmpty();
        }

        @Override protected void draw(MinecraftClient mc, boolean sample) {
            box(0, 0, width, height);
            for (int i = 0; i < items.size(); i++) {
                ItemStack stack = items.get(i);
                boolean row = layout.at == 1;
                int cell = shows.at != 2 ? 26 : 18;
                float x = row ? 1 + i * cell + (cell - 16) / 2f : 2, y = row ? 2 : 2 + i * 17;
                Draw.item(stack, x, y);
                if (shows.at == 2) continue;
                String label = "";
                int color = ink();
                if (stack.isDamageable()) {
                    int left = stack.getMaxDamage() - stack.getDamage();
                    float part = left / (float) stack.getMaxDamage();
                    label = shows.at == 0 ? Math.round(part * 100) + "%" : String.valueOf(left);
                    if (part < 0.5f) color = Draw.blend(0xFFFF6B6B, 0xFFFFD23F, part * 2f);
                } else if (stack.count > 1) label = String.valueOf(stack.count);
                if (row) Draw.shadowed(label, x + 8 - Draw.width(label, 0.75f) / 2f, 19, 0.75f, color);
                else Draw.shadowed(label, 20, y + 4.5f, 0.9f, color);
            }
        }
    }

    static final class Keystrokes extends HudModule {
        private final Option.Toggle mouse = toggle("Mouse buttons", true);
        private final Option.Toggle clicks = toggle("Clicks per second", true);
        private final Option.Toggle space = toggle("Space bar", true);
        private final Option.Toggle accent = toggle("Pressed in the accent", true);
        private final float[] lit = new float[7];
        private long last;

        Keystrokes() { super("keyboard", "Keystrokes", "WASD, mouse and space", true, 0.005f, 0.32f); }

        @Override protected boolean measure(MinecraftClient mc, boolean sample) {
            width = 64;
            height = 42 + (mouse.on ? 22 : 0) + (space.on ? 14 : 0);
            return true;
        }

        @Override protected void draw(MinecraftClient mc, boolean sample) {
            long now = System.nanoTime();
            float dt = Math.min(0.1f, (now - last) / 1e9f);
            last = now;
            key(0, mc.options.forwardKey, 22, 0, 20, 20, null, null, dt);
            key(1, mc.options.leftKey, 0, 22, 20, 20, null, null, dt);
            key(2, mc.options.backKey, 22, 22, 20, 20, null, null, dt);
            key(3, mc.options.rightKey, 44, 22, 20, 20, null, null, dt);
            float y = 44;
            if (mouse.on) {
                key(4, mc.options.attackKey, 0, y, 31, 20, "LMB", clicks.on ? Clicks.LEFT.perSecond() + " CPS" : null, dt);
                key(5, mc.options.useKey, 33, y, 31, 20, "RMB", clicks.on ? Clicks.RIGHT.perSecond() + " CPS" : null, dt);
                y += 22;
            }
            if (space.on) key(6, mc.options.jumpKey, 0, y, 64, 12, "", null, dt);
        }

        private void key(int i, KeyBinding key, float x, float y, float w, float h, String label, String below, float dt) {
            lit[i] = Draw.approach(lit[i], key.isPressed() ? 1f : 0f, dt, 28f);
            int full = accent.on ? Draw.accent() : 0xFFF4F3F5, rest = Math.round(dark.value * 2.55f) << 24 | 0x0A0709;
            if (background.on || lit[i] > 0) Draw.round(x, y, x + w, y + h, corners.value, Draw.blend(background.on ? rest : full & 0xFFFFFF, Draw.alpha(full, 0xE6), lit[i]));
            int ink = Draw.blend(ink(), Draw.onAccent(full), lit[i]);
            if (label == null) {
                int code = key.getCode();
                String name = code > 0 ? Keyboard.getKeyName(code) : "M" + (code + 101);
                label = name == null ? "?" : name.length() > 4 ? name.substring(0, 4) : name;
            }
            float cx = x + w / 2f, cy = y + h / 2f;
            if (label.isEmpty()) Draw.pill(cx - 11, cy - 0.75f, cx + 11, cy + 0.75f, ink);
            else if (below == null) Draw.centered(label, cx, cy - 3.7f, 1f, ink);
            else {
                Draw.centered(label, cx, cy - 7f, 0.9f, ink);
                Draw.centered(below, cx, cy + 2f, 0.65f, Draw.alpha(ink, 0xC0));
            }
        }
    }
}
