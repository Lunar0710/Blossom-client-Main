package dev.crystal.client.mixin;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.gui.ContainerTooltip;
import dev.crystal.client.gui.FoodBar;
import dev.crystal.client.module.misc.ShulkerPreview;
import dev.crystal.client.module.player.SaturationDisplay;
import dev.crystal.client.module.render.LiteBoost;
import dev.crystal.client.module.render.ShinyPots;
import net.minecraft.network.chat.Component;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Mixin(ItemStack.class)
public class MixinItemStack {

    /** ShinyPots: potions report a glint so they render with the shimmer. */
    @Inject(method = "hasFoil", at = @At("RETURN"), cancellable = true)
    private void crystal$shinyPots(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) {
            // Lite: the glint draws everything enchanted twice. Things that always shine keep it, or a golden apple looks like an enchanted one.
            LiteBoost lite = LiteBoost.on();
            if (lite != null && lite.hidesGlint() && ((ItemStack) (Object) this).isEnchanted()) cir.setReturnValue(false);
            return;
        }
        CrystalClient client = CrystalClient.getInstance();
        if (client == null) return;
        ShinyPots module = client.getModuleManager().getEnabled(ShinyPots.class);
        if (module != null && module.shouldShine((ItemStack) (Object) this)) cir.setReturnValue(true);
    }

    /** ShulkerPreview: the picture of the contents, and Minecraft's own list of them left out. */
    @Inject(method = "getTooltipImage", at = @At("RETURN"), cancellable = true)
    private void crystal$shulker(CallbackInfoReturnable<Optional<TooltipComponent>> cir) {
        if (cir.getReturnValue().isPresent()) return;
        ContainerTooltip contents = crystal$contents();
        if (contents != null) cir.setReturnValue(Optional.of(contents));
    }

    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private void crystal$shulkerLines(CallbackInfoReturnable<List<Component>> cir) {
        if (cir.getReturnValue().stream().anyMatch(ContainerTooltip::isListLine) && crystal$contents() != null) {
            cir.setReturnValue(new ArrayList<>(cir.getReturnValue().stream().filter(l -> !ContainerTooltip.isListLine(l)).toList()));
        }
    }

    @Unique
    private ContainerTooltip crystal$contents() {
        CrystalClient client = CrystalClient.getInstance();
        return client == null || client.getModuleManager().getEnabled(ShulkerPreview.class) == null ? null : ContainerTooltip.of((ItemStack) (Object) this);
    }

    /** Item-Infos: durability and anvil penalty at the end. */
    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private void crystal$itemInfos(CallbackInfoReturnable<List<Component>> cir) {
        CrystalClient client = CrystalClient.getInstance();
        if (client == null || cir.getReturnValue().isEmpty()) return;
        var module = client.getModuleManager().getEnabled(dev.crystal.client.module.render.ItemInfos.class);
        List<Component> more = module == null ? List.of() : module.lines((ItemStack) (Object) this);
        if (more.isEmpty()) return;
        List<Component> lines = new ArrayList<>(cir.getReturnValue());
        lines.addAll(more);
        cir.setReturnValue(lines);
    }

    /** Saturation: a food's hunger and saturation as drumsticks under its name. */
    @Inject(method = "getTooltipLines", at = @At("RETURN"), cancellable = true)
    private void crystal$foodTooltip(CallbackInfoReturnable<List<Component>> cir) {
        CrystalClient client = CrystalClient.getInstance();
        if (client == null || cir.getReturnValue().isEmpty()) return;
        SaturationDisplay module = client.getModuleManager().getEnabled(SaturationDisplay.class);
        Component line = module != null && module.isTooltip() ? FoodBar.tooltip((ItemStack) (Object) this) : null;
        if (line == null) return;
        List<Component> lines = new ArrayList<>(cir.getReturnValue());
        lines.add(1, line);
        cir.setReturnValue(lines);
    }
}
