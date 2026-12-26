package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import java.util.function.Consumer;

/**
 * A ring that spreads over the ground where you jump. Only on your own screen.
 * Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}.
 */
public class JumpRings extends Module {

    private static final String JUMP = "Beim Springen", LAND = "Beim Landen", BOTH = "Beides";
    private static final List<String> WHEN = List.of(JUMP, LAND, BOTH);

    /** One ring on the ground. */
    public record Ring(double x, double y, double z, long born) {}

    private final List<Ring> rings = new ArrayList<>();
    private final Consumer<TickEvent> tickListener = e -> tick();

    private String when = JUMP;
    private int color = 0xFFFF4FAB, edge = 0xFFFFFFFF;
    private float size = 1.3f, width = 0.45f, seconds = 0.7f;
    private boolean rainbow = false;

    private boolean onGround = true, known;
    private double groundX, groundY, groundZ;

    public JumpRings() {
        super("JumpRings", "Ein Leuchtring breitet sich am Boden aus, wo du abspringst oder landest. Nur du siehst ihn", ModuleCategory.RENDER);
    }

    @Override
    public void onEnable() {
        known = false;
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        rings.clear();
    }

    private void tick() {
        var player = mc.player;
        if (player == null || mc.level == null || player.isSpectator()) { known = false; rings.clear(); return; }
        long now = System.currentTimeMillis();
        rings.removeIf(r -> now - r.born > lifeMs());
        boolean ground = player.onGround();
        if (known && ground != onGround) {
            // Walking off an edge is no jump: only upwards counts.
            if (!ground && !LAND.equals(when) && player.getY() > groundY + 0.05) add(groundX, groundY, groundZ, now);
            if (ground && !JUMP.equals(when)) add(player.getX(), player.getY(), player.getZ(), now);
        }
        if (ground) {
            groundX = player.getX();
            groundY = player.getY();
            groundZ = player.getZ();
        }
        onGround = ground;
        known = true;
    }

    private void add(double x, double y, double z, long now) {
        rings.add(new Ring(x, y, z, now));
        if (rings.size() > 12) rings.removeFirst();
    }

    public List<Ring> rings() { return rings; }
    public float lifeMs() { return seconds * 1000f; }
    public float getSize() { return size; }
    public float getWidth() { return width; }

    /** {@code part}: 0 to 1 around the ring; {@code outer}: its bright rim. */
    public int colorAt(double part, boolean outer) {
        if (rainbow) return 0xFF000000 | ColorUtil.hsbToRgb((float) (part + System.currentTimeMillis() % 4000 / 4000.0) % 1f, outer ? 0.55f : 0.85f, 1f);
        return 0xFF000000 | (outer ? edge : color);
    }

    /** For the menu: one ring after the other, seen from the side. */
    public void drawSample(GuiGraphics ctx, int cx, int cy) {
        float left = 1f - System.currentTimeMillis() % (long) (lifeMs() + 400) / lifeMs();
        if (left <= 0f) return;
        float r = 34 * size * (1 - left * left * left), thick = 1 + 12 * width * left;
        for (int i = 0; i < 200; i++) {
            double part = i / 200.0, angle = part * Math.PI * 2, cos = Math.cos(angle), sin = Math.sin(angle) * 0.35;
            for (int step = 0; step <= 6; step++) {
                float at = r - thick * step / 6f;
                if (at < 0) break;
                int x = cx + (int) Math.round(cos * at), y = cy + 8 + (int) Math.round(sin * at);
                ctx.fill(x, y, x + 1, y + 1, ColorUtil.scaleAlpha(colorAt(part, step == 0), (1f - step / 7f) * Math.min(1f, left * 1.6f)));
            }
        }
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Wann", () -> when, v -> when = WHEN.contains(v) ? v : JUMP, WHEN),
                new ColorSetting("Farbe", () -> color, v -> color = v, 0xFFFF4FAB),
                new ColorSetting("Farbe am Rand", () -> edge, v -> edge = v, 0xFFFFFFFF),
                new BooleanSetting("Regenbogen", () -> rainbow, v -> rainbow = v, false),
                new SliderSetting("Größe", () -> size, v -> size = v, 0.5f, 3f, 0.1f, 1),
                new SliderSetting("Breite", () -> width, v -> width = v, 0.1f, 1f, 0.05f, 2),
                new SliderSetting("Dauer (s)", () -> seconds, v -> seconds = v, 0.3f, 2f, 0.1f, 1));
    }
}
