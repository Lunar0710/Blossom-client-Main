package dev.blossom.legacy.mixin;

import dev.blossom.legacy.Blossom;
import dev.blossom.legacy.Draw;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Leaning buttons and sliders, as in the big client. */
@Mixin(ButtonWidget.class)
public abstract class MixinButton {
    @Shadow public int x;
    @Shadow public int y;
    @Shadow protected int width;
    @Shadow protected int height;
    @Shadow public String message;
    @Shadow public boolean active;
    @Shadow public boolean visible;
    @Shadow protected boolean hovered;
    @Shadow @Final protected static Identifier WIDGETS_LOCATION;
    @Unique private float blossom$glow;
    @Unique private long blossom$last;

    @Shadow protected abstract void mouseDragged(MinecraftClient client, int mouseX, int mouseY);

    @Inject(method = "render(Lnet/minecraft/client/MinecraftClient;II)V", at = @At("HEAD"), cancellable = true)
    private void blossom$draw(MinecraftClient mc, int mouseX, int mouseY, CallbackInfo ci) {
        // Buttons with a picture draw themselves and never get here.
        if (!visible || !Blossom.CLIENT.buttons.on) return;
        ci.cancel();
        hovered = mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
        long now = System.nanoTime();
        blossom$glow = Draw.approach(blossom$glow, hovered && active ? 1f : 0f, Math.min(0.1f, (now - blossom$last) / 1e9f), 18f);
        blossom$last = now;
        Draw.begin();
        Draw.entry(x, y, x + width, y + height, blossom$glow, active ? Draw.accent() : 0xFF5C5A60, false);
        // A slider follows the pointer in here and draws how far it is.
        mc.getTextureManager().bindTexture(WIDGETS_LOCATION);
        GL11.glColor4f(1f, 1f, 1f, 1f);
        mouseDragged(mc, mouseX, mouseY);
        float size = Math.max(0.7f, Math.min(1f, (width - 14) / Math.max(1f, Draw.width(message))));
        Draw.centered(Draw.trim(message, (width - 12) / size), x + width / 2f, y + height / 2f - 3.7f * size, size, active ? Draw.INK : 0xFF7D7A82);
    }
}
