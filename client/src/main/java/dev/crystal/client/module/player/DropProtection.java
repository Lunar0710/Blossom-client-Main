package dev.crystal.client.module.player;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.List;

/** Q on a tool, weapon, armour piece, enchanted item or totem has to be pressed twice. */
public class DropProtection extends Module {

    private ItemStack asked = ItemStack.EMPTY;
    private long askedAt;
    private boolean gear = true;
    private boolean enchanted = true;
    private boolean totems = true;
    private float seconds = 1.5f;

    public DropProtection() {
        super("Drop-Schutz", "Werkzeug, Waffen, Rüstung und Totems erst beim zweiten Mal Q wegwerfen", ModuleCategory.PLAYER);
    }

    /** True when this press must not drop anything yet. */
    public boolean holdBack(LocalPlayer player) {
        ItemStack stack = player.getMainHandItem();
        boolean kept = gear && stack.isDamageableItem() || enchanted && stack.isEnchanted() || totems && stack.is(Items.TOTEM_OF_UNDYING);
        if (!kept) return false;
        long now = System.currentTimeMillis();
        if (stack == asked && now - askedAt < seconds * 1000) return false;
        asked = stack;
        askedAt = now;
        player.displayClientMessage(dev.crystal.client.util.Lang.literal("Nochmal Q drücken zum Wegwerfen"), true);
        return true;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Werkzeug, Waffen, Rüstung", () -> gear, v -> gear = v, true),
                new BooleanSetting("Verzaubertes", () -> enchanted, v -> enchanted = v, true),
                new BooleanSetting("Totems", () -> totems, v -> totems = v, true),
                new SliderSetting("Zeit fürs zweite Q (Sekunden)", () -> seconds, v -> seconds = v, 0.5f, 4f, 0.5f, 1));
    }
}
