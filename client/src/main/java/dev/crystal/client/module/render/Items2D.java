package dev.crystal.client.module.render;

import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import java.util.List;

/**
 * Dropped items always face the camera, like flat sprites, and stop bobbing.
 * Easier to read what's on the floor. Rendering is in MixinItemEntityRenderer.
 */
public class Items2D extends Module {
    private float size = 100f;
    private boolean floating = false;

    public float getSize() { return size / 100f; }
    public boolean isFloating() { return floating; }

    public Items2D() {
        super("2D Items", "Items am Boden sehen flach aus und drehen sich zu dir", ModuleCategory.RENDER);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Size", () -> size, v -> size = v, 50f, 200f, 5f, 0),
                new BooleanSetting("Auf und ab schweben", () -> floating, v -> floating = v, false));
    }
}
