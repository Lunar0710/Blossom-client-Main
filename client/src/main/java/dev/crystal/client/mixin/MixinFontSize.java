package dev.crystal.client.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.font.providers.TrueTypeGlyphProviderDefinition;
import net.minecraft.resources.Identifier;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Blossom's game fonts are made exactly as big as the GUI scale shows them: the game does not
 * smooth font pictures, so any other size drops pixels and looks frayed. The menu font (Geist)
 * has fixed sizes of its own, see GuiRender.
 */
// ponytail: after changing the GUI scale the letters fit again from the next resource reload on
@Mixin(TrueTypeGlyphProviderDefinition.class)
public class MixinFontSize {

    @Shadow @Final private Identifier location;
    @Shadow @Final private float oversample;

    @Redirect(method = "load", at = @At(value = "FIELD", opcode = Opcodes.GETFIELD,
            target = "Lnet/minecraft/client/gui/font/providers/TrueTypeGlyphProviderDefinition;oversample:F"))
    private float crystal$screenSize(TrueTypeGlyphProviderDefinition self) {
        Minecraft mc = Minecraft.getInstance();
        if (!location.getNamespace().equals("crystal") || location.getPath().startsWith("geist") || mc == null || mc.getWindow() == null || mc.options == null) return oversample;
        return Math.max(1, mc.getWindow().calculateScale(mc.options.guiScale().get(), mc.isEnforceUnicode()));
    }
}
