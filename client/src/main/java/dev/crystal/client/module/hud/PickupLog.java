package dev.crystal.client.module.hud;

import dev.crystal.client.compat.InventoryCompat;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What you just picked up, with icon and amount. Read from your own inventory; drawn by CrystalHUD. */
public class PickupLog extends HudModule {

    /** One line. The same item picked up again counts up in its line. */
    public static final class Entry {
        public final ItemStack stack;
        public int count;
        public long at;
        Entry(Item item, int count, long at) { stack = new ItemStack(item); this.count = count; this.at = at; }
    }

    private static final EquipmentSlot[] ALSO = {EquipmentSlot.OFFHAND, EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};

    private final List<Entry> entries = new ArrayList<>();
    private Map<Item, Integer> before;
    private Player owner;

    private float seconds = 4f, lines = 5f;
    private boolean names = true, total = false;

    public PickupLog() {
        super("PickupLog", "Zeigt mit Symbol und Anzahl, was du gerade aufgehoben hast", 345, 196);
        ClientTickEvents.END_CLIENT_TICK.register(this::tick);
    }

    @Override
    public void onDisable() { entries.clear(); before = null; }

    private void tick(Minecraft mc) {
        if (!isEnabled()) return;
        long now = System.currentTimeMillis();
        entries.removeIf(e -> now - e.at > seconds * 1000f);
        // Things taken out of a chest or moved around are not picked up; start over after the screen.
        if (mc.player == null || mc.player != owner || mc.screen instanceof AbstractContainerScreen<?>) {
            owner = mc.player;
            before = null;
            return;
        }
        Map<Item, Integer> held = new HashMap<>();
        for (ItemStack stack : InventoryCompat.nonEquipmentItems(mc.player)) if (!stack.isEmpty()) held.merge(stack.getItem(), stack.getCount(), Integer::sum);
        // Worn things too: armour swapped with a right click comes back into the inventory, it wasn't picked up.
        for (EquipmentSlot slot : ALSO) {
            ItemStack stack = mc.player.getItemBySlot(slot);
            if (!stack.isEmpty()) held.merge(stack.getItem(), stack.getCount(), Integer::sum);
        }
        if (before != null) held.forEach((item, count) -> {
            int more = count - before.getOrDefault(item, 0);
            if (more > 0) add(item, more, now);
        });
        before = held;
    }

    private void add(Item item, int count, long now) {
        for (Entry e : entries) if (e.stack.getItem() == item) { e.count += count; e.at = now; return; }
        entries.add(new Entry(item, count, now));
        while (entries.size() > Math.round(lines)) entries.removeFirst();
    }

    public List<Entry> entries() { return entries; }

    /** For the editor and the menu, where nothing is being picked up. */
    public static List<Entry> sample() {
        long now = System.currentTimeMillis();
        return List.of(new Entry(Items.DIAMOND, 12, now), new Entry(Items.END_CRYSTAL, 64, now), new Entry(Items.TOTEM_OF_UNDYING, 1, now));
    }

    /** 1 while it is fresh, then it fades within the last half second. */
    public float shown(Entry e) { return Math.max(0f, Math.min(1f, (seconds * 1000f - (System.currentTimeMillis() - e.at)) / 500f)); }

    public String label(Entry e) {
        String text = "+" + e.count + (names ? " " + e.stack.getHoverName().getString() : "");
        return total && before != null && before.containsKey(e.stack.getItem()) ? text + " (" + before.get(e.stack.getItem()) + ")" : text;
    }

    @Override
    protected boolean isLine() { return false; }

    @Override
    public String getText() { return ""; }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new SliderSetting("Anzeigedauer (s)", () -> seconds, v -> seconds = v, 1f, 15f, 1f, 0),
                new SliderSetting("Zeilen", () -> lines, v -> lines = v, 1f, 10f, 1f, 0),
                new BooleanSetting("Name zeigen", () -> names, v -> names = v, true),
                new BooleanSetting("Bestand zeigen", () -> total, v -> total = v, false));
    }
}
