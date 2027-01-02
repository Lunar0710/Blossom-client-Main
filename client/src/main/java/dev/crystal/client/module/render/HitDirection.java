package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.gui.GuiRender;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * An arc around the crosshair that points to where the damage came from, from what the
 * server says about every hit anyway. The place is taken once, at the hit: it does not follow anyone.
 */
public class HitDirection extends Module {

    /** {@code yaw}: which way you would have to look. */
    private record Hit(float yaw, float strength, long at) {}

    private final Consumer<TickEvent> tickListener = e -> tick();
    private final List<Hit> hits = new ArrayList<>();
    private int hurtBefore;
    private float healthBefore = -1;

    private int color = 0xFFE5484D;
    private float seconds = 1.4f, distance = 34f, width = 50f, thickness = 4f;
    private boolean byDamage = true;

    public HitDirection() {
        super("Treffer-Richtung", "Ein Bogen am Fadenkreuz zeigt, aus welcher Richtung du getroffen wurdest", ModuleCategory.RENDER);
    }

    @Override
    public void onEnable() { CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener); }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        hits.clear();
    }

    private void tick() {
        var player = mc.player;
        if (player == null) { hits.clear(); healthBefore = -1; hurtBefore = 0; return; }
        long now = System.currentTimeMillis();
        hits.removeIf(h -> now - h.at > seconds * 1000);
        float health = player.getHealth() + player.getAbsorptionAmount(), lost = healthBefore < 0 ? 0 : healthBefore - health;
        // The hurt animation only counts down, so a jump up is a new hit.
        if (player.hurtTime > hurtBefore) {
            var source = player.getLastDamageSource();
            // Whoever shot, not the arrow that is already here.
            var from = source == null ? null : source.getEntity() != null ? source.getEntity().position() : source.getSourcePosition();
            if (from != null && source.getEntity() != player) {
                double dx = from.x - player.getX(), dz = from.z - player.getZ();
                if (dx * dx + dz * dz > 0.01) hits.add(new Hit((float) Math.toDegrees(Math.atan2(-dx, dz)), Math.max(0.35f, Math.min(1f, lost / 7f)), now));
                if (hits.size() > 8) hits.remove(0);
            }
        }
        hurtBefore = player.hurtTime;
        healthBefore = health;
    }

    /** For the smoke test: where the newest hit is seen from here, clockwise from ahead; NaN for none. */
    public float newestForTest() { return hits.isEmpty() || mc.player == null ? Float.NaN : Mth.wrapDegrees(hits.get(hits.size() - 1).yaw - mc.player.getYRot()); }

    public void draw(GuiGraphics ctx, int screenW, int screenH) {
        if (hits.isEmpty() || mc.player == null) return;
        long now = System.currentTimeMillis();
        for (Hit h : hits) draw(ctx, screenW / 2f, screenH / 2f, Mth.wrapDegrees(h.yaw - mc.player.getYRot()), h.strength, (now - h.at) / (seconds * 1000));
    }

    /** {@code turn}: degrees clockwise from the top; {@code age}: 0 when new, 1 when gone. */
    public void draw(GuiGraphics ctx, float cx, float cy, float turn, float strength, float age) {
        if (age >= 1f) return;
        float seen = Math.min(1f, (1f - Math.max(0f, age)) * 1.6f), force = byDamage ? strength : 0.7f;
        // Pushed in from outside when it is new.
        float r = distance * 4 + 24 * (float) Math.pow(1 - Math.min(1f, age * 8), 2), half = width / 2 * (0.7f + 0.5f * force);
        int ink = ColorUtil.scaleAlpha(0xFF000000 | color, seen);
        ctx.pose().pushMatrix();
        ctx.pose().translate(cx, cy);
        // Four steps per GUI pixel, so the arc comes out smooth.
        ctx.pose().scale(0.25f, 0.25f);
        int steps = Math.max(8, Math.round(half * 2 * r / 57.3f / 3));
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps * 2 - 1;
            double a = Math.toRadians(turn + t * half);
            // Thick in the middle, a point at both ends.
            int dot = Math.max(1, Math.round(thickness * 2 * (0.6f + 0.6f * force) * (1 - t * t)));
            GuiRender.circle(ctx, (int) Math.round(Math.sin(a) * r), (int) Math.round(-Math.cos(a) * r), dot, ink);
        }
        ctx.pose().popMatrix();
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ColorSetting("Farbe", () -> color, v -> color = v, 0xFFE5484D),
                new SliderSetting("Dauer (s)", () -> seconds, v -> seconds = v, 0.4f, 4f, 0.2f, 1),
                new SliderSetting("Abstand zur Mitte", () -> distance, v -> distance = v, 14f, 90f, 2f, 0),
                new SliderSetting("Länge (Grad)", () -> width, v -> width = v, 16f, 90f, 2f, 0),
                new SliderSetting("Dicke", () -> thickness, v -> thickness = v, 1f, 6f, 0.5f, 1),
                new BooleanSetting("Größer bei mehr Schaden", () -> byDamage, v -> byDamage = v, true));
    }
}
