package dev.crystal.client.module.hud;

import dev.crystal.client.compat.InventoryCompat;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

/**
 * The arrow the bow shoots next, as its picture (tipped ones in their potion's colour), and how many
 * of that kind are left; the other kinds beside it on request. By default only with a bow or crossbow in hand.
 */
public class ArrowCounter extends HudModule implements ItemRow {

    private boolean onlyWithBow = true;
    private boolean allKinds = false;
    /** Beside the crosshair, at this distance from the middle of the screen; dragging changes the distance. */
    private boolean atCrosshair = true;
    private float awayX = 10f, awayY = -8f;

    private static int middle(boolean across) {
        var window = Minecraft.getInstance().getWindow();
        return (across ? window.getGuiScaledWidth() : window.getGuiScaledHeight()) / 2;
    }

    @Override
    public int getX() { return atCrosshair ? middle(true) + Math.round(awayX) : super.getX(); }

    @Override
    public int getY() { return atCrosshair ? middle(false) + Math.round(awayY) : super.getY(); }

    @Override
    public void setPosition(int x, int y) {
        if (!atCrosshair) {
            super.setPosition(x, y);
            return;
        }
        awayX = x - middle(true);
        awayY = y - middle(false);
    }

    public ArrowCounter() {
        super("ArrowCounter", "Der Pfeil, den du als Nächstes schießt, und wie viele du davon hast", 4, 268);
    }

    @Override
    protected boolean isLine() { return false; }

    private static boolean isArrow(ItemStack stack) {
        return stack.is(Items.ARROW) || stack.is(Items.SPECTRAL_ARROW) || stack.is(Items.TIPPED_ARROW);
    }

    private static ItemStack heldBow(Player player) {
        for (ItemStack stack : List.of(player.getMainHandItem(), player.getOffhandItem())) {
            if (stack.is(Items.BOW) || stack.is(Items.CROSSBOW)) return stack;
        }
        return ItemStack.EMPTY;
    }

    /** Every kind of arrow carried with its number, in the order the game takes them: other hand, hotbar, inventory. */
    public static List<Entry> kinds(Player player) {
        List<ItemStack> stacks = new ArrayList<>();
        stacks.add(player.getOffhandItem());
        stacks.addAll(InventoryCompat.nonEquipmentItems(player));
        List<Entry> kinds = new ArrayList<>();
        for (ItemStack stack : stacks) {
            if (isArrow(stack)) add(kinds, stack);
        }
        return kinds;
    }

    private static void add(List<Entry> kinds, ItemStack stack) {
        for (int i = 0; i < kinds.size(); i++) {
            Entry kind = kinds.get(i);
            if (!ItemStack.isSameItemSameComponents(kind.stack(), stack)) continue;
            kinds.set(i, new Entry(kind.stack(), kind.count() + stack.getCount(), 0));
            return;
        }
        kinds.add(new Entry(stack, stack.getCount(), 0));
    }

    @Override
    public List<Entry> row(boolean sample) {
        Player player = Minecraft.getInstance().player;
        ItemStack bow = player == null ? ItemStack.EMPTY : heldBow(player);
        if (player == null || onlyWithBow && bow.isEmpty()) return sample ? List.of(new Entry(new ItemStack(Items.ARROW), 64, 0)) : List.of();
        List<Entry> kinds = kinds(player);
        if (!bow.isEmpty()) {
            // A crossbow with a rocket in the other hand shoots that one first.
            ItemStack next = player.getProjectile(bow);
            if (next.is(Items.FIREWORK_ROCKET)) kinds.add(0, new Entry(next, next.getCount(), 0));
        }
        if (kinds.isEmpty()) kinds.add(new Entry(new ItemStack(Items.ARROW), 0, 0));
        List<Entry> row = new ArrayList<>();
        for (Entry kind : allKinds ? kinds : kinds.subList(0, 1)) {
            row.add(new Entry(kind.stack(), kind.count(), trafficLight() ? ItemRow.traffic(kind.count(), 8, 24) : 0));
        }
        return row;
    }

    /** Declared here so the "Ampelfarben" switch turns up in the settings. */
    @Override
    public Integer valueColor() { return null; }

    @Override
    public String getText() { return ""; }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Am Fadenkreuz", () -> atCrosshair, v -> atCrosshair = v, true),
                new SliderSetting("Abstand nach rechts", () -> awayX, v -> awayX = v, -960f, 960f, 1f, 0),
                new SliderSetting("Abstand nach unten", () -> awayY, v -> awayY = v, -540f, 540f, 1f, 0),
                new BooleanSetting("Nur mit Bogen in der Hand", () -> onlyWithBow, v -> onlyWithBow = v, true),
                new BooleanSetting("Alle Pfeilsorten zeigen", () -> allKinds, v -> allKinds = v, false));
    }
}
