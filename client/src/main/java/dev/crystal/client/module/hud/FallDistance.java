package dev.crystal.client.module.hud;

import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;

import java.util.List;

/** How far you have fallen, only while falling. */
public class FallDistance extends HudModule {

    private float from = 2f;

    public FallDistance() {
        super("Fallhöhe", "Wie tief du gerade fällst, rot sobald es weh tut", 150, 132);
    }

    /** More than three blocks hurt. */
    @Override
    public Integer valueColor() {
        var player = Minecraft.getInstance().player;
        return player != null && dev.crystal.client.util.Fall.distance(player) > 3 ? 0xFFE5484D : null;
    }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null) return "";
        double fallen = dev.crystal.client.util.Fall.distance(player);
        return fallen < from ? "" : "Fall: " + Math.round(fallen) + " Blöcke";
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new SliderSetting("Zeigen ab (Blöcke)", () -> from, v -> from = v, 1f, 20f, 1f, 0));
    }
}
