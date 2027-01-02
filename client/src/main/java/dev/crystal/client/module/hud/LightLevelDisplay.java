package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.render.Lighting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.LightLayer;

/**
 * Block light at the player's feet. Hostile mobs spawn at block light 0, so
 * this is what matters when lighting up an area; sky light is shown separately.
 */
public class LightLevelDisplay extends HudModule {

    private boolean showSkyLight = false;
    private boolean fullbright = false;

    public LightLevelDisplay() {
        super("LightLevel", "Lichtlevel an deiner Position. Bei Blocklicht 0 erscheinen Monster", 4, 200);
    }

    /** Full brightness, switched on right here instead of in the Fullbright module. */
    public boolean fullbright() { return fullbright; }

    @Override public void onEnable() { Lighting.refresh(); }
    @Override public void onDisable() { Lighting.refresh(); }

    @Override
    public String getText() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null) return "Light: -";
        BlockPos pos = mc.player.blockPosition();
        int block = mc.level.getBrightness(LightLayer.BLOCK, pos);
        String text = "Light: " + block + (block == 0 ? " (Mobs!)" : "");
        if (showSkyLight) text += "  Sky: " + mc.level.getBrightness(LightLayer.SKY, pos);
        return text;
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(new BooleanSetting("Show Sky Light", () -> showSkyLight, v -> showSkyLight = v, false),
                new BooleanSetting("Fullbright", () -> fullbright, v -> {
                    fullbright = v;
                    Lighting.refresh();
                }, false));
    }
}
