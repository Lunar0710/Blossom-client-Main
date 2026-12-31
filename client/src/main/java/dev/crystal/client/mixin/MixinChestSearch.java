package dev.crystal.client.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import dev.crystal.client.module.misc.ChestSearch;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AbstractContainerScreen.class)
public class MixinChestSearch {

    @Inject(method = /*? if >=26 {*//*"extractSlot"*//*?} else {*/"renderSlot"/*?}*/, at = @At("HEAD"))
    private void crystal$match(CallbackInfo ci, @Local(argsOnly = true) GuiGraphics ctx, @Local(argsOnly = true) Slot slot) {
        ChestSearch.slot(this, ctx, slot);
    }

    @Inject(method = "slotClicked", at = @At("HEAD"))
    private void crystal$clicked(CallbackInfo ci) {
        ChestSearch.clicked(this);
    }
}
