package dev.blossom.legacy.mixin;

import net.minecraft.client.render.world.AbstractChunkRenderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractChunkRenderManager.class)
public interface ViewAccessor {
    @Accessor("viewX") double blossom$x();
    @Accessor("viewY") double blossom$y();
    @Accessor("viewZ") double blossom$z();
}
