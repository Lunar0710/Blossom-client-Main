package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Blossom;
import net.minecraft.entity.player.PlayerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerInventory.class)
public class MixinInventory {
    /** While zooming the wheel changes the zoom, not the slot. */
    @Inject(method = "scrollInHotbar(I)V", at = @At("HEAD"), cancellable = true)
    private void blossom$wheel(int by, CallbackInfo ci) { if (Blossom.wheel(by)) ci.cancel(); }
}
