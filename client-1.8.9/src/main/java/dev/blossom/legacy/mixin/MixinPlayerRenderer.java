package dev.blossom.legacy.mixin;

import dev.blossom.legacy.wear.Wear;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.client.render.entity.PlayerEntityRenderer;
import net.minecraft.client.render.entity.model.EntityModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerEntityRenderer.class)
public abstract class MixinPlayerRenderer extends LivingEntityRenderer<AbstractClientPlayerEntity> {
    private MixinPlayerRenderer(EntityRenderDispatcher dispatcher, EntityModel model, float shadow) { super(dispatcher, model, shadow); }

    @Inject(method = "<init>(Lnet/minecraft/client/render/entity/EntityRenderDispatcher;Z)V", at = @At("RETURN"))
    private void blossom$dress(EntityRenderDispatcher dispatcher, boolean slim, CallbackInfo ci) { addFeature(new Wear((PlayerEntityRenderer) (Object) this)); }
}
