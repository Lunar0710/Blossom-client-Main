package dev.crystal.client.mixin;

import dev.crystal.client.gui.ChatHudDrag;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** HUD elements can be dragged while the chat is open ({@link ChatHudDrag}). */
@Mixin(ChatScreen.class)
public class MixinChatScreenDrag {

    @Inject(method = "render", at = @At("TAIL"))
    private void crystal$drag(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        ChatHudDrag.frame((Screen) (Object) this, ctx, mouseX, mouseY);
    }

    @Inject(method = "removed", at = @At("HEAD"))
    private void crystal$drop(CallbackInfo ci) {
        ChatHudDrag.drop();
    }
}
