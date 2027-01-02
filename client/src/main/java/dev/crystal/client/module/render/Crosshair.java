package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.HiddenTextSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.util.ColorUtil;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;

import java.util.List;

/** Drawing happens in {@link dev.crystal.client.mixin.MixinInGameHud}; this holds the style. */
public class Crosshair extends Module {

    private int color = 0xFFFFFFFF;
    private float size = 5f;
    private float thickness = 1f;
    private boolean dot = false;
    private String shape = SHAPE_CROSS;
    private boolean chroma = false;
    private float opacity = 100f;
    private float gap = 0f;
    private boolean outline = false;
    private boolean onEntity = true;
    private int entityColor = 0xFFFF4040, friendColor = 0xFF3DDC6B, mobColor = 0xFFFFB84D;
    private boolean onMobs = false, onFriends = true, spread = false;

    /** How far the colour has gone over to the one for what is aimed at, and which one that is. */
    private float aimed = 0f, open = 0f;
    private int aimColor = entityColor;
    private long lastFrame;

    private byte[] squares;
    private String squaresOf = "";

    public static final String SHAPE_CROSS = "Cross";
    public static final String SHAPE_GAP = "Gap Cross";
    public static final String SHAPE_CIRCLE = "Circle";
    public static final String SHAPE_X = "X";
    public static final String SHAPE_BRACKETS = "Brackets";
    public static final String SHAPE_CUSTOM = "Custom";

    /** The pixel editor's canvas is GRID x GRID pixels, centred on the screen centre. */
    public static final int GRID = 15;

    /** Painted pixels of the Custom shape, row by row, '1' = on. Starts as a small plus. */
    private String pixels = defaultPixels();

    public Crosshair() {
        super("Crosshair", "Dein eigenes Fadenkreuz statt dem von Minecraft", ModuleCategory.RENDER);
    }

    public int getColor() {
        return ColorUtil.withAlphaPercent(chroma ? ColorUtil.rainbow(1.5f) : color, opacity);
    }
    public float getSize() { return size; }
    public float getThickness() { return thickness; }
    public boolean isDot() { return dot; }

    /** One of the ready-made ones; with its own size again, so it looks as in the gallery. */
    public void usePreset(String name) {
        if (!CrosshairPreset.ALL.containsKey(name)) return;
        shape = name; dot = false; size = 5f; thickness = 1f; gap = 0f;
    }

    private static List<String> shapes() {
        List<String> all = new java.util.ArrayList<>(List.of(SHAPE_CROSS, SHAPE_CUSTOM, SHAPE_GAP, SHAPE_CIRCLE, SHAPE_X, SHAPE_BRACKETS));
        all.addAll(CrosshairPreset.ALL.keySet());
        return all;
    }

    public String getShape() {
        return shape;
    }

    public boolean isPixel(int x, int y) {
        int i = y * GRID + x;
        return i >= 0 && i < pixels.length() && pixels.charAt(i) == '1';
    }

    public void setPixel(int x, int y, boolean on) {
        if (x < 0 || y < 0 || x >= GRID || y >= GRID) return;
        StringBuilder sb = new StringBuilder(normalized(pixels));
        sb.setCharAt(y * GRID + x, on ? '1' : '0');
        pixels = sb.toString();
    }

    public void setPixels(String value) { pixels = normalized(value); }
    public String getPixels() { return normalized(pixels); }

    /** Switches to the Custom shape; used when the editor saves. */
    public void useCustomShape() { shape = SHAPE_CUSTOM; dot = false; }

    private static String normalized(String value) {
        StringBuilder sb = new StringBuilder(GRID * GRID);
        for (int i = 0; i < GRID * GRID; i++) sb.append(value != null && i < value.length() && value.charAt(i) == '1' ? '1' : '0');
        return sb.toString();
    }

    public static String defaultPixels() {
        StringBuilder sb = new StringBuilder();
        int c = GRID / 2;
        for (int y = 0; y < GRID; y++) for (int x = 0; x < GRID; x++) {
            boolean arm = (x == c && Math.abs(y - c) >= 2 && Math.abs(y - c) <= 4) || (y == c && Math.abs(x - c) >= 2 && Math.abs(x - c) <= 4);
            sb.append(arm || (x == c && y == c) ? '1' : '0');
        }
        return sb.toString();
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ButtonSetting("Vorlagen", () -> "Alle ansehen", () ->
                        net.minecraft.client.Minecraft.getInstance().setScreen(new dev.crystal.client.gui.CrosshairGalleryScreen(this))),
                new ColorSetting("Color", () -> color, v -> color = v, 0xFFFFFFFF),
                new SliderSetting("Size", () -> size, v -> size = v, 2f, 12f, 1f, 0),
                new SliderSetting("Thickness", () -> thickness, v -> thickness = v, 1f, 4f, 1f, 0),
                new SliderSetting("Lücke", () -> gap, v -> gap = v, 0f, 8f, 1f, 0),
                new SliderSetting("Opacity", () -> opacity, v -> opacity = v, 10f, 100f, 5f, 0),
                new BooleanSetting("Schwarzer Rand", () -> outline, v -> outline = v, false),
                new BooleanSetting("Andere Farbe auf Gegnern", () -> onEntity, v -> onEntity = v, true),
                new ColorSetting("Farbe auf Gegnern", () -> entityColor, v -> entityColor = v, 0xFFFF4040),
                new BooleanSetting("Freunde extra", () -> onFriends, v -> onFriends = v, true),
                new ColorSetting("Farbe auf Freunden", () -> friendColor, v -> friendColor = v, 0xFF3DDC6B),
                new BooleanSetting("Auch auf Tieren und Monstern", () -> onMobs, v -> onMobs = v, false),
                new ColorSetting("Farbe auf Tieren und Monstern", () -> mobColor, v -> mobColor = v, 0xFFFFB84D),
                new BooleanSetting("Geht beim Laufen auf", () -> spread, v -> spread = v, false),
                new BooleanSetting("Dot Style", () -> dot, v -> dot = v, false),
                new EnumSetting("Shape", () -> shape, v -> shape = v, shapes()),
                new ButtonSetting("Eigenes Fadenkreuz", () -> "Editor öffnen", () ->
                        net.minecraft.client.Minecraft.getInstance().setScreen(new dev.crystal.client.gui.CrosshairEditorScreen(this))),
                new BooleanSetting("Chroma", () -> chroma, v -> chroma = v, false),
                new HiddenTextSetting("Pixels", () -> pixels, v -> pixels = normalized(v))
        );
    }

    /** Draws the crosshair centred on (cx, cy): in-game by MixinInGameHud and in the menu's live preview. */
    public void draw(net.minecraft.client.gui.GuiGraphics context, int cx, int cy) {
        draw(context, cx, cy, getColor());
    }

    /** The colour for what could be hit right now, 0 for none. */
    private int target() {
        if (!onEntity || !(net.minecraft.client.Minecraft.getInstance().hitResult instanceof net.minecraft.world.phys.EntityHitResult hit)) return 0;
        var entity = hit.getEntity();
        // Who can't be seen doesn't give themselves away here either.
        if (!(entity instanceof net.minecraft.world.entity.LivingEntity) || entity.isInvisible()) return 0;
        if (!(entity instanceof net.minecraft.world.entity.player.Player)) return onMobs ? mobColor : 0;
        return onFriends && dev.crystal.client.net.CrystalNet.isFriend(entity.getName().getString()) ? friendColor : entityColor;
    }

    /** As above, in the other colour while a player is under it. */
    public void drawInGame(net.minecraft.client.gui.GuiGraphics context, int cx, int cy) {
        long now = System.nanoTime();
        float step = Math.min(1f, (now - lastFrame) / 9e7f);
        lastFrame = now;
        int target = target();
        if (target != 0) aimColor = target;
        aimed = Math.max(0f, Math.min(1f, aimed + (target != 0 ? step : -step)));
        var player = net.minecraft.client.Minecraft.getInstance().player;
        double speed = !spread || player == null ? 0 : player.onGround() ? player.getDeltaMovement().horizontalDistance() * 14 : 4;
        open += ((float) Math.min(4, speed) - open) * step * 0.6f;
        int color = ColorUtil.mix(getColor(), ColorUtil.withAlphaPercent(aimColor, opacity), aimed);
        CrosshairPreset preset = dot ? null : CrosshairPreset.ALL.get(shape);
        if (preset == null) draw(context, cx, cy, color);
        else fine(context, preset, dev.crystal.client.gui.FineShape.centerX(), dev.crystal.client.gui.FineShape.centerY(), color, Math.round(open));
    }

    private void fine(net.minecraft.client.gui.GuiGraphics context, CrosshairPreset preset, float cx, float cy, int color, int more) {
        int longer = Math.round(size) - 5, wider = Math.round(gap) + more, thick = Math.max(1, Math.round(thickness));
        String key = shape + ' ' + longer + ' ' + wider + ' ' + thick;
        if (squares == null || !key.equals(squaresOf)) { squares = preset.squares(longer, wider, thick); squaresOf = key; }
        byte[] on = squares;
        int rim = outline ? ColorUtil.withAlphaPercent(0xFF000000, opacity * 0.75f) : 0;
        dev.crystal.client.gui.FineShape.draw(context, cx, cy, 1f, (x, y) -> switch (on[y * dev.crystal.client.gui.FineShape.SIZE + x]) { case 1 -> color; case 2 -> rim; default -> 0; });
    }

    /** One of the ready-made ones in the gallery, in the chosen colour. */
    public void drawPreset(net.minecraft.client.gui.GuiGraphics context, String name, int cx, int cy) {
        byte[] on = CrosshairPreset.ALL.get(name).squares(0, 0, 1);
        int color = getColor() | 0xFF000000;
        dev.crystal.client.gui.FineShape.draw(context, cx, cy, 1f, (x, y) -> on[y * dev.crystal.client.gui.FineShape.SIZE + x] == 1 ? color : on[y * dev.crystal.client.gui.FineShape.SIZE + x] == 2 && outline ? 0xC0000000 : 0);
    }

    private void draw(net.minecraft.client.gui.GuiGraphics context, int cx, int cy, int color) {
        CrosshairPreset preset = dot ? null : CrosshairPreset.ALL.get(shape);
        if (preset != null) {
            fine(context, preset, cx, cy, color, 0);
            return;
        }
        if (outline) {
            int dark = ColorUtil.withAlphaPercent(0xFF000000, opacity);
            for (int dy = -1; dy <= 1; dy++) for (int dx = -1; dx <= 1; dx++) {
                if (dx != 0 || dy != 0) paint(context, cx + dx, cy + dy, dark);
            }
        }
        paint(context, cx, cy, color);
    }

    private void paint(net.minecraft.client.gui.GuiGraphics context, int cx, int cy, int color) {
        int size = Math.round(this.getSize());
        int thickness = Math.round(this.getThickness());
        int space = Math.round(gap);

        if (this.isDot()) {
            context.fill(cx - thickness, cy - thickness, cx + thickness, cy + thickness, color);
            return;
        }

        switch (this.getShape()) {
            case SHAPE_CUSTOM -> {
                // Each painted pixel is drawn Thickness screen pixels big, centred.
                int px = Math.max(1, thickness);
                int half = GRID / 2;
                for (int y = 0; y < GRID; y++) {
                    for (int x = 0; x < GRID; x++) {
                        if (!isPixel(x, y)) continue;
                        int sx = cx + (x - half) * px, sy = cy + (y - half) * px;
                        context.fill(sx, sy, sx + px, sy + px, color);
                    }
                }
            }
            case SHAPE_GAP -> {
                int gap = thickness + 2 + space;
                context.fill(cx - size - gap, cy - thickness, cx - gap, cy + thickness, color);
                context.fill(cx + gap, cy - thickness, cx + size + gap, cy + thickness, color);
                context.fill(cx - thickness, cy - size - gap, cx + thickness, cy - gap, color);
                context.fill(cx - thickness, cy + gap, cx + thickness, cy + size + gap, color);
            }
            case SHAPE_CIRCLE -> {
                // Ring stamped at pixel steps; 1px dot in the middle for aiming.
                int steps = Math.max(24, size * 8);
                for (int i = 0; i < steps; i++) {
                    double a = Math.PI * 2 * i / steps;
                    int px = cx + (int) Math.round(Math.cos(a) * size);
                    int py = cy + (int) Math.round(Math.sin(a) * size);
                    context.fill(px, py, px + thickness, py + thickness, color);
                }
                context.fill(cx, cy, cx + 1, cy + 1, color);
            }
            case SHAPE_X -> {
                for (int i = -size; i <= size; i++) {
                    if (i == 0) continue;
                    context.fill(cx + i, cy + i, cx + i + thickness, cy + i + thickness, color);
                    context.fill(cx + i, cy - i, cx + i + thickness, cy - i + thickness, color);
                }
            }
            case SHAPE_BRACKETS -> {
                int half = Math.max(2, size / 2 + 1);
                int arm = Math.max(2, size / 2);
                // [ on the left
                context.fill(cx - size - thickness, cy - half, cx - size, cy + half, color);
                context.fill(cx - size, cy - half, cx - size + arm, cy - half + thickness, color);
                context.fill(cx - size, cy + half - thickness, cx - size + arm, cy + half, color);
                // ] on the right
                context.fill(cx + size, cy - half, cx + size + thickness, cy + half, color);
                context.fill(cx + size - arm, cy - half, cx + size, cy - half + thickness, color);
                context.fill(cx + size - arm, cy + half - thickness, cx + size, cy + half, color);
                context.fill(cx, cy, cx + 1, cy + 1, color);
            }
            default -> {
                if (space > 0) {
                    context.fill(cx - size - space, cy - thickness, cx - space, cy + thickness, color);
                    context.fill(cx + space, cy - thickness, cx + size + space, cy + thickness, color);
                    context.fill(cx - thickness, cy - size - space, cx + thickness, cy - space, color);
                    context.fill(cx - thickness, cy + space, cx + thickness, cy + size + space, color);
                    return;
                }
                context.fill(cx - size, cy - thickness, cx + size, cy + thickness, color);
                context.fill(cx - thickness, cy - size, cx + thickness, cy + size, color);
            }
        }
    }
}
