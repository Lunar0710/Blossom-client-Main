package dev.crystal.client.module.misc;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.gui.PhotoScreen;
import dev.crystal.client.module.ButtonSetting;
import dev.crystal.client.module.KeybindSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Consumer;

/** Opens the photo mode on a key; the Looks menu has a button for it that works without this. */
public class PhotoMode extends Module {

    private int hotkey = GLFW.GLFW_KEY_O;
    private boolean wasPressed = false;
    private final Consumer<TickEvent> tickListener = this::onTick;

    public PhotoMode() {
        super("Fotomodus", "Kamera um dich herum, Pose, Look, Uhrzeit und Format wählen, Foto machen", ModuleCategory.MISC);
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
        boolean pressed = hotkey != GLFW.GLFW_KEY_UNKNOWN && isEnabled() && mc.player != null && mc.screen == null
                && dev.crystal.client.util.Keys.down(mc, hotkey);
        if (pressed && !wasPressed) mc.setScreen(new PhotoScreen());
        wasPressed = pressed;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new KeybindSetting("Taste", () -> hotkey, v -> hotkey = v),
                new ButtonSetting("Fotomodus", () -> "Öffnen", () -> {
                    if (Minecraft.getInstance().player != null) Minecraft.getInstance().setScreen(new PhotoScreen());
                }));
    }
}
