package dev.crystal.client.mixin;

import dev.crystal.client.module.render.Lighting;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** options.txt gets the player's own brightness, not the full brightness of the module: vanilla refuses to write that one and the own value was gone after a crash. */
@Mixin(Options.class)
public class MixinOptionsSave {

    @Inject(method = "save", at = @At("HEAD"))
    private void crystal$ownBrightness(CallbackInfo ci) {
        Lighting.beforeSave((Options) (Object) this);
    }

    @Inject(method = "save", at = @At("RETURN"))
    private void crystal$brightAgain(CallbackInfo ci) {
        Lighting.afterSave((Options) (Object) this);
    }
}
