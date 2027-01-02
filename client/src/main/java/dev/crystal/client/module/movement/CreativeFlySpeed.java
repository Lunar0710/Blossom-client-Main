package dev.crystal.client.module.movement;

import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;

import java.util.List;

/**
 * Flies faster in creative mode, and only there: in survival the server's own speed stays.
 * The speed itself is read in {@link dev.crystal.client.mixin.MixinAbilities}.
 */
public class CreativeFlySpeed extends Module {

    private static final List<String> STEPS = List.of("2x", "3x", "4x", "5x", "6x", "7x", "8x");

    private String step = "2x";

    public CreativeFlySpeed() {
        super("CreativeFlySpeed", "Fliegt im Kreativmodus 2x bis 8x so schnell", ModuleCategory.MOVEMENT);
    }

    public int factor() { return step.charAt(0) - '0'; }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(new EnumSetting("Tempo", () -> step, v -> step = v, STEPS));
    }
}
