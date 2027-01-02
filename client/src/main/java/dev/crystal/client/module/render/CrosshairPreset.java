package dev.crystal.client.module.render;

import dev.crystal.client.gui.FineShape;
import java.util.LinkedHashMap;
import java.util.Map;

/** The ready-made crosshairs: fine ones, unlike the shapes made of Minecraft's big pixels. */
public record CrosshairPreset(int arm, int gap, boolean dot, boolean top, Extra extra) {

    public enum Extra { NONE, RING, DIAMOND, CORNERS, CHEVRON, DIAGONAL, BLOSSOM, SIDES }

    public static final Map<String, CrosshairPreset> ALL = new LinkedHashMap<>();
    static {
        ALL.put("Fein", new CrosshairPreset(4, 2, false, true, Extra.NONE));
        ALL.put("Mini", new CrosshairPreset(2, 1, false, true, Extra.NONE));
        ALL.put("Punkt", new CrosshairPreset(0, 0, true, true, Extra.NONE));
        ALL.put("Fein mit Punkt", new CrosshairPreset(4, 3, true, true, Extra.NONE));
        ALL.put("T-Form", new CrosshairPreset(5, 2, false, false, Extra.NONE));
        ALL.put("Weit", new CrosshairPreset(6, 6, true, true, Extra.NONE));
        ALL.put("Ring", new CrosshairPreset(0, 6, true, true, Extra.RING));
        ALL.put("Visier", new CrosshairPreset(4, 7, true, true, Extra.RING));
        ALL.put("Raute", new CrosshairPreset(0, 6, true, true, Extra.DIAMOND));
        ALL.put("Ecken", new CrosshairPreset(0, 6, true, true, Extra.CORNERS));
        ALL.put("Pfeilspitze", new CrosshairPreset(0, 0, false, true, Extra.CHEVRON));
        ALL.put("Schräg", new CrosshairPreset(4, 2, true, true, Extra.DIAGONAL));
        ALL.put("Seiten", new CrosshairPreset(0, 6, true, true, Extra.SIDES));
        ALL.put("Blüte", new CrosshairPreset(0, 0, false, true, Extra.BLOSSOM));
    }

    /** Which squares belong to it, 1 for the shape and 2 for the rim around it. */
    byte[] squares(int longer, int wider, int thick) {
        byte[] out = new byte[FineShape.SIZE * FineShape.SIZE];
        int half = thick / 2, other = thick - 1 - half, far = gap + wider;
        for (int y = 0; y < FineShape.SIZE; y++) for (int x = 0; x < FineShape.SIZE; x++) {
            int dx = x - FineShape.MIDDLE, dy = y - FineShape.MIDDLE, ax = Math.abs(dx), ay = Math.abs(dy);
            boolean acrossX = dx >= -half && dx <= other, acrossY = dy >= -half && dy <= other;
            boolean on = dot && acrossX && acrossY;
            if (arm > 0 && extra != Extra.DIAGONAL) {
                int end = far + arm + longer;
                on |= acrossY && ax > far && ax <= end || acrossX && ay > far && ay <= end && (top || dy > 0);
            }
            double round = Math.sqrt(dx * dx + dy * dy);
            on |= switch (extra) {
                case NONE -> false;
                case RING -> round > far - 0.5 && round < far + thick - 0.4;
                case DIAMOND -> ax + ay >= far + longer && ax + ay < far + longer + thick;
                case CORNERS -> {
                    int edge = far + longer, most = Math.max(ax, ay);
                    yield most >= edge && most < edge + thick && Math.min(ax, ay) >= edge - 2 - longer / 2;
                }
                case CHEVRON -> dy >= 0 && dy <= 5 + longer && dy >= ax && dy < ax + thick + 1;
                case DIAGONAL -> ax > far && ax <= far + arm + longer && Math.abs(ax - ay) < thick;
                case SIDES -> round > far - 0.5 && round < far + thick - 0.4 && ax > ay * 1.3;
                case BLOSSOM -> {
                    // Five petals around an open middle.
                    double turn = Math.atan2(dx, -dy) * 5 / (Math.PI * 2), part = Math.abs(turn - Math.rint(turn)) * 2;
                    double rim = 4.2 + wider + longer * 0.5 + 2.2 * Math.sqrt(1 - part * part);
                    yield round > rim - thick - 0.2 && round <= rim || round < 0.9;
                }
            };
            if (on) out[y * FineShape.SIZE + x] = 1;
        }
        for (int y = 0; y < FineShape.SIZE; y++) for (int x = 0; x < FineShape.SIZE; x++) {
            if (out[y * FineShape.SIZE + x] != 0) continue;
            for (int ny = Math.max(0, y - 1); ny <= Math.min(FineShape.SIZE - 1, y + 1); ny++)
                for (int nx = Math.max(0, x - 1); nx <= Math.min(FineShape.SIZE - 1, x + 1); nx++)
                    if (out[ny * FineShape.SIZE + nx] == 1) out[y * FineShape.SIZE + x] = 2;
        }
        return out;
    }
}
