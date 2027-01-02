package dev.crystal.client.module.hud;

import dev.crystal.client.compat.InventoryCompat;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** Empty slots in the inventory, red when nearly full. */
public class FreeSlots extends HudModule {

    private boolean onlyLow = false;
    private float low = 3f;

    public FreeSlots() {
        super("Inventar-Platz", "Wie viele Plätze im Inventar noch frei sind", 150, 52);
    }

    private static int free() {
        var player = Minecraft.getInstance().player;
        if (player == null) return 0;
        int n = 0;
        for (ItemStack stack : InventoryCompat.nonEquipmentItems(player)) if (stack.isEmpty()) n++;
        return n;
    }

    @Override
    public Integer valueColor() { return free() <= low ? 0xFFE5484D : null; }

    @Override
    public String getText() {
        if (Minecraft.getInstance().player == null) return "";
        int n = free();
        if (onlyLow && n > low) return "";
        return n == 0 ? "Inventar voll!" : "Frei: " + n;
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Nur wenn fast voll", () -> onlyLow, v -> onlyLow = v, false),
                new SliderSetting("Fast voll ab", () -> low, v -> low = v, 1f, 15f, 1f, 0));
    }
}
