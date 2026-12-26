package dev.crystal.client.mixin;

import dev.crystal.client.Afk;
import net.minecraft.client.Options;
import net.minecraft.sounds.SoundSource;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** An AFK instance is silent: the game doesn't start a sound with no volume. The sliders keep their values. */
@Mixin(Options.class)
public class MixinAfkSound {

    @Inject(method = "getSoundSourceVolume", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$silent(SoundSource source, CallbackInfoReturnable<Float> cir) {
        if (Afk.on) cir.setReturnValue(0f);
    }

    //? if >=1.21.11 {
    @Inject(method = "getFinalSoundSourceVolume", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$silentToo(SoundSource source, CallbackInfoReturnable<Float> cir) {
        if (Afk.on) cir.setReturnValue(0f);
    }
    //?}
}
