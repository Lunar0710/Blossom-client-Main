package dev.crystal.client.mixin;

import org.spongepowered.asm.mixin.Mixin;
//? if >=1.21.6 {
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.hud.LocatorBarHUD;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;
import net.minecraft.client.gui.contextualbar.LocatorBarRenderer;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
//?}

/** The LocatorBarHUD module's heads and label, on top of the vanilla dots. Before 1.21.6 there is no such bar. */
//? if >=1.21.6 {
@Mixin(LocatorBarRenderer.class)
public class MixinLocatorBar {

    @Inject(method = "render", at = @At("TAIL"))
    private void crystal$heads(GuiGraphics ctx, DeltaTracker delta, CallbackInfo ci) {
        Minecraft mc = Minecraft.getInstance();
        var self = mc.getCameraEntity();
        if (CrystalClient.getInstance() == null || self == null || mc.player == null) return;
        LocatorBarHUD module = CrystalClient.getInstance().getModuleManager().getEnabled(LocatorBarHUD.class);
        if (module == null) return;

        int top = ctx.guiHeight() - 29; // the bar: 182 x 5, right above the hotbar
        int middle = Mth.ceil((ctx.guiWidth() - 9) / 2f);
        String[] label = {null};
        double[] nearest = {10}; // degrees from the middle of the view

        mc.player.connection.getWaypointManager().forEachWaypoint(self, waypoint -> {
            var id = waypoint.id().left().orElse(null);
            if (id == null || id.equals(self.getUUID())) return;
            PlayerInfo info = mc.player.connection.getPlayerInfo(id);
            if (info == null) return;

            //? if >=26 {
            /*var camera = mc.gameRenderer.mainCamera();
            *///?} else {
            var camera = mc.gameRenderer.getMainCamera();
            //?}
            //? if >=1.21.9 {
            double yaw = waypoint.yawAngleToCamera(self.level(), camera, entity -> delta.getGameTimeDeltaPartialTick(true));
            //?} else {
            /*double yaw = waypoint.yawAngleToCamera(self.level(), camera);
            *///?}
            if (yaw <= -60 || yaw > 60) return;

            if (module.isHeads()) {
                int x = middle + Mth.floor(yaw * 173 / 2 / 60);
                ctx.fill(x, top - 2, x + 9, top + 7, 0xFF000000);
                PlayerFaceRenderer.draw(ctx, info.getSkin(), x + 1, top - 1, 7);
            }
            if (Math.abs(yaw) < nearest[0]) {
                nearest[0] = Math.abs(yaw);
                //? if >=1.21.9 {
                String name = info.getProfile().name();
                //?} else {
                /*String name = info.getProfile().getName();
                *///?}
                double metres = Math.sqrt(waypoint.distanceSquared(self)); // infinite when the server only sends a direction
                String far = module.isDistance() && Double.isFinite(metres) ? Math.round(metres) + " m" : "";
                label[0] = ((module.isNames() ? name : "") + " " + far).trim();
            }
        });
        if (label[0] != null && !label[0].isEmpty()) {
            ctx.drawString(mc.font, label[0], ctx.guiWidth() / 2 + 96, top - 2, 0xFFFFFFFF);
        }
    }
}
//?} else {
/*@Mixin(net.minecraft.client.Minecraft.class)
public class MixinLocatorBar {
}
*///?}
