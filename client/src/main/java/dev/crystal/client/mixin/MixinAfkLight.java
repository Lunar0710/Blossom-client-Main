package dev.crystal.client.mixin;

import dev.crystal.client.Afk;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * An AFK instance keeps no light. The game works the queue off while it draws the world,
 * which never happens there: the updates would only pile up, hour after hour.
 */
@Mixin(ClientLevel.class)
public class MixinAfkLight {

    @Inject(method = "queueLightUpdate", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$none(Runnable update, CallbackInfo ci) {
        if (Afk.on) ci.cancel();
    }

    /** What changed blocks leave behind in the light engine, every few seconds. */
    @Inject(method = "tickEntities", at = @At("HEAD"), require = 0)
    private void crystal$drain(CallbackInfo ci) {
        ClientLevel level = (ClientLevel) (Object) this;
        if (Afk.on && level.getGameTime() % 100 == 0) level.getChunkSource().getLightEngine().runLightUpdates();
    }

    /** The search for blocks that smoke, drip or make a noise: none of it would be seen or heard. */
    @Inject(method = "animateTick", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$still(CallbackInfo ci) {
        if (Afk.on) ci.cancel();
    }

    /** Full AFK: only you and what is within eight blocks, which could push you, still moves. */
    @Inject(method = "tickNonPassenger", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$far(Entity entity, CallbackInfo ci) {
        if (!Afk.full) return;
        var player = Minecraft.getInstance().player;
        if (player != null && entity != player && entity != player.getRootVehicle() && entity.distanceToSqr(player) > 64) ci.cancel();
    }
}
