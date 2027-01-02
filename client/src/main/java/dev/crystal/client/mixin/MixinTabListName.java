package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.BlossomLogo;
import net.minecraft.client.gui.components.PlayerTabOverlay;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** BlossomLogo in the tab list: the logo in front of Blossom players' names. */
@Mixin(PlayerTabOverlay.class)
public class MixinTabListName {

    @Inject(method = "getNameForDisplay", at = @At("RETURN"), cancellable = true)
    private void crystal$logo(PlayerInfo info, CallbackInfoReturnable<Component> cir) {
        CrystalClient client = CrystalClient.getInstance();
        BlossomLogo logo = client == null ? null : client.getModuleManager().getEnabled(BlossomLogo.class);
        if (logo == null || !BlossomLogo.usesCrystal(info.getProfile().id(), info.getProfile().name())) return;
        cir.setReturnValue(BlossomLogo.withLogo(cir.getReturnValue(), info.getProfile().id(), info.getProfile().name()));
    }
}
