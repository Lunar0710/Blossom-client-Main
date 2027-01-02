package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.FogCustomizer;
//? if >=1.21.6 {
import net.minecraft.client.renderer.fog.FogRenderer;
//?} else {
/*import net.minecraft.client.renderer.FogParameters;
import net.minecraft.client.renderer.FogRenderer;
*///?}
import org.joml.Vector4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * FogCustomizer's colour. It has to be in place before the game hands its fog
 * to the shaders: what setupFog returns up to 1.21.11 is only the backdrop
 * behind the sky. From 26 on it returns the whole fog, sent off afterwards.
 */
@Mixin(FogRenderer.class)
public class MixinFogRenderer {

    //? if >=26 {
    /*@Inject(method = "setupFog", at = @At("RETURN"))
    private void crystal$fog(CallbackInfoReturnable<net.minecraft.client.renderer.fog.FogData> cir) {
        net.minecraft.client.renderer.fog.FogData fog = cir.getReturnValue();
        dev.crystal.client.render.WorldEffect.tintFog(fog.color);
        FogCustomizer module = crystal$module();
        if (module == null) return;
        module.tintFog(fog.color);
        if (module.noFog()) {
            fog.environmentalStart = Float.MAX_VALUE / 4;
            fog.environmentalEnd = Float.MAX_VALUE / 2;
            fog.renderDistanceStart = Float.MAX_VALUE / 4;
            fog.renderDistanceEnd = Float.MAX_VALUE / 2;
        }
    }
    *///?} else if >=1.21.6 {
    @Inject(method = "computeFogColor", at = @At("RETURN"))
    private void crystal$color(CallbackInfoReturnable<Vector4f> cir) {
        FogCustomizer module = crystal$module();
        dev.crystal.client.render.WorldEffect.tintFog(cir.getReturnValue());
        if (module != null) module.tintFog(cir.getReturnValue());
    }

    // The fog of whatever the camera is in: 1st and 2nd of the six distances.
    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 0)
    private float crystal$nearStart(float start) {
        FogCustomizer module = crystal$module();
        return module != null && module.noFog() ? Float.MAX_VALUE / 4 : start;
    }

    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 1)
    private float crystal$nearEnd(float end) {
        FogCustomizer module = crystal$module();
        return module != null && module.noFog() ? Float.MAX_VALUE / 2 : end;
    }

    // The fog at the edge of the loaded chunks: 3rd and 4th of the six distances.
    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 2)
    private float crystal$edgeStart(float start) {
        FogCustomizer module = crystal$module();
        return module != null && module.noFog() ? Float.MAX_VALUE / 4 : start;
    }

    @ModifyVariable(method = "updateBuffer", at = @At("HEAD"), argsOnly = true, ordinal = 3)
    private float crystal$edgeEnd(float end) {
        FogCustomizer module = crystal$module();
        return module != null && module.noFog() ? Float.MAX_VALUE / 2 : end;
    }
    //?} else {
    /*@Inject(method = "computeFogColor", at = @At("RETURN"))
    private static void crystal$color(CallbackInfoReturnable<Vector4f> cir) {
        FogCustomizer module = crystal$module();
        dev.crystal.client.render.WorldEffect.tintFog(cir.getReturnValue());
        if (module != null) module.tintFog(cir.getReturnValue());
    }

    @Inject(method = "setupFog", at = @At("RETURN"), cancellable = true)
    private static void crystal$distance(CallbackInfoReturnable<FogParameters> cir) {
        FogCustomizer module = crystal$module();
        FogParameters fog = cir.getReturnValue();
        if (module == null || fog == FogParameters.NO_FOG) return;
        if (!FogCustomizer.inOpenAir()) {
            if (module.noFog()) cir.setReturnValue(new FogParameters(Float.MAX_VALUE / 4, Float.MAX_VALUE / 2, fog.shape(), fog.red(), fog.green(), fog.blue(), fog.alpha()));
            return;
        }
        // The sky's own fog begins at 0: it is what blends the horizon into the sky, so it stays.
        if (fog.start() == 0f) return;
        cir.setReturnValue(new FogParameters(module.start(fog.start()), module.end(fog.end()), fog.shape(),
                fog.red(), fog.green(), fog.blue(), fog.alpha()));
    }
    *///?}

    @org.spongepowered.asm.mixin.Unique
    private static FogCustomizer crystal$module() {
        CrystalClient client = CrystalClient.getInstance();
        return client == null || client.getModuleManager() == null ? null : client.getModuleManager().getEnabled(FogCustomizer.class);
    }
}
