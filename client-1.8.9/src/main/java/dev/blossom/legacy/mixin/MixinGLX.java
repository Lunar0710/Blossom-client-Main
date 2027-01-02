package dev.blossom.legacy.mixin;

import com.mojang.blaze3d.platform.GLX;
import dev.blossom.legacy.Turbo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GLX.class)
public class MixinGLX {
    /** Turbo stores the world in buffers whatever the game's own switch for them says. */
    @Inject(method = "supportsVbo()Z", at = @At("HEAD"), cancellable = true)
    private static void blossom$buffers(CallbackInfoReturnable<Boolean> cir) { if (Turbo.on()) cir.setReturnValue(true); }
}
