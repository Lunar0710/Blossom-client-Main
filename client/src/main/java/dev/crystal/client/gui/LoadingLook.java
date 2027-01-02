package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.multiplayer.ServerData;

/**
 * What Blossom shows while a world loads or a server connects: the cherry grove,
 * a blossom whose petals open one after the other with the progress, the name of
 * the world or server and what is happening.
 */
public final class LoadingLook {

    private static ServerData server;
    private static float shown;
    private static long lastFrame;

    private LoadingLook() {}

    /** Which server is being joined, from the moment the game starts to connect. */
    public static void joining(ServerData data) { server = data; }

    public static void backdrop(GuiGraphics ctx, int width, int height) {
        BlossomBackground.draw(ctx, width, height, 0.55f);
    }

    /** The world's or server's name, as far as it is known yet. */
    private static String place() {
        Minecraft mc = Minecraft.getInstance();
        var local = mc.getSingleplayerServer();
        if (local != null) return local.getWorldData().getLevelName();
        ServerData data = mc.getCurrentServer() != null ? mc.getCurrentServer() : server;
        if (data == null) return "";
        return data.name == null || data.name.isBlank() || "Minecraft Server".equals(data.name) ? data.ip : data.name;
    }

    /** {@code progress} from 0 to 1, or below 0 when nobody knows how long it takes. */
    public static void draw(GuiGraphics ctx, int width, int height, String status, float progress) {
        int accent = CrystalClient.getInstance().getThemeManager().getAccent();
        long now = System.currentTimeMillis();
        // A new screen starts empty; between frames of one the petals glide to where the progress is.
        float dt = (now - lastFrame) / 1000f;
        if (dt > 0.6f || progress >= 0 && progress < shown - 0.3f) shown = 0;
        lastFrame = now;
        if (progress >= 0) shown = GuiRender.approach(shown, Math.min(1f, progress), Math.min(0.1f, dt), 7f);

        GuiRender.petals(ctx, width, height, accent, 0.9f);
        int cx = width / 2, cy = Math.round(height * 0.4f), size = Math.max(40, Math.min(76, height / 4));
        GuiRender.glow(ctx, cx, cy, size, accent, 0.35f);
        double t = now % 6_283_185L / 1000.0;
        for (int i = 0; i < 5; i++) {
            float open = progress >= 0 ? Math.max(0f, Math.min(1f, shown * 5 - i))
                    : (float) Math.pow(0.5 + 0.5 * Math.sin(t * 3 - i * Math.PI * 2 / 5), 2);
            ctx.pose().pushMatrix();
            ctx.pose().translate(cx, cy);
            // Petal 0 points right by itself; the first one to open stands at the top.
            GuiRender.rotate(ctx, (float) (-Math.PI / 2 + Math.sin(t * 0.8) * 0.06));
            GuiRender.blossomPart(ctx, i, size, GuiRender.withAlpha(accent, 0x30));
            if (open > 0.01f) GuiRender.blossomPart(ctx, i, size * open, size, GuiRender.blend(accent, 0xFFFFFFFF, 0.12f * i));
            if (i == 4) GuiRender.blossomPart(ctx, 5, size, 0xFFFFE3F1);
            ctx.pose().popMatrix();
        }

        int y = cy + size / 2 + 16;
        String place = GuiRender.trimToWidth(GuiRender.clean(place()), Math.round((width - 40) / 1.6f));
        if (!place.isEmpty()) {
            GuiRender.heading(ctx, place, cx - GuiRender.boldWidth(place) * 1.5f / 2, y, 1.5f, 0xFFFFFFFF);
            y += 20;
        }
        String line = GuiRender.trimToWidth(GuiRender.clean(status), width - 40);
        GuiRender.text(ctx, line, cx - GuiRender.width(line) / 2, y, 0xFFD9C7D0);
        if (progress < 0) return;
        int bar = Math.min(200, width - 60), x = cx - bar / 2;
        y += 18;
        GuiRender.pill(ctx, x, y, x + bar, y + 4, 0x33FFFFFF);
        int filled = Math.round(bar * shown);
        if (filled >= 4) GuiRender.pill(ctx, x, y, x + filled, y + 4, accent);
        String percent = Math.round(shown * 100) + " %";
        GuiRender.scaledText(ctx, percent, cx - GuiRender.scaledWidth(percent, 0.85f) / 2, y + 10, 0.85f, 0xFFB9A7B0);
    }
}
