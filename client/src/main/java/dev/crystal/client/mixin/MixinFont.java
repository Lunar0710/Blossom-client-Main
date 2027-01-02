package dev.crystal.client.mixin;

import net.minecraft.client.gui.Font;
import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.11 <26 {
import dev.crystal.client.render.WorldText;
import net.minecraft.util.FormattedCharSequence;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
//?}

/** Lines of text in the world are laid out once instead of in every frame (WorldText). */
@Mixin(Font.class)
public abstract class MixinFont {

    //? if >=1.21.11 <26 {
    // Another mod may lay out text its own way: then its way stays.
    @Redirect(method = {"drawInBatch(Lnet/minecraft/util/FormattedCharSequence;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V",
            "drawInBatch(Lnet/minecraft/network/chat/Component;FFIZLorg/joml/Matrix4f;Lnet/minecraft/client/renderer/MultiBufferSource;Lnet/minecraft/client/gui/Font$DisplayMode;II)V"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/Font;prepareText(Lnet/minecraft/util/FormattedCharSequence;FFIZZI)Lnet/minecraft/client/gui/Font$PreparedText;"), require = 0)
    private Font.PreparedText blossom$known(Font font, FormattedCharSequence line, float x, float y, int color, boolean shadow, boolean empty, int background) {
        return WorldText.of(font, line, x, y, color, shadow, empty, background);
    }
    //?}
}
