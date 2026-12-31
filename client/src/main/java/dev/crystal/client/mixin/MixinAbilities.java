package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.movement.CreativeFlySpeed;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Abilities;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The own flying speed in creative mode. Only read, never stored, so nothing is left behind when it is switched off. */
@Mixin(Abilities.class)
public class MixinAbilities {

    @Inject(method = "getFlyingSpeed", at = @At("RETURN"), cancellable = true)
    private void blossom$faster(CallbackInfoReturnable<Float> cir) {
        Abilities self = (Abilities) (Object) this;
        if (!self.instabuild) return;
        // The server of a singleplayer world asks as well, for its own copy of the player.
        var player = Minecraft.getInstance().player;
        if (player == null || player.getAbilities() != self || CrystalClient.getInstance() == null) return;
        CreativeFlySpeed module = CrystalClient.getInstance().getModuleManager().getEnabled(CreativeFlySpeed.class);
        if (module != null) cir.setReturnValue(cir.getReturnValueF() * module.factor());
    }
}
