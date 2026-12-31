package dev.crystal.client.mixin;

//? if >=1.21.9 <26 {
import dev.crystal.client.render.DirectScreen;
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}
import org.spongepowered.asm.mixin.Mixin;

/** The rest of DirectScreen's work: clearing, reading, and leaving out the copy to the window. */
//? if >=1.21.9 <26 {
@Mixin(com.mojang.blaze3d.opengl.GlCommandEncoder.class)
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
*///?}
public class MixinDirectScreen {
    //? if >=1.21.9 <26 {
    @Inject(method = "presentTexture", at = @At("HEAD"), cancellable = true)
    private void crystal$noCopy(GpuTextureView view, CallbackInfo ci) {
        if (DirectScreen.shown(view.texture())) ci.cancel();
    }

    @Inject(method = "clearDepthTexture", at = @At("HEAD"), cancellable = true)
    private void crystal$clearDepth(GpuTexture texture, double value, CallbackInfo ci) {
        if (DirectScreen.clearDepth(texture, value)) ci.cancel();
    }

    @Inject(method = "clearColorTexture", at = @At("HEAD"))
    private void crystal$clearColor(GpuTexture texture, int value, CallbackInfo ci) { DirectScreen.beforeRead(texture); }

    @Inject(method = "copyTextureToBuffer(Lcom/mojang/blaze3d/textures/GpuTexture;Lcom/mojang/blaze3d/buffers/GpuBuffer;JLjava/lang/Runnable;IIIII)V", at = @At("HEAD"))
    private void crystal$readBuffer(GpuTexture texture, GpuBuffer buffer, long offset, Runnable done, int mip, int x, int y, int w, int h, CallbackInfo ci) {
        DirectScreen.beforeRead(texture);
    }

    @Inject(method = "copyTextureToTexture", at = @At("HEAD"))
    private void crystal$readTexture(GpuTexture from, GpuTexture to, int mip, int x, int y, int fromX, int fromY, int w, int h, CallbackInfo ci) {
        DirectScreen.beforeRead(from);
    }
    //?}
}
