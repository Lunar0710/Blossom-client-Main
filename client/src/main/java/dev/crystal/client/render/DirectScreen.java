package dev.crystal.client.render;

//? if >=1.21.9 <26 {
import com.mojang.blaze3d.opengl.GlStateManager;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.textures.GpuTexture;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.Lite;
import dev.crystal.client.module.render.FastFrames;
import dev.crystal.client.module.render.LiteBoost;
import dev.crystal.client.util.BenchClock;
import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import net.minecraft.client.Minecraft;
import org.lwjgl.opengl.GL30C;

/**
 * Minecraft draws every frame into a framebuffer of its own and copies the finished
 * picture into the window's. Here it draws into the window's straight away and the copy is left out.
 *
 * Only while nothing needs the picture as a texture: no menu, no shader pack, no post effect. That is
 * decided anew at the start of each frame, which clears everything, so changing in between is safe.
 * Not from 26.1 on: its depth runs backwards and needs more precision than a window's depth has.
 * Hooked in MixinDirectScreen, MixinDirectTexture and MixinDirectFrame.
 */
public final class DirectScreen {

    private static boolean active, last, pictured;
    private static Boolean opengl;
    private static GpuTexture color, depth;
    private static MethodHandle shaders;
    private static Object iris;
    private static boolean looked;

    private DirectScreen() {}

    /** This frame never reaches the window: the monitor couldn't show it. */
    private static boolean unseen;
    private static long shownAt;
    private static int benchFrame;

    /** At the start of a frame. */
    public static void begin() {
        // With Vulkan (VulkanMod) the window has no OpenGL at all, and any call to it ends the game.
        if (opengl == null) opengl = org.lwjgl.glfw.GLFW.glfwGetCurrentContext() != 0L;
        if (!opengl) return;
        active = wanted();
        last = active;
        unseen = tooSoon();
        if (BenchClock.ON) BenchClock.kind((active ? 1 : 0) + (BenchClock.dropping() ? 2 : 0));
    }

    /**
     * More pictures than two for each one the monitor shows only cost time on their way to the window. The idea is
     * from the mod "FPS to the Trash" (CC0). The game still waits for the graphics card (its buffers go round in
     * threes), so no frames pile up.
     */
    private static boolean tooSoon() {
        if (dev.crystal.client.Afk.rests()) return true;
        LiteBoost boost = LiteBoost.on();
        Minecraft mc = Minecraft.getInstance();
        if (boost == null || mc.level == null || mc.screen != null || mc.getOverlay() != null) return false;
        if (BenchClock.ON) return BenchClock.dropping() && ++benchFrame % 4 != 0;
        return boost.dropsUnseen() && System.nanoTime() - shownAt < 500_000_000L / Math.max(30, mc.getWindow().getRefreshRate());
    }

    /** Whether the window keeps what it shows. */
    public static boolean unseen() { return unseen; }

    /** Full AFK: nothing is drawn into this frame either. */
    public static boolean empty() { return unseen && dev.crystal.client.Afk.full; }

    public static boolean openGl() { return Boolean.TRUE.equals(opengl); }

    public static void swapped() { shownAt = System.nanoTime(); }

    private static boolean wanted() {
        if (!FastFrames.straightToScreen()) return false;
        // The frame rate test changes over every two seconds, in Lite only: there it compares both ways in one run.
        if (BenchClock.ON && Lite.ON && !BenchClock.quarter()) return false;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.screen != null || mc.getOverlay() != null || mc.gameRenderer.currentPostEffect() != null) return false;
        if (WorldEffect.wanted() || dev.crystal.client.util.CameraView.current() != null) return false;
        RenderTarget main = mc.getMainRenderTarget();
        var window = mc.getWindow();
        if (main.width != window.getWidth() || main.height != window.getHeight() || shadersOn()) return false;
        color = main.getColorTexture();
        depth = main.getDepthTexture();
        return color != null && depth != null;
    }

    private static boolean shadersOn() {
        if (!looked) {
            looked = true;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                iris = api.getMethod("getInstance").invoke(null);
                shaders = MethodHandles.publicLookup().findVirtual(api, "isShaderPackInUse", MethodType.methodType(boolean.class)).bindTo(iris);
            } catch (Throwable noIris) { shaders = null; }
        }
        if (shaders == null) return false;
        try { return (boolean) shaders.invoke(); } catch (Throwable broken) { return true; }
    }

    /** The framebuffer for this pair would be Minecraft's own one: use the window's. */
    public static boolean replaces(GpuTexture colorTexture, GpuTexture depthTexture) {
        return active && colorTexture == color && (depthTexture == null || depthTexture == depth);
    }

    public static boolean isColor(GpuTexture texture) { return active && texture == color; }

    /** Clears the window's depth in place of the texture's. */
    public static boolean clearDepth(GpuTexture texture, double value) {
        if (!active || texture != depth) return false;
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, 0);
        GL30C.glClearDepth(value);
        GlStateManager._depthMask(true);
        GlStateManager._disableScissorTest();
        GlStateManager._clear(GL30C.GL_DEPTH_BUFFER_BIT);
        return true;
    }

    /** Something wants to read the picture in the middle of a frame: put it into the texture and go on the usual way. */
    public static void resolve(int framebuffer) {
        active = false;
        last = false;
        GlStateManager._disableScissorTest();
        GlStateManager._glBindFramebuffer(GL30C.GL_READ_FRAMEBUFFER, 0);
        GlStateManager._glBindFramebuffer(GL30C.GL_DRAW_FRAMEBUFFER, framebuffer);
        int w = color.getWidth(0), h = color.getHeight(0);
        GL30C.glBlitFramebuffer(0, 0, w, h, 0, 0, w, h, GL30C.GL_COLOR_BUFFER_BIT, GL30C.GL_NEAREST);
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, 0);
    }

    /** At the end of a frame: true if the picture is in the window already. */
    public static boolean shown(GpuTexture texture) {
        if (!isColor(texture)) return unseen && texture == Minecraft.getInstance().getMainRenderTarget().getColorTexture();
        if (BenchClock.ON && !pictured && BenchClock.seconds() > 5) { pictured = true; picture(); }
        active = false;
        return true;
    }

    /** A screenshot between two frames: draw one more, the usual way. */
    public static void beforeScreenshot(RenderTarget target) {
        Minecraft mc = Minecraft.getInstance();
        if (active || !last || target != mc.getMainRenderTarget()) return;
        last = false;
        mc.gameRenderer.render(mc.getDeltaTracker(), true);
        if (active) resolveBack();
    }

    private static void resolveBack() {
        var access = ((com.mojang.blaze3d.opengl.GlTexture) color);
        active = false;
        int framebuffer = GL30C.glGenFramebuffers();
        GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, framebuffer);
        GL30C.glFramebufferTexture2D(GL30C.GL_FRAMEBUFFER, GL30C.GL_COLOR_ATTACHMENT0, GL30C.GL_TEXTURE_2D, access.glId(), 0);
        resolve(framebuffer);
        GL30C.glDeleteFramebuffers(framebuffer);
    }

    /** For anything that reads the texture while its picture is in the window. */
    public static void beforeRead(GpuTexture texture) { if (isColor(texture)) resolveBack(); }

    /** What is really in the window, for the frame rate test: straight.png. */
    private static void picture() {
        int w = color.getWidth(0), h = color.getHeight(0);
        java.nio.ByteBuffer pixels = org.lwjgl.system.MemoryUtil.memAlloc(w * h * 4);
        try {
            GlStateManager._glBindFramebuffer(GL30C.GL_FRAMEBUFFER, 0);
            GL30C.glReadPixels(0, 0, w, h, GL30C.GL_RGBA, GL30C.GL_UNSIGNED_BYTE, pixels);
            var image = new java.awt.image.BufferedImage(w, h, java.awt.image.BufferedImage.TYPE_INT_RGB);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
                int i = (y * w + x) * 4;
                image.setRGB(x, h - 1 - y, (pixels.get(i) & 255) << 16 | (pixels.get(i + 1) & 255) << 8 | pixels.get(i + 2) & 255);
            }
            java.io.File dir = new java.io.File(Minecraft.getInstance().gameDirectory, "straight");
            dir.mkdirs();
            javax.imageio.ImageIO.write(image, "png", new java.io.File(dir, "straight.png"));
            CrystalClient.LOGGER.info("[Blossom] BENCH_STRAIGHT picture written, GL error {}", GL30C.glGetError());
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] BENCH_STRAIGHT no picture", e);
        } finally {
            org.lwjgl.system.MemoryUtil.memFree(pixels);
        }
    }
}
//?} else {
/*public final class DirectScreen {}
*///?}
