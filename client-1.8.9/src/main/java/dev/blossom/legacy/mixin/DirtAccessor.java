package dev.blossom.legacy.mixin;

import net.minecraft.client.gui.DrawableHelper;
import net.minecraft.util.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** The dirt behind the game's own menus. */
@Mixin(DrawableHelper.class)
public interface DirtAccessor {
    @Mutable
    @Accessor("OPTIONS_BACKGROUND_TEXTURE")
    static void blossom$setDirt(Identifier id) { throw new AssertionError(); }
}
