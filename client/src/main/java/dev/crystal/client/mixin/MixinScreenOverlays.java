package dev.crystal.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.crystal.client.module.render.Overlays;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;

/** Overlays: the pictures the game lays over the whole screen, fainter or not at all. */
//? if >=26 {
/*@Mixin(net.minecraft.client.gui.Hud.class)
*///?} else {
@Mixin(net.minecraft.client.gui.Gui.class)
//?}
public class MixinScreenOverlays {

    @WrapMethod(method = /*? if >=26 {*//*"extractTextureOverlay"*//*?} else {*/"renderTextureOverlay"/*?}*/, require = 0)
    private void crystal$picture(GuiGraphics ctx, Identifier id, float alpha, Operation<Void> draw) {
        Overlays module = Overlays.active();
        float left = module == null ? alpha : alpha * module.picture(id);
        if (left > 0.004f) draw.call(ctx, id, left);
    }

    @WrapMethod(method = /*? if >=26 {*//*"extractPortalOverlay"*//*?} else {*/"renderPortalOverlay"/*?}*/, require = 0)
    private void crystal$portal(GuiGraphics ctx, float alpha, Operation<Void> draw) {
        Overlays module = Overlays.active();
        float left = module == null ? alpha : alpha * module.portal();
        if (left > 0.004f) draw.call(ctx, left);
    }

    @WrapMethod(method = /*? if >=26 {*//*"extractConfusionOverlay"*//*?} else {*/"renderConfusionOverlay"/*?}*/, require = 0)
    private void crystal$nausea(GuiGraphics ctx, float alpha, Operation<Void> draw) {
        Overlays module = Overlays.active();
        float left = module == null ? alpha : alpha * module.nausea();
        if (left > 0.004f) draw.call(ctx, left);
    }

    @WrapMethod(method = /*? if >=26 {*//*"extractVignette"*//*?} else {*/"renderVignette"/*?}*/, require = 0)
    private void crystal$corners(GuiGraphics ctx, Entity entity, Operation<Void> draw) {
        Overlays module = Overlays.active();
        if (module == null || module.corners()) draw.call(ctx, entity);
    }
}
