package dev.crystal.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.6 {
import dev.crystal.client.gui.HudReuse;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/** Drawing a kept HUD again in Blossom Lite: its letters, items and small pictures are ready; see HudReuse. */
//? if >=1.21.6 {
@Mixin(GuiRenderer.class)
public class MixinGuiRenderer {

    // In braces on purpose: replacements.gradle renames a plain method = "render" for 26.x.
    @Inject(method = {"render"}, at = @At("HEAD"))
    private void crystal$begin(CallbackInfo ci) {
        HudReuse.drawing(true);
    }

    @Inject(method = {"render"}, at = @At("RETURN"))
    private void crystal$end(CallbackInfo ci) {
        HudReuse.drawing(false);
    }

    @Inject(method = {"prepareText", "prepareItemElements", "preparePictureInPicture", "clearUnusedOversizedItemRenderers"}, at = @At("HEAD"), cancellable = true)
    private void crystal$ready(CallbackInfo ci) {
        if (HudReuse.reusing()) ci.cancel();
    }
}
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
public class MixinGuiRenderer {
}
*///?}
