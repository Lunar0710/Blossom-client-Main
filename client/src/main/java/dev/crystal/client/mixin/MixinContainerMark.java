package dev.crystal.client.mixin;

import dev.crystal.client.module.render.BlossomLogo;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Blossom's logo and name in the corner of an open chest or inventory. On the background: the screens with a recipe book draw the rest their own way. */
//? if >=26 {
/*@Mixin(Screen.class)
*///?} else {
@Mixin(AbstractContainerScreen.class)
//?}
public class MixinContainerMark {

    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("TAIL"), require = 0)
    private void crystal$mark(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        Screen screen = (Screen) (Object) this;
        // From 26 on the containers use the background of every other screen.
        if (!(screen instanceof AbstractContainerScreen)) return;
        BlossomLogo.watermark(ctx, screen.width, screen.height);
    }
}
