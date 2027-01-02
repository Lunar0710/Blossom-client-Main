package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Blossom;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** The first four numbers are the colour of a hit: red, green, blue, strength. */
@Mixin(LivingEntityRenderer.class)
public class MixinLivingRenderer {
    private static final String TINT = "method_10252(Lnet/minecraft/entity/LivingEntity;FZ)Z", PUT = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;";

    private static float blossom$part(int shift, float usual) { return Blossom.HIT_COLOR.enabled ? (Blossom.HIT_COLOR.color.value >> shift & 255) / 255f : usual; }

    @ModifyArg(method = TINT, at = @At(value = "INVOKE", target = PUT, ordinal = 0, remap = false))
    private float blossom$red(float v) { return blossom$part(16, v); }

    @ModifyArg(method = TINT, at = @At(value = "INVOKE", target = PUT, ordinal = 1, remap = false))
    private float blossom$green(float v) { return blossom$part(8, v); }

    @ModifyArg(method = TINT, at = @At(value = "INVOKE", target = PUT, ordinal = 2, remap = false))
    private float blossom$blue(float v) { return blossom$part(0, v); }

    @ModifyArg(method = TINT, at = @At(value = "INVOKE", target = PUT, ordinal = 3, remap = false))
    private float blossom$strength(float v) { return Blossom.HIT_COLOR.enabled ? Blossom.HIT_COLOR.strength.value / 100f : v; }
}
