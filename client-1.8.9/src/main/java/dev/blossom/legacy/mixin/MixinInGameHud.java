package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Blossom;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.client.util.Window;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(InGameHud.class)
public class MixinInGameHud {
    @Inject(method = "render(F)V", at = @At("TAIL"))
    private void blossom$hud(float delta, CallbackInfo ci) { Blossom.drawHud(MinecraftClient.getInstance()); }

    @Inject(method = "showCrosshair()Z", at = @At("HEAD"), cancellable = true)
    private void blossom$crosshair(CallbackInfoReturnable<Boolean> cir) {
        if (Blossom.CROSSHAIR.enabled && !MinecraftClient.getInstance().options.debugEnabled) cir.setReturnValue(false);
    }

    @Inject(method = "renderScoreboardObjective(Lnet/minecraft/scoreboard/ScoreboardObjective;Lnet/minecraft/client/util/Window;)V", at = @At("HEAD"), cancellable = true)
    private void blossom$scoreboard(ScoreboardObjective objective, Window window, CallbackInfo ci) {
        if (!Blossom.SCOREBOARD.enabled) return;
        Blossom.SCOREBOARD.show(objective);
        ci.cancel();
    }
}
