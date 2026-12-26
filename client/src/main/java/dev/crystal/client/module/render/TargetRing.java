package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * A glowing ring around whoever you hit last. Walls hide it like everything
 * else in the world, so it never shows where someone is that you can't see.
 * Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}.
 */
public class TargetRing extends Module {

    private static final String MOVING = "Auf und ab", GROUND = "Am Boden", BOTH = "Beides";
    private static final List<String> STYLES = List.of(MOVING, GROUND, BOTH);

    private String style = MOVING;
    private int first = 0xFFFF4FAB, second = 0xFFFFD1EC;
    private float size = 1f, tail = 0.5f, speed = 1f, seconds = 4f;
    private boolean mobs = true;

    private LivingEntity target;
    private long since, last;

    public TargetRing() {
        super("TargetRing", "Ein Leuchtring um den Gegner, den du zuletzt getroffen hast. Durch Wände sieht man ihn nicht", ModuleCategory.RENDER);
    }

    @Override
    public void onDisable() { target = null; }

    /** From CombatTracker: you swung at it. */
    public void hit(LivingEntity entity) {
        if (!mobs && !(entity instanceof Player)) return;
        long now = System.currentTimeMillis();
        if (entity != target || now - last > seconds * 1000f) since = now;
        target = entity;
        last = now;
    }

    /** Whom to draw it around, or null. */
    public LivingEntity target() {
        if (target == null) return null;
        if (System.currentTimeMillis() - last > seconds * 1000f || target.isRemoved() || target.isDeadOrDying() || target.level() != mc.level || target.isInvisible()) target = null;
        return target;
    }

    /** Fades in quickly and out over the last half second. */
    public float strength() {
        long now = System.currentTimeMillis();
        return Math.max(0f, Math.min(1f, Math.min((now - since) / 200f, (seconds * 1000f - (now - last)) / 500f)));
    }

    public boolean isMoving() { return !GROUND.equals(style); }
    public boolean isGround() { return !MOVING.equals(style); }
    public float getSize() { return size; }
    public float getTail() { return tail; }

    /** Where it is on its way, in radians. */
    public double phase() { return System.currentTimeMillis() % 3_600_000L / 1000.0 * 3.0 * speed; }

    /** The two colours run around the ring. {@code part}: 0 to 1 around it. */
    public int colorAt(double part) {
        double at = part * Math.PI * 4 + phase() * 0.7;
        return 0xFF000000 | ColorUtil.mix(first, second, (float) (0.5 + 0.5 * Math.sin(at)));
    }

    /** For the menu: the ring seen from the side, with its tail. */
    public void drawSample(GuiGraphics ctx, int cx, int cy) {
        double wave = Math.sin(phase());
        int rx = Math.round(26 * size), y = cy + (int) Math.round((isMoving() ? -wave : 1) * 18);
        for (int i = 0; i < 160; i++) {
            double part = i / 160.0, angle = part * Math.PI * 2;
            int x = cx + (int) Math.round(Math.cos(angle) * rx), z = y + (int) Math.round(Math.sin(angle) * 7), color = colorAt(part);
            int reach = isMoving() ? (int) Math.round(Math.cos(phase()) * tail * 18) : 0;
            if (reach != 0) ctx.fill(x, Math.min(z, z + reach), x + 1, Math.max(z, z + reach), ColorUtil.scaleAlpha(color, 0.22f));
            ctx.fill(x, z, x + 2, z + 2, color);
            if (BOTH.equals(style)) ctx.fill(x, z - y + cy + 22, x + 2, z - y + cy + 23, color);
        }
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Stil", () -> style, v -> style = STYLES.contains(v) ? v : MOVING, STYLES),
                new ColorSetting("Farbe 1", () -> first, v -> first = v, 0xFFFF4FAB),
                new ColorSetting("Farbe 2", () -> second, v -> second = v, 0xFFFFD1EC),
                new SliderSetting("Größe", () -> size, v -> size = v, 0.7f, 2f, 0.1f, 1),
                new SliderSetting("Schweif", () -> tail, v -> tail = v, 0f, 1.2f, 0.1f, 1),
                new SliderSetting("Tempo", () -> speed, v -> speed = v, 0.3f, 3f, 0.1f, 1),
                new SliderSetting("Dauer nach dem Treffer (s)", () -> seconds, v -> seconds = v, 1f, 10f, 0.5f, 1),
                new BooleanSetting("Auch bei Mobs", () -> mobs, v -> mobs = v, true));
    }
}
