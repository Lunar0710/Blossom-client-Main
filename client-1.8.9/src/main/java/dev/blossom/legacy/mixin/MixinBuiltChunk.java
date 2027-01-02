package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Turbo;
import net.minecraft.client.world.BuiltChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BuiltChunk.class)
public class MixinBuiltChunk implements Turbo.Holder {
    /** One for each RenderLayer. */
    @Unique private Turbo.Piece[] blossom$pieces;

    @Override public Turbo.Piece[] blossom$pieces() {
        if (blossom$pieces == null) blossom$pieces = new Turbo.Piece[4];
        return blossom$pieces;
    }

    /** Moved to another place or deleted. */
    @Inject(method = "method_10171()V", at = @At("TAIL"))
    private void blossom$release(CallbackInfo ci) { if (blossom$pieces != null) Turbo.release(blossom$pieces); }
}
