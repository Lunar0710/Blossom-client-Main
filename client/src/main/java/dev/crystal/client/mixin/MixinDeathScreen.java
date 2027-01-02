package dev.crystal.client.mixin;

import dev.crystal.client.gui.BlossomWidgets;
import dev.crystal.client.gui.DeathLook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/** The death screen in Blossom's look. Its buttons and their one second of waiting stay vanilla's. */
@Mixin(DeathScreen.class)
public class MixinDeathScreen {

    @Shadow @Final private Component causeOfDeath;
    @Shadow @Final private List<Button> exitButtons;
    @Unique private DeathLook crystal$look;

    @Inject(method = "init", at = @At("TAIL"))
    private void crystal$place(CallbackInfo ci) {
        if (!BlossomWidgets.enabled()) return;
        Screen self = (Screen) (Object) this;
        if (crystal$look == null) crystal$look = new DeathLook(self.getTitle(), causeOfDeath);
        // Room above them for the killer and the numbers.
        int y = Math.min(self.height - 56, Math.max(150, self.height / 2 + 30));
        for (Button button : exitButtons) {
            button.setY(y);
            y += 24;
        }
    }

    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At("HEAD"), cancellable = true)
    private void crystal$backdrop(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!BlossomWidgets.enabled()) return;
        Screen self = (Screen) (Object) this;
        DeathLook.backdrop(ctx, self.width, self.height);
        ci.cancel();
    }

    @Inject(method = "render", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            //? if >=26 {
            /*target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"),
            *///?} else {
            target = "Lnet/minecraft/client/gui/screens/Screen;render(Lnet/minecraft/client/gui/GuiGraphics;IIF)V"),
            //?}
            cancellable = true)
    private void crystal$draw(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (crystal$look == null || !BlossomWidgets.enabled()) return;
        Screen self = (Screen) (Object) this;
        int buttons = exitButtons.isEmpty() ? self.height / 4 + 72 : exitButtons.get(0).getY();
        crystal$look.draw(ctx, self.width, self.height, buttons);
        ci.cancel();
    }
}
