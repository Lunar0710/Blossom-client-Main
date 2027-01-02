package dev.crystal.client.mixin;

import dev.crystal.client.gui.BlossomWidgets;
import dev.crystal.client.gui.ServerCard;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.FaviconTexture;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Arrays;

/** Draws a server as Blossom's card. Vanilla's row still runs for the one frame in which it starts the ping. */
@Mixin(targets = "net.minecraft.client.gui.screens.multiplayer.ServerSelectionList$OnlineServerEntry")
public abstract class MixinServerCard {

    @Shadow @Final private JoinMultiplayerScreen screen;
    @Shadow @Final private ServerData serverData;
    @Shadow @Final private FaviconTexture icon;
    @Shadow private byte[] lastIconBytes;

    @Shadow private boolean uploadServerIcon(byte[] bytes) { throw new AssertionError(); }
    @Shadow public abstract void updateServerList();
    @Shadow private void swap(int from, int to) { throw new AssertionError(); }

    @Unique private int crystal$x, crystal$y, crystal$w;
    @Unique private boolean crystal$pinging;

    @Unique
    private ServerSelectionList crystal$list() {
        for (var child : screen.children()) if (child instanceof ServerSelectionList list) return list;
        return null;
    }

    @Unique
    private int crystal$index() {
        ServerSelectionList list = crystal$list();
        return list == null ? -1 : list.children().indexOf((Object) this);
    }

    @Unique
    private void crystal$draw(GuiGraphics ctx, int mx, int my) {
        byte[] bytes = serverData.getIconBytes();
        if (!Arrays.equals(bytes, lastIconBytes)) {
            if (uploadServerIcon(bytes)) lastIconBytes = bytes;
            else {
                serverData.setIconBytes(null);
                updateServerList();
            }
        }
        ServerSelectionList list = crystal$list();
        int index = crystal$index();
        ServerCard.draw(ctx, serverData, icon.textureLocation(), crystal$x, crystal$y, crystal$w, mx, my,
                list != null && (Object) list.getSelected() == this, index > 0, index >= 0 && index < screen.getServers().size() - 1);
    }

    //? if >=1.21.9 {
    //? if >=26 {
    /*private static final String DRAW = "extractContent";
    *///?} else {
    private static final String DRAW = "renderContent";
    //?}

    @Inject(method = DRAW, at = @At("HEAD"), cancellable = true)
    private void crystal$card(GuiGraphics ctx, int mx, int my, boolean hovered, float delta, CallbackInfo ci) {
        var at = (net.minecraft.client.gui.layouts.LayoutElement) (Object) this;
        crystal$x = at.getX();
        crystal$y = at.getY();
        crystal$w = at.getWidth();
        crystal$start(ctx, mx, my, ci);
    }

    @Inject(method = DRAW, at = @At("RETURN"))
    private void crystal$over(GuiGraphics ctx, int mx, int my, boolean hovered, float delta, CallbackInfo ci) {
        crystal$end(ctx, mx, my);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void crystal$click(net.minecraft.client.input.MouseButtonEvent click, boolean doubled, CallbackInfoReturnable<Boolean> cir) {
        crystal$clicked(click.x(), click.y(), cir);
    }
    //?} else {
    /*@Inject(method = "render", at = @At("HEAD"), cancellable = true)
    private void crystal$card(GuiGraphics ctx, int index, int top, int left, int width, int height, int mx, int my, boolean hovered, float delta, CallbackInfo ci) {
        crystal$x = left - 2;
        crystal$y = top - 2;
        crystal$w = width;
        crystal$start(ctx, mx, my, ci);
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void crystal$over(GuiGraphics ctx, int index, int top, int left, int width, int height, int mx, int my, boolean hovered, float delta, CallbackInfo ci) {
        crystal$end(ctx, mx, my);
    }

    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void crystal$click(double mx, double my, int button, CallbackInfoReturnable<Boolean> cir) {
        crystal$clicked(mx, my, cir);
    }
    *///?}

    @Unique
    private void crystal$start(GuiGraphics ctx, int mx, int my, CallbackInfo ci) {
        crystal$pinging = false;
        if (!BlossomWidgets.enabled()) return;
        if (serverData.state() == ServerData.State.INITIAL) {
            crystal$pinging = true;
            return;
        }
        crystal$draw(ctx, mx, my);
        ci.cancel();
    }

    @Unique
    private void crystal$end(GuiGraphics ctx, int mx, int my) {
        if (!crystal$pinging) return;
        crystal$pinging = false;
        crystal$draw(ctx, mx, my);
    }

    @Unique
    private void crystal$clicked(double mx, double my, CallbackInfoReturnable<Boolean> cir) {
        if (!BlossomWidgets.enabled() || crystal$w == 0) return;
        int index = crystal$index();
        String what = ServerCard.clicked(crystal$x, crystal$y, crystal$w, mx, my, index > 0, index >= 0 && index < screen.getServers().size() - 1);
        if (what == null) return;
        switch (what) {
            case "up" -> swap(index, index - 1);
            case "down" -> swap(index, index + 1);
            default -> ServerCard.join(screen, serverData);
        }
        cir.setReturnValue(true);
    }
}
