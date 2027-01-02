package dev.crystal.client.module.hud;

import dev.crystal.client.compat.InventoryCompat;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.component.DataComponents;

import java.util.List;

/** Everything edible in the inventory, red when it runs out. */
public class FoodCounter extends HudModule {

    private boolean onlyLow = false;
    private float low = 8f;

    public FoodCounter() {
        super("Essen", "Wie viel Essen du noch dabei hast", 150, 68);
    }

    private static int count() {
        var player = Minecraft.getInstance().player;
        if (player == null) return 0;
        int n = 0;
        for (ItemStack stack : InventoryCompat.nonEquipmentItems(player)) if (stack.has(DataComponents.FOOD)) n += stack.getCount();
        ItemStack off = player.getOffhandItem();
        return off.has(DataComponents.FOOD) ? n + off.getCount() : n;
    }

    @Override
    public Integer valueColor() { return count() <= low ? 0xFFE5484D : null; }

    @Override
    public String getText() {
        if (Minecraft.getInstance().player == null) return "";
        int n = count();
        if (onlyLow && n > low) return "";
        return n == 0 ? "Kein Essen!" : "Essen: " + n;
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Nur wenn wenig", () -> onlyLow, v -> onlyLow = v, false),
                new SliderSetting("Wenig ab", () -> low, v -> low = v, 1f, 64f, 1f, 0));
    }
}
