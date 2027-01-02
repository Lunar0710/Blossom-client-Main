package dev.crystal.client.mixin;

import dev.crystal.client.gui.BlossomWidgets;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The options menu leaves a wide hole under its first row; with Blossom's menu on the rest moves up to it. */
@Mixin(OptionsScreen.class)
public abstract class MixinOptionsGap extends Screen {

    private MixinOptionsGap(Component title) {
        super(title);
    }

    @Inject(method = "repositionElements", at = @At("TAIL"), require = 0)
    private void crystal$closeGap(CallbackInfo ci) {
        if (!BlossomWidgets.enabled()) return;
        var rows = children().stream()
                .filter(c -> c instanceof AbstractButton || c instanceof AbstractSliderButton)
                .map(c -> (AbstractWidget) c).toList();
        int top = rows.stream().mapToInt(AbstractWidget::getY).min().orElse(0);
        int below = rows.stream().mapToInt(AbstractWidget::getY).filter(y -> y > top).min().orElse(0);
        int first = rows.stream().filter(w -> w.getY() == top).mapToInt(AbstractWidget::getHeight).max().orElse(0);
        int gap = below - top - first - 8;
        if (gap > 0) rows.stream().filter(w -> w.getY() > top).forEach(w -> w.setY(w.getY() - gap));
    }
}
