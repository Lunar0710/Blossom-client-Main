package dev.blossom.legacy.mixin;

import dev.blossom.legacy.wear.Acting;
import net.minecraft.client.render.entity.model.BiPedModel;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Emotes move the figure after the game has. Armour is such a figure too, so it goes along. */
@Mixin(BiPedModel.class)
public class MixinFigure {
    private static final String POSE = "setAngles(FFFFFFLnet/minecraft/entity/Entity;)V";

    @Inject(method = POSE, at = @At("HEAD"))
    private void blossom$before(float a, float b, float c, float d, float e, float f, Entity who, CallbackInfo ci) { Acting.restore((BiPedModel) (Object) this); }

    @Inject(method = POSE, at = @At("TAIL"))
    private void blossom$emote(float a, float b, float c, float d, float e, float f, Entity who, CallbackInfo ci) { Acting.pose((BiPedModel) (Object) this, who); }
}
