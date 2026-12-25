package dev.crystal.client.module.render;

import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;

import java.util.List;

/**
 * The outer skin layer (hat, jacket, sleeves, trousers) with real 3D depth,
 * built from one small block per painted pixel, joined to its neighbours. Drawn by Skins3DFeatureRenderer for players
 * within the range; further away the normal flat layer is used, which is
 * cheaper and looks the same at that distance.
 */
public class Skins3D extends Module {

    private float range = 16f;
    private float depth = 100f;

    public Skins3D() {
        super("3D Skins", "Die äußere Skin-Schicht steht räumlich ab, Pixel für Pixel", ModuleCategory.RENDER);
    }

    public double getRangeSquared() { return range * range; }

    /** How far the pixels stand out, 1 being about half a skin pixel. */
    public float getDepth() { return depth / 100f; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Range", () -> range, v -> range = v, 4f, 48f, 2f, 0),
                new SliderSetting("Tiefe (%)", () -> depth, v -> depth = v, 40f, 200f, 10f, 0));
    }
}
