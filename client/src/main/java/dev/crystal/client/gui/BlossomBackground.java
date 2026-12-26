package dev.crystal.client.gui;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.ReloadableTexture;
import net.minecraft.client.renderer.texture.TextureContents;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.ResourceManager;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;

/**
 * The backdrop behind Blossom's menus: a cherry grove at sunset, once around, photographed in the
 * game with the shader pack Complementary Unbound. It turns past slowly, with room for the buttons
 * on the left and blurred blossoms close to the camera that move with the pointer.
 */
public final class BlossomBackground {

    private static final int GROVE_W = 4096, GROVE_H = 900;
    /** Where the turn begins: the sun stands right of the buttons. */
    private static final int START = 140;
    private static final double SECONDS_AROUND = 420;
    private static final int NEAR_W = 1920, NEAR_H = 1080;

    private static final Identifier GROVE = Identifier.fromNamespaceAndPath("crystal", "textures/gui/cherry_grove.jpg");
    private static final Identifier NEAR = Identifier.fromNamespaceAndPath("crystal", "textures/gui/night_near.png");

    private static float pointerX, pointerY, dim;
    private static long lastFrame, begin;
    private static boolean loaded;

    private BlossomBackground() {}

    /** The grove is a JPEG, which Minecraft doesn't read by itself; as PNG it would be six times the size. */
    private static final class Grove extends ReloadableTexture {
        Grove() { super(GROVE); }

        @Override
        public TextureContents loadContents(ResourceManager resources) throws IOException {
            BufferedImage picture;
            try (InputStream in = resources.getResourceOrThrow(GROVE).open()) { picture = ImageIO.read(in); }
            if (picture == null) throw new IOException("cherry_grove.jpg is not readable");
            int w = picture.getWidth(), h = picture.getHeight();
            int[] row = new int[w];
            NativeImage image = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) {
                picture.getRGB(0, y, w, 1, row, 0, w);
                for (int x = 0; x < w; x++) image.setPixel(x, y, row[x]);
            }
            // Smooth like the blossoms in front of it: their settings (night_near.png.mcmeta).
            try (TextureContents near = TextureContents.load(resources, NEAR)) { return new TextureContents(image, near.metadata()); }
        }
    }

    // Not called render(GuiGraphics, int, ...): on 26.2 the build renames methods
    // with that shape, which is meant for Screen.render, not for this one.
    public static void draw(GuiGraphics ctx, int width, int height) {
        draw(ctx, width, height, 0f);
    }

    /** {@code dark}: how far the picture steps back behind a screen that fills the middle, 0 to 1; it gets there gently. */
    public static void draw(GuiGraphics ctx, int width, int height, float dark) {
        long now = System.nanoTime();
        float dt = lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1e9f);
        lastFrame = now;
        var mc = net.minecraft.client.Minecraft.getInstance();
        float mx = (float) (mc.mouseHandler.xpos() / Math.max(1, mc.getWindow().getScreenWidth())) - 0.5f;
        float my = (float) (mc.mouseHandler.ypos() / Math.max(1, mc.getWindow().getScreenHeight())) - 0.5f;
        pointerX = GuiRender.approach(pointerX, Math.max(-0.5f, Math.min(0.5f, mx)), dt, 5f);
        pointerY = GuiRender.approach(pointerY, Math.max(-0.5f, Math.min(0.5f, my)), dt, 5f);
        dim = GuiRender.approach(dim, dark, dt, 11f);
        picture(ctx, width, height, 1f);
    }

    /** The backdrop as it stands now, {@code strength} opaque: laid over a new screen it lets that screen fade in. */
    static void picture(GuiGraphics ctx, int width, int height, float strength) {
        if (!loaded) {
            loaded = true;
            begin = System.nanoTime();
            net.minecraft.client.Minecraft.getInstance().getTextureManager().registerAndLoad(GROVE, new Grove());
        }
        int white = Math.round(255 * strength) << 24 | 0xFFFFFF;
        double seconds = (System.nanoTime() - begin) / 1e9;

        // A little higher than the window, so there is something left to look up and down to.
        float scale = Math.max(height * 1.06f / GROVE_H, width / (float) GROVE_W);
        int drawW = Math.round(GROVE_W * scale), drawH = Math.round(GROVE_H * scale);
        double turned = (START / (double) GROVE_W + seconds / SECONDS_AROUND) % 1;
        ctx.pose().pushMatrix();
        ctx.pose().translate((float) (-turned * drawW) - pointerX * 6, (height - drawH) / 2f - pointerY * height * 0.04f);
        for (int i = -1; i <= 1; i++) {
            if ((i + 1 - turned) * drawW < -8 || (i - turned) * drawW > width + 8) continue;
            ctx.blit(RenderPipelines.GUI_TEXTURED, GROVE, i * drawW, 0, 0f, 0f, drawW, drawH, GROVE_W, GROVE_H, GROVE_W, GROVE_H, white);
        }
        ctx.pose().popMatrix();

        // Darker in the middle, behind the buttons, whatever is passing there; both sides stay bright.
        int half = Math.round(width * 0.42f), steps = Math.min(half, 0x8C), centre = width / 2; // one per shade of the dark, so no stripes show
        for (int i = 0; i < steps; i++) {
            float in = 1f - i / (float) steps;
            int from = half * i / steps, to = half * (i + 1) / steps, shade = alpha(Math.round(0x8C * in * in * (3 - 2 * in)), strength) | 0x12060F;
            ctx.fill(centre + from, 0, centre + to, height, shade);
            ctx.fill(centre - to, 0, centre - from, height, shade);
        }

        // The blossoms in front hang from the right edge and swing in the wind. They start past that edge and are
        // drawn larger, so the cut side of the picture never comes into view however far the pointer goes.
        float cover = Math.max(width / (float) NEAR_W, height / (float) NEAR_H);
        int nearW = Math.round(NEAR_W * cover), nearH = Math.round(NEAR_H * cover);
        ctx.pose().pushMatrix();
        ctx.pose().translate(width + height * (0.04f - pointerX * 0.06f), height * (0.45f - pointerY * 0.06f));
        GuiRender.rotate(ctx, 0.012f * (float) Math.sin(seconds * 2 * Math.PI / 7));
        ctx.pose().scale(1.1f, 1.1f);
        ctx.pose().translate(-width, -height * 0.45f);
        ctx.blit(RenderPipelines.GUI_TEXTURED, NEAR, (width - nearW) / 2, (height - nearH) / 2, 0f, 0f, nearW, nearH, NEAR_W, NEAR_H, NEAR_W, NEAR_H, white);
        ctx.pose().popMatrix();

        ctx.fillGradient(0, 0, width, 60, alpha(0x55, strength), 0x00000000);
        ctx.fillGradient(0, height - 70, width, height, 0x00000000, alpha(0x66, strength));
        int dark = alpha(Math.round(0x99 * dim), strength);
        if (dark != 0) ctx.fill(0, 0, width, height, dark | 0x070307);
    }

    private static int alpha(int amount, float strength) {
        return Math.round(amount * strength) << 24;
    }
}
