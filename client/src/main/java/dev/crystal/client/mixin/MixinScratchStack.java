package dev.crystal.client.mixin;

import dev.crystal.client.module.render.FastFrames;
import dev.crystal.client.render.ScratchStack;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Sodium asks for scratch memory for every face of an item and every box of a mob (ScratchStack). */
@Pseudo
@Mixin(targets = {
        "net.caffeinemc.mods.sodium.client.render.immediate.model.BakedModelEncoder",
        "net.caffeinemc.mods.sodium.client.render.immediate.model.EntityRenderer"}, remap = false)
public class MixinScratchStack {

    @Redirect(method = {"writeQuadVertices*", "renderCuboid*"}, require = 0,
            at = @At(value = "INVOKE", target = "Lorg/lwjgl/system/MemoryStack;stackPush()Lorg/lwjgl/system/MemoryStack;"))
    private static MemoryStack crystal$scratch() {
        return FastFrames.uses("scratch") ? ScratchStack.push() : MemoryStack.stackPush();
    }
}
