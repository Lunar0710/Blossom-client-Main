package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import net.minecraft.client.Minecraft;

import java.util.List;

/** Level, and the points missing for the next one. */
public class XpDisplay extends HudModule {

    private boolean missing = true;

    public XpDisplay() {
        super("XP-Anzeige", "Dein Level und wie viel XP zum nächsten fehlt", 150, 100);
    }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null) return "";
        int need = player.getXpNeededForNextLevel();
        String text = "Level: " + player.experienceLevel;
        return missing ? text + "  Fehlt: " + Math.max(0, need - Math.round(player.experienceProgress * need)) + " XP" : text;
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Fehlende XP", () -> missing, v -> missing = v, true));
    }
}
