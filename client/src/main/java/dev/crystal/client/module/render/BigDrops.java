package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;

/** Dropped items that matter in a fight are drawn bigger than the rest. Drawn in MixinItemEntityRenderer. */
public class BigDrops extends Module {

    private float size = 200f;
    private boolean healing = true, lifesavers = true, crystals = true, armor = true;

    public BigDrops() {
        super("BigDrops", "Wichtige Items am Boden sind größer: Goldäpfel, Totems, Kristalle, gute Ausrüstung", ModuleCategory.RENDER);
    }

    /** How much bigger this item is drawn; 1 as in the game. */
    public static float scale(ItemStack stack) {
        CrystalClient client = CrystalClient.getInstance();
        BigDrops module = client == null ? null : client.getModuleManager().getEnabled(BigDrops.class);
        return module != null && module.matters(BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath()) ? module.size / 100f : 1f;
    }

    private boolean matters(String item) {
        return switch (item) {
            case "golden_apple", "enchanted_golden_apple", "player_head", "potion", "splash_potion", "lingering_potion" -> healing;
            case "totem_of_undying", "ender_pearl", "wind_charge", "elytra" -> lifesavers;
            case "end_crystal", "obsidian", "respawn_anchor", "glowstone", "experience_bottle" -> crystals;
            case "mace", "trident" -> armor;
            // Not every diamond_…: blocks and ores are no gear.
            default -> armor && (item.startsWith("netherite_") || item.startsWith("diamond_"))
                    && item.matches(".*_(helmet|chestplate|leggings|boots|sword|axe|pickaxe|spear)");
        };
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Size", () -> size, v -> size = v, 125f, 400f, 25f, 0),
                new BooleanSetting("Goldäpfel, Köpfe und Tränke", () -> healing, v -> healing = v, true),
                new BooleanSetting("Totems, Perlen und Elytren", () -> lifesavers, v -> lifesavers = v, true),
                new BooleanSetting("Kristalle, Obsidian und Anker", () -> crystals, v -> crystals = v, true),
                new BooleanSetting("Diamant- und Netherit-Ausrüstung", () -> armor, v -> armor = v, true));
    }
}
