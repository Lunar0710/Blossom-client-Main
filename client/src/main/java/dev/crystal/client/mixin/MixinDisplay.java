package dev.crystal.client.mixin;

import dev.crystal.client.render.DisplayCulling;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** How big a display turned out to be when it was last drawn (DisplayCulling). */
@Mixin(Display.class)
public class MixinDisplay implements DisplayCulling.Sized {

    @Unique private Object blossom$of;
    @Unique private float blossom$reach, blossom$height;

    @Override public float blossom$size() { return blossom$reach; }
    @Override public Object blossom$measured() { return blossom$of; }
    @Override public void blossom$measure(Object of, float size) { blossom$of = of; blossom$reach = size; }
    @Override public float blossom$line() { return blossom$height; }
    @Override public void blossom$line(float height) { blossom$height = height; }
}
