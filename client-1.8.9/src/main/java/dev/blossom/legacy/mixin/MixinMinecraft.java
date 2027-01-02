package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Blossom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import org.lwjgl.opengl.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public class MixinMinecraft {
    @Inject(method = "tick()V", at = @At("TAIL"))
    private void blossom$tick(CallbackInfo ci) { Blossom.tick((MinecraftClient) (Object) this); }

    @ModifyVariable(method = "setScreen(Lnet/minecraft/client/gui/screen/Screen;)V", at = @At("HEAD"), argsOnly = true)
    private Screen blossom$menus(Screen screen) { return Blossom.swap((MinecraftClient) (Object) this, screen); }

    /** A screen without VSync is no reason to crash (Pylon throws there, LWJGL 2 does not). */
    @Redirect(method = "initializeGame()V", at = @At(value = "INVOKE", target = "Lorg/lwjgl/opengl/Display;setVSyncEnabled(Z)V", remap = false))
    private void blossom$vsync(boolean on) {
        try {
            Display.setVSyncEnabled(on);
        } catch (RuntimeException e) {
            Blossom.LOG.warn("VSync could not be set: {}", e.getMessage());
        }
    }
}
