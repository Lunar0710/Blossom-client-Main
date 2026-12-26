package dev.crystal.client.module.player;

import com.mojang.blaze3d.platform.InputConstants;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.gui.PacksScreen;
import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.KeybindSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.packs.Packs;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Consumer;

/**
 * Opens the Packs menu on a key, K by default, and brings this instance's
 * packs in line with the shared selection once the game is up.
 */
public class BlossomPacks extends Module {

    private int hotkey = GLFW.GLFW_KEY_K;
    private boolean wasPressed = false, started = false;
    private final Consumer<TickEvent> tickListener = this::onTick;

    public BlossomPacks() {
        super("BlossomPacks", "Crystal, Totem, Schwert und mehr einzeln aus Texture Packs wählen, für alle Instanzen", ModuleCategory.PLAYER);
        setEnabled(true);
    }

    @Override
    public void onEnable() {
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        wasPressed = false;
    }

    private void onTick(TickEvent event) {
        Minecraft mc = event.getClient();
        if (!started && mc.getOverlay() == null) {
            started = true;
            Packs.start(mc);
        }
        boolean pressed = hotkey != GLFW.GLFW_KEY_UNKNOWN && isEnabled() && mc.player != null && mc.screen == null
                && InputConstants.isKeyDown(mc.getWindow(), hotkey);
        if (pressed && !wasPressed) mc.setScreen(new PacksScreen());
        wasPressed = pressed;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new KeybindSetting("Taste", () -> hotkey, v -> hotkey = v),
                new ButtonSetting("Packs", () -> "Öffnen", () -> Minecraft.getInstance().setScreen(new PacksScreen())));
    }
}
