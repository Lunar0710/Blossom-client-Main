package dev.crystal.client.mixin;

//? if >=1.21.9 {
import dev.crystal.client.render.ParticleFrames;
import dev.crystal.client.render.ScratchStack;
import org.lwjgl.system.MemoryStack;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

import java.util.Map;
import java.util.function.Function;
//?}
import org.spongepowered.asm.mixin.Mixin;

/**
 * Particles sit in lists by texture and way of drawing. Most come in runs of the same kind, so the last list is
 * remembered instead of searched for; and Sodium's scratch memory comes from ScratchStack. After Sodium (1000),
 * whose method the second one is in.
 */
//? if >=26 {
/*@Mixin(value = net.minecraft.client.renderer.state.level.QuadParticleRenderState.class, priority = 1500)
*///?} else if >=1.21.9 {
@Mixin(value = net.minecraft.client.renderer.state.QuadParticleRenderState.class, priority = 1500)
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
*///?}
public class MixinParticleState {
    //? if >=1.21.9 {
    @Unique private Object blossom$kind;
    @Unique private Object blossom$list;

    // The lists are emptied after a frame but never taken out of the map.
    @Redirect(method = "add", require = 0, at = @At(value = "INVOKE", target = "Ljava/util/Map;computeIfAbsent(Ljava/lang/Object;Ljava/util/function/Function;)Ljava/lang/Object;", remap = false))
    private Object blossom$sameList(Map<Object, Object> lists, Object kind, Function<Object, Object> fresh) {
        if (kind == blossom$kind && ParticleFrames.on()) return blossom$list;
        Object list = lists.computeIfAbsent(kind, fresh);
        blossom$kind = kind;
        blossom$list = list;
        return list;
    }

    @Redirect(method = "sodium$emitVertices", remap = false, require = 0, at = @At(value = "INVOKE", target = "Lorg/lwjgl/system/MemoryStack;stackPush()Lorg/lwjgl/system/MemoryStack;", remap = false))
    private MemoryStack blossom$scratch() {
        return ParticleFrames.on() ? ScratchStack.push() : MemoryStack.stackPush();
    }
    //?}
}
