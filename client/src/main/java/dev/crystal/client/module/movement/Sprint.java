package dev.crystal.client.module.movement;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;

public class Sprint extends Module {

    private final Consumer<TickEvent> tickListener = this::onTick;

    public Sprint() {
        super("Sprint", "Sprintet von selbst, wenn du vorwärts läufst", ModuleCategory.MOVEMENT);
    }


    @Override
    public void onEnable() {
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
    }

    private void onTick(TickEvent event) {
        Minecraft mc = event.getClient();
        if (mc.player == null) return;

        // Only where vanilla lets you sprint too: sprinting sideways, hungry or into
        // a wall is what a server's anticheat pulls players back for.
        var player = mc.player;
        boolean forward = mc.options.keyUp.isDown() && !mc.options.keyDown.isDown();
        boolean food = player.getFoodData().getFoodLevel() > 6 || player.getAbilities().mayfly;
        if (forward && food && !player.isSprinting() && !player.isShiftKeyDown() && !player.isUsingItem()
                && !player.horizontalCollision && !player.isInWater() && !player.isPassenger()
                && !player.hasEffect(net.minecraft.world.effect.MobEffects.BLINDNESS)) {
            player.setSprinting(true);
        }
    }
}
