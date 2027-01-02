package dev.crystal.client.mixin;

import dev.crystal.client.Afk;
import dev.crystal.client.gui.GuiRender;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Black in place of world and HUD, Blossom's too, and a line saying why. */
//? if >=26 {
/*@Mixin(net.minecraft.client.gui.Hud.class)
*///?} else {
@Mixin(net.minecraft.client.gui.Gui.class)
//?}
public class MixinAfkHud {

    @Inject(method = /*? if >=26 {*//*"extractRenderState"*//*?} else {*/"render"/*?}*/, at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$black(CallbackInfo ci, @com.llamalad7.mixinextras.sugar.Local(argsOnly = true) GuiGraphics ctx) {
        if (!Afk.on) return;
        var window = Minecraft.getInstance().getWindow();
        ctx.fill(0, 0, window.getGuiScaledWidth(), window.getGuiScaledHeight(), 0xFF000000);
        String text = Afk.full ? "Voll-AFK: Es wird nichts gezeichnet" : "AFK-Modus: Welt, HUD und Ton sind aus";
        GuiRender.text(ctx, text, (window.getGuiScaledWidth() - GuiRender.width(text)) / 2, window.getGuiScaledHeight() / 2 - 4, 0xFF9A9A9F);
        ci.cancel();
    }
}
