package dev.crystal.client.mixin;

import dev.crystal.client.gui.ChatHudDrag;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** HUD elements can be dragged while the chat is open ({@link ChatHudDrag}), and sums are worked out (ChatCalculator). */
@Mixin(ChatScreen.class)
public class MixinChatScreenDrag {

    @Shadow protected EditBox input;

    @Inject(method = "render", at = @At("TAIL"))
    private void crystal$drag(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ChatHudDrag.frame((Screen) (Object) this, ctx, mouseX, mouseY);
        dev.crystal.client.gui.ScreenshotToast.chatFrame(ctx, mouseX, mouseY);
        Screen self = (Screen) (Object) this;
        dev.crystal.client.util.Emoji.draw(ctx, input, self.width, self.height, mouseX, mouseY);
        if (input != null) dev.crystal.client.module.misc.ChatCalculator.draw(ctx, input.getValue(), ((Screen) (Object) this).height);
    }

    @Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
    private void crystal$sum(String typed, boolean remember, CallbackInfo ci) {
        if (dev.crystal.client.module.misc.ChatCalculator.take(typed)) ci.cancel();
    }

    /** Tab after ":he" puts the heart in, before the game's own suggestions take the key. */
    //? if >=1.21.9 {
    @Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void crystal$emoji(net.minecraft.client.input.KeyEvent key, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (key.key() == 258 && dev.crystal.client.util.Emoji.tab(input)) cir.setReturnValue(true);
    }
    //?} else {
    /*@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
    private void crystal$emoji(int key, int scan, int mods, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (key == 258 && dev.crystal.client.util.Emoji.tab(input)) cir.setReturnValue(true);
    }
    *///?}

    @Inject(method = "removed", at = @At("HEAD"))
    private void crystal$drop(CallbackInfo ci) {
        ChatHudDrag.drop();
    }
}
