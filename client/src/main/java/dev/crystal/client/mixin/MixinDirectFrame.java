package dev.crystal.client.mixin;

//? if >=1.21.9 <26 {
import dev.crystal.client.render.DirectScreen;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import java.util.function.Consumer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}
import org.spongepowered.asm.mixin.Mixin;

/** A screenshot between two frames needs a picture in the texture (DirectScreen). */
@Mixin(net.minecraft.client.Screenshot.class)
public class MixinDirectFrame {
    //? if >=1.21.9 <26 {
    @Inject(method = "takeScreenshot(Lcom/mojang/blaze3d/pipeline/RenderTarget;ILjava/util/function/Consumer;)V", at = @At("HEAD"))
    private static void crystal$drawAgain(RenderTarget target, int scale, Consumer<NativeImage> done, CallbackInfo ci) {
        DirectScreen.beforeScreenshot(target);
    }
    //?}
}
