package dev.crystal.client.mixin;

import dev.crystal.client.util.PingMeter;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.ping.ClientboundPongResponsePacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Answers to PingMeter; all others go on to Minecraft's own ping chart. */
@Mixin(ClientPacketListener.class)
public class MixinPong {

    @Inject(method = "handlePongResponse", at = @At("HEAD"), cancellable = true)
    private void crystal$ping(ClientboundPongResponsePacket packet, CallbackInfo ci) {
        if (PingMeter.answered(packet.time())) ci.cancel();
    }
}
