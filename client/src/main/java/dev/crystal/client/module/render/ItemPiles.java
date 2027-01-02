package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import it.unimi.dsi.fastutil.ints.Int2IntOpenHashMap;
import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Many equal items in one place are drawn as a single one with their number over it; it grows with the
 * pile, and round numbers are celebrated. A hundred thousand bones are 1600 things to draw otherwise.
 * The items themselves are left alone. Hidden in MixinRenderLimits, the number is drawn in WorldRenderHandler.
 */
public class ItemPiles extends Module {

    /** One pile: the item that is still drawn, and how many there are in all. */
    public static final class Pile {
        public final ItemEntity shown;
        private final IntOpenHashSet others = new IntOpenHashSet();
        private int count, stacks;
        private String label = "";
        private boolean seen;

        private Pile(ItemEntity shown) { this.shown = shown; }

        public String label() { return label; }
        public int count() { return count; }
        public boolean seen() { return seen; }
        public int color() { return count >= 100_000 ? 0xFFFF4FAB : count >= 10_000 ? 0xFFFFC23D : count >= 1_000 ? 0xFF4FD8FF : 0xFFFFFFFF; }
    }

    /** Read for every entity of every frame, so kept apart from the piles. Replaced, never changed. */
    private static IntOpenHashSet hidden = new IntOpenHashSet();
    private static Int2IntOpenHashMap counts = new Int2IntOpenHashMap();

    private List<Pile> piles = List.of();
    /** The highest round number already celebrated, per item. */
    private final Map<Item, Integer> reached = new HashMap<>();

    private float from = 4f, radius = 2f;
    private boolean numbers = true, grow = true, celebrate = true;

    public ItemPiles() {
        super("Item-Haufen", "Viele gleiche Items an einem Ort werden ein großes mit Zahl. Bringt FPS, und bei 10k und 100k passiert was", ModuleCategory.RENDER);
        setEnabled(true);
        if (runsInThisMode()) CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, e -> tick());
    }

    public static boolean hides(Entity entity) { return !hidden.isEmpty() && hidden.contains(entity.getId()); }

    /** How much bigger the item standing for a pile is drawn. */
    public static float scale(Entity entity) {
        int count = counts.isEmpty() ? 0 : counts.get(entity.getId());
        return count >= 100_000 ? 3f : count >= 10_000 ? 2.3f : count >= 1_000 ? 1.7f : count > 0 ? 1.3f : 1f;
    }

    /** Never changed once handed out. */
    public List<Pile> piles() { return numbers ? piles : List.of(); }

    private void tick() {
        if (!isEnabled() || mc.player == null || mc.level == null) {
            if (!piles.isEmpty()) use(List.of());
            if (mc.level == null) reached.clear();
            return;
        }
        if (mc.player.tickCount % 5 != 0) return;
        List<ItemEntity> items = new ArrayList<>();
        for (Entity entity : mc.level.entitiesForRendering())
            if (entity instanceof ItemEntity item && item.distanceToSqr(mc.player) < 64 * 64) items.add(item);
        List<Pile> found = group(items);
        for (Pile pile : found) {
            // Nothing is said about what lies behind a wall; a farm has hundreds of piles, so only near ones are looked for.
            pile.seen = pile.shown.distanceToSqr(mc.player) < 32 * 32 && mc.player.hasLineOfSight(pile.shown);
            if (celebrate && pile.seen) celebrate(pile);
        }
        use(found);
    }

    private void use(List<Pile> found) {
        IntOpenHashSet hide = new IntOpenHashSet();
        Int2IntOpenHashMap sizes = new Int2IntOpenHashMap();
        for (Pile pile : found) {
            hide.addAll(pile.others);
            if (grow) sizes.put(pile.shown.getId(), pile.count);
        }
        hidden = hide;
        counts = sizes;
        piles = found;
    }

    /** The piles among these items; equal ones belong together as long as they lie near the first of them. */
    public List<Pile> group(List<ItemEntity> items) {
        // By place, cells as wide as the radius: comparing every item with every pile took too long in a farm.
        Map<Item, Long2ObjectOpenHashMap<List<Pile>>> byItem = new HashMap<>();
        List<Pile> all = new ArrayList<>();
        for (ItemEntity item : items) {
            ItemStack stack = item.getItem();
            if (stack.isEmpty()) continue;
            var cells = byItem.computeIfAbsent(stack.getItem(), k -> new Long2ObjectOpenHashMap<>());
            int x = Mth.floor(item.getX() / radius), y = Mth.floor(item.getY() / radius), z = Mth.floor(item.getZ() / radius);
            Pile into = near(cells.get(BlockPos.asLong(x, y, z)), item, stack);
            for (int i = 0; into == null && i < 27; i++)
                if (i != 13) into = near(cells.get(BlockPos.asLong(x + i % 3 - 1, y + i / 3 % 3 - 1, z + i / 9 - 1)), item, stack);
            if (into == null) {
                all.add(into = new Pile(item));
                cells.computeIfAbsent(BlockPos.asLong(x, y, z), k -> new ArrayList<>()).add(into);
            } else into.others.add(item.getId());
            into.count += stack.getCount();
            into.stacks++;
        }
        List<Pile> found = new ArrayList<>();
        for (Pile pile : all) {
            if (pile.stacks < from) continue;
            pile.label = number(pile.count) + "x " + pile.shown.getItem().getHoverName().getString();
            found.add(pile);
        }
        return found;
    }

    private Pile near(List<Pile> cell, ItemEntity item, ItemStack stack) {
        if (cell != null) for (Pile pile : cell)
            if (pile.shown.distanceToSqr(item) <= radius * radius && ItemStack.isSameItemSameComponents(pile.shown.getItem(), stack)) return pile;
        return null;
    }

    /** 384, 1.2k, 102k, 1.5M. */
    static String number(int count) {
        if (count < 1_000) return String.valueOf(count);
        double value = count >= 1_000_000 ? count / 1e6 : count / 1e3;
        // Cut, not rounded: 99,990 are not 100k yet.
        String text = value >= 100 ? String.valueOf((int) value) : String.format(Locale.ROOT, "%.1f", Math.floor(value * 10) / 10);
        return (text.endsWith(".0") ? text.substring(0, text.length() - 2) : text) + (count >= 1_000_000 ? "M" : "k");
    }

    private void celebrate(Pile pile) {
        int goal = pile.count >= 1_000_000 ? 1_000_000 : pile.count >= 100_000 ? 100_000 : pile.count >= 10_000 ? 10_000 : 0;
        Item item = pile.shown.getItem().getItem();
        if (goal <= reached.getOrDefault(item, 0)) return;
        reached.put(item, goal);
        boolean big = goal >= 100_000;
        var random = mc.level.getRandom();
        for (int i = 0; i < (big ? 160 : 50); i++) {
            double turn = random.nextDouble() * Math.PI * 2, out = random.nextDouble() * (big ? 0.5 : 0.25);
            mc.level.addParticle(big ? ParticleTypes.TOTEM_OF_UNDYING : ParticleTypes.END_ROD, pile.shown.getX(), pile.shown.getY() + 0.4, pile.shown.getZ(),
                    Math.cos(turn) * out, 0.15 + random.nextDouble() * (big ? 0.7 : 0.3), Math.sin(turn) * out);
        }
        mc.getSoundManager().play(SimpleSoundInstance.forUI(big ? SoundEvents.UI_TOAST_CHALLENGE_COMPLETE : SoundEvents.PLAYER_LEVELUP, 1f));
        mc.player.displayClientMessage(dev.crystal.client.util.Lang.literal(number(goal) + " " + pile.shown.getItem().getHoverName().getString() + " auf einem Haufen!"), true);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Ab so vielen Stapeln", () -> from, v -> from = v, 2f, 32f, 1f, 0),
                new SliderSetting("Umkreis (Blöcke)", () -> radius, v -> radius = v, 0.5f, 6f, 0.5f, 1),
                new BooleanSetting("Zahl zeigen", () -> numbers, v -> numbers = v, true),
                new BooleanSetting("Wächst mit der Menge", () -> grow, v -> grow = v, true),
                new BooleanSetting("Feiern bei 10k, 100k und 1M", () -> celebrate, v -> celebrate = v, true));
    }
}
