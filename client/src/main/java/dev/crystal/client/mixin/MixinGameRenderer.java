package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.util.FovControl;
import dev.crystal.client.module.render.NoHurtCam;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(GameRenderer.class)
public class MixinGameRenderer {

    // Optional, so a version without this method still starts.
    // In braces, so the rename of widgets' render() for 26.1 leaves it alone.
    @Inject(method = {"render"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void onRenderFrame(CallbackInfo ci) {
        //? if >=1.21.9 <26 {
        dev.crystal.client.render.DirectScreen.begin();
        // Full AFK: no menus or HUD either, the window keeps its last picture. Decided anew each frame, right above.
        if (dev.crystal.client.render.DirectScreen.empty()) { ci.cancel(); return; }
        //?}
    }

    @Inject(method = "bobHurt", at = @At("HEAD"), cancellable = true)
    private void onTiltViewWhenHurt(CallbackInfo ci) {
        if (CrystalClient.getInstance() == null) return;

        NoHurtCam noHurtCam = CrystalClient.getInstance().getModuleManager().getEnabled(NoHurtCam.class);
        if (noHurtCam != null && noHurtCam.strength() <= 0f) ci.cancel();
    }

    /** NoHurtCam above 0 %: the tilt vanilla reads from its "damage tilt" option, scaled down. */
    //? if >=26 {
    /*@com.llamalad7.mixinextras.injector.ModifyExpressionValue(method = "bobHurt", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/state/OptionsRenderState;damageTiltStrength:D"))
    private double crystal$scaleTilt(double tilt) {
        if (CrystalClient.getInstance() == null) return tilt;
        NoHurtCam noHurtCam = CrystalClient.getInstance().getModuleManager().getEnabled(NoHurtCam.class);
        return noHurtCam == null ? tilt : tilt * noHurtCam.strength();
    }
    *///?} else {
    @org.spongepowered.asm.mixin.injection.Redirect(method = "bobHurt", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/OptionInstance;get()Ljava/lang/Object;"))
    private Object crystal$scaleTilt(net.minecraft.client.OptionInstance<?> option) {
        Object value = option.get();
        if (CrystalClient.getInstance() == null) return value;
        NoHurtCam noHurtCam = CrystalClient.getInstance().getModuleManager().getEnabled(NoHurtCam.class);
        if (noHurtCam != null && value instanceof Double tilt) return tilt * noHurtCam.strength();
        return value;
    }
    //?}

    // From 26.1 on the camera computes the FOV; see MixinCamera.
    //? if <26 {
    @Inject(method = "getFov", at = @At("RETURN"), cancellable = true)
    private void onGetFov(CallbackInfoReturnable<Float> cir) {
        float fov = FovControl.adjust(cir.getReturnValue());
        if (fov != cir.getReturnValue()) cir.setReturnValue(fov);
    }
    //?}
}
