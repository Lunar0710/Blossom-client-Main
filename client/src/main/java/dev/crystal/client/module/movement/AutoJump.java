package dev.crystal.client.module.movement;

import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import net.minecraft.client.Minecraft;

/** Thin wrapper around vanilla's own Auto Jump accessibility option — restores it on disable so it doesn't stay stuck on. */
public class AutoJump extends Module {

    private boolean previousValue, captured;
    private final java.util.function.Consumer<dev.crystal.client.event.events.TickEvent> tickListener = event -> take();

    public AutoJump() {
        super("AutoJump", "Springt von selbst, wenn du gegen einen Block läufst", ModuleCategory.MOVEMENT);
    }

    @Override
    public void onEnable() {
        // With the first tick: saved modules are switched on while the game has no options yet.
        dev.crystal.client.CrystalClient.getInstance().getEventBus().subscribe(dev.crystal.client.event.events.TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        dev.crystal.client.CrystalClient.getInstance().getEventBus().unsubscribe(dev.crystal.client.event.events.TickEvent.class, tickListener);
        if (captured) Minecraft.getInstance().options.autoJump().set(previousValue);
        captured = false;
    }

    private void take() {
        if (captured) return;
        captured = true;
        var option = Minecraft.getInstance().options.autoJump();
        previousValue = option.get();
        option.set(true);
    }
}
