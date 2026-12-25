package dev.crystal.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.6 {
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.hud.LocatorBarHUD;
import net.minecraft.client.waypoints.ClientWaypointManager;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
//?}

/** LocatorBar's "Hide Bar": without waypoints the game shows the experience bar as before. */
//? if >=1.21.6 {
@Mixin(ClientWaypointManager.class)
public class MixinWaypointManager {

    @Inject(method = "hasWaypoints", at = @At("HEAD"), cancellable = true)
    private void crystal$hideBar(CallbackInfoReturnable<Boolean> cir) {
        if (CrystalClient.getInstance() == null) return;
        LocatorBarHUD module = CrystalClient.getInstance().getModuleManager().getEnabled(LocatorBarHUD.class);
        if (module != null && module.isHidden()) cir.setReturnValue(false);
    }
}
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
public class MixinWaypointManager {
}
*///?}
