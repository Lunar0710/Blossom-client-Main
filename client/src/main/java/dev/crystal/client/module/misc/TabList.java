package dev.crystal.client.module.misc;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.List;

/** The player list in Blossom's look; BlossomTabList draws it. */
public class TabList extends Module {

    private boolean heads = true, numbers = true, friends = true;
    private float opacity = 80f;

    public TabList() {
        super("TabList", "Die Spielerliste im Blossom-Stil: Köpfe, Ping als Zahl, Freunde oben", ModuleCategory.MISC);
        setEnabled(true);
    }

    public boolean heads() { return heads; }
    public boolean numbers() { return numbers; }
    public boolean friendsFirst() { return friends; }
    public float opacity() { return opacity / 100f; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Köpfe", () -> heads, v -> heads = v, true),
                new BooleanSetting("Ping als Zahl", () -> numbers, v -> numbers = v, true),
                new BooleanSetting("Freunde oben", () -> friends, v -> friends = v, true),
                new SliderSetting("Deckkraft (%)", () -> opacity, v -> opacity = v, 20f, 100f, 5f, 0));
    }
}
