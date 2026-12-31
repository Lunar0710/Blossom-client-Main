package dev.crystal.client.module.hud;

import net.minecraft.world.item.ItemStack;

import java.util.List;

/** A HUD element drawn as items with a number each: just the picture and how many, no symbol and no words. */
public interface ItemRow {

    /** One item; {@code color} is the number's colour, 0 for the element's own. */
    record Entry(ItemStack stack, int count, int color) {}

    /**
     * What to show now; empty shows nothing, null draws the element as its line of text.
     * {@code sample}: in the editor and the menu, where there should always be something to see.
     */
    List<Entry> row(boolean sample);

    /** Red up to {@code low}, yellow up to {@code medium}, else the element's own colour. */
    static int traffic(int count, int low, int medium) {
        return count <= low ? 0xFFE5484D : count <= medium ? 0xFFE8C547 : 0;
    }
}
