package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.effect.MobEffects;

import java.util.List;
import java.util.Locale;

/** After a golden apple: the yellow hearts that are left and how long they last. */
public class AppleTimer extends HudModule {

    private boolean regeneration = true;

    public AppleTimer() {
        super("Apfel-Timer", "Gelbe Herzen nach einem Goldapfel und wie lange sie noch halten", 265, 188);
    }

    /** Red from one heart down: time for the next one. */
    @Override
    public Integer valueColor() {
        var player = Minecraft.getInstance().player;
        return player != null && player.getAbsorptionAmount() <= 2f ? 0xFFE5484D : 0xFFE8C547;
    }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null || player.getAbsorptionAmount() <= 0) return "";
        String text = "Apfel: +" + String.format(Locale.ROOT, "%.1f", player.getAbsorptionAmount() / 2) + " ♥";
        var hearts = player.getEffect(MobEffects.ABSORPTION);
        if (hearts != null && !hearts.isInfiniteDuration()) text += "  " + time(hearts.getDuration());
        var healing = player.getEffect(MobEffects.REGENERATION);
        if (regeneration && healing != null && !healing.isInfiniteDuration()) text += "  Regen " + time(healing.getDuration());
        return text;
    }

    private static String time(int ticks) {
        int seconds = (ticks + 19) / 20;
        return seconds / 60 + ":" + String.format(Locale.ROOT, "%02d", seconds % 60);
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(new BooleanSetting("Regeneration zeigen", () -> regeneration, v -> regeneration = v, true));
    }
}
