package dev.crystal.client.module.player;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.HiddenTextSetting;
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
    /** What this module last put into Minecraft's options, or null before the first time. */
    private Boolean setSneak, setSprint;
    /**
     * The player's own two options ("true,false") from before this module, put back when it goes off. In the config,
     * because Minecraft saves ours in options.txt; empty until known.
     */
    private String own = "";

    private final Consumer<TickEvent> tickListener = this::onTick;

    public ToggleSneakSprint() {
        super("ToggleSneakSprint", "Schleichen und Sprinten zum Umschalten statt Gedrückthalten", ModuleCategory.PLAYER);
    }

    @Override
    public void onEnable() {
        setSneak = setSprint = null;
        // Minecraft has no options yet while the config loads: on since an earlier session, so what was saved then counts.
        var mc = Minecraft.getInstance();
        if (mc != null && mc.options != null) own = mc.options.toggleCrouch().get() + "," + mc.options.toggleSprint().get();
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        apply(Minecraft.getInstance(), own.startsWith("true"), own.endsWith("true"));
        own = "";
    }

    private void onTick(TickEvent event) {
        var options = event.getClient().options;
        if (options == null) return;
        // Changed in Minecraft's own controls: that counts, instead of being put back a moment later.
        if (setSneak != null && options.toggleCrouch().get() != setSneak.booleanValue()) toggleSneak = options.toggleCrouch().get();
        if (setSprint != null && options.toggleSprint().get() != setSprint.booleanValue()) toggleSprint = options.toggleSprint().get();
        apply(event.getClient(), toggleSneak, toggleSprint);
        setSneak = toggleSneak;
        setSprint = toggleSprint;
    }

    private static void apply(Minecraft mc, boolean sneak, boolean sprint) {
        if (mc == null || mc.options == null) return;
        if (mc.options.toggleCrouch().get() != sneak) mc.options.toggleCrouch().set(sneak);
        if (mc.options.toggleSprint().get() != sprint) mc.options.toggleSprint().set(sprint);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Toggle Sneak", () -> toggleSneak, v -> { toggleSneak = v; setSneak = null; }, true),
                new BooleanSetting("Toggle Sprint", () -> toggleSprint, v -> { toggleSprint = v; setSprint = null; }, true),
                new HiddenTextSetting("Vorher", () -> own, v -> own = v)
        );
    }
}
