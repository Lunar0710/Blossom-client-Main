package dev.crystal.client.mixin;

//? if >=1.21.11 {
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import com.mojang.blaze3d.vertex.PoseStack;
import dev.crystal.client.render.ItemFaces;
import java.util.List;
import net.minecraft.client.renderer.item.ItemStackRenderState;
//? if >=26 {
/*import net.minecraft.client.resources.model.geometry.BakedQuad;
*///?} else {
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.spongepowered.asm.mixin.Shadow;
//?}
import org.spongepowered.asm.mixin.injection.At;
//?}
import org.spongepowered.asm.mixin.Mixin;

/** Hands in only the sides of an item that the camera can see (ItemFaces). */
//? if >=1.21.11 {
@Mixin(ItemStackRenderState.LayerRenderState.class)
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
*///?}
public class MixinItemFaces {
    //? if >=26 {
    /*@ModifyExpressionValue(method = "submit", require = 0, at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;quads:Ljava/util/List;"))
    private List<BakedQuad> blossom$seen(List<BakedQuad> all, @Local(argsOnly = true) PoseStack pose) {
        return ItemFaces.seen(all, pose.last().pose(), null);
    }
    *///?} else if >=1.21.11 {
    @Shadow private RenderType renderType;

    @ModifyExpressionValue(method = "submit", require = 0, at = @At(value = "FIELD", target = "Lnet/minecraft/client/renderer/item/ItemStackRenderState$LayerRenderState;quads:Ljava/util/List;"))
    private List<BakedQuad> blossom$seen(List<BakedQuad> all, @Local(argsOnly = true) PoseStack pose) {
        return ItemFaces.seen(all, pose.last().pose(), renderType);
    }
    //?}
}
