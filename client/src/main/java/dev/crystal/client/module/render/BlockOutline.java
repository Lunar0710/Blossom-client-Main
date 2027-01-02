package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;

import java.util.List;

/** Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}; this holds the style. */
public class BlockOutline extends Module {

    private final Gradient gradient = new Gradient(0xFF60a5fa, 0xFFF472B6);
    private float fill = 12f;
    private boolean glide = true;
    private float alpha = 100f;
    private float lineWidth = 2f;
    private boolean rainbow = false;
    private float rainbowSpeed = 2f;

    public BlockOutline() {
        super("BlockOutline", "Farbe und Dicke des Rahmens um den anvisierten Block", ModuleCategory.RENDER);
    }

    /** The colours for this frame, including the alpha slider and rainbow cycling. */
    public Gradient.Shade shade() { return gradient.shade(alpha, rainbow ? rainbowSpeed : 0f); }

    /** Into how many pieces an edge has to be cut for them. */
    public int steps() { return gradient.steps(rainbow); }

    /** How dense the faces are, in percent. */
    public float getFill() { return fill; }

    /** Whether it slides over to the next block instead of jumping there. */
    public boolean isGlide() { return glide; }

    /** Set up before there was a second colour: it stays the one that was picked. */
    @Override
    public void onSettingsLoaded(com.google.gson.JsonObject saved) {
        if (!saved.has("Verlauf") && saved.has("Color") && (gradient.first() & 0xFFFFFF) != 0x60a5fa) { gradient.turnOff(); fill = 0f; }
    }

    public float getLineWidth() { return lineWidth; }

    @Override
    public List<Setting<?>> getSettings() {
        List<Setting<?>> all = new java.util.ArrayList<>();
        all.add(gradient.color());
        all.addAll(gradient.settings());
        all.addAll(List.of(
                new SliderSetting("Füllung (%)", () -> fill, v -> fill = v, 0f, 60f, 4f, 0),
                new BooleanSetting("Weich gleiten", () -> glide, v -> glide = v, true),
                new SliderSetting("Opacity", () -> alpha, v -> alpha = v, 10f, 100f, 5f, 0),
                new SliderSetting("Line Width", () -> lineWidth, v -> lineWidth = v, 1f, 8f, 0.5f, 1),
                new BooleanSetting("Rainbow", () -> rainbow, v -> rainbow = v, false),
                new SliderSetting("Rainbow Speed", () -> rainbowSpeed, v -> rainbowSpeed = v, 0.5f, 10f, 0.5f, 1)
        ));
        return all;
    }
}
