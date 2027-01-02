package dev.crystal.client.mixin;

import dev.crystal.client.render.WorldText;
import net.minecraft.client.gui.font.FontSet;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells the kept lines of text when the letters they point at are gone. */
@Mixin(FontSet.class)
public class MixinFontSet {

    @Inject(method = {"reload(Ljava/util/Set;)V", "close"}, at = @At("HEAD"))
    private void blossom$forget(CallbackInfo ci) {
        WorldText.forget();
    }
}
