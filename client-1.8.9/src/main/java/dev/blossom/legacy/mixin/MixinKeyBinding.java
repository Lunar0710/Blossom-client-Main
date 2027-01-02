package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Blossom;
import net.minecraft.client.option.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(KeyBinding.class)
public class MixinKeyBinding {
    @Inject(method = "onKeyPressed(I)V", at = @At("HEAD"))
    private static void blossom$pressed(int code, CallbackInfo ci) { Blossom.pressed(code); }
}
