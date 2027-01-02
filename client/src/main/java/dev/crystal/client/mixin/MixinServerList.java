package dev.crystal.client.mixin;

import dev.crystal.client.gui.BlossomWidgets;
import dev.crystal.client.gui.ServerCard;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Room for Blossom's server cards: higher and wider rows than vanilla's. */
@Mixin(ServerSelectionList.class)
public class MixinServerList {

    @ModifyVariable(method = "<init>", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private static int crystal$rowHeight(int height) {
        return BlossomWidgets.enabled() ? ServerCard.ROW : height;
    }

    @Inject(method = "getRowWidth", at = @At("HEAD"), cancellable = true)
    private void crystal$rowWidth(CallbackInfoReturnable<Integer> cir) {
        if (BlossomWidgets.enabled()) cir.setReturnValue(ServerCard.rowWidth(((AbstractWidget) (Object) this).getWidth()));
    }
}
