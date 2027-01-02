package dev.crystal.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.6 {
import dev.crystal.client.gui.HudReuse;
import net.minecraft.client.gui.render.GuiRenderer;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/** Drawing a kept HUD again in Blossom Lite: its letters, items and small pictures are ready; see HudReuse. */
//? if >=1.21.6 {
@Mixin(GuiRenderer.class)
public class MixinGuiRenderer {

    // In braces on purpose: replacements.gradle renames a plain method = "render" for 26.x.
    @Inject(method = {"render"}, at = @At("HEAD"))
    private void crystal$begin(CallbackInfo ci) {
        HudReuse.drawing(true);
    }

    @Inject(method = {"render"}, at = @At("RETURN"))
    private void crystal$end(CallbackInfo ci) {
        HudReuse.drawing(false);
    }

    //? if =1.21.11 {
    // The finished triangles are kept as well: they lie in the graphics card's memory already.
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private java.util.List<Object> draws;
    @org.spongepowered.asm.mixin.Shadow private int firstDrawIndexAfterBlur;
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private java.util.Map<?, net.minecraft.client.renderer.MappableRingBuffer> vertexBuffers;
    @org.spongepowered.asm.mixin.Unique private final java.util.List<Object> crystal$draws = new java.util.ArrayList<>();
    @org.spongepowered.asm.mixin.Unique private int crystal$afterBlur;
    @org.spongepowered.asm.mixin.Unique private boolean crystal$turn;

    @Inject(method = "prepare", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/render/GuiRenderer;preparePictureInPicture()V"), cancellable = true)
    private void crystal$keptMeshes(CallbackInfo ci) {
        if (HudReuse.reusing() && !crystal$draws.isEmpty() && !dev.crystal.client.util.BenchClock.without("mesh")) {
            draws.addAll(crystal$draws);
            HudReuse.keptMeshes++;
            firstDrawIndexAfterBlur = crystal$afterBlur;
            ci.cancel();
            return;
        }
        // Only now: the turn also marks until when the card reads a buffer, and that was up to the last kept frame.
        if (crystal$turn) for (var buffer : vertexBuffers.values()) buffer.rotate();
        crystal$turn = true;
    }

    @Inject(method = "prepare", at = @At("RETURN"))
    private void crystal$keep(CallbackInfo ci) {
        if (HudReuse.reusing() && !crystal$draws.isEmpty() && !dev.crystal.client.util.BenchClock.without("mesh")) return;
        crystal$draws.clear();
        crystal$draws.addAll(draws);
        crystal$afterBlur = firstDrawIndexAfterBlur;
    }

    /** Left to the next time the HUD is built, see above. */
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = {"render"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/MappableRingBuffer;rotate()V"))
    private void crystal$later(net.minecraft.client.renderer.MappableRingBuffer buffer, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> rotate) {}
    //?}

    //? if >=26.2 {
    /*// The same on 26.2, where one object holds the triangles and hands its buffers back at the end of a frame.
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final private java.util.List<Object> draws;
    @org.spongepowered.asm.mixin.Shadow private int firstDrawIndexAfterBlur;
    @org.spongepowered.asm.mixin.Shadow @org.spongepowered.asm.mixin.Final
    private net.minecraft.client.renderer.StagedVertexBuffer vertexBuffer;
    @org.spongepowered.asm.mixin.Unique private final java.util.List<Object> crystal$draws = new java.util.ArrayList<>();
    @org.spongepowered.asm.mixin.Unique private int crystal$afterBlur;
    @org.spongepowered.asm.mixin.Unique private boolean crystal$open, crystal$same;

    @Inject(method = "prepare", at = @At("HEAD"), cancellable = true)
    private void crystal$keptMeshes(CallbackInfo ci) {
        crystal$same = HudReuse.reusing() && crystal$open && !crystal$draws.isEmpty() && !dev.crystal.client.util.BenchClock.without("mesh");
        if (crystal$same) {
            draws.addAll(crystal$draws);
            HudReuse.keptMeshes++;
            firstDrawIndexAfterBlur = crystal$afterBlur;
            ci.cancel();
            return;
        }
        // Only now: this also marks until when the card reads the buffers, and that was up to the last kept frame.
        if (crystal$open) vertexBuffer.endFrame();
        crystal$open = true;
    }

    @Inject(method = "prepare", at = @At("RETURN"))
    private void crystal$keep(CallbackInfo ci) {
        if (crystal$same) return;
        crystal$draws.clear();
        crystal$draws.addAll(draws);
        crystal$afterBlur = firstDrawIndexAfterBlur;
    }

    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = {"render"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;upload()V"))
    private void crystal$uploadOnce(net.minecraft.client.renderer.StagedVertexBuffer buffer, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> upload) {
        if (!crystal$same) upload.call(buffer);
    }

    // Left to the next time the HUD is built, see above.
    @com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation(method = {"render"}, at = {
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;endDraw()V"),
            @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/StagedVertexBuffer;endFrame()V")})
    private void crystal$later(net.minecraft.client.renderer.StagedVertexBuffer buffer, com.llamalad7.mixinextras.injector.wrapoperation.Operation<Void> end) {}
    *///?}

    @Inject(method = {"prepareText", "prepareItemElements", "preparePictureInPicture", "clearUnusedOversizedItemRenderers"}, at = @At("HEAD"), cancellable = true)
    private void crystal$ready(CallbackInfo ci) {
        if (HudReuse.reusing()) ci.cancel();
    }
}
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
public class MixinGuiRenderer {
}
*///?}
