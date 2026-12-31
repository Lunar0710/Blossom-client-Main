package dev.crystal.client.module.hud;

import dev.crystal.client.compat.InventoryCompat;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.Items;

import java.util.List;

/** Durability of the worn elytra and the rockets left; red when one of them runs low. */
public class ElytraInfo extends HudModule {

    private boolean onlyFlying = false;
    private float warnAt = 60f;

    public ElytraInfo() {
        super("Elytra-Anzeige", "Haltbarkeit der Elytra und deine Raketen", 150, 36);
    }

    private static int left(ItemStack elytra) { return elytra.getMaxDamage() - elytra.getDamageValue(); }

    private static int rockets() {
        var player = Minecraft.getInstance().player;
        int n = 0;
        for (ItemStack stack : InventoryCompat.nonEquipmentItems(player)) if (stack.is(Items.FIREWORK_ROCKET)) n += stack.getCount();
        ItemStack off = player.getOffhandItem();
        return off.is(Items.FIREWORK_ROCKET) ? n + off.getCount() : n;
    }

    @Override
    public Integer valueColor() {
        var player = Minecraft.getInstance().player;
        if (player == null) return null;
        ItemStack elytra = player.getItemBySlot(EquipmentSlot.CHEST);
        return elytra.is(Items.ELYTRA) && (left(elytra) <= warnAt || rockets() == 0) ? 0xFFE5484D : null;
    }

    @Override
    public String getText() {
        var player = Minecraft.getInstance().player;
        if (player == null) return "";
        ItemStack elytra = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!elytra.is(Items.ELYTRA) || (onlyFlying && !player.isFallFlying())) return "";
        return "Elytra: " + left(elytra) + "/" + elytra.getMaxDamage() + "  Raketen: " + rockets();
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Nur beim Fliegen", () -> onlyFlying, v -> onlyFlying = v, false),
                new SliderSetting("Rot ab Haltbarkeit", () -> warnAt, v -> warnAt = v, 10f, 200f, 10f, 0));
    }
}
