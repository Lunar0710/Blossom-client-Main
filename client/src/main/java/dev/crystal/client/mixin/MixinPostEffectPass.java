package dev.crystal.client.mixin;

// Post effect uniform buffers exist from 1.21.6 on; older versions get an empty mixin.
//? if >=1.21.6 {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.framegraph.FrameGraphBuilder;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.resource.ResourceHandle;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.ColorSaturation;
import dev.crystal.client.module.render.MotionBlur;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import net.minecraft.client.renderer.PostPass;
import net.minecraft.resources.Identifier;

/**
 * Live uniforms for Blossom's color_grade post effect. Vanilla fills a post
 * pass's uniform buffers once from the JSON, so the ColorSaturation sliders
 * would otherwise only apply after a resource reload. Here the buffer is
 * rewritten with the current slider values right before the pass draws, but
 * only when they changed: writing a buffer the GPU may still be reading every
 * frame can make the CPU wait for the GPU.
 */
@Mixin(PostPass.class)
public class MixinPostEffectPass {

    private static final String BLOCK = "CrystalColorGrade";
    private static final String BLUR_BLOCK = "CrystalMotionBlur";

    @Shadow @Final private Map<String, GpuBuffer> customUniforms;

    /** What each buffer was last filled with; a new buffer (after a reload) gets written once. */
    private static final Map<GpuBuffer, float[]> WRITTEN = new java.util.WeakHashMap<>();

    private static boolean changed(GpuBuffer buffer, float... values) {
        float[] last = WRITTEN.get(buffer);
        if (last != null && java.util.Arrays.equals(last, values)) return false;
        WRITTEN.put(buffer, values);
        return true;
    }

    /** Vanilla creates the buffers as uniform-only; writing to them later also needs COPY_DST. */
    @ModifyConstant(method = "<init>", constant = @Constant(intValue = GpuBuffer.USAGE_UNIFORM))
    private int crystal$allowUniformWrites(int usage) {
        return usage | GpuBuffer.USAGE_COPY_DST;
    }

    @Shadow @Final private Identifier outputTargetId;

    /** Blossom's sky reads the depth of the picture it is laid over, so that depth can't be part of the target. */
    //? if >=26 {
    /*@org.spongepowered.asm.mixin.injection.Redirect(method = "lambda$addToFrame$1", require = 0, at = @At(value = "INVOKE",
    *///?} else {
    @org.spongepowered.asm.mixin.injection.Redirect(method = "method_67884", require = 0, at = @At(value = "INVOKE",
    //?}
            target = "Lcom/mojang/blaze3d/pipeline/RenderTarget;getDepthTextureView()Lcom/mojang/blaze3d/textures/GpuTextureView;"))
    private com.mojang.blaze3d.textures.GpuTextureView crystal$noDepth(RenderTarget target) {
        return outputTargetId.getPath().equals("main") && customUniforms.containsKey(dev.crystal.client.render.WorldEffect.BLOCK) ? null : target.getDepthTextureView();
    }

    @Inject(method = "addToFrame", at = @At("HEAD"))
    private void crystal$updateColorGrade(FrameGraphBuilder builder, Map<Identifier, ResourceHandle<RenderTarget>> handles, GpuBufferSlice slice, CallbackInfo ci) {
        if (CrystalClient.getInstance() == null) return;
        dev.crystal.client.render.WorldEffect.fill(customUniforms);
        GpuBuffer blurBuffer = customUniforms.get(BLUR_BLOCK);
        if (blurBuffer != null) {
            MotionBlur blur = CrystalClient.getInstance().getModuleManager().get(MotionBlur.class);
            float[] now = blur == null ? null : blur.values();
            if (now != null && changed(blurBuffer, now)) {
                try (MemoryStack stack = MemoryStack.stackPush()) {
                    var data = Std140Builder.onStack(stack, 16).putFloat(now[0]).putFloat(now[1]).putFloat(now[2]).putFloat(now[3]).get();
                    RenderSystem.getDevice().createCommandEncoder().writeToBuffer(blurBuffer.slice(), data);
                }
            }
        }

        GpuBuffer buffer = customUniforms.get(BLOCK);
        if (buffer == null) return;

        ColorSaturation module = CrystalClient.getInstance().getModuleManager().get(ColorSaturation.class);
        if (module == null) return;
        float[] values = module.values();
        if (!changed(buffer, values)) return;

        try (MemoryStack stack = MemoryStack.stackPush()) {
            Std140Builder block = Std140Builder.onStack(stack, values.length * 4);
            for (float value : values) block.putFloat(value);
            var data = block.get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(buffer.slice(), data);
        }
    }
}
//?} else {
/*@org.spongepowered.asm.mixin.Mixin(net.minecraft.client.Minecraft.class)
public class MixinPostEffectPass {
}
*///?}
