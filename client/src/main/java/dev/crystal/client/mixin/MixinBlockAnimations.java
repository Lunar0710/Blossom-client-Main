package dev.crystal.client.mixin;

import dev.crystal.client.module.render.LiteBoost;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Every tick Minecraft tries 667 random blocks within 16 and 667 within 32 blocks for smoke, drips and crackling.
 * Blossom Lite shows next to nothing of the farther ones, so it leaves that half out.
 */
@Mixin(ClientLevel.class)
public class MixinBlockAnimations {

    @Inject(method = "doAnimateTick", at = @At("HEAD"), cancellable = true)
    private void crystal$nearOnly(int x, int y, int z, int range, RandomSource random, Block marker, BlockPos.MutableBlockPos pos, CallbackInfo ci) {
        LiteBoost boost = LiteBoost.on();
        if (range > 16 && marker == null && boost != null && boost.skipsFarBlocks()) ci.cancel();
    }
}
