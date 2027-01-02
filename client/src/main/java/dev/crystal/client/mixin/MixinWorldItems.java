package dev.crystal.client.mixin;

//? if >=1.21.11 {
import dev.crystal.client.render.ItemFaces;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}
import net.minecraft.client.renderer.LevelRenderer;
import org.spongepowered.asm.mixin.Mixin;

/** Tells ItemFaces when items are in the world, and not in a menu or the hand. */
@Mixin(LevelRenderer.class)
public class MixinWorldItems {
    //? if >=1.21.11 {
    @Inject(method = {"submitEntities", "submitBlockEntities"}, require = 0, at = @At("HEAD"))
    private void blossom$world(CallbackInfo ci) { ItemFaces.world(true); }

    @Inject(method = {"submitEntities", "submitBlockEntities"}, require = 0, at = @At("RETURN"))
    private void blossom$done(CallbackInfo ci) { ItemFaces.world(false); }
    //?}
}
