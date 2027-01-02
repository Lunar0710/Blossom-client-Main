package dev.crystal.client.module.render;

import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import java.util.List;

/**
 * Dropped items lie flat on the ground once they land instead of floating and
 * spinning. Takes priority over 2D Items for items on the ground. Rendering is
 * in MixinItemEntityRenderer.
 */
public class ItemPhysics extends Module {
    private float size = 100f, spin = 100f;
    private boolean scattered = true;

    public float getSize() { return size / 100f; }
    /** How fast an item turns while it falls; 1 as in the game. */
    public float getSpin() { return spin / 100f; }
    public boolean isScattered() { return scattered; }

    public ItemPhysics() {
        super("ItemPhysics", "Items liegen am Boden, statt zu schweben", ModuleCategory.RENDER);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Size", () -> size, v -> size = v, 50f, 200f, 5f, 0),
                new BooleanSetting("Kreuz und quer", () -> scattered, v -> scattered = v, true),
                new SliderSetting("Drehung im Fallen (%)", () -> spin, v -> spin = v, 0f, 500f, 25f, 0));
    }
}
