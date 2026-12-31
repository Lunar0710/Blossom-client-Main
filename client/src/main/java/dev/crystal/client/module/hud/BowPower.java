package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.BowItem;
import net.minecraft.world.item.CrossbowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TridentItem;

import java.util.List;

/** How far a bow, crossbow or trident is drawn; green once it is ready. */
public class BowPower extends HudModule {

    private boolean bar = true;

    public BowPower() {
        super("Bogen-Kraft", "Wie weit Bogen, Armbrust oder Dreizack gespannt sind", 150, 180);
    }

    /** 0 to 1, or -1 while nothing is drawn. */
    private static float power() {
        var player = Minecraft.getInstance().player;
        if (player == null || !player.isUsingItem()) return -1;
        ItemStack stack = player.getUseItem();
        int ticks = player.getTicksUsingItem();
        if (stack.getItem() instanceof BowItem) return BowItem.getPowerForTime(ticks);
        if (stack.getItem() instanceof CrossbowItem) return Math.min(1f, ticks / (float) Math.max(1, CrossbowItem.getChargeDuration(stack, player)));
        if (stack.getItem() instanceof TridentItem) return Math.min(1f, ticks / 10f);
        return -1;
    }

    @Override
    public Integer valueColor() { return power() >= 1f ? 0xFF4ADE80 : null; }

    @Override
    public String getText() {
        float power = power();
        if (power < 0) return "";
        String text = "Kraft: " + Math.round(power * 100) + "%";
        int full = Math.round(power * 10);
        return bar ? text + " " + "|".repeat(full) + ".".repeat(10 - full) : text;
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(new BooleanSetting("Mit Balken", () -> bar, v -> bar = v, true));
    }
}
