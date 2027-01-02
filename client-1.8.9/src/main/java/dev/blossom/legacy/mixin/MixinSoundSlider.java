package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Blossom;
import dev.blossom.legacy.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The same for the volumes. */
@Mixin(targets = "net.minecraft.client.gui.screen.SoundsScreen$SoundButtonWidget")
public abstract class MixinSoundSlider extends ButtonWidget {
    @Shadow public float volume;

    private MixinSoundSlider() { super(0, 0, 0, ""); }

    @Redirect(method = "mouseDragged(Lnet/minecraft/client/MinecraftClient;II)V", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/screen/SoundsScreen$SoundButtonWidget;drawTexture(IIIIII)V"))
    private void blossom$knob(@Coerce ButtonWidget self, int kx, int ky, int u, int v, int w, int h) {
        if (!Blossom.CLIENT.buttons.on) { drawTexture(kx, ky, u, v, w, h); return; }
        if (u != 0) return;
        float at = x + (width - 4) * volume;
        Draw.round(x, y, at + 4, y + height, Math.min(height / 6f, (at + 4 - x) / 2f), Draw.alpha(Draw.accent(), 0x4D));
        Draw.round(at, y, at + 4, y + height, 2f, 0xFFFFFFFF);
    }
}
