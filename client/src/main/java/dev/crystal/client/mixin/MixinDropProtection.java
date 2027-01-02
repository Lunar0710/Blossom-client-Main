package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.player.DropProtection;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LocalPlayer.class)
public class MixinDropProtection {

    @Inject(method = "drop(Z)Z", at = @At("HEAD"), cancellable = true)
    private void crystal$holdBack(boolean fullStack, CallbackInfoReturnable<Boolean> cir) {
        CrystalClient client = CrystalClient.getInstance();
        DropProtection guard = client == null ? null : client.getModuleManager().getEnabled(DropProtection.class);
        if (guard != null && guard.holdBack((LocalPlayer) (Object) this)) cir.setReturnValue(false);
    }
}
