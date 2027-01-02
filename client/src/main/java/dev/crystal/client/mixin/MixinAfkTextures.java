package dev.crystal.client.mixin;

import dev.crystal.client.Afk;
import net.minecraft.client.renderer.texture.TextureManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Full AFK: water, lava and fire don't flow, which would go to the graphics card twenty times a second. */
@Mixin(TextureManager.class)
public class MixinAfkTextures {

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$still(CallbackInfo ci) {
        if (Afk.full) ci.cancel();
    }
}
