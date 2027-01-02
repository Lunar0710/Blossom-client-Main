package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/**
 * Marks the blocks around you where monsters can appear, so you know where a torch is missing.
 * Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}.
 */
public class SpawnLight extends Module {

    public record Spot(int x, int y, int z, boolean always) {}

    /** The area is looked through in this many ticks, a strip each, so no single tick has to do it all. */
    private static final int PARTS = 10;
    private static final int MOST = 3000;

    private final Consumer<TickEvent> tickListener = e -> tick();
    private List<Spot> spots = List.of(), found = new ArrayList<>();
    private BlockPos middle = BlockPos.ZERO;
    private int part;

    private int always = 0xFFE5484D, night = 0xFFFACC15;
    private boolean showNight = true;
    private float range = 12f, opacity = 40f;

    public SpawnLight() {
        super("Monster-Licht", "Färbt Blöcke, auf denen Monster entstehen können: rot immer, gelb nur nachts", ModuleCategory.RENDER);
    }

    @Override
    public void onEnable() {
        part = 0;
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        spots = List.of();
    }

    private void tick() {
        var level = mc.level;
        if (mc.player == null || level == null) { spots = List.of(); part = 0; return; }
        int r = Math.round(range);
        if (part == 0) {
            middle = mc.player.blockPosition();
            found = new ArrayList<>();
        }
        var at = new BlockPos.MutableBlockPos();
        var under = new BlockPos.MutableBlockPos();
        for (int dx = -r + part; dx <= r; dx += PARTS) {
            for (int dz = -r; dz <= r; dz++) {
                if (dx * dx + dz * dz > r * r) continue;
                for (int dy = -6; dy <= 4 && found.size() < MOST; dy++) {
                    at.set(middle.getX() + dx, middle.getY() + dy, middle.getZ() + dz);
                    under.set(at.getX(), at.getY() - 1, at.getZ());
                    var ground = level.getBlockState(under);
                    if (ground.isAir()) continue;
                    var here = level.getBlockState(at);
                    // Light in the block lets no monster appear, whatever the sky does.
                    if (level.getBrightness(LightLayer.BLOCK, at) > 0) continue;
                    if (!here.getFluidState().isEmpty() || !here.getCollisionShape(level, at).isEmpty()) continue;
                    if (!ground.isValidSpawn(level, under, net.minecraft.world.entity.EntityType.ZOMBIE)) continue;
                    boolean dark = level.getBrightness(LightLayer.SKY, at) < 8;
                    if (dark || showNight) found.add(new Spot(at.getX(), at.getY(), at.getZ(), dark));
                }
            }
        }
        if (++part < PARTS) return;
        part = 0;
        spots = found;
    }

    /** Never changed once handed out. */
    public List<Spot> spots() { return spots; }
    public float getOpacity() { return opacity / 100f; }
    public int colorOf(boolean dark) { return 0xFF000000 | (dark ? always : night); }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ColorSetting("Immer dunkel", () -> always, v -> always = v, 0xFFE5484D),
                new BooleanSetting("Auch nur nachts dunkle", () -> showNight, v -> showNight = v, true),
                new ColorSetting("Nur nachts dunkel", () -> night, v -> night = v, 0xFFFACC15),
                new SliderSetting("Umkreis (Blöcke)", () -> range, v -> range = v, 4f, 24f, 1f, 0),
                new SliderSetting("Deckkraft (%)", () -> opacity, v -> opacity = v, 10f, 100f, 5f, 0));
    }
}
