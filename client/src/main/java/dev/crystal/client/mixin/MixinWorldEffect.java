package dev.crystal.client.mixin;

//? if >=1.21.6 {
import com.mojang.blaze3d.resource.CrossFrameResourcePool;
import dev.crystal.client.render.WorldEffect;
import net.minecraft.client.renderer.GameRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The two places WorldEffect needs: the world's projection, and the moment between the world and the hand. */
@Mixin(GameRenderer.class)
public class MixinWorldEffect {

    @Shadow @Final private CrossFrameResourcePool resourcePool;

    //? if >=26 {
    /*@ModifyArg(method = "renderLevel", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/ProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"))
    *///?} else {
    @ModifyArg(method = "renderLevel", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/renderer/PerspectiveProjectionMatrixBuffer;getBuffer(Lorg/joml/Matrix4f;)Lcom/mojang/blaze3d/buffers/GpuBufferSlice;"))
    //?}
    private Matrix4f crystal$projection(Matrix4f matrix) {
        WorldEffect.projection(matrix);
        return matrix;
    }

    @Inject(method = "renderLevel", require = 0, at = @At(value = "INVOKE", ordinal = 0,
            target = "Lcom/mojang/blaze3d/systems/RenderSystem;getDevice()Lcom/mojang/blaze3d/systems/GpuDevice;"))
    private void crystal$paint(net.minecraft.client.DeltaTracker delta, CallbackInfo ci) {
        WorldEffect.draw(resourcePool);
    }
}
//?} else {
/*@org.spongepowered.asm.mixin.Mixin(net.minecraft.client.Minecraft.class)
public class MixinWorldEffect {
}
*///?}
