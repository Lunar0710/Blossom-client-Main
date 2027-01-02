package dev.crystal.client.mixin;

import dev.crystal.client.Afk;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** An AFK instance asks the server for two chunks, so it holds hardly any. */
@Mixin(Options.class)
public class MixinAfkDistance {

    @ModifyArg(method = "buildPlayerInformation", index = 1, require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ClientInformation;<init>"))
    private int crystal$near(int chunks) {
        return Afk.on ? 2 : chunks;
    }
}
