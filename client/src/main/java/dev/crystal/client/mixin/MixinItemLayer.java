package dev.crystal.client.mixin;

//? if >=1.21.11 {
import dev.crystal.client.render.ItemBounds;
import java.util.function.Supplier;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import org.joml.Matrix4f;
import org.joml.Vector3fc;
import org.spongepowered.asm.mixin.Shadow;
//?}
import org.spongepowered.asm.mixin.Mixin;

/** Lets ItemBounds see what decides an item's size. */
//? if >=1.21.11 {
@Mixin(ItemStackRenderState.LayerRenderState.class)
public class MixinItemLayer implements ItemBounds.Layer {
    @Shadow private Supplier<Vector3fc[]> extents;
    //? if >=26 {
    /*@Shadow private net.minecraft.client.resources.model.cuboid.ItemTransform itemTransform;
    @Shadow private Matrix4f localTransform;
    *///?} else {
    @Shadow net.minecraft.client.renderer.block.model.ItemTransform transform;
    //?}

    @Override public Supplier<?> crystal$extents() { return extents; }

    //? if >=26 {
    /*@Override public Object crystal$transform() { return itemTransform; }
    @Override public Matrix4f crystal$local() { return localTransform; }
    *///?} else {
    @Override public Object crystal$transform() { return transform; }
    @Override public Matrix4f crystal$local() { return null; }
    //?}
}
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
public class MixinItemLayer {}
*///?}
