package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Combo;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPlayerInteractionManager.class)
public class MixinInteraction {
    @Inject(method = "attackEntity", at = @At("HEAD"))
    private void blossom$attack(PlayerEntity player, Entity target, CallbackInfo ci) { Combo.attacked(target); }
}
