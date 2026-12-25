package dev.crystal.client.module.render;

import com.mojang.blaze3d.platform.NativeImage;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.gui.GuiRender;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.util.ColorUtil;
import java.util.List;
import net.minecraft.client.renderer.texture.DynamicTexture;

/**
 * Recolours the flash mobs and players get when they take damage (vanilla:
 * translucent red). Works by repainting the hurt rows of Minecraft's overlay
 * texture, see {@link dev.crystal.client.mixin.MixinOverlayTexture}.
 */
public class HitColor extends Module {

    /** Vanilla's hurt tint. The alpha is how much of the mob's own picture stays: 70%, under 30% red. */
    private static final int VANILLA = 0xB2FF0000;

    private static DynamicTexture overlay;

    private int color = 0xFF7C6AF5;
    private float strength = 45f;
    private boolean rainbow = false;
    private float rainbowSpeed = 3f;
    private int painted = VANILLA;

    public HitColor() {
        super("HitColor", "Eigene Farbe, in der Getroffene aufleuchten", ModuleCategory.RENDER);
        // Not while Blossom Lite leaves this module out: its texture is never replaced there.
        if (runsInThisMode()) CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, e -> sync());
    }

    public static void attach(DynamicTexture texture) {
        overlay = texture;
    }

    private void sync() {
        int wanted = isEnabled() ? ColorUtil.withAlphaPercent(rainbow ? ColorUtil.rainbow(rainbowSpeed) : color, 100f - strength) : VANILLA;
        if (wanted == painted || overlay == null) return;
        NativeImage image = overlay.getPixels();
        if (image == null) return;
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 16; x++) image.setPixel(x, y, wanted);
        }
        overlay.upload();
        painted = wanted;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new ColorSetting("Color", () -> color, v -> color = v, 0xFF7C6AF5),
                new SliderSetting("Strength", () -> strength, v -> strength = v, 5f, 100f, 5f, 0),
                new BooleanSetting("Rainbow", () -> rainbow, v -> rainbow = v, false),
                new SliderSetting("Rainbow Speed", () -> rainbowSpeed, v -> rainbowSpeed = v, 0.5f, 10f, 0.5f, 1));
    }

    /** {@code base} as it looks on something that was just hit; for the menu's preview. */
    public int tint(int base) {
        return GuiRender.blend(base, 0xFF000000 | (rainbow ? ColorUtil.rainbow(rainbowSpeed) : color), strength / 100f);
    }
}
