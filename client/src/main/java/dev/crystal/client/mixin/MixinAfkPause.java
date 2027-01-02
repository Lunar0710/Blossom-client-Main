package dev.crystal.client.mixin;

import dev.crystal.client.Afk;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An AFK instance opens no pause menu when you tab out of it: that would cost frames and stop your own world. */
@Mixin(Minecraft.class)
public class MixinAfkPause {

    @Inject(method = "pauseGame", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$goOn(boolean onlyPause, CallbackInfo ci) {
        if (Afk.on && !((Minecraft) (Object) this).isWindowActive()) ci.cancel();
    }
}
