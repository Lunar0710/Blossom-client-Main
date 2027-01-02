package dev.crystal.client.module.player;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.emote.EmotePlayer;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.gui.EmoteWheelScreen;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.KeybindSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.function.Consumer;

/**
 * A wheel of emotes (wave, cheer, clap, dance...) on one key. Other Blossom players see them too.
 */
public class Emotes extends Module {

    private int hotkey = GLFW.GLFW_KEY_B;
    private boolean turnCamera = true;
    private static boolean particles = true;
    /** Hearts, notes and clouds that come with some emotes. */
    public static boolean particles() { return particles; }
    private static boolean sound = true, othersSound = true;
    private static float volume = 70f;
    /** How loud emotes are, 0 to 1: your own or those of others. */
    public static float volume(boolean own) { return sound && (own || othersSound) ? volume / 100f : 0f; }
    private boolean wasPressed = false;

    private final Consumer<TickEvent> tickListener = this::onTick;

    public Emotes() {
        super("Emotes", "Emote-Rad: Taste halten, zielen, loslassen. Andere Blossom-Spieler sehen es", ModuleCategory.PLAYER);
    }

    @Override
    public void onEnable() {
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
        EmotePlayer.stop();
        wasPressed = false;
    }

    private void onTick(TickEvent event) {
        Minecraft mc = event.getClient();
        EmotePlayer.tick(mc);
        boolean pressed = hotkey != GLFW.GLFW_KEY_UNKNOWN && isEnabled() && mc.player != null && mc.screen == null
                && dev.crystal.client.util.Keys.down(mc, hotkey);
        if (pressed && !wasPressed) mc.setScreen(new EmoteWheelScreen(turnCamera, hotkey));
        wasPressed = pressed;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new KeybindSetting("Taste", () -> hotkey, v -> hotkey = v),
                new BooleanSetting("Kamera drehen", () -> turnCamera, v -> turnCamera = v, true),
                new BooleanSetting("Partikel", () -> particles, v -> particles = v, true),
                new BooleanSetting("Ton", () -> sound, v -> sound = v, true),
                new SliderSetting("Lautstärke", () -> volume, v -> volume = v, 5f, 100f, 5f, 0),
                new BooleanSetting("Ton von anderen", () -> othersSound, v -> othersSound = v, true)
        );
    }
}
