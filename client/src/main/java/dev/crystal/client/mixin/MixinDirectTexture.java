package dev.crystal.client.mixin;

//? if >=1.21.9 <26 {
import dev.crystal.client.render.DirectScreen;
import com.mojang.blaze3d.opengl.DirectStateAccess;
import com.mojang.blaze3d.textures.GpuTexture;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?}
import org.spongepowered.asm.mixin.Mixin;

/** Drawing into Minecraft's main picture goes into the window (DirectScreen). */
//? if >=1.21.9 <26 {
@Mixin({com.mojang.blaze3d.opengl.GlTexture.class, com.mojang.blaze3d.opengl.GlTextureView.class})
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
*///?}
public class MixinDirectTexture {
    //? if >=1.21.9 <26 {
    @Inject(method = "getFbo", at = @At("HEAD"), cancellable = true)
    private void crystal$window(DirectStateAccess access, GpuTexture depth, CallbackInfoReturnable<Integer> cir) {
        Object self = this;
        GpuTexture color = self instanceof com.mojang.blaze3d.opengl.GlTextureView view ? view.texture() : (GpuTexture) self;
        if (DirectScreen.replaces(color, depth)) cir.setReturnValue(0);
    }
    //?}
}
