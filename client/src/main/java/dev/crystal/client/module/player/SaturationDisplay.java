package dev.crystal.client.module.player;

import dev.crystal.client.gui.FoodBar;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import java.util.List;

/**
 * The hidden saturation as a gold rim on Minecraft's own hunger bar, what the
 * food in your hand would fill up, and the same as a line in food tooltips.
 * Drawn by {@link FoodBar}.
 */
public class SaturationDisplay extends Module {

    private boolean rim = true;
    private boolean preview = true;
    private boolean tooltip = true;

    public SaturationDisplay() {
        super("Saturation", "Saturation on the hunger bar, and what the food in your hand would fill up", ModuleCategory.PLAYER);
        setEnabled(true);
    }

    public boolean isRim() { return rim; }
    public boolean isPreview() { return preview; }
    public boolean isTooltip() { return tooltip; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Sättigung als Goldrand", () -> rim, v -> rim = v, true),
                new BooleanSetting("Vorschau beim Essen", () -> preview, v -> preview = v, true),
                new BooleanSetting("Werte beim Item", () -> tooltip, v -> tooltip = v, true)
        );
    }
}
