package dev.crystal.client.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.crystal.client.module.player.TotemPops;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * TotemPops: the totem that flies at the screen when yours is used, smaller,
 * lower or not at all. Drawn as part of the GUI up to 1.21.5, in front of the
 * camera from 1.21.6 on.
 */
//? if >=1.21.6 {
@Mixin(net.minecraft.client.renderer.ScreenEffectRenderer.class)
//?} else {
/*@Mixin(net.minecraft.client.renderer.GameRenderer.class)
*///?}
public class MixinTotemAnimation {

    @Inject(method = "renderItemActivationAnimation", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$hidden(CallbackInfo ci) {
        if (TotemPops.animationSize() <= 0f) ci.cancel();
    }

    @WrapOperation(method = "renderItemActivationAnimation", require = 0,
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;translate(FFF)V"))
    private void crystal$lower(PoseStack pose, float x, float y, float z, Operation<Void> move) {
        float down = TotemPops.animationDrop();
        // The game throws it to a random side; the small one flies straight.
        boolean straight = TotemPops.fliesStraight();
        //? if >=1.21.6 {
        // It comes towards the camera from z = -10; the same share of the view all the way.
        move.call(pose, straight ? 0f : x, (straight ? 0f : y) + z * 0.7f * down, z);
        //?} else {
        /*var window = net.minecraft.client.Minecraft.getInstance().getWindow();
        float middle = window.getGuiScaledHeight() / 2f;
        move.call(pose, straight ? window.getGuiScaledWidth() / 2f : x, (straight ? middle : y) + middle * down, z);
        *///?}
    }

    @WrapOperation(method = "renderItemActivationAnimation", require = 0,
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/vertex/PoseStack;scale(FFF)V"))
    private void crystal$smaller(PoseStack pose, float x, float y, float z, Operation<Void> scale) {
        float size = TotemPops.animationSize();
        scale.call(pose, x * size, y * size, z * size);
    }
}
