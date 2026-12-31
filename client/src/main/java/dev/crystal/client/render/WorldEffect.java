package dev.crystal.client.render;

//? if >=1.21.6 {
import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.Std140Builder;
import com.mojang.blaze3d.resource.GraphicsResourceAllocator;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.SkyStyle;
import dev.crystal.client.module.render.WorldShader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelTargetBundle;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.material.FogType;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.lwjgl.system.MemoryStack;

import java.util.Map;

/**
 * Blossom's skies and light ({@link SkyStyle}, {@link WorldShader}): one pass over the finished
 * world, before the hand is drawn and while the world's depth is still there. The rest is in
 * assets/crystal/shaders/post/world.fsh; both modules off costs nothing.
 */
public final class WorldEffect {

    public static final String BLOCK = "BlossomWorld";
    private static final Identifier CHAIN = Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "world");
    /** Two matrices and ten vectors. */
    private static final int SIZE = 2 * 64 + 10 * 16;

    private static final Matrix4f projection = new Matrix4f();
    private static boolean known, broken;
    private static int frames;
    /** Taken in turn: writing into a buffer the graphics card still reads would make the game wait. */
    private static final GpuBuffer[] BUFFERS = new GpuBuffer[4];
    private static int turn;
    private static double seconds;
    private static long lastNanos;
    /** How much open sky is above the camera, eased: no sunlight in caves. */
    private static float open = 1f;

    private WorldEffect() {}

    /** The projection the world is drawn with this frame, view bobbing included. */
    public static void projection(Matrix4f matrix) {
        projection.set(matrix);
        known = true;
    }

    /** Every tick: the mirrored sky keeps its picture of the world up to date. */
    public static void tick(Minecraft mc) {
        SkyStyle sky = sky();
        if (sky != null && sky.number() == SkyStyle.MIRROR) WorldMap.tick(mc);
    }

    /** How many frames were painted, for the test. */
    public static int frames() { return frames; }

    private static <T extends dev.crystal.client.module.Module> T on(Class<T> type) {
        return CrystalClient.getInstance() == null ? null : CrystalClient.getInstance().getModuleManager().getEnabled(type);
    }

    /** Whether it is about to paint over the world, which it reads as a texture. */
    public static boolean wanted() { return !broken && (on(SkyStyle.class) != null || on(WorldShader.class) != null); }

    private static java.util.function.BooleanSupplier iris;

    /** Whether Iris draws the world with a pack right now. */
    private static boolean shaderPack() {
        if (iris == null) {
            iris = () -> false;
            try {
                Class<?> api = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
                Object one = api.getMethod("getInstance").invoke(null);
                var inUse = api.getMethod("isShaderPackInUse");
                iris = () -> {
                    try { return (boolean) inUse.invoke(one); } catch (ReflectiveOperationException e) { return true; }
                };
            } catch (ReflectiveOperationException | LinkageError noIris) { /* stays false */ }
        }
        return iris.getAsBoolean();
    }

    /** Only above ground, in dimensions with a sky, and not on top of a shader pack that paints its own. */
    private static SkyStyle sky() {
        SkyStyle sky = on(SkyStyle.class);
        Minecraft mc = Minecraft.getInstance();
        return sky == null || broken || mc.level == null || !mc.level.dimensionType().hasSkyLight() || shaderPack() ? null : sky;
    }

    public static boolean hidesClouds() {
        SkyStyle sky = sky();
        return sky != null && sky.hidesClouds();
    }

    public static net.minecraft.client.Camera camera() {
        //? if >=26 {
        /*return Minecraft.getInstance().gameRenderer.mainCamera();
        *///?} else {
        return Minecraft.getInstance().gameRenderer.getMainCamera();
        //?}
    }

    public static void draw(GraphicsResourceAllocator pool) {
        if (!known) return;
        known = false;
        Minecraft mc = Minecraft.getInstance();
        if (broken || mc.level == null || on(SkyStyle.class) == null && on(WorldShader.class) == null) return;
        if (camera().getFluidInCamera() != FogType.NONE || shaderPack()) return;
        try {
            WorldMap.prepare();
            PostChain chain = mc.getShaderManager().getPostChain(CHAIN, LevelTargetBundle.MAIN_TARGETS);
            if (chain == null) return;
            chain.process(mc.getMainRenderTarget(), pool);
            frames++;
        } catch (RuntimeException e) {
            broken = true;
            CrystalClient.LOGGER.error("[Blossom] world effect FAILED, switched off until the next start", e);
        }
    }

    /** Puts this frame's values in place of the ones from the JSON. */
    public static void fill(Map<String, GpuBuffer> uniforms) {
        GpuBuffer old = uniforms.get(BLOCK);
        if (old == null) return;
        turn = (turn + 1) % BUFFERS.length;
        if (BUFFERS[turn] == null || BUFFERS[turn].isClosed())
            BUFFERS[turn] = RenderSystem.getDevice().createBuffer(() -> "Blossom world", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, SIZE);
        boolean ours = false;
        for (GpuBuffer b : BUFFERS) ours |= b == old;
        if (!ours) old.close();

        Minecraft mc = Minecraft.getInstance();
        var camera = camera();
        //? if >=1.21.11 {
        var at = camera.position();
        //?} else {
        /*var at = camera.getPosition();
        *///?}
        SkyStyle sky = sky();
        WorldShader light = on(WorldShader.class);
        long now = System.nanoTime();
        float above = mc.level.getBrightness(net.minecraft.world.level.LightLayer.SKY, net.minecraft.core.BlockPos.containing(at)) / 15f;
        open += (above - open) * Math.min(1f, (now - lastNanos) / 6e8f);
        seconds = (seconds + Math.min(0.25, (now - lastNanos) / 1e9) * (sky == null ? 1f : sky.speed())) % 3600;
        lastNanos = now;

        Matrix4f toScreen = new Matrix4f(projection).rotate(camera.rotation().conjugate(new Quaternionf()));
        Matrix4f toWorld = toScreen.invert(new Matrix4f());
        int a = sky == null ? 0 : sky.first(), b = sky == null ? 0 : sky.second(), style = sky == null ? 0 : sky.number();
        //? if >=26 {
        /*boolean halved = !RenderSystem.getDevice().getDeviceInfo().isZZeroToOne();
        float skyDepth = 0f;
        *///?} else {
        boolean halved = true;
        float skyDepth = 1f;
        //?}
        // Vanilla's own curve from the time of day to the sun's place.
        double day = mc.level.getDayTime() / 24000.0 - 0.25;
        day -= Math.floor(day);
        double angle = (day * 2 + 0.5 - Math.cos(day * Math.PI) / 2) / 3 * Math.PI * 2;
        boolean sun = Math.cos(angle) > -0.05 && mc.level.dimensionType().hasSkyLight() && (style == 0 || style == 4) && !mc.level.isRaining();
        // With a short view distance a high mirror would only show right above: it comes down with it.
        float mirror = sky == null ? 90f : Math.min(sky.mirrorHeight(), Math.max(40f, mc.options.getEffectiveRenderDistance() * 16f * 0.42f));
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var data = Std140Builder.onStack(stack, SIZE)
                    .putMat4f(toWorld).putMat4f(toScreen)
                    .putVec4((a >> 16 & 255) / 255f, (a >> 8 & 255) / 255f, (a & 255) / 255f, style)
                    .putVec4((b >> 16 & 255) / 255f, (b >> 8 & 255) / 255f, (b & 255) / 255f, (float) seconds)
                    .putVec4(part(at.x), part(at.y), part(at.z), mc.options.getEffectiveRenderDistance() * 16f)
                    .putVec4(light == null ? 0f : light.water(), light == null ? 0f : light.glow(), light == null ? 0f : light.rays(), sky == null ? 0f : sky.tint())
                    .putVec4((float) -Math.sin(angle), (float) Math.cos(angle), 0f, sun ? 1f : 0f)
                    .putVec4(skyDepth, halved ? 2f : 1f, halved ? -1f : 0f, (sky != null && sky.hasHaze() ? 1f : 0f) + (sky != null && sky.isQuick() || light != null && light.isQuick() ? 2f : 0f))
                    .putVec4(sky == null ? 0f : sky.flashes(), mirror, (float) at.y, (float) Math.max(0, Math.min(1, Math.cos(angle) * 2.2 + 0.35)))
                    .putVec4(WorldMap.highest(), 0f, 0f, 0f)
                    .putVec4(light == null ? 0f : light.shadows(), light == null ? 0f : light.sunlight(), light == null ? 0f : light.corners(), light == null ? 0f : light.air())
                    .putVec4(light == null ? 0f : light.colors(), open, 0f, 0f)
                    .get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(BUFFERS[turn].slice(), data);
        }
        uniforms.put(BLOCK, BUFFERS[turn]);
    }

    /** Within 1024 blocks, so the ripples stay fine far away from the middle of the world. */
    private static float part(double x) { return (float) (x - Math.floor(x / 1024) * 1024); }
}
//?} else {
/*public final class WorldEffect {
    private WorldEffect() {}
    public static boolean hidesClouds() { return false; }
    public static net.minecraft.client.Camera camera() { return net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera(); }
}
*///?}
