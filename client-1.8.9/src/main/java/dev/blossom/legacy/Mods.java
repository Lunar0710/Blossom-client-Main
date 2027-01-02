package dev.blossom.legacy;

import org.lwjgl.input.Keyboard;

/** The modules that change how the game looks or plays; what they do sits in the mixins. */
public final class Mods {
    private Mods() { }

    public static final class Client extends Module {
        public final Option.Tint accent = tint("Accent", 0xFF4FA3);
        public final Option.Toggle mainMenu = toggle("Blossom main menu", true);
        public final Option.Toggle pauseMenu = toggle("Blossom pause menu", true);
        public final Option.Toggle buttons = toggle("Blossom buttons", true);
        public final Option.Toggle petals = toggle("Falling petals", true);
        public final Option.Key menuKey = add(new Option.Key("Menu key", Keyboard.KEY_RSHIFT));

        Client() { super(Category.UTILITY, "settings", "Client", "Colors, menus and keys of Blossom itself", true); }
    }

    public static final class Sprint extends Module {
        Sprint() { super(Category.COMBAT, "chevrons_right", "Toggle sprint", "Always sprint while you walk forward", true); }
    }

    public static final class Sneak extends Module {
        public final Option.Key key = add(new Option.Key("Key", Keyboard.KEY_NONE));
        public boolean down;

        Sneak() { super(Category.COMBAT, "lock", "Toggle sneak", "Press the key once to stay sneaking", false); }
    }

    public static final class Zoom extends Module {
        public final Option.Key key = add(new Option.Key("Key", Keyboard.KEY_C));
        public final Option.Slider factor = slider("Zoom", 2f, 10f, 0.5f, 4f, "x");
        public final Option.Toggle scroll = toggle("Mouse wheel zooms on", true);
        public final Option.Toggle smooth = toggle("Glide in and out", true);
        public final Option.Toggle steady = toggle("Smooth camera", false);

        Zoom() { super(Category.VISUAL, "zoom_in", "Zoom", "Hold the key to look closer", true); }
    }

    public static final class Fullbright extends Module {
        Fullbright() { super(Category.VISUAL, "lightbulb", "Fullbright", "Caves and nights as bright as day", false); }
    }

    public static final class HurtCam extends Module {
        public final Option.Slider strength = slider("Shake", 0f, 100f, 5f, 0f, "%");

        HurtCam() { super(Category.COMBAT, "eye", "Hurt shake", "How much the view shakes when you get hit", false); }
    }

    public static final class Crosshair extends Module {
        public final Option.Choice shape = choice("Shape", "Cross", "Dot", "Circle", "T");
        public final Option.Tint color = tint("Color", 0xFFFFFF);
        public final Option.Tint target = tint("Color on players", 0xE5333F);
        public final Option.Toggle marks = toggle("Changes on players", true);
        public final Option.Slider length = slider("Length", 1f, 12f, 0.5f, 4f, "");
        public final Option.Slider gap = slider("Gap", 0f, 8f, 0.5f, 1.5f, "");
        public final Option.Slider width = slider("Thickness", 0.5f, 4f, 0.5f, 1f, "");
        public final Option.Toggle dot = toggle("Dot in the middle", false);
        public final Option.Toggle edge = toggle("Dark edge", true);

        Crosshair() { super(Category.COMBAT, "crosshair", "Crosshair", "Your own crosshair", false); }

        void draw(float cx, float cy, boolean onPlayer) {
            int ink = 0xFF000000 | (onPlayer && marks.on ? target.value : color.value);
            if (edge.on) shape(cx, cy, 0.5f, 0x90000000);
            shape(cx, cy, 0f, ink);
        }

        private void shape(float cx, float cy, float more, int ink) {
            float w = width.value / 2f, l = length.value, g = gap.value;
            if (shape.at == 1 || dot.on) Draw.circle(cx, cy, (shape.at == 1 ? Math.max(1f, l / 3f) : Math.max(0.75f, w)) + more, ink);
            if (shape.at == 1) return;
            if (shape.at == 2) {
                float r = g + l, t = width.value;
                if (more == 0f) Draw.outline(cx - r, cy - r, cx + r, cy + r, r, t, ink);
                else Draw.outline(cx - r - more, cy - r - more, cx + r + more, cy + r + more, r + more, t + 2 * more, ink);
                return;
            }
            Draw.fill(cx - g - l - more, cy - w - more, cx - g + more, cy + w + more, ink);
            Draw.fill(cx + g - more, cy - w - more, cx + g + l + more, cy + w + more, ink);
            Draw.fill(cx - w - more, cy + g - more, cx + w + more, cy + g + l + more, ink);
            if (shape.at == 0) Draw.fill(cx - w - more, cy - g - l - more, cx + w + more, cy - g + more, ink);
        }
    }

    public static final class Outline extends Module {
        public final Option.Tint color = tint("Color", 0xFF4FA3);
        public final Option.Slider strength = slider("Strength", 10f, 100f, 5f, 100f, "%");
        public final Option.Slider width = slider("Line width", 1f, 8f, 0.5f, 2.5f, "");

        Outline() { super(Category.VISUAL, "box", "Block outline", "Color and width of the line around blocks", false); }
    }

    public static final class Time extends Module {
        public final Option.Slider hour = slider("Hour", 0f, 24f, 0.5f, 12f, "h");

        Time() { super(Category.VISUAL, "sun", "Time changer", "The time of day only you see", false); }

        /** How far the sun has turned; the game's own formula. */
        public float angle() {
            float day = (hour.value * 1000f - 6000f + 24000f) % 24000f / 24000f - 0.25f;
            if (day < 0) day += 1f;
            float round = 1f - (float) ((Math.cos(day * Math.PI) + 1.0) / 2.0);
            return day + (round - day) / 3f;
        }
    }

    public static final class Weather extends Module {
        Weather() { super(Category.VISUAL, "sun", "Clear weather", "No rain and no thunder on your screen", false); }
    }

    public static final class Fov extends Module {
        public final Option.Toggle bow = toggle("Keep bow zoom", true);

        Fov() { super(Category.COMBAT, "eye", "Steady view", "Speed and sprinting no longer change your field of view", false); }
    }

    public static final class OldAnimations extends Module {
        public final Option.Toggle block = toggle("Block hitting", true);
        public final Option.Toggle eat = toggle("Eating and drinking", true);
        public final Option.Toggle bow = toggle("Bow", true);
        public final Option.Toggle dig = toggle("Swing at blocks while using", true);

        OldAnimations() { super(Category.COMBAT, "swords", "1.7 animations", "The sword swings while you block, as in 1.7", true); }
    }

    public static final class HitColor extends Module {
        public final Option.Tint color = tint("Color", 0xFF4FA3);
        public final Option.Slider strength = slider("Strength", 0f, 100f, 5f, 40f, "%");

        HitColor() { super(Category.COMBAT, "heart", "Hit color", "The color players turn when they are hit", false); }
    }

    public static final class LowFire extends Module {
        public final Option.Slider lower = slider("Lower by", 0f, 100f, 5f, 45f, "%");

        LowFire() { super(Category.COMBAT, "sun", "Low fire", "Fire covers less of your view", true); }
    }

    public static final class Turbo extends Module {
        public final Option.Toggle faces = toggle("Leave out faces that point away", true);
        public final Option.Toggle fog = toggle("Leave out what the fog hides", true);

        Turbo() { super(Category.UTILITY, "chevrons_right", "Turbo", "More FPS: draws the world in a few big pieces instead of thousands of small ones", true); }
    }

    public static final class Cosmetics extends Module {
        public final Option.Toggle cape = toggle("Cape", true);
        public final Option.Toggle head = toggle("Hats and masks", true);
        public final Option.Toggle back = toggle("Wings and backpacks", true);
        public final Option.Toggle aura = toggle("Aura", true);
        public final Option.Toggle pet = toggle("Pet", true);

        Cosmetics() { super(Category.VISUAL, "shirt", "Cosmetics", "What you put on in the launcher", true); }
    }

    public static final class Emotes extends Module {
        public final Option.Key key = add(new Option.Key("Key", Keyboard.KEY_B));
        public final Option.Toggle camera = toggle("Show yourself while it plays", true);
        public final Option.Toggle particles = toggle("Particles", true);

        Emotes() { super(Category.UTILITY, "sparkles", "Emotes", "Press the key and pick one, press it again to stop", true); }
    }

    public static final class MotionBlur extends Module {
        public final Option.Choice kind = choice("Kind", "1", "2", "3");
        public final Option.Slider strength = slider("Strength", 10f, 90f, 5f, 50f, "%");

        MotionBlur() { super(Category.VISUAL, "chevrons_right", "Motion blur", "1 is the original, 2 follows the camera, 3 comes with speed", false); }
    }

    public static final class Skies extends Module {
        private static final String[] NAMES = {"Northern lights", "Pink northern lights", "Galaxy", "Dusk", "Cinema clouds", "Glass sky", "Thunderstorm", "Pink clouds",
                "Blue clouds", "Golden hour", "Giant moon", "Blood moon", "Ringed planet", "Mountains", "Shooting stars", "Black hole"};
        /** Number in world.fsh and the two colours, as in the big client's SkyStyle. */
        private static final int[][] LOOKS = {{1, 0x1AFF73, 0x3380FF}, {1, 0xFF408C, 0x9933FF}, {2, 0x6B1FBF, 0xFF59BF}, {3, 0x5C33BF, 0xFF808C}, {4, 0x1F57D9, 0xBFE0FF},
                {5, 0x731ACC, 0xE666FF}, {7, 0x1C212E, 0x5C6375}, {8, 0x5B3FC4, 0xFF8FC8}, {8, 0x1E63E0, 0xA9DBFF}, {8, 0x7A4BB8, 0xFFA45C}, {9, 0x1B3C8F, 0xA8CCFF},
                {9, 0x7A0F1E, 0xFF5A4A}, {10, 0x4A2BB8, 0xFFA36B}, {11, 0x3A2A86, 0xFF8E7A}, {12, 0x3B1E9E, 0xC58BFF}, {13, 0x5B2BD0, 0xFF8A3C}};

        public final Option.Choice look = choice("Sky", NAMES);
        public final Option.Toggle own = toggle("My own colors", false);
        public final Option.Tint one = tint("First color", 0x7A3CFF);
        public final Option.Tint two = tint("Second color", 0xFF4FA3);
        public final Option.Slider speed = slider("Speed", 0f, 300f, 10f, 100f, "%");
        public final Option.Slider flashes = slider("Lightning", 0f, 100f, 5f, 60f, "%");
        public final Option.Toggle clouds = toggle("Hide the game's clouds", true);
        public final Option.Toggle haze = toggle("Haze in the sky's colors", true);
        public final Option.Toggle fine = toggle("Finer (costs FPS)", false);

        Skies() { super(Category.VISUAL, "globe", "Skies", "Whole painted skies instead of the game's", false); }

        int number() { return LOOKS[look.at][0]; }
        int first() { return 0xFF000000 | (own.on ? one.value : LOOKS[look.at][1]); }
        int second() { return 0xFF000000 | (own.on ? two.value : LOOKS[look.at][2]); }
        /** How bright the haze is: at night less than under clouds in the sun. */
        float dark() { int n = number(); return n == 4 || n == 7 || n == 8 ? 0.85f : n == 3 || n == 11 ? 0.55f : 0.3f; }
    }

    public static final class Scoreboard extends HudModule {
        public final Option.Toggle numbers = toggle("Red numbers", false);
        public final Option.Toggle hide = toggle("Hide it", false);

        Scoreboard() {
            super("layers", "Scoreboard", "The server's scoreboard in Blossom's look", true, 1f, 0.45f);
        }

        private net.minecraft.scoreboard.ScoreboardObjective objective;
        private final java.util.List<String[]> rows = new java.util.ArrayList<String[]>();
        private String title = "";
        private long seen;

        /** The game was about to draw this one. */
        public void show(net.minecraft.scoreboard.ScoreboardObjective it) { objective = it; seen = System.nanoTime(); }

        @Override protected boolean measure(net.minecraft.client.MinecraftClient mc, boolean sample) {
            rows.clear();
            boolean fresh = objective != null && System.nanoTime() - seen < 500_000_000L;
            if (!sample && (hide.on || !fresh)) return false;
            if (fresh) {
                title = objective.getDisplayName();
                net.minecraft.scoreboard.Scoreboard board = objective.getScoreboard();
                java.util.List<net.minecraft.scoreboard.ScoreboardPlayerScore> all = new java.util.ArrayList<net.minecraft.scoreboard.ScoreboardPlayerScore>();
                for (Object each : board.getAllPlayerScores(objective)) {
                    net.minecraft.scoreboard.ScoreboardPlayerScore score = (net.minecraft.scoreboard.ScoreboardPlayerScore) each;
                    if (score.getPlayerName() != null && !score.getPlayerName().startsWith("#")) all.add(score);
                }
                // Lowest first; the game shows the top fifteen.
                for (int i = all.size() - 1; i >= Math.max(0, all.size() - 15); i--) {
                    net.minecraft.scoreboard.ScoreboardPlayerScore score = all.get(i);
                    rows.add(new String[]{net.minecraft.scoreboard.Team.decorateName(board.getPlayerTeam(score.getPlayerName()), score.getPlayerName()), String.valueOf(score.getScore())});
                }
            } else {
                title = "\u00a7dSCOREBOARD";
                rows.add(new String[]{"Kills: \u00a7a4", "3"});
                rows.add(new String[]{"Map: \u00a7eGarden", "2"});
                rows.add(new String[]{"play.example.net", "1"});
            }
            float widest = Draw.width(title);
            for (String[] row : rows) widest = Math.max(widest, Draw.width(row[0]) + (numbers.on ? Draw.width(row[1]) + 8 : 0));
            width = (float) Math.ceil(widest) + 12;
            height = 17 + rows.size() * 10 + 2;
            return !rows.isEmpty();
        }

        @Override protected void draw(net.minecraft.client.MinecraftClient mc, boolean sample) {
            box(0, 0, width, height);
            Draw.shadowed(title, (width - Draw.width(title)) / 2f, 3.5f, 1f, ink());
            Draw.fill(6, 13.5f, width - 6, 14, 0x24FFFFFF);
            for (int i = 0; i < rows.size(); i++) {
                String[] row = rows.get(i);
                Draw.shadowed(row[0], 6, 17 + i * 10, 1f, ink());
                if (numbers.on) Draw.shadowed(row[1], width - 6 - Draw.width(row[1]), 17 + i * 10, 1f, 0xFFFF6B6B);
            }
        }
    }
}
