package dev.crystal.client.mixin;

import dev.crystal.client.gui.BlossomWidgets;
import dev.crystal.client.gui.LoadingLook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The screens between two places paint their own backdrop (panorama, portal, dirt); with Blossom's menu on it is the grove. */
//? if >=1.21.9 {
@Mixin({net.minecraft.client.gui.screens.LevelLoadingScreen.class, net.minecraft.client.gui.screens.GenericMessageScreen.class})
//?} else {
/*@Mixin({net.minecraft.client.gui.screens.ReceivingLevelScreen.class, net.minecraft.client.gui.screens.GenericMessageScreen.class})
*///?}
public class MixinLoadingBackground {

    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$grove(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!BlossomWidgets.enabled()) return;
        Screen self = (Screen) (Object) this;
        LoadingLook.backdrop(ctx, self.width, self.height);
        ci.cancel();
    }

    //? if <1.21.9 {
    /*@Inject(method = "render", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$look(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Screen self = (Screen) (Object) this;
        if (!BlossomWidgets.enabled() || !(self instanceof net.minecraft.client.gui.screens.ReceivingLevelScreen)) return;
        LoadingLook.backdrop(ctx, self.width, self.height);
        LoadingLook.draw(ctx, self.width, self.height, net.minecraft.network.chat.Component.translatable("multiplayer.downloadingTerrain").getString(), -1f);
        ci.cancel();
    }
    *///?}
}
