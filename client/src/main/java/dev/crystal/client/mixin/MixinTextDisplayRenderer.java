package dev.crystal.client.mixin;

import dev.crystal.client.module.render.BlossomLogo;
import dev.crystal.client.render.DisplayCulling;
import net.minecraft.client.renderer.entity.state.TextDisplayEntityRenderState;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.WeakHashMap;

/** The Blossom logo in name tags that a server draws itself, as a floating text above the player. */
@Mixin(targets = "net.minecraft.client.renderer.entity.DisplayRenderer$TextDisplayRenderer")
public abstract class MixinTextDisplayRenderer {

    @Shadow private Display.TextDisplay.CachedInfo splitLines(Component text, int width) { throw new AssertionError(); }

    /** What a tag was last turned into; looked at anew when its text changes, and twice a second. */
    @Unique private static final Map<Display.TextDisplay, Object[]> blossom$TAGS = new WeakHashMap<>();

    @Inject(method = "extractRenderState(Lnet/minecraft/world/entity/Display$TextDisplay;Lnet/minecraft/client/renderer/entity/state/TextDisplayEntityRenderState;F)V", at = @At("TAIL"))
    private void blossom$logo(Display.TextDisplay display, TextDisplayEntityRenderState state, float partial, CallbackInfo ci) {
        var tag = state.textRenderState;
        if (tag == null || state.cachedInfo == null) return;
        if (((DisplayCulling.Sized) display).blossom$measured() != display.textRenderState()) {
            int lines = state.cachedInfo.lines().size();
            // The text stands on its position. The logo is a little wider than nothing.
            double wide = (state.cachedInfo.width() / 2.0 + 14) * 0.025, high = (lines * 10 + 2) * 0.025;
            boolean words = !tag.text().getString().isBlank(); // a blank one is a coloured panel
            DisplayCulling.measured(display, (float) Math.sqrt(wide * wide + high * high), words ? 0.2f : 0);
        }
        Object[] known = blossom$TAGS.get(display);
        if (known == null || known[0] != state.cachedInfo || display.tickCount - (int) known[2] >= 10) {
            Component text = BlossomLogo.onOwnTag(display, tag.text());
            known = new Object[]{state.cachedInfo, text == tag.text() ? null : splitLines(text, tag.lineWidth()), display.tickCount};
            blossom$TAGS.put(display, known);
        }
        if (known[1] != null) state.cachedInfo = (Display.TextDisplay.CachedInfo) known[1];
    }
}
