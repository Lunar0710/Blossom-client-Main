package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Colours that run into each other over a box: up to three, or a ready set, in several directions, still or moving. */
public class Gradient {

    /** The colour at a place in the box, each from 0 to 1. Taken once a frame, so it holds still while drawing. */
    public interface Shade { int at(double x, double y, double z); }

    private static final String DOWN = "Oben nach unten", ACROSS = "Schräg", AROUND = "Rundherum", PULSE = "Alles wechselt";
    private static final String OWN = "Eigene Farben";
    private static final Map<String, int[]> SETS = new LinkedHashMap<>();
    static {
        SETS.put(OWN, new int[0]);
        SETS.put("Kirschblüte", new int[]{0xFFFFD6E8, 0xFFFF4FAB, 0xFF8B3DFF});
        SETS.put("Abendrot", new int[]{0xFFFFD166, 0xFFFF5E62, 0xFF6A3093});
        SETS.put("Ozean", new int[]{0xFF7FFFE1, 0xFF1FA2FF, 0xFF1B3FD8});
        SETS.put("Lava", new int[]{0xFFFFE259, 0xFFFF6A00, 0xFFC4001D});
        SETS.put("Polarlicht", new int[]{0xFF5CFFB0, 0xFF2DD4BF, 0xFFA06BFF});
        SETS.put("Galaxie", new int[]{0xFF5B8CFF, 0xFFB14BFF, 0xFFFF6FD8});
        SETS.put("Gift", new int[]{0xFFE9FF70, 0xFF57E32C, 0xFF0B8457});
        SETS.put("Gold", new int[]{0xFFFFF3B0, 0xFFFFC93C, 0xFFD98200});
    }

    private final int firstDefault, secondDefault;
    private int first, second, third = 0xFF34D399;
    private boolean on = true, three = false, moving = false;
    private String set = OWN, way = DOWN;
    private float speed = 3f;

    public Gradient(int first, int second) {
        this.first = firstDefault = first;
        this.second = secondDefault = second;
    }

    public int first() { return SETS.get(set).length > 0 ? SETS.get(set)[0] : first; }

    /** Everything in the one colour that was picked, as it was before there were gradients. */
    public void turnOff() { on = false; }

    private int[] stops() {
        int[] ready = SETS.get(set);
        return ready.length > 0 ? ready : three ? new int[]{first, second, third} : new int[]{first, second};
    }

    private boolean runs() { return moving || PULSE.equals(way); }

    /** Into how many pieces an edge is cut for the colours to come out right. */
    public int steps(boolean rainbow) {
        if (!on || PULSE.equals(way)) return 1;
        return DOWN.equals(way) && !moving && (rainbow || stops().length == 2) ? 1 : 8;
    }

    /** {@code rainbowSpeed} above 0 takes the rainbow instead of the colours. */
    public Shade shade(float alpha, float rainbowSpeed) {
        if (!on) {
            int c = ColorUtil.withAlphaPercent(rainbowSpeed > 0 ? ColorUtil.rainbow(rainbowSpeed) : first(), alpha);
            return (x, y, z) -> c;
        }
        double round = 12000 / speed, phase = runs() ? System.currentTimeMillis() % (long) round / round : 0;
        int[] stops = stops();
        String way = this.way;
        // Running ones, and those that go around, end where they began.
        boolean closed = runs() || AROUND.equals(way);
        float hue = rainbowSpeed > 0 ? ColorUtil.rainbowAt(rainbowSpeed) : 0f;
        return (x, y, z) -> {
            double t = switch (way) {
                case ACROSS -> (x + 1 - y + z) / 3;
                case AROUND -> Math.atan2(z - 0.5, x - 0.5) / (Math.PI * 2) + 0.5;
                case PULSE -> 0;
                default -> 1 - y;
            };
            int c = rainbowSpeed > 0 ? 0xFF000000 | ColorUtil.hsbToRgb((float) (hue + t * (AROUND.equals(way) ? 1 : 0.25)), 0.85f, 1f) : along(stops, t - phase, closed);
            return ColorUtil.withAlphaPercent(c, alpha);
        };
    }

    /** The colour at a part of the way through the stops; a closed way leads from the last back to the first. */
    static int along(int[] stops, double t, boolean closed) {
        if (closed) t -= Math.floor(t);
        else t = Math.max(0, Math.min(1, t));
        double at = t * (closed ? stops.length : stops.length - 1);
        int i = Math.min((int) at, closed ? stops.length - 1 : stops.length - 2);
        return ColorUtil.mix(stops[i], stops[(i + 1) % stops.length], (float) (at - i));
    }

    public ColorSetting color() { return new ColorSetting("Color", () -> first, v -> first = v, firstDefault); }

    /** What belongs under the first colour. */
    public List<Setting<?>> settings() {
        return List.of(
                new BooleanSetting("Verlauf", () -> on, v -> on = v, true),
                new EnumSetting("Farbsatz", () -> set, v -> { if (SETS.containsKey(v)) set = v; }, List.copyOf(SETS.keySet())),
                new ColorSetting("Zweite Farbe", () -> second, v -> second = v, secondDefault),
                new BooleanSetting("Drei Farben", () -> three, v -> three = v, false),
                new ColorSetting("Dritte Farbe", () -> third, v -> third = v, 0xFF34D399),
                new EnumSetting("Richtung", () -> way, v -> way = v, List.of(DOWN, ACROSS, AROUND, PULSE)),
                new BooleanSetting("Verlauf wandert", () -> moving, v -> moving = v, false),
                new SliderSetting("Verlauf-Tempo", () -> speed, v -> speed = v, 1f, 12f, 1f, 0)
        );
    }
}
