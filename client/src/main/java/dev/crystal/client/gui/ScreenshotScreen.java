package dev.crystal.client.gui;

import java.nio.file.Path;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;

/** The last screenshot, large, inside the game. */
public class ScreenshotScreen extends Screen {

    private final Path file;

    ScreenshotScreen(Path file) {
        super(dev.crystal.client.util.Lang.literal("Screenshot"));
        this.file = file;
    }

    @Override
    protected void init() {
        int y = height - 28;
        addRenderableWidget(Button.builder(dev.crystal.client.util.Lang.literal("Kopieren"), b -> {
            ScreenshotToast.copy();
            b.setMessage(dev.crystal.client.util.Lang.literal("Kopiert"));
        }).bounds(width / 2 - 154, y, 100, 20).build());
        addRenderableWidget(Button.builder(dev.crystal.client.util.Lang.literal("Ordner öffnen"), b -> openFolder())
                .bounds(width / 2 - 50, y, 100, 20).build());
        addRenderableWidget(Button.builder(dev.crystal.client.util.Lang.literal("Fertig"), b -> onClose()).bounds(width / 2 + 54, y, 100, 20).build());
    }

    /** (Minecraft's own helper for this moved between versions.) */
    private void openFolder() {
        try {
            new ProcessBuilder("explorer.exe", file.getParent().toAbsolutePath().toString()).start();
        } catch (java.io.IOException e) {
            dev.crystal.client.CrystalClient.LOGGER.warn("[Blossom] Folder could not be opened: {}", e.getMessage());
        }
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        // A newer screenshot would have taken the picture's place.
        if (!file.equals(ScreenshotToast.file())) return;
        int[] size = ScreenshotToast.size();
        int w = width - 40, h = w * size[1] / Math.max(1, size[0]);
        if (h > height - 48) {
            h = height - 48;
            w = h * size[0] / Math.max(1, size[1]);
        }
        ctx.blit(RenderPipelines.GUI_TEXTURED, ScreenshotToast.texture(), (width - w) / 2, 10, 0f, 0f, w, h, w, h);
    }
}
