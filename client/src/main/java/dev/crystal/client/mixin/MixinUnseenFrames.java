package dev.crystal.client.mixin;

//? if >=1.21.9 <26 {
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.crystal.client.render.DirectScreen;
import org.lwjgl.opengl.GL11C;
import org.spongepowered.asm.mixin.injection.At;
//?}
import org.spongepowered.asm.mixin.Mixin;

/** Frames the monitor couldn't show stay out of the window (DirectScreen). */
@Mixin(com.mojang.blaze3d.systems.RenderSystem.class)
public class MixinUnseenFrames {
    //? if >=1.21.9 <26 {
    @WrapOperation(method = "flipFrame", require = 0, at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSwapBuffers(J)V"))
    private static void crystal$swap(long window, Operation<Void> original) {
        if (DirectScreen.unseen()) {
            GL11C.glFlush();
            return;
        }
        original.call(window);
        DirectScreen.swapped();
    }
    //?}
}
