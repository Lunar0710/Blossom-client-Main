package dev.crystal.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.compat.TextureCompat;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;

/**
 * After a screenshot: the picture small in the lower right corner, like on a phone. With the chat open
 * the mouse is free; over the picture there are "Kopieren" and "Ansehen".
 */
public final class ScreenshotToast {

    private static final Identifier ID = Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "screenshot_toast");
    private static final long SHOWN_MS = 12_000;

    private static Path file;
    private static long since;
    private static int imageW, imageH;
    private static boolean loaded, held;
    private static String said = "";

    private ScreenshotToast() {}

    /** Every chat line passes by here; the game's own "Saved screenshot as ..." brings the file name. */
    public static void onChat(Component line) {
        if (!(line.getContents() instanceof TranslatableContents text) || !"screenshot.success".equals(text.getKey())) return;
        if (text.getArgs().length == 0 || !(text.getArgs()[0] instanceof Component name)) return;
        file = Minecraft.getInstance().gameDirectory.toPath().resolve("screenshots").resolve(name.getString());
        since = System.currentTimeMillis();
        loaded = false;
        said = "";
    }

    static Path file() { return file; }

    private static boolean load() {
        if (loaded) return true;
        if (file == null || !Files.exists(file)) return false;
        try (InputStream in = Files.newInputStream(file)) {
            NativeImage image = NativeImage.read(in);
            imageW = image.getWidth();
            imageH = image.getHeight();
            Minecraft.getInstance().getTextureManager().register(ID, TextureCompat.create(ID::toString, image));
            loaded = true;
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] Screenshot preview: {}", e.getMessage());
            file = null;
        }
        return loaded;
    }

    /** {x, y, width, height} of the small picture. */
    private static int[] box(int screenW, int screenH) {
        int w = Math.min(120, screenW / 4), h = Math.max(1, w * imageH / Math.max(1, imageW));
        return new int[] {screenW - w - 6, screenH - h - 42, w, h};
    }

    /** Drawn over the game. */
    public static void draw(GuiGraphics ctx) {
        if (file == null || System.currentTimeMillis() - since > SHOWN_MS || !load()) return;
        int[] b = box(ctx.guiWidth(), ctx.guiHeight());
        GuiRender.roundedRect(ctx, b[0] - 2, b[1] - 2, b[0] + b[2] + 2, b[1] + b[3] + 2, 4, 0xF0FFFFFF);
        ctx.blit(RenderPipelines.GUI_TEXTURED, ID, b[0], b[1], 0f, 0f, b[2], b[3], b[2], b[3]);
        // Without a free mouse there is nothing to click yet.
        if (Minecraft.getInstance().screen == null) {
            String hint = "Chat öffnen zum Ansehen";
            int w = GuiRender.scaledWidth(hint, 0.75f) + 10, x = b[0] + (b[2] - w) / 2, y = b[1] + b[3] - 13;
            GuiRender.pill(ctx, x, y, x + w, y + 10, 0xB0000000);
            GuiRender.scaledText(ctx, hint, x + 5, y + 2, 0.75f, 0xFFFFFFFF);
        }
    }

    /** With the chat open: the two buttons while the pointer is on the picture. */
    public static void chatFrame(GuiGraphics ctx, int mouseX, int mouseY) {
        boolean down = dev.crystal.client.util.Keys.leftDown(Minecraft.getInstance());
        boolean click = down && !held;
        held = down;
        if (file == null || !loaded || System.currentTimeMillis() - since > SHOWN_MS) return;
        int[] b = box(ctx.guiWidth(), ctx.guiHeight());
        if (mouseX < b[0] || mouseX > b[0] + b[2] || mouseY < b[1] || mouseY > b[1] + b[3]) return;
        since = Math.max(since, System.currentTimeMillis() - SHOWN_MS / 2);
        ctx.fill(b[0], b[1], b[0] + b[2], b[1] + b[3], 0xB0000000);
        String[] labels = {said.isEmpty() ? "Kopieren" : said, "Ansehen"};
        for (int i = 0; i < 2; i++) {
            int y1 = b[1] + b[3] / 2 - 17 + i * 18, y2 = y1 + 15;
            boolean over = mouseY >= y1 && mouseY <= y2;
            GuiRender.roundedRect(ctx, b[0] + 10, y1, b[0] + b[2] - 10, y2, 5, over ? 0xFFFF4FAB : 0xC0303030);
            GuiRender.text(ctx, labels[i], b[0] + (b[2] - GuiRender.width(labels[i])) / 2, y1 + 4, over ? 0xFF1C0411 : 0xFFFFFFFF);
            if (over && click) {
                if (i == 0) copy();
                else Minecraft.getInstance().setScreen(new ScreenshotScreen(file));
            }
        }
    }

    /** The picture into the clipboard. Java in the game has no window system of its own for that, Windows does. */
    static void copy() {
        if (file == null || !System.getProperty("os.name").startsWith("Windows")) return;
        try {
            ProcessBuilder shell = new ProcessBuilder("powershell", "-NoProfile", "-STA", "-Command",
                    "Add-Type -AssemblyName System.Windows.Forms,System.Drawing;"
                    + "$i=[Drawing.Image]::FromFile($env:BLOSSOM_SHOT);[Windows.Forms.Clipboard]::SetImage($i);$i.Dispose()");
            // The path goes in the environment, so no name can be read as a command.
            shell.environment().put("BLOSSOM_SHOT", file.toAbsolutePath().toString());
            shell.redirectOutput(ProcessBuilder.Redirect.DISCARD).redirectError(ProcessBuilder.Redirect.DISCARD).start();
            said = "Kopiert";
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] Screenshot could not be copied: {}", e.getMessage());
        }
    }

    static Identifier texture() { return ID; }

    static int[] size() { return new int[] {imageW, imageH}; }
}
