package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.gui.BlossomWidgets;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla's buttons keep their stone texture on every screen Blossom does not
 * draw itself. With Blossom's menu on they get its flat row instead.
 *
 * Only plain buttons and option buttons are touched: the small ones that draw
 * an icon of their own paint it inside this method, and cancelling it would
 * leave them blank.
 */
@Mixin(AbstractButton.class)
public class MixinButtonSkin {

    @Inject(method = "renderWidget(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$blossomSkin(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (CrystalClient.getInstance() == null) return;

        Object self = this;
        //? if >=1.21.11 {
        // Buttons with a picture (recipe book, language) draw it in here too, so only the ones with nothing but text.
        if (!(self instanceof Button.Plain) && !(self instanceof CycleButton)) return;
        //?} else {
        /*if (!(self instanceof Button) && !(self instanceof CycleButton)) return;
        *///?}
        // Shows its state with a picture (locked_button and unlocked_button in this mod's own look).
        if (self instanceof net.minecraft.client.gui.components.LockIconButton) return;

        var menu = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.misc.CustomMainMenu.class);
        if (menu == null || !menu.isEnabled()) return;

        AbstractButton button = (AbstractButton) self;
        BlossomWidgets.button(ctx, button.getX(), button.getY(), button.getWidth(), button.getHeight(),
                button.getMessage(), button.isHoveredOrFocused(), button.active, 1f);
        ci.cancel();
    }
}
