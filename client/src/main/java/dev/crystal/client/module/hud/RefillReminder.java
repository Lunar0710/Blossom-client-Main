package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Says so when the hotbar runs out of healing while the inventory still has some. It never moves items itself. */
public class RefillReminder extends HudModule {

    private float from = 1f;
    private boolean pots = true, soups = true, apples = false, pearls = false, totems = false;

    public RefillReminder() {
        super("Nachfüllen", "Sagt Bescheid, wenn die Schnellleiste leer wird, du aber noch Tränke im Inventar hast", 265, 172);
    }

    private boolean counts(ItemStack stack) {
        return pots && PotCounter.isHealing(stack) || soups && stack.is(Items.MUSHROOM_STEW) || apples && stack.is(Items.GOLDEN_APPLE)
                || pearls && stack.is(Items.ENDER_PEARL) || totems && stack.is(Items.TOTEM_OF_UNDYING);
    }

    @Override
    public Integer valueColor() { return 0xFFE8C547; }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null) return "";
        int ready = counts(player.getOffhandItem()) ? player.getOffhandItem().getCount() : 0, packed = 0;
        // 0 to 8 is the hotbar, 9 to 35 the rest.
        for (int i = 0; i < 36; i++) {
            ItemStack stack = player.getInventory().getItem(i);
            if (!counts(stack)) continue;
            if (i < 9) ready += stack.getCount(); else packed += stack.getCount();
        }
        return packed == 0 || ready > from ? "" : "Nachfüllen! Noch " + packed + " im Inventar";
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new SliderSetting("Ab so vielen in der Leiste", () -> from, v -> from = v, 0f, 8f, 1f, 0),
                new BooleanSetting("Heiltränke", () -> pots, v -> pots = v, true),
                new BooleanSetting("Suppen", () -> soups, v -> soups = v, true),
                new BooleanSetting("Goldäpfel", () -> apples, v -> apples = v, false),
                new BooleanSetting("Enderperlen", () -> pearls, v -> pearls = v, false),
                new BooleanSetting("Totems", () -> totems, v -> totems = v, false));
    }
}
