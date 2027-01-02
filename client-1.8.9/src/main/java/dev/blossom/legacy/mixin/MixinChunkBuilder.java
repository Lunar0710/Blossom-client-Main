package dev.blossom.legacy.mixin;

import com.google.common.util.concurrent.Futures;
import com.google.common.util.concurrent.ListenableFuture;
import com.mojang.blaze3d.platform.GLX;
import dev.blossom.legacy.Turbo;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.chunk.ChunkBuilder;
import net.minecraft.client.render.world.ChunkRenderHelperImpl;
import net.minecraft.client.world.BuiltChunk;
import net.minecraft.client.world.ChunkAssemblyHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ChunkBuilder.class)
public class MixinChunkBuilder {
    @Inject(method = "upload(Lnet/minecraft/client/render/RenderLayer;Lnet/minecraft/client/render/BufferBuilder;Lnet/minecraft/client/world/BuiltChunk;Lnet/minecraft/client/world/ChunkAssemblyHelper;)Lcom/google/common/util/concurrent/ListenableFuture;", at = @At("HEAD"), cancellable = true)
    private void blossom$fill(RenderLayer layer, BufferBuilder buffer, BuiltChunk chunk, ChunkAssemblyHelper helper, CallbackInfoReturnable<ListenableFuture<Object>> cir) {
        if (!MinecraftClient.getInstance().isOnThread()) return;
        // A chunk from before buffers were switched on or off: it is about to be thrown away.
        boolean stale = GLX.supportsVbo() == chunk instanceof ChunkRenderHelperImpl;
        if (!stale && !Turbo.on()) return;
        if (!stale) Turbo.fill(chunk, layer, buffer);
        buffer.offset(0, 0, 0);
        cir.setReturnValue(Futures.<Object>immediateFuture(null));
    }

    /** The game builds chunks on two threads, however many there are. */
    @ModifyConstant(method = "<init>()V", constant = @Constant(intValue = 2))
    private int blossom$threads(int usual) { return blossom$workers(); }

    @ModifyConstant(method = "<init>()V", constant = @Constant(intValue = 5))
    private int blossom$buffers(int usual) { return blossom$workers() + 3; }

    /** Stopping waits until all of them are back. */
    @ModifyConstant(method = "stop()V", constant = @Constant(intValue = 5))
    private int blossom$allBuffers(int usual) { return blossom$workers() + 3; }

    private static int blossom$workers() { return Math.max(2, Math.min(4, Runtime.getRuntime().availableProcessors() / 2)); }
}
