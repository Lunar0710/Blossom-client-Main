package dev.crystal.client.module.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import dev.crystal.client.compat.InventoryCompat;

public class ItemCounter extends HudModule {

        public ItemCounter() {
        super("ItemCounter", "Wie viele du vom Item in deiner Hand insgesamt hast", 4, 88);
    }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null) return "Held: N/A";

        ItemStack held = player.getMainHandItem();
        if (held.isEmpty()) return "Held: nothing";

        int total = 0;
        for (ItemStack stack : InventoryCompat.nonEquipmentItems(player)) {
            if (ItemStack.isSameItemSameComponents(stack, held)) total += stack.getCount();
        }
        return held.getItem().getName(held).getString() + ": " + total;
    }
}
