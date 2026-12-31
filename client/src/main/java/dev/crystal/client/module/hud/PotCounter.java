package dev.crystal.client.module.hud;

import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import java.util.ArrayList;
import java.util.List;

/**
 * What is left for the fight: healing potions (splash, and optionally
 * drinkable), and on request soups, totems, ender pearls, end crystals and
 * obsidian, golden apples, bottles o' enchanting and cobwebs, counted over the
 * whole inventory including the offhand. Drawn as item pictures with a number
 * each, or as a line of text.
 */
public class PotCounter extends HudModule implements ItemRow {

    private boolean countDrinkable = false;
    private boolean countSoup = false;
    private boolean countTotems = false;
    private boolean countPearls = false;
    private boolean countCrystals = false;
    private boolean countObsidian = false;
    private boolean countApples = false;
    private boolean countBottles = false;
    private boolean countWebs = false;
    private boolean pictures = true;
    private ItemStack potion;

    public PotCounter() {
        super("PotCounter", "Heiltränke und andere Vorräte für den Kampf", 4, 216);
    }

    private static boolean isHealing(ItemStack stack) {
        PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
        return contents != null && (contents.is(Potions.HEALING) || contents.is(Potions.STRONG_HEALING));
    }

    private static int count(List<ItemStack> stacks, Item item) {
        int n = 0;
        for (ItemStack stack : stacks) if (stack.is(item)) n += stack.getCount();
        return n;
    }

    /** Everything carried, the offhand too. */
    private static List<ItemStack> carried(Minecraft mc) {
        var inventory = mc.player.getInventory();
        List<ItemStack> stacks = new ArrayList<>();
        for (int i = 0; i < inventory.getContainerSize(); i++) {
            ItemStack stack = inventory.getItem(i);
            if (!stack.isEmpty()) stacks.add(stack);
        }
        return stacks;
    }

    private int pots(List<ItemStack> stacks) {
        int pots = 0;
        for (ItemStack stack : stacks) {
            if (stack.is(Items.SPLASH_POTION) && isHealing(stack)) pots += stack.getCount();
            else if (countDrinkable && stack.is(Items.POTION) && isHealing(stack)) pots += stack.getCount();
        }
        return pots;
    }

    @Override
    public List<Entry> row(boolean sample) {
        if (!pictures) return null;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return List.of();
        List<ItemStack> stacks = carried(mc);
        List<Entry> row = new ArrayList<>();
        if (potion == null) potion = PotionContents.createItemStack(Items.SPLASH_POTION, Potions.STRONG_HEALING);
        row.add(entry(potion, pots(stacks), 2, 5));
        if (countSoup) add(row, stacks, Items.MUSHROOM_STEW, 2, 5);
        if (countTotems) add(row, stacks, Items.TOTEM_OF_UNDYING, 1, 3);
        if (countPearls) add(row, stacks, Items.ENDER_PEARL, 2, 6);
        if (countCrystals) add(row, stacks, Items.END_CRYSTAL, 8, 24);
        if (countObsidian) add(row, stacks, Items.OBSIDIAN, 8, 24);
        if (countApples) {
            add(row, stacks, Items.GOLDEN_APPLE, 4, 12);
            // The rare ones only while there are any.
            if (count(stacks, Items.ENCHANTED_GOLDEN_APPLE) > 0) add(row, stacks, Items.ENCHANTED_GOLDEN_APPLE, 0, 0);
        }
        if (countBottles) add(row, stacks, Items.EXPERIENCE_BOTTLE, 16, 48);
        if (countWebs) add(row, stacks, Items.COBWEB, 4, 12);
        return row;
    }

    private void add(List<Entry> row, List<ItemStack> stacks, Item item, int low, int medium) {
        row.add(entry(new ItemStack(item), count(stacks, item), low, medium));
    }

    private Entry entry(ItemStack stack, int count, int low, int medium) {
        return new Entry(stack, count, trafficLight() ? ItemRow.traffic(count, low, medium) : 0);
    }

    /** Declared here so the "Ampelfarben" switch turns up in the settings. */
    @Override
    public Integer valueColor() { return null; }

    @Override
    public String getText() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return "";
        List<ItemStack> stacks = carried(mc);
        StringBuilder text = new StringBuilder("Pots: ").append(pots(stacks));
        if (countSoup) text.append("  Suppen: ").append(count(stacks, Items.MUSHROOM_STEW));
        if (countTotems) text.append("  Totems: ").append(count(stacks, Items.TOTEM_OF_UNDYING));
        if (countPearls) text.append("  Perlen: ").append(count(stacks, Items.ENDER_PEARL));
        if (countCrystals) text.append("  Kristalle: ").append(count(stacks, Items.END_CRYSTAL));
        if (countObsidian) text.append("  Obsi: ").append(count(stacks, Items.OBSIDIAN));
        if (countApples) text.append("  Goldäpfel: ").append(count(stacks, Items.GOLDEN_APPLE) + count(stacks, Items.ENCHANTED_GOLDEN_APPLE));
        if (countBottles) text.append("  XP: ").append(count(stacks, Items.EXPERIENCE_BOTTLE));
        if (countWebs) text.append("  Netze: ").append(count(stacks, Items.COBWEB));
        return text.toString();
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Als Bilder", () -> pictures, v -> pictures = v, true),
                new BooleanSetting("Trinkbare mitzählen", () -> countDrinkable, v -> countDrinkable = v, false),
                new BooleanSetting("Suppen zählen", () -> countSoup, v -> countSoup = v, false),
                new BooleanSetting("Totems zählen", () -> countTotems, v -> countTotems = v, false),
                new BooleanSetting("Enderperlen zählen", () -> countPearls, v -> countPearls = v, false),
                new BooleanSetting("End-Kristalle zählen", () -> countCrystals, v -> countCrystals = v, false),
                new BooleanSetting("Obsidian zählen", () -> countObsidian, v -> countObsidian = v, false),
                new BooleanSetting("Goldäpfel zählen", () -> countApples, v -> countApples = v, false),
                new BooleanSetting("XP-Flaschen zählen", () -> countBottles, v -> countBottles = v, false),
                new BooleanSetting("Spinnennetze zählen", () -> countWebs, v -> countWebs = v, false));
    }
}
