package dev.crystal.client.mixin;

import dev.crystal.client.gui.BlossomWidgets;
import dev.crystal.client.gui.LoadingLook;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A world loading in Blossom's look, in place of the map of chunks. Injected behind vanilla's narration, which stays. */
@Mixin(LevelLoadingScreen.class)
public class MixinLoadingScreen {

    //? if >=1.21.9 {
    @Shadow private net.minecraft.client.multiplayer.LevelLoadTracker loadTracker;
    @Shadow private float smoothedProgress;

    private float crystal$progress() { return loadTracker.hasProgress() ? smoothedProgress : -1f; }
    //?} else {
    /*@Shadow @org.spongepowered.asm.mixin.Final private net.minecraft.server.level.progress.StoringChunkProgressListener progressListener;

    private float crystal$progress() { return Math.max(0, Math.min(100, progressListener.getProgress())) / 100f; }
    *///?}

    @Inject(method = "render", at = @At(value = "FIELD", target = "Lnet/minecraft/client/gui/screens/LevelLoadingScreen;width:I", ordinal = 0),
            cancellable = true, require = 0)
    private void crystal$look(GuiGraphics ctx, int mouseX, int mouseY, float delta, CallbackInfo ci) {
        if (!BlossomWidgets.enabled()) return;
        Screen self = (Screen) (Object) this;
        LoadingLook.draw(ctx, self.width, self.height, Component.translatable("multiplayer.downloadingTerrain").getString(), crystal$progress());
        ci.cancel();
    }
}
