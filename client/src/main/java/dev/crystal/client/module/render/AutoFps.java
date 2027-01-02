package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * Keeps the frame rate at a target: while it is below, far mobs, dropped items,
 * frames, signs and needless particles are left out in up to four steps, and
 * they come back once there is room again. Players, bosses and named mobs are
 * always drawn. Nothing in the game's own options is touched, so a crash leaves
 * no trace and no chunk is ever rebuilt. Hooked where RenderLimits is.
 */
public class AutoFps extends Module {

    /** Per step: how far mobs are drawn, how many at most, how far items and decoration are drawn, new particles a tick. */
    private static final int[] MOB_BLOCKS = {0, 64, 40, 28, 18}, MOBS = {0, 60, 36, 22, 12}, THING_BLOCKS = {0, 40, 28, 18, 12}, PARTICLES = {0, 60, 30, 15, 6};
    /** The frame rate is looked at twice a second. */
    private static final int CHECK_TICKS = 10, SHORT_HOLD = 8, LONG_HOLD = 120;

    private static AutoFps active;
    /** The one that is on and has something to leave out right now, or null. */
    public static AutoFps working() { return active != null && active.step > 0 ? active : null; }

    private final Consumer<TickEvent> tickListener = e -> tick(e.getClient());
    private float target = 120f, most = 4f;
    private boolean mobs = true, things = true, particles = true;

    private int step, ticks, low, high, hold = SHORT_HOLD, sinceEased = LONG_HOLD, addedThisTick;
    private double mobReach, thingReach;
    private double[] distances = new double[256];

    public AutoFps() {
        super("AutoFps", "Hält deine Ziel-FPS: lässt ferne Mobs, Items und Partikel weg, solange es ruckelt", ModuleCategory.RENDER);
    }

    @Override
    public void onEnable() {
        active = this;
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        if (active == this) active = null;
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        step = low = high = 0;
        hold = SHORT_HOLD;
    }

    public int step() { return step; }

    private void tick(Minecraft mc) {
        addedThisTick = 0;
        if (mc.level == null || mc.player == null) { step = 0; return; }
        // In the background the game is slowed down on purpose.
        if (++ticks % CHECK_TICKS != 0 || !mc.isWindowActive() || mc.isPaused()) return;
        judge(mc.getFps(), reachable(mc));
        if (step > 0) measure(mc);
    }

    /** The target, or what the frame limit and the monitor allow when that is less. */
    private float reachable(Minecraft mc) {
        float cap = mc.options.framerateLimit().get() >= 260 ? Float.MAX_VALUE : mc.options.framerateLimit().get();
        if (mc.options.enableVsync().get()) cap = Math.min(cap, mc.getWindow().getRefreshRate());
        return Math.min(target, cap * 0.95f);
    }

    /** One look at the frame rate: a step further after a second below the target, a step back after a while above it. */
    void judge(int fps, float goal) {
        sinceEased++;
        if (fps < goal * 0.94f) { low++; high = 0; }
        else if (fps >= goal) { high++; low = 0; }
        else low = high = 0;
        if (low >= 2 && step < Math.round(most)) {
            // Easing off just now was too early: wait longer before the next try, or things would blink in and out.
            if (sinceEased < 12) hold = Math.min(LONG_HOLD, hold * 2);
            step++;
            low = 0;
        } else if (high >= hold && step > 0) {
            step--;
            high = 0;
            sinceEased = 0;
            if (step == 0) hold = Math.max(SHORT_HOLD, hold / 2);
        }
    }

    private void measure(Minecraft mc) {
        thingReach = (double) THING_BLOCKS[step] * THING_BLOCKS[step];
        double far = (double) MOB_BLOCKS[step] * MOB_BLOCKS[step];
        int n = 0;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!RenderLimits.isPlainMob(entity)) continue;
            if (n == distances.length) distances = Arrays.copyOf(distances, n * 2);
            distances[n++] = entity.distanceToSqr(mc.player);
        }
        if (n > MOBS[step]) {
            Arrays.sort(distances, 0, n);
            // What can reach the player stays visible.
            far = Math.min(far, Math.max(RenderLimits.CLOSE, distances[MOBS[step]]));
        }
        mobReach = far;
    }

    public boolean hides(Entity entity, double distanceSq) {
        if (distanceSq <= RenderLimits.CLOSE) return false;
        if (mobs && distanceSq > mobReach && RenderLimits.isPlainMob(entity)) return true;
        return things && distanceSq > thingReach && RenderLimits.isThing(entity);
    }

    public boolean hides(BlockEntity blockEntity, double distanceSq) { return things && distanceSq > thingReach && RenderLimits.isSign(blockEntity); }

    public boolean blocks(ParticleOptions options) { return particles && step > 1 && PerformanceMode.needless(options.getType()); }

    public boolean admits() { return !particles || ++addedThisTick <= PARTICLES[step]; }

    /** For the world test: goes through the steps with made-up frame rates and says what went wrong, or null. */
    public String selfTest(Minecraft mc, Entity mob) {
        int before = step;
        try {
            step = low = high = 0; hold = SHORT_HOLD; sinceEased = LONG_HOLD;
            for (int i = 0; i < 20; i++) judge(40, 120f);
            if (step != Math.round(most)) return "step " + step + " after low fps";
            measure(mc);
            if (!hides(mob, 100 * 100)) return "far mob stays";
            if (hides(mob, 5 * 5)) return "near mob gone";
            if (hides(mc.player, 100 * 100)) return "player gone";
            for (int i = 0; i < 200; i++) judge(200, 120f);
            return step == 0 ? null : "step " + step + " after high fps";
        } finally {
            step = before; low = high = 0; hold = SHORT_HOLD;
        }
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Ziel-FPS", () -> target, v -> target = v, 30f, 5000f, 10f, 0).curved(3f),
                new SliderSetting("Höchste Stufe", () -> most, v -> most = v, 1f, 4f, 1f, 0),
                new BooleanSetting("Ferne Mobs weglassen", () -> mobs, v -> mobs = v, true),
                new BooleanSetting("Ferne Items, Rahmen und Schilder weglassen", () -> things, v -> things = v, true),
                new BooleanSetting("Weniger Partikel", () -> particles, v -> particles = v, true));
    }
}
