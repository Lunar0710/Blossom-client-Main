package dev.crystal.client.module.hud;

import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import java.util.List;

public class FPSDisplay extends HudModule {

    private float bad = 30f, fair = 60f;

        public FPSDisplay() {
        super("FPS", "Bilder pro Sekunde", 4, 16);
        setEnabled(true);
    }

    /** Red and yellow below their limits, otherwise the normal colour. */
    @Override
    public Integer valueColor() {
        int fps = Minecraft.getInstance().getFps();
        if (fps < bad) return 0xFFE5484D;
        if (fps < fair) return 0xFFE8C547;
        return null;
    }

    @Override
    public String getText() {
        return "FPS: " + Minecraft.getInstance().getFps();
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new SliderSetting("Rot unter", () -> bad, v -> bad = v, 10f, 240f, 10f, 0),
                new SliderSetting("Gelb unter", () -> fair, v -> fair = v, 20f, 480f, 10f, 0));
    }
}
