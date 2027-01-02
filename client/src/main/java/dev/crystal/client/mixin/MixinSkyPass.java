package dev.crystal.client.mixin;

//? if >=1.21.6 {
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import dev.crystal.client.render.WorldEffect;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The steps of an effect always replace their picture. Blossom's sky is laid over it instead, which saves copying the whole screen twice. */
@Mixin(PostChain.class)
public class MixinSkyPass {

    @ModifyArg(method = "createPass", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;withFragmentShader(Lnet/minecraft/resources/Identifier;)Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;"))
    private static Identifier crystal$shader(Identifier shader) {
        WorldEffect.building(shader);
        return shader;
    }

    @Redirect(method = "createPass", require = 0, at = @At(value = "INVOKE",
            target = "Lcom/mojang/blaze3d/pipeline/RenderPipeline$Builder;build()Lcom/mojang/blaze3d/pipeline/RenderPipeline;"))
    private static RenderPipeline crystal$blend(RenderPipeline.Builder builder) {
        int way = WorldEffect.blending();
        if (way == 0) return builder.build();
        //? if >=26 {
        /*var factor = new BlendFunction(com.mojang.blaze3d.platform.BlendFactor.DST_COLOR, com.mojang.blaze3d.platform.BlendFactor.ZERO);
        return builder.withColorTargetState(new com.mojang.blaze3d.pipeline.ColorTargetState(way == 1 ? factor : BlendFunction.TRANSLUCENT)).build();
        *///?} else {
        var factor = new BlendFunction(com.mojang.blaze3d.platform.SourceFactor.DST_COLOR, com.mojang.blaze3d.platform.DestFactor.ZERO);
        return builder.withBlend(way == 1 ? factor : BlendFunction.TRANSLUCENT).build();
        //?}
    }
}
//?} else {
/*@org.spongepowered.asm.mixin.Mixin(net.minecraft.client.Minecraft.class)
public class MixinSkyPass {
}
*///?}
