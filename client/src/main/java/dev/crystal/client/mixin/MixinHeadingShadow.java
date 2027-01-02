package dev.crystal.client.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** Headings on the option screens without the hard shadow, which reads as a second, blurred print under a smooth font. */
//? if >=1.21.11 {
@Mixin(targets = "net.minecraft.client.gui.GuiGraphics$RenderingTextCollector")
public class MixinHeadingShadow {

    //? if >=26 {
    /*private static final String TEXT = "Lnet/minecraft/client/renderer/state/gui/GuiTextRenderState;";
    *///?} else {
    private static final String TEXT = "Lnet/minecraft/client/gui/render/state/GuiTextRenderState;";
    //?}

    @org.spongepowered.asm.mixin.injection.ModifyArg(
            method = "accept(Lnet/minecraft/client/gui/TextAlignment;IILnet/minecraft/client/gui/ActiveTextCollector$Parameters;Lnet/minecraft/util/FormattedCharSequence;)V",
            at = @org.spongepowered.asm.mixin.injection.At(value = "INVOKE", target = TEXT + "<init>(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;Lorg/joml/Matrix3x2fc;IIIIZZLnet/minecraft/client/gui/navigation/ScreenRectangle;)V"),
            index = 7, require = 0)
    private boolean crystal$noShadow(boolean shadow) {
        return shadow && !dev.crystal.client.gui.BlossomWidgets.onMenu();
    }
}
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
public class MixinHeadingShadow {
}
*///?}
