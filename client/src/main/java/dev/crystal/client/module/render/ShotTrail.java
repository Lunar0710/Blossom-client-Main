package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A ribbon behind pearls, arrows and everything else that is thrown. It shows only where they
 * have been, never where they are going. Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}.
 */
public class ShotTrail extends Module {

    public record Point(Vec3 at, long time) {}

    /** The places one projectile came past; {@code flying} while it still moves. */
    public static final class Way {
        public final List<Point> points = new ArrayList<>();
        public boolean flying = true;
    }

    private final Map<Integer, Way> ways = new HashMap<>();
    private final Consumer<TickEvent> tickListener = e -> tick();

    private int color = 0xFFFF4FAB;
    private boolean rainbow = false, onlyOwn = true;
    private float seconds = 1.2f, width = 0.12f;

    public ShotTrail() {
        super("Wurf-Spur", "Eine leuchtende Spur hinter Perlen, Pfeilen und allem, was du wirfst. Nur du siehst sie", ModuleCategory.RENDER);
    }

    @Override
    public void onEnable() { CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener); }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        ways.clear();
    }

    private void tick() {
        if (mc.player == null || mc.level == null) { ways.clear(); return; }
        long now = System.currentTimeMillis();
        for (Way way : ways.values()) way.flying = false;
        for (Entity entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof Projectile shot) || entity.getType() == net.minecraft.world.entity.EntityType.FISHING_BOBBER) continue;
            if (onlyOwn && shot.getOwner() != mc.player) continue;
            Way way = ways.get(entity.getId());
            Vec3 at = entity.position().add(0, entity.getBbHeight() / 2, 0);
            if (way != null && !way.points.isEmpty()) {
                double moved = way.points.getLast().at().distanceToSqr(at);
                if (moved < 0.0004) continue; // it is stuck
                if (moved > 400) way.points.clear(); // another one under the same number
            }
            if (way == null) ways.put(entity.getId(), way = new Way());
            way.points.add(new Point(at, now));
            way.flying = true;
        }
        ways.values().removeIf(way -> {
            way.points.removeIf(p -> now - p.time > lifeMs());
            return way.points.isEmpty();
        });
    }

    public Collection<Way> ways() { return ways.values(); }
    public float lifeMs() { return seconds * 1000f; }
    public float getWidth() { return width; }

    /** {@code age}: 0 at the projectile, 1 at the end of the ribbon. */
    public int colorAt(float age) {
        int c = rainbow ? ColorUtil.hsbToRgb(age % 1f, 0.7f, 1f) : color;
        return ColorUtil.scaleAlpha(0xFF000000 | c, 0.85f * (1f - age));
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ColorSetting("Farbe", () -> color, v -> color = v, 0xFFFF4FAB),
                new BooleanSetting("Regenbogen", () -> rainbow, v -> rainbow = v, false),
                new BooleanSetting("Nur eigene", () -> onlyOwn, v -> onlyOwn = v, true),
                new SliderSetting("Dauer (s)", () -> seconds, v -> seconds = v, 0.3f, 5f, 0.1f, 1),
                new SliderSetting("Breite", () -> width, v -> width = v, 0.04f, 0.5f, 0.02f, 2));
    }
}
