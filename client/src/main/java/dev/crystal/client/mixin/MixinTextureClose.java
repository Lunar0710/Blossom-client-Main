package dev.crystal.client.mixin;

import dev.crystal.client.gui.HudReuse;
import net.minecraft.client.renderer.texture.AbstractTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A closed texture (new skin, cover picture or font) must not be drawn from a kept HUD or a kept line of text; see HudReuse and WorldText. */
@Mixin(AbstractTexture.class)
public class MixinTextureClose {

    @Inject(method = "close", at = @At("HEAD"))
    private void crystal$closed(CallbackInfo ci) {
        HudReuse.textureClosed();
        dev.crystal.client.render.WorldText.forget();
    }
}
