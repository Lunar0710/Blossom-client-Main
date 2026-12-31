package dev.crystal.client.module.hud;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

/** How far the block you are mining is, and how long it still takes with what you hold. */
public class BreakProgress extends HudModule {

    private static final String BAR = "Balken am Block", TEXT = "Text", BOTH = "Beides";
    private String show = BAR;
    private float wide = 0.7f, high = 0.1f;
    private AABB box;
    private Direction side = Direction.UP;

    private boolean time = true, name = false, hide = false;
    private BlockPos at;
    private float done, perTick;
    private String block = "";

    public BreakProgress() {
        super("BreakProgress", "Ein Balken auf dem Block füllt sich beim Abbauen. Auf Wunsch auch als Text mit Restzeit", 345, 210);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    private void tick(Minecraft mc) {
        if (!isEnabled() || mc.player == null || mc.level == null || mc.gameMode == null || !mc.gameMode.isDestroying()
                || !(mc.hitResult instanceof BlockHitResult hit)) { at = null; return; }
        BlockPos pos = hit.getBlockPos();
        var state = mc.level.getBlockState(pos);
        if (state.isAir()) { at = null; return; }
        if (!pos.equals(at)) {
            at = pos.immutable();
            done = 0f;
            block = state.getBlock().getName().getString();
        }
        var shape = state.getShape(mc.level, pos);
        box = shape.isEmpty() ? new AABB(0, 0, 0, 1, 1, 1) : shape.bounds();
        side = hit.getDirection();
        perTick = state.getDestroyProgress(mc.player, mc.level, pos);
        done = Math.min(1f, done + perTick);
    }

    /** The block whose bar is to be drawn, or null. */
    public BlockPos barAt() { return TEXT.equals(show) ? null : at; }
    public AABB box() { return box; }
    public Direction side() { return side; }
    public float wide() { return wide; }
    public float high() { return high; }
    /** 0 to 1, between two ticks as well, so the bar fills smoothly. */
    public float filled(float partial) { return Math.min(1f, done + perTick * partial); }
    public int barColor(float filled) {
        if (perTick <= 0f) return 0xFFFF5A54;
        return trafficLight() ? ColorUtil.healthGradient(filled) | 0xFF000000 : CrystalClient.getInstance().getThemeManager().getAccent() | 0xFF000000;
    }

    @Override
    public String getText() {
        if (BAR.equals(show)) return "";
        if (at == null) return hide ? "" : "Abbau: -";
        if (perTick <= 0f) return "Abbau: geht nicht";
        String text = (name ? block : "Abbau") + ": " + (int) (done * 100f) + " %";
        return time ? text + String.format(Locale.ROOT, "  %.1f s", (1f - done) / perTick / 20f) : text;
    }

    @Override
    public Integer valueColor() { return at == null ? null : perTick <= 0f ? 0xFFFF5A54 : done > 0.75f ? 0xFF6FE08A : 0xFFF4D35E; }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new EnumSetting("Anzeige", () -> show, v -> show = v, List.of(BAR, TEXT, BOTH)),
                new SliderSetting("Breite des Balkens", () -> wide * 100f, v -> wide = v / 100f, 30f, 100f, 5f, 0),
                new SliderSetting("Höhe des Balkens", () -> high * 100f, v -> high = v / 100f, 4f, 30f, 2f, 0),
                new BooleanSetting("Restzeit", () -> time, v -> time = v, true),
                new BooleanSetting("Name des Blocks", () -> name, v -> name = v, false),
                new BooleanSetting("Ausblenden, wenn du nicht abbaust", () -> hide, v -> hide = v, false));
    }
}
