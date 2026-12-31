package dev.crystal.client.module.render;

import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;

import java.util.List;

/** Overridden in {@link dev.crystal.client.mixin.MixinClientWorld} — same client-only-instance guard as TimeChanger. */
public class WeatherChanger extends Module {

    public static final String CLEAR = "Clear";
    public static final String RAIN = "Rain";
    public static final String THUNDER = "Thunder";

    private String weather = CLEAR;

    public WeatherChanger() {
        super("WeatherChanger", "Eigenes Wetter, nur für dich", ModuleCategory.RENDER);
    }

    private float strength = 100f;

    /** How hard it rains, 0 to 1; also how grey the sky gets. */
    public float getStrength() { return strength / 100f; }

    public String getWeather() { return weather; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(new EnumSetting("Weather", () -> weather, v -> weather = v, List.of(CLEAR, RAIN, THUNDER)),
                new SliderSetting("Stärke", () -> strength, v -> strength = v, 25f, 100f, 5f, 0));
    }
}
