package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import java.util.List;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.BlockHitResult;

/** How far the block you are mining is, and how long it still takes with what you hold. */
public class BreakProgress extends HudModule {

    private boolean time = true, name = false, hide = false;
    private BlockPos at;
    private float done, perTick;
    private String block = "";

    public BreakProgress() {
        super("BreakProgress", "Zeigt beim Abbauen, wie weit der Block ist und wie lange es noch dauert", 345, 210);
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
        perTick = state.getDestroyProgress(mc.player, mc.level, pos);
        done = Math.min(1f, done + perTick);
    }

    @Override
    public String getText() {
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
                new BooleanSetting("Restzeit", () -> time, v -> time = v, true),
                new BooleanSetting("Name des Blocks", () -> name, v -> name = v, false),
                new BooleanSetting("Ausblenden, wenn du nicht abbaust", () -> hide, v -> hide = v, false));
    }
}
