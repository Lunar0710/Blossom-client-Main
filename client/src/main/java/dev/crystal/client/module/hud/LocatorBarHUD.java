package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;

import java.util.List;

/**
 * Minecraft's locator bar (1.21.6 and later) with the players' heads instead of
 * coloured dots, and the name and distance of the one you look towards. Drawn in
 * {@link dev.crystal.client.mixin.MixinLocatorBar}; it only shows what the
 * server sends for the bar anyway.
 */
public class LocatorBarHUD extends Module {

    private boolean heads = true;
    private boolean names = true;
    private boolean distance = true;
    private boolean hidden = false;

    public LocatorBarHUD() {
        super("LocatorBar", "Köpfe, Namen und Entfernung auf der Ortungsleiste von Minecraft", ModuleCategory.HUD);
        setEnabled(true);
    }

    public boolean isHeads() { return heads; }
    public boolean isNames() { return names; }
    public boolean isDistance() { return distance; }
    public boolean isHidden() { return hidden; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Spielerköpfe", () -> heads, v -> heads = v, true),
                new BooleanSetting("Name zeigen", () -> names, v -> names = v, true),
                new BooleanSetting("Entfernung zeigen", () -> distance, v -> distance = v, true),
                new BooleanSetting("Leiste ausblenden (XP zeigen)", () -> hidden, v -> hidden = v, false)
        );
    }
}
