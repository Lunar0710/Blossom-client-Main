package dev.crystal.client;

import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/**
 * Leaves out mixins that would have nothing to do: SmartCulling's hooks when EntityCulling is
 * installed (ModCompat), the particle ones next to Polydium, and those that only Blossom Lite needs.
 */
public final class LiteMixinPlugin implements IMixinConfigPlugin {

    private static final Set<String> SMART_CULLING = Set.of("MixinSmartCullingEntity", "MixinSmartCullingBlockEntity");
    private static final Set<String> LITE_ONLY = Set.of("MixinLiteItemCount", "MixinUnseenFrames", "MixinBlockAnimations");
    // Polydium (Vulkan) draws particles its own, faster way, and switches that off when another mod is in these classes.
    private static final Set<String> PARTICLES = Set.of("MixinParticleState", "MixinParticleLight");

    @Override
    public boolean shouldApplyMixin(String targetClassName, String mixinClassName) {
        String simple = mixinClassName.substring(mixinClassName.lastIndexOf('.') + 1);
        if (SMART_CULLING.contains(simple)) return ModCompat.replacedBy("SmartCulling") == null;
        if (PARTICLES.contains(simple)) return !FabricLoader.getInstance().isModLoaded("polydium");
        return Lite.ON || !LITE_ONLY.contains(simple);
    }

    @Override public void onLoad(String mixinPackage) {}
    @Override public String getRefMapperConfig() { return null; }
    @Override public void acceptTargets(Set<String> myTargets, Set<String> otherTargets) {}
    @Override public List<String> getMixins() { return null; }
    @Override public void preApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
    @Override public void postApply(String targetClassName, ClassNode targetClass, String mixinClassName, IMixinInfo mixinInfo) {}
}
