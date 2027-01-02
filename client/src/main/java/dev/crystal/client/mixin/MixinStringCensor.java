package dev.crystal.client.mixin;

import dev.crystal.client.module.misc.StreamerUtils;
import net.minecraft.util.StringDecomposer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * StreamerUtils' anti-leak: all text the game measures or draws comes through here, so the server's
 * scoreboard, tab list, titles and boss bars are covered like the chat.
 */
@Mixin(StringDecomposer.class)
public class MixinStringCensor {

    @ModifyVariable(method = "iterateFormatted(Ljava/lang/String;ILnet/minecraft/network/chat/Style;Lnet/minecraft/network/chat/Style;Lnet/minecraft/util/FormattedCharSink;)Z",
            at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private static String crystal$censor(String text) {
        return StreamerUtils.censor(text);
    }
}
