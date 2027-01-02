package dev.crystal.client.util;

import com.google.gson.JsonObject;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.gui.BlossomPauseScreen;
import dev.crystal.client.mixin.ScreenInvoker;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.VideoSettingsScreen;
import net.minecraft.network.chat.Component;
import org.lwjgl.glfw.GLFW;

import java.nio.file.Files;
import java.nio.file.Path;

/**
 * OpenGL or Vulkan, on a button in the video settings (Minecraft's and Sodium's). Which one it is gets
 * decided before the game starts, so the button leaves a note for the launcher and closes the game; the
 * launcher puts the instance on the other one and starts it again (launcher: Vulkan.ts).
 */
public final class GraphicsApi {

    /** "opengl" or "vulkan", from a launcher that can change it; null without one. */
    private static final String STARTED = System.getProperty("blossom.graphics");
    private static final int W = 128, H = 20;

    private GraphicsApi() {}

    /** What the game really draws with. A window made for Vulkan has no OpenGL context. */
    public static boolean vulkan() { return GLFW.glfwGetCurrentContext() == 0L; }

    public static void register() {
        if (STARTED == null) return;
        ScreenEvents.AFTER_INIT.register((mc, screen, width, height) -> {
            boolean sodium = screen.getClass().getName().equals("net.caffeinemc.mods.sodium.client.gui.VideoSettingsScreen");
            if (!sodium && !(screen instanceof VideoSettingsScreen)) return;
            boolean vulkan = vulkan();
            ((ScreenInvoker) screen).crystal$add(Button.builder(dev.crystal.client.util.Lang.literal("Grafik-API: " + (vulkan ? "Vulkan" : "OpenGL")), b -> ask(mc, screen, !vulkan))
                    .bounds(width - W - 6, sodium ? 32 : 6, W, H).build()); // Sodium has its own buttons in the corner
        });
    }

    private static void ask(Minecraft mc, Screen back, boolean vulkan) {
        String to = vulkan ? "Vulkan" : "OpenGL";
        // The launcher takes Polydium for this version (Vulkan.ts); the ones before get VulkanMod, 26.2 on has its own.
        boolean polydium = vulkan && FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString().equals("1.21.11");
        mc.setScreen(new ConfirmScreen(yes -> {
            if (yes) restart(mc, vulkan);
            else mc.setScreen(back);
        }, dev.crystal.client.util.Lang.literal("Auf " + to + " wechseln?"), dev.crystal.client.util.Lang.literal("Das Spiel startet dafür neu und kommt danach auf denselben Server zurück." + (polydium ? "\n\nVulkan kommt von Polydium, gemacht von Polyfrost." : ""))));
    }

    static void restart(Minecraft mc, boolean vulkan) {
        JsonObject wish = new JsonObject();
        wish.addProperty("vulkan", vulkan);
        var server = mc.getCurrentServer();
        if (server != null && mc.level != null) wish.addProperty("server", server.ip);
        try {
            Path file = CrystalPaths.inGame().resolve("graphics-api.json");
            Files.createDirectories(file.getParent());
            Files.writeString(file, wish.toString());
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] Grafik-API nicht umgestellt: {}", e.getMessage());
            mc.setScreen(null);
            return;
        }
        if (mc.level != null) BlossomPauseScreen.leaveWorld(mc);
        mc.stop();
    }
}
