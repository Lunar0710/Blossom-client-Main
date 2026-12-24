package dev.crystal.client.module.player;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Setting;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

/**
 * Sneak and sprint as toggles, through Minecraft's own "Toggle" options.
 *
 * It must stay vanilla's own doing: this module once forced sprinting on at the
 * end of every tick, even standing still, walking backwards or eating. A server's
 * anticheat takes that for cheating and pulls the player back until nobody can move.
 */
public class ToggleSneakSprint extends Module {

    private boolean toggleSneak = true;
    private boolean toggleSprint = true;

    private final Consumer<TickEvent> tickListener = this::onTick;

    public ToggleSneakSprint() {
        super("ToggleSneakSprint", "Turns sneak and sprint into toggles instead of hold-to-activate", ModuleCategory.PLAYER);
    }

    @Override
    public void onEnable() {
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        apply(Minecraft.getInstance(), false, false);
    }

    private void onTick(TickEvent event) {
        apply(event.getClient(), toggleSneak, toggleSprint);
    }

    private static void apply(Minecraft mc, boolean sneak, boolean sprint) {
        if (mc == null || mc.options == null) return;
        if (mc.options.toggleCrouch().get() != sneak) mc.options.toggleCrouch().set(sneak);
        if (mc.options.toggleSprint().get() != sprint) mc.options.toggleSprint().set(sprint);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Toggle Sneak", () -> toggleSneak, v -> toggleSneak = v, true),
                new BooleanSetting("Toggle Sprint", () -> toggleSprint, v -> toggleSprint = v, true)
        );
    }
}
