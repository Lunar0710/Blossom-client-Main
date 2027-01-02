package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.BenchClock;

import java.util.List;

/**
 * Full Blossom's share of what LiteBoost does: nothing here changes how the game looks, so it is on
 * from the start. The HUD is put together some 45 times a second instead of in every frame
 * (HudReuse), and the finished picture isn't copied once more (DirectScreen).
 */
public class FastFrames extends Module {

    private static final boolean OLD = Boolean.getBoolean("crystal.smoke.oldhud");

    /** The enabled one, read in every frame. */
    private static FastFrames active;

    private float hudRate = 45f;
    private boolean straight = true;

    public FastFrames() {
        super("FastFrames", "Mehr FPS ohne sichtbaren Unterschied: baut das HUD seltener neu und spart eine Bildkopie", ModuleCategory.RENDER);
        if (!OLD) setEnabled(true);
    }

    @Override public void onEnable() { active = this; }
    @Override public void onDisable() { if (active == this) active = null; }

    /** How long the HUD stays as it is, in nanoseconds; 0: new in every frame. In Lite its own module decides. */
    public static long hudInterval() {
        LiteBoost lite = LiteBoost.on();
        if (lite != null) return lite.hudInterval();
        return active == null || active.hudRate >= 360f || BenchClock.ON && BenchClock.without("hud") ? 0 : (long) (1e9 / active.hudRate);
    }

    /** Whether the copy of the finished picture is left out. */
    public static boolean straightToScreen() {
        LiteBoost lite = LiteBoost.on();
        return lite != null ? lite.straightToScreen() : active != null && active.straight && !(BenchClock.ON && BenchClock.without("straight"));
    }

    /** Whether one of the shortcuts nobody can see is taken: "items" (ItemBounds) or "scratch" (ScratchStack). */
    public static boolean uses(String shortcut) {
        return (active != null || LiteBoost.on() != null) && !(BenchClock.ON && BenchClock.without(shortcut));
    }

    @Override
    public List<Setting<?>> getSettings() {
        List<Setting<?>> all = new java.util.ArrayList<>();
        all.add(new SliderSetting("HUD neu pro Sekunde (360 = jedes Bild)", () -> hudRate, v -> hudRate = v, 30f, 360f, 5f, 0));
        //? if >=1.21.9 <26
        all.add(new BooleanSetting("Direkt auf den Bildschirm zeichnen", () -> straight, v -> straight = v, true));
        return all;
    }
}
