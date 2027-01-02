package dev.crystal.client.module.render;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** Durability and the anvil penalty as lines in an item's tooltip. */
public class ItemInfos extends Module {

    private boolean durability = true;
    private boolean anvil = true;

    public ItemInfos() {
        super("Item-Infos", "Haltbarkeit und Amboss-Aufschlag, wenn du über ein Item fährst", ModuleCategory.RENDER);
    }

    public List<Component> lines(ItemStack stack) {
        List<Component> out = new ArrayList<>();
        // With F3+H the game writes the durability itself.
        if (durability && stack.isDamageableItem() && !Minecraft.getInstance().options.advancedItemTooltips) {
            int max = stack.getMaxDamage(), left = max - stack.getDamageValue(), percent = Math.round(100f * left / max);
            out.add(dev.crystal.client.util.Lang.literal("Haltbarkeit: " + left + "/" + max + " (" + percent + " %)")
                    .withStyle(percent > 50 ? ChatFormatting.GREEN : percent > 20 ? ChatFormatting.YELLOW : ChatFormatting.RED));
        }
        int cost = stack.getOrDefault(DataComponents.REPAIR_COST, 0);
        if (anvil && cost > 0) out.add(dev.crystal.client.util.Lang.literal("Amboss: +" + cost + " Level").withStyle(cost >= 31 ? ChatFormatting.RED : ChatFormatting.GRAY));
        return out;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Haltbarkeit", () -> durability, v -> durability = v, true),
                new BooleanSetting("Amboss-Aufschlag", () -> anvil, v -> anvil = v, true));
    }
}
