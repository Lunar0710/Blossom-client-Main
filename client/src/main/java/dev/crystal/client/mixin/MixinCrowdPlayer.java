package dev.crystal.client.mixin;

import dev.crystal.client.module.render.CrowdBoost;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** CrowdBoost: far players in a crowd go without what can't be seen from there. */
//? if >=1.21.9 {
@Mixin(net.minecraft.client.renderer.entity.player.AvatarRenderer.class)
//?} else {
/*@Mixin(net.minecraft.client.renderer.entity.player.PlayerRenderer.class)
*///?}
public class MixinCrowdPlayer {

    //? if >=1.21.9 {
    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Avatar;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void blossom$simpler(net.minecraft.world.entity.Avatar player, AvatarRenderState state, float partial, CallbackInfo ci) { CrowdBoost.simplify(state); }
    //?} else {
    /*@Inject(method = "extractRenderState(Lnet/minecraft/client/player/AbstractClientPlayer;Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;F)V", at = @At("TAIL"))
    private void blossom$simpler(net.minecraft.client.player.AbstractClientPlayer player, AvatarRenderState state, float partial, CallbackInfo ci) { CrowdBoost.simplify(state); }
    *///?}
}
