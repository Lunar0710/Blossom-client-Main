package dev.crystal.client.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.hud.VanillaHud;
import net.minecraft.client.DeltaTracker;
//? if >=26 {
/*import net.minecraft.client.gui.Hud;
*///?} else {
import net.minecraft.client.gui.Gui;
//?}
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * MinecraftHUD: draws the hotbar, the hearts and the hunger bar where the HUD editor put them.
 * Minecraft draws hearts and hunger as part of the hotbar, so its move is taken back for them first.
 */
//? if >=26 {
/*@Mixin(Hud.class)
*///?} else {
@Mixin(Gui.class)
//?}
public class MixinVanillaHud {

    @Unique
    private static VanillaHud crystal$hud() {
        CrystalClient client = CrystalClient.getInstance();
        return client == null ? null : client.getModuleManager().getEnabled(VanillaHud.class);
    }

    @Unique
    private static void crystal$at(GuiGraphics ctx, VanillaHud.Part part, Runnable draw) {
        ctx.pose().pushMatrix();
        part.apply(ctx);
        draw.run();
        ctx.pose().popMatrix();
    }

    @WrapMethod(method = "renderHotbarAndDecorations")
    private void crystal$hotbar(GuiGraphics ctx, DeltaTracker delta, Operation<Void> original) {
        VanillaHud hud = crystal$hud();
        if (hud == null) original.call(ctx, delta);
        else crystal$at(ctx, hud.hotbar, () -> original.call(ctx, delta));
    }

    @WrapMethod(method = "renderPlayerHealth")
    private void crystal$health(GuiGraphics ctx, Operation<Void> original) {
        VanillaHud hud = crystal$hud();
        if (hud == null) {
            original.call(ctx);
            return;
        }
        ctx.pose().pushMatrix();
        hud.hotbar.undo(ctx);
        original.call(ctx);
        ctx.pose().popMatrix();
    }

    /** The horse's hearts stand where the hunger bar is, and go with it. */
    @WrapMethod(method = "renderVehicleHealth")
    private void crystal$vehicle(GuiGraphics ctx, Operation<Void> original) {
        VanillaHud hud = crystal$hud();
        if (hud == null) {
            original.call(ctx);
            return;
        }
        ctx.pose().pushMatrix();
        hud.hotbar.undo(ctx);
        hud.hunger.apply(ctx);
        original.call(ctx);
        ctx.pose().popMatrix();
    }

    @WrapMethod(method = "renderHearts")
    private void crystal$hearts(GuiGraphics ctx, Player player, int x, int y, int rowHeight, int regen, float max, int health,
                                int shown, int absorption, boolean blink, Operation<Void> original) {
        VanillaHud hud = crystal$hud();
        if (hud == null) original.call(ctx, player, x, y, rowHeight, regen, max, health, shown, absorption, blink);
        else crystal$at(ctx, hud.hearts, () -> original.call(ctx, player, x, y, rowHeight, regen, max, health, shown, absorption, blink));
    }

    @WrapMethod(method = "renderArmor")
    private static void crystal$armor(GuiGraphics ctx, Player player, int y, int rows, int rowHeight, int x, Operation<Void> original) {
        VanillaHud hud = crystal$hud();
        if (hud == null) original.call(ctx, player, y, rows, rowHeight, x);
        else crystal$at(ctx, hud.hearts, () -> original.call(ctx, player, y, rows, rowHeight, x));
    }

    @WrapMethod(method = "renderFood")
    private void crystal$food(GuiGraphics ctx, Player player, int y, int right, Operation<Void> original) {
        VanillaHud hud = crystal$hud();
        if (hud == null) original.call(ctx, player, y, right);
        else crystal$at(ctx, hud.hunger, () -> original.call(ctx, player, y, right));
    }

    @WrapMethod(method = "renderAirBubbles")
    private void crystal$air(GuiGraphics ctx, Player player, int hearts, int y, int right, Operation<Void> original) {
        VanillaHud hud = crystal$hud();
        if (hud == null) original.call(ctx, player, hearts, y, right);
        else crystal$at(ctx, hud.hunger, () -> original.call(ctx, player, hearts, y, right));
    }
}
