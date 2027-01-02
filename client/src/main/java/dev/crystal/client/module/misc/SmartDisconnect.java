package dev.crystal.client.module.misc;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.util.CombatTracker;
import java.util.List;

/** Leaving a server takes a second click, so a slip in the pause menu does not cost a fight. Asked by BlossomPauseScreen. */
// ponytail: only in Blossom's pause menu; with CustomMainMenu off Minecraft's own one leaves at once
public class SmartDisconnect extends Module {

    private boolean onlyInFight = false;

    public SmartDisconnect() {
        super("SmartDisconnect", "Fragt im Pausemenü nach, bevor du einen Server verlässt", ModuleCategory.MISC);
    }

    public boolean asks() {
        return mc.getSingleplayerServer() == null && (!onlyInFight || CombatTracker.opponent() != null);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(new BooleanSetting("Nur im Kampf", () -> onlyInFight, v -> onlyInFight = v, false));
    }
}
