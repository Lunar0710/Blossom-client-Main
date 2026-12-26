package dev.crystal.client.module.render;

import dev.crystal.client.mixin.SimpleOptionAccessor;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;

/**
 * Fullbright via vanilla's own gamma value.
 *
 * setValue() can't be used here: gamma's validator clamps to 0..1, so asking
 * for 16 quietly stored 1 and the module appeared to do nothing. The backing
 * field is written directly instead (see {@link SimpleOptionAccessor}), and
 * the player's original gamma is put back on disable.
 */
public class Lighting extends Module {

    private float brightness = 16f;
    /** The player's own brightness while a brighter one is set, else null. */
    private static Double before;

    public Lighting() {
        super("Lighting", "Volle Helligkeit, auch in dunklen Höhlen", ModuleCategory.RENDER);
        ClientTickEvents.END_CLIENT_TICK.register(Lighting::tick);
        // Your own brightness goes back into options.txt.
        ClientLifecycleEvents.CLIENT_STOPPING.register(mc -> {
            if (restore()) mc.options.save();
        });
    }

    /** The frame rate test compares with and without light. */
    private static final boolean OLD_LIGHT = Boolean.getBoolean("crystal.smoke.oldlight");
    private static boolean wasDark;

    /** No light and dark, for Lite and the performance mode: everything is fully bright, and chunks stay as they are when only light changes (MixinLightRebuild). */
    public static boolean lightsOut() {
        return !OLD_LIGHT && (LiteBoost.wantsNoLight() || PerformanceMode.wantsNoLight());
    }

    private static void tick(Minecraft mc) {
        boolean dark = lightsOut();
        refresh();
        // The light in the chunks is from when they were built.
        if (wasDark && !dark && mc.level != null) {
            //? if >=26 {
            /*mc.levelExtractor.allChanged();
            *///?} else {
            mc.levelRenderer.allChanged();
            //?}
        }
        wasDark = dark;
    }

    @Override public void onEnable() { refresh(); }
    @Override public void onDisable() { refresh(); }

    /** Sets the brightness this module or "Licht aus" asks for, or puts the player's own back. */
    public static void refresh() {
        var options = Minecraft.getInstance().options;
        var client = dev.crystal.client.CrystalClient.getInstance();
        if (options == null || client == null || client.getModuleManager() == null) return;
        Lighting module = client.getModuleManager().getEnabled(Lighting.class);
        if (module == null && !lightsOut()) {
            restore();
            return;
        }
        double want = module != null ? module.brightness : 16, now = options.gamma().get();
        if (now == want) return;
        if (before == null) before = Math.min(1, now);
        setGamma(want);
    }

    /** Puts the player's own brightness back; false if it was never changed. */
    static boolean restore() {
        if (before == null) return false;
        setGamma(before);
        before = null;
        return true;
    }

    private static void setGamma(double value) {
        ((SimpleOptionAccessor) (Object) Minecraft.getInstance().options.gamma()).crystal$setRawValue(value);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(new SliderSetting("Brightness", () -> brightness, v -> {
            brightness = v;
            refresh();
        }, 1f, 20f, 1f, 0));
    }
}
