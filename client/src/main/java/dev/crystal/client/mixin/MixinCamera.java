package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.movement.Freelook;
import dev.crystal.client.module.movement.Snaplook;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//? if >=26 {
/*import dev.crystal.client.util.FovControl;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
*///?}

/**
 * Freelook and Snaplook change where the camera looks by replacing the yaw and
 * pitch that Camera.update() reads from the player, rather than overwriting
 * the yaw/pitch fields afterwards.
 *
 * The old TAIL approach only changed those two float fields. Rendering uses the
 * rotation quaternion and direction vectors that setRotation() derives, and the
 * third-person camera position is computed from them too, so the view never
 * actually turned. Feeding the values in before setRotation() runs keeps all
 * of that consistent, including the orbit in third person.
 */
@Mixin(Camera.class)
public class MixinCamera {

    @Shadow private Entity entity;
    @Shadow private float eyeHeight;

    /** OldAnimations: the camera is down as soon as you sneak, instead of gliding there. */
    @Inject(method = "tick", at = @At("TAIL"))
    private void crystal$quickSneak(CallbackInfo ci) {
        if (entity == null || !isLocalPlayer(entity)) return;
        var old = dev.crystal.client.module.render.OldAnimations.active();
        if (old != null && old.quickSneak()) eyeHeight = entity.getEyeHeight();
    }

    //? if >=26 {
    /*private static final String ALIGN = "alignWithEntity";

    @Inject(method = "calculateFov", at = @At("RETURN"), cancellable = true)
    private void crystal$fov(CallbackInfoReturnable<Float> cir) {
        float fov = FovControl.adjust(cir.getReturnValue());
        if (fov != cir.getReturnValue()) cir.setReturnValue(fov);
    }
    *///?} else {
    private static final String ALIGN = "setup";
    //?}

    @Redirect(method = ALIGN, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewYRot(F)F"))
    private float crystal$cameraYaw(Entity entity, float tickDelta) {
        var photo = dev.crystal.client.util.CameraView.current();
        if (photo != null) return photo.yaw();
        float yaw = entity.getViewYRot(tickDelta);
        if (!isLocalPlayer(entity)) return yaw;
        yaw += dev.crystal.client.gui.SetupScreen.sway();

        Freelook freelook = freelook();
        if (freelook != null) return freelook.getCameraYaw();

        Snaplook snaplook = snaplook();
        return snaplook != null ? snaplook.snap(yaw) : yaw;
    }

    @Redirect(method = ALIGN, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getViewXRot(F)F"))
    private float crystal$cameraPitch(Entity entity, float tickDelta) {
        var photo = dev.crystal.client.util.CameraView.current();
        if (photo != null) return photo.pitch();
        float pitch = entity.getViewXRot(tickDelta);
        if (!isLocalPlayer(entity)) return pitch;

        Freelook freelook = freelook();
        return freelook != null ? freelook.getCameraPitch() : pitch;
    }

    /** The photo mode's own distance. The game still shortens it at walls. */
    @org.spongepowered.asm.mixin.injection.ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true)
    private float crystal$photoDistance(float distance) {
        var photo = dev.crystal.client.util.CameraView.current();
        return photo == null ? distance : photo.distance();
    }

    private static boolean isLocalPlayer(Entity entity) {
        return CrystalClient.getInstance() != null && entity == Minecraft.getInstance().player;
    }

    // Twice per frame: a map probe, no Optional or lambdas.
    private static Freelook freelook() {
        Freelook module = CrystalClient.getInstance().getModuleManager().getEnabled(Freelook.class);
        return module != null && module.isActive() ? module : null;
    }

    private static Snaplook snaplook() {
        Snaplook module = CrystalClient.getInstance().getModuleManager().getEnabled(Snaplook.class);
        return module != null && module.isActive() ? module : null;
    }
}
