package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.gui.GuiRender;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The lists on the world and server screens tile a dark texture behind their
 * entries and cut themselves off with two textured strips. On Blossom's backdrop
 * that reads as a box, so they get a window like the module menu's instead.
 */
@Mixin(AbstractSelectionList.class)
public class MixinListSkin {

    private boolean crystal$skinned() {
        if (CrystalClient.getInstance() == null) return false;
        var menu = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.misc.CustomMainMenu.class);
        return menu != null && menu.isEnabled();
    }

    @Inject(method = "renderListBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$listBackground(GuiGraphics ctx, CallbackInfo ci) {
        if (!crystal$skinned()) return;

        AbstractSelectionList<?> list = (AbstractSelectionList<?>) (Object) this;
        // A window around the rows, wide enough for the scroll bar beside them.
        int left = Math.max(list.getX() + 2, list.getRowLeft() - 18), right = Math.min(list.getX() + list.getWidth() - 2, list.getRowRight() + 18);
        int accent = CrystalClient.getInstance().getThemeManager().getAccent();
        GuiRender.roundedRect(ctx, left, list.getY(), right, list.getY() + list.getHeight(), 10, GuiRender.withAlpha(GuiRender.tone(accent, 0.02f), 0xD8));
        GuiRender.roundedOutline(ctx, left, list.getY(), right, list.getY() + list.getHeight(), 10, GuiRender.withAlpha(accent, 0x40));
        ci.cancel();
    }

    @Inject(method = "renderListSeparators(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$listSeparators(GuiGraphics ctx, CallbackInfo ci) {
        if (!crystal$skinned()) return;

        ci.cancel();
    }

    //? if >=1.21.9 {
    /** The chosen world or server: a card in the accent instead of a white frame. */
    @Inject(method = "renderSelection(Lnet/minecraft/client/gui/GuiGraphics;Lnet/minecraft/client/gui/components/AbstractSelectionList$Entry;I)V",
            at = @At("HEAD"), cancellable = true, require = 0)
    private void crystal$selection(GuiGraphics ctx, @org.spongepowered.asm.mixin.injection.Coerce net.minecraft.client.gui.layouts.LayoutElement entry, int color, CallbackInfo ci) {
        if (!crystal$skinned()) return;
        int accent = CrystalClient.getInstance().getThemeManager().getAccent();
        int x1 = entry.getX(), y1 = entry.getY(), x2 = x1 + entry.getWidth(), y2 = y1 + entry.getHeight();
        GuiRender.roundedRect(ctx, x1, y1, x2, y2, 6, GuiRender.tone(accent, 0.2f));
        GuiRender.roundedOutline(ctx, x1, y1, x2, y2, 6, accent);
        ci.cancel();
    }
    //?}
}
