package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.ItemsSetting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;

/**
 * A beam over good items on the ground. Only over those you could see anyway: nothing behind a wall.
 * Drawing happens in {@link dev.crystal.client.render.WorldRenderHandler}.
 */
public class LootBeam extends Module {

    public record Beam(ItemEntity item, int color, String label) {}

    private static final String TOP = "Nur sehr seltene", GOOD = "Seltene und wertvolle", ALL = "Alles Besondere";
    private static final int MOST = 48;
    private static final Set<String> BEST = Set.of("ancient_debris", "elytra", "totem_of_undying", "mace", "heavy_core", "nether_star", "dragon_egg", "dragon_head",
            "enchanted_golden_apple", "beacon", "trident");
    private static final Set<String> FINE = Set.of("golden_apple", "emerald_block", "enchanted_book", "heart_of_the_sea", "end_crystal", "experience_bottle", "echo_shard",
            "wither_skeleton_skull", "ender_chest", "conduit", "breeze_rod");

    private final Consumer<TickEvent> tickListener = e -> tick();
    private List<Beam> beams = List.of();

    private String which = GOOD, own = "";
    private int best = 0xFFFFC23D, fine = 0xFF4FD8FF, special = 0xFFC77DFF, ownColor = 0xFFFF4FAB;
    private float height = 3f, width = 0.12f, range = 40f;
    private boolean labels = true, glow = true;

    public LootBeam() {
        super("Beute-Strahl", "Ein Lichtstrahl über wertvollen Items am Boden, zum Beispiel Netherit, Diamanten und Totems. Nicht durch Wände", ModuleCategory.RENDER);
    }

    @Override
    public void onEnable() { CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener); }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        beams = List.of();
    }

    private void tick() {
        if (mc.player == null || mc.level == null) { beams = List.of(); return; }
        // Four times a second is enough; the beam itself follows its item every frame.
        if (mc.player.tickCount % 5 != 0) return;
        Set<String> wanted = ItemsSetting.ids(own);
        List<Beam> found = new ArrayList<>();
        for (var entity : mc.level.entitiesForRendering()) {
            if (!(entity instanceof ItemEntity item) || ItemPiles.hides(item) || item.distanceToSqr(mc.player) > range * range) continue;
            int color = colorOf(item.getItem(), wanted);
            if (color == 0 || !mc.player.hasLineOfSight(item)) continue;
            ItemStack stack = item.getItem();
            found.add(new Beam(item, color, labels ? (stack.getCount() > 1 ? stack.getCount() + "x " : "") + stack.getHoverName().getString() : ""));
            if (found.size() >= MOST) break;
        }
        beams = found;
    }

    /** 0 for an item that gets no beam. */
    private int colorOf(ItemStack stack, Set<String> wanted) {
        String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
        if (wanted.contains(id)) return 0xFF000000 | ownColor;
        if (id.startsWith("netherite") || BEST.contains(id)) return 0xFF000000 | best;
        if (TOP.equals(which)) return 0;
        if (id.startsWith("diamond") || id.endsWith("shulker_box") || FINE.contains(id)) return 0xFF000000 | fine;
        return ALL.equals(which) && (stack.isEnchanted() || stack.getRarity() != Rarity.COMMON) ? 0xFF000000 | special : 0;
    }

    /** Never changed once handed out. */
    public List<Beam> beams() { return beams; }
    public float getHeight() { return height; }
    public float getWidth() { return width; }
    public boolean hasGlow() { return glow; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new EnumSetting("Welche Items", () -> which, v -> which = v, List.of(TOP, GOOD, ALL)),
                new ItemsSetting("Eigene Items (englisch, mit Komma)", () -> own, v -> own = v),
                new BooleanSetting("Name zeigen", () -> labels, v -> labels = v, true),
                new BooleanSetting("Leuchten am Boden", () -> glow, v -> glow = v, true),
                new SliderSetting("Höhe (Blöcke)", () -> height, v -> height = v, 1f, 12f, 0.5f, 1),
                new SliderSetting("Breite", () -> width, v -> width = v, 0.04f, 0.4f, 0.02f, 2),
                new SliderSetting("Bis (Blöcke)", () -> range, v -> range = v, 10f, 80f, 5f, 0),
                new ColorSetting("Sehr selten", () -> best, v -> best = v, 0xFFFFC23D),
                new ColorSetting("Wertvoll", () -> fine, v -> fine = v, 0xFF4FD8FF),
                new ColorSetting("Besonders", () -> special, v -> special = v, 0xFFC77DFF),
                new ColorSetting("Eigene", () -> ownColor, v -> ownColor = v, 0xFFFF4FAB));
    }
}
