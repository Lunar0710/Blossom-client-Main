package dev.crystal.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.6 {
import dev.crystal.client.gui.HudReuse;
//? if >=26 {
/*import net.minecraft.client.renderer.state.gui.GuiRenderState;
*///?} else {
import net.minecraft.client.gui.render.state.GuiRenderState;
//?}
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/** The list of what the HUD draws, kept for the next frames in Blossom Lite; see HudReuse. */
//? if >=1.21.6 {
@Mixin(GuiRenderState.class)
public class MixinGuiRenderState {

    @Inject(method = "reset", at = @At("HEAD"), cancellable = true)
    private void crystal$keep(CallbackInfo ci) {
        if (HudReuse.keepsList()) ci.cancel();
    }

    //? if >=26 {
    /*@Inject(method = {"addItem", "addText", "addPicturesInPictureState", "addGuiElement", "nextStratum", "blurBeforeThisStratum", "up"}, at = @At("HEAD"), cancellable = true)
    *///?} else {
    @Inject(method = {"submitItem", "submitText", "submitPicturesInPictureState", "submitGuiElement", "nextStratum", "blurBeforeThisStratum", "up"}, at = @At("HEAD"), cancellable = true)
    //?}
    private void crystal$addNothing(CallbackInfo ci) {
        if (HudReuse.reusing()) ci.cancel();
    }

    //? if <1.21.9 {
    /*@Inject(method = "down", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$stay(CallbackInfo ci) {
        if (HudReuse.reusing()) ci.cancel();
    }
    *///?}
}
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
public class MixinGuiRenderState {
}
*///?}
