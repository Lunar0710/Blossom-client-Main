package dev.crystal.client.module.hud;

import dev.crystal.client.compat.InventoryCompat;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Says so while the offhand has no totem although there are some in the inventory. It never moves items itself. */
public class TotemWarning extends HudModule {

    private boolean last = true;

    public TotemWarning() {
        super("Totem-Warnung", "Warnt, wenn kein Totem in der Nebenhand ist, du aber noch welche hast", 150, 20);
    }

    @Override
    public Integer valueColor() { return 0xFFE5484D; }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null) return "";
        int left = 0;
        for (ItemStack stack : InventoryCompat.nonEquipmentItems(player)) if (stack.is(Items.TOTEM_OF_UNDYING)) left += stack.getCount();
        boolean ready = player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) || player.getMainHandItem().is(Items.TOTEM_OF_UNDYING);
        if (!ready) return left == 0 ? "" : "Totem fehlt! Noch " + left;
        // One in the hand is part of the inventory too, one in the offhand is not.
        int spare = player.getOffhandItem().is(Items.TOTEM_OF_UNDYING) ? left : left - 1;
        return last && spare == 0 ? "Letztes Totem!" : "";
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(new BooleanSetting("Auch beim letzten Totem", () -> last, v -> last = v, true));
    }
}
