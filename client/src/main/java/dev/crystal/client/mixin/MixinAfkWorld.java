package dev.crystal.client.mixin;

import dev.crystal.client.Afk;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An AFK instance does not draw the world. */
@Mixin(GameRenderer.class)
public class MixinAfkWorld {

    @Inject(method = "renderLevel", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$skip(CallbackInfo ci) {
        if (Afk.on) ci.cancel();
    }
}
