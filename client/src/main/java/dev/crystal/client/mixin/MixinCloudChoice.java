package dev.crystal.client.mixin;

import dev.crystal.client.render.WorldEffect;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** No blocky clouds in front of a sky of Blossom's; the player's own option stays as it is. */
@Mixin(Options.class)
public class MixinCloudChoice {

    //? if >=26 {
    /*@Inject(method = "getCloudStatus", at = @At("HEAD"), cancellable = true, require = 0)
    *///?} else {
    @Inject(method = "getCloudsType", at = @At("HEAD"), cancellable = true, require = 0)
    //?}
    private void crystal$noClouds(CallbackInfoReturnable<CloudStatus> cir) {
        if (WorldEffect.hidesClouds()) cir.setReturnValue(CloudStatus.OFF);
    }
}
