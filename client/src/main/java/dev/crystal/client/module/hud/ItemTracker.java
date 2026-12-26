package dev.crystal.client.module.hud;

import net.minecraft.core.registries.BuiltInRegistries;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.HiddenTextSetting;
import dev.crystal.client.module.ButtonSetting;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import dev.crystal.client.compat.InventoryCompat;

public class ItemTracker extends HudModule {

    /** Switched on with an item in the hand, that one is counted. Kept in the settings, so it is still known after a restart. */
    private Item tracked = Items.AIR;

    public ItemTracker() {
        super("ItemTracker", "Zeigt immer, wie viele du von einem gewählten Item hast", 4, 100);
    }

    @Override
    public void onEnable() {
        var player = Minecraft.getInstance().player;
        if (player != null && !player.getMainHandItem().isEmpty()) tracked = player.getMainHandItem().getItem();
    }

    private static String idOf(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).toString();
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new ButtonSetting("Gezähltes Item", () -> tracked == Items.AIR ? "Item in der Hand nehmen" : tracked.getName(tracked.getDefaultInstance()).getString(), this::onEnable),
                new HiddenTextSetting("Item", () -> idOf(tracked), id -> tracked = BuiltInRegistries.ITEM.stream().filter(i -> idOf(i).equals(id)).findFirst().orElse(Items.AIR)));
    }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null || tracked == Items.AIR) return "Tracking: none";

        int total = 0;
        for (ItemStack stack : InventoryCompat.nonEquipmentItems(player)) {
            if (stack.is(tracked)) total += stack.getCount();
        }
        return tracked.getName(tracked.getDefaultInstance()).getString() + ": " + total;
    }
}
