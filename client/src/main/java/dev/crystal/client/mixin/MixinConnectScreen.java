package dev.crystal.client.mixin;

import dev.crystal.client.gui.BlossomWidgets;
import dev.crystal.client.gui.LoadingLook;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.TransferState;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Connecting to a server in Blossom's look. Injected behind vanilla's narration, which stays. */
@Mixin(ConnectScreen.class)
public class MixinConnectScreen {

    @Shadow private Component status;

    @Inject(method = "startConnecting", at = @At("HEAD"))
    private static void crystal$joining(Screen parent, Minecraft mc, ServerAddress address, ServerData data, boolean quickPlay, TransferState transfer, CallbackInfo ci) {
        LoadingLook.joining(data);
    }

    @Inject(method = "render", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/ConnectScreen;font:Lnet/minecraft/client/gui/Font;"),
            cancellable = true, require = 0)
    private void crystal$look(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!BlossomWidgets.enabled()) return;
        Screen self = (Screen) (Object) this;
        LoadingLook.draw(ctx, self.width, self.height, status.getString(), -1f);
        ci.cancel();
    }
}
