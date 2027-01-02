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
 * world, before the hand is drawn and while the world's depth is still there. Glow and dark corners
 * are prepared in two small pictures (world_bright.fsh, world_shade.fsh), the rest is in
 * assets/crystal/shaders/post/world.fsh; both modules off costs nothing.
 */
public final class WorldEffect {

    public static final String BLOCK = "BlossomWorld";
    private static final Identifier CHAIN = Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "world");
    /** The sky without the light: laid straight over the picture, see sky.fsh. */
    private static final Identifier SKY_CHAIN = Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "sky");
    private static final int STARS = 20;
    /** Two matrices, twelve vectors and two for each shooting star. */
    private static final int SIZE = 2 * 64 + 12 * 16 + STARS * 2 * 16;

    private static final Matrix4f projection = new Matrix4f();
    private static boolean known, broken;
    /** Set while this frame's values are not written yet: all steps of the effect share one buffer. */
    private static boolean fresh;
    private static int frames;
    /** Taken in turn: writing into a buffer the graphics card still reads would make the game wait. */
    private static final GpuBuffer[] BUFFERS = new GpuBuffer[4];
    private static int turn;
    private static double seconds;
    private static long lastNanos;
    /** How much open sky is above the camera, eased: no sunlight in caves. */
    private static float open = 1f;

    // The sky is a picture of three layers (world_dome.fsh): one fades into the next while the third is
    // painted, a few rows per frame. A whole layer takes half a second, however many frames that is.
    private static final int DOME_ROWS = 2560;
    private static final double DOME_SECONDS = 0.5;
    private static int before, now, next = 1, rows;
    private static double progress, nextTime;
    /** The picture must outlive its frame: in a version whose effects can't keep one, this doesn't compile. */
    private static final java.util.function.Predicate<net.minecraft.client.renderer.PostChainConfig.InternalTarget> KEPT = net.minecraft.client.renderer.PostChainConfig.InternalTarget::persistent;
    private static PostChain paintedBy;
    private static int paintedStyle, paintedFirst, paintedSecond;
    private static boolean whole;
    private static final float[] TILE = new float[4];

    private WorldEffect() {}

    /** Which rows of the sky's picture this frame paints. */
    private static void nextRows(int style, int first, int second, double passed) {
        java.util.Arrays.fill(TILE, 0f);
        if (style == 0 || style == SkyStyle.MIRROR) return;
        if (!whole || style != paintedStyle || first != paintedFirst || second != paintedSecond) {
            // A sky nobody has seen yet: all of it at once.
            whole = true;
            paintedStyle = style; paintedFirst = first; paintedSecond = second;
            before = now = 0; next = 1; rows = 0; progress = 0; nextTime = seconds;
            TILE[2] = 1f / 3f; TILE[3] = 1f;
            return;
        }
        if (progress >= 1) {
            int free = before;
            before = now; now = next;
            next = free == now || free == before ? 3 - before - now : free;
            rows = 0; progress = 0; nextTime = seconds;
        }
        progress = Math.min(1, progress + Math.min(passed / DOME_SECONDS, 0.125));
        int until = (int) Math.round(progress * DOME_ROWS);
        TILE[0] = next / 3f; TILE[1] = rows / (float) DOME_ROWS; TILE[2] = (next + 1) / 3f; TILE[3] = until / (float) DOME_ROWS;
        rows = until;
    }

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
        CrystalClient client = CrystalClient.getInstance();
        return client == null || client.getModuleManager() == null ? null : client.getModuleManager().getEnabled(type);
    }

    /** Whether it is about to paint over the world, which it reads as a texture. */
    public static boolean wanted() { return !broken && (on(SkyStyle.class) != null || on(WorldShader.class) != null); }

    private static java.util.function.BooleanSupplier iris;

    /** Whether Iris draws the world with a pack right now. */
    static boolean shaderPack() {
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

    private static Identifier building;
    private static boolean blends;

    /** A step of an effect is being put together with this shader (MixinSkyPass). */
    public static void building(Identifier shader) { building = shader; }

    /** How that step goes onto the picture: 0 as always, 1 multiplied, 2 laid over. */
    public static int blending() {
        if (building == null || !building.getNamespace().equals(CrystalClient.MOD_ID)) return 0;
        int way = building.getPath().equals("post/sky_tint") ? 1 : building.getPath().equals("post/sky") ? 2 : 0;
        if (way == 2) blends = true;
        return way;
    }

    /** Only the sky is on: no light that has to read the picture. */
    private static boolean alone(SkyStyle sky) {
        return sky != null && on(WorldShader.class) == null && !dev.crystal.client.util.BenchClock.without("sky");
    }

    /** Whether nothing of the game's own sky will be left to see in this frame: then it isn't drawn either. */
    public static boolean covers() {
        return alone(sky()) && frames > 0 && camera().getFluidInCamera() == FogType.NONE;
    }

    /** The game's fog in the colour of the painted horizon. New chunks fade in from it too: in the blue of day they shone under a dark sky. */
    public static void tintFog(org.joml.Vector4f fog) {
        SkyStyle sky = sky();
        if (sky == null || !dev.crystal.client.module.render.FogCustomizer.inOpenAir()) return;
        int rgb = sky.horizon();
        fog.x = (rgb >> 16 & 0xFF) / 255f;
        fog.y = (rgb >> 8 & 0xFF) / 255f;
        fog.z = (rgb & 0xFF) / 255f;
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
            PostChain chain = alone(sky()) ? mc.getShaderManager().getPostChain(SKY_CHAIN, LevelTargetBundle.MAIN_TARGETS) : null;
            // Without blending the sky would paint over the world: then the long way.
            if (chain == null || !blends) chain = mc.getShaderManager().getPostChain(CHAIN, LevelTargetBundle.MAIN_TARGETS);
            if (chain == null) return;
            // Reloaded resources bring an empty picture.
            if (chain != paintedBy) { paintedBy = chain; whole = false; }
            fresh = true;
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
        boolean first = fresh || BUFFERS[turn] == null || BUFFERS[turn].isClosed();
        fresh = false;
        if (first) turn = (turn + 1) % BUFFERS.length;
        if (BUFFERS[turn] == null || BUFFERS[turn].isClosed())
            BUFFERS[turn] = RenderSystem.getDevice().createBuffer(() -> "Blossom world", GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST, SIZE);
        boolean ours = false;
        for (GpuBuffer b : BUFFERS) ours |= b == old;
        if (!ours) old.close();
        if (!first) {
            uniforms.put(BLOCK, BUFFERS[turn]);
            return;
        }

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
        double passed = (now - lastNanos) / 1e9;
        seconds = (seconds + Math.min(0.25, passed) * (sky == null ? 1f : sky.speed())) % 3600;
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
        nextRows(style, a, b, passed);
        // With a short view distance a high mirror would only show right above: it comes down with it.
        float mirror = sky == null ? 90f : Math.min(sky.mirrorHeight(), Math.max(40f, mc.options.getEffectiveRenderDistance() * 16f * 0.42f));
        int falling = style == 12 ? fall((float) seconds) : 0;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var block = Std140Builder.onStack(stack, SIZE)
                    .putMat4f(toWorld).putMat4f(toScreen)
                    .putVec4((a >> 16 & 255) / 255f, (a >> 8 & 255) / 255f, (a & 255) / 255f, style)
                    .putVec4((b >> 16 & 255) / 255f, (b >> 8 & 255) / 255f, (b & 255) / 255f, (float) seconds)
                    .putVec4(part(at.x), part(at.y), part(at.z), mc.options.getEffectiveRenderDistance() * 16f)
                    .putVec4(light == null ? 0f : light.water(), light == null ? 0f : light.glow(), light == null ? 0f : light.rays(), sky == null ? 0f : sky.tint())
                    .putVec4((float) -Math.sin(angle), (float) Math.cos(angle), 0f, sun ? 1f : 0f)
                    .putVec4(skyDepth, halved ? 2f : 1f, halved ? -1f : 0f, (sky != null && sky.hasHaze() ? 1f : 0f) + (sky != null && sky.isQuick() || light != null && light.isQuick() ? 2f : light != null && light.isMiddle() ? 4f : 0f))
                    .putVec4(sky == null ? 0f : sky.flashes(), mirror, (float) at.y, (float) Math.max(0, Math.min(1, Math.cos(angle) * 2.2 + 0.35)))
                    .putVec4(WorldMap.highest(), falling, 0f, 0f)
                    .putVec4(light == null ? 0f : light.shadows(), light == null ? 0f : light.sunlight(), light == null ? 0f : light.corners(), light == null ? 0f : light.air())
                    .putVec4(light == null ? 0f : light.colors(), open, 0f, 0f)
                    .putVec4(before, WorldEffect.now, (float) progress, (float) nextTime)
                    .putVec4(TILE[0], TILE[1], TILE[2], TILE[3]);
            for (int i = 0; i < STARS * 8; i += 4) block.putVec4(FALLS[i], FALLS[i + 1], FALLS[i + 2], FALLS[i + 3]);
            var data = block.get();
            RenderSystem.getDevice().createCommandEncoder().writeToBuffer(BUFFERS[turn].slice(), data);
        }
        uniforms.put(BLOCK, BUFFERS[turn]);
    }

    private static final float[] FALLS = new float[STARS * 8];

    private static float fract(float v) { return v - (float) Math.floor(v); }

    /** The same dice as hash1 in the shaders. */
    private static float dice(float x, float y, float z) {
        x = fract(x * 0.1031f); y = fract(y * 0.1030f); z = fract(z * 0.0973f);
        float more = x * (y + 33.33f) + y * (x + 33.33f) + z * (z + 33.33f);
        return fract((x + y + more * 2) * (z + more));
    }

    /** The shooting stars in the air right now, each in a lane of its own, all falling the same way; returns how many. */
    private static int fall(float t) {
        int n = 0;
        for (int k = 0; k < STARS; k++) {
            float run = t / (2.6f + 2.2f * dice(k, 1, 2)) + dice(k, 5, 3), turn = (float) Math.floor(run), at = (run - turn) * 2.4f;
            if (at > 1) continue;
            double yaw = 2 * Math.PI * dice(k, turn, 4), up = 0.35 + 0.75 * dice(turn, k, 8);
            var from = new org.joml.Vector3f((float) (Math.cos(yaw) * Math.cos(up)), (float) Math.sin(up), (float) (Math.sin(yaw) * Math.cos(up)));
            var side = new org.joml.Vector3f((float) -Math.sin(yaw), 0, (float) Math.cos(yaw));
            var down = side.cross(from, new org.joml.Vector3f());
            var fall = side.sub(down.mul(0.62f * Math.signum(down.y))).normalize();
            int i = n++ * 8;
            FALLS[i] = from.x; FALLS[i + 1] = from.y; FALLS[i + 2] = from.z; FALLS[i + 3] = at * 0.75f - 0.2f;
            FALLS[i + 4] = fall.x; FALLS[i + 5] = fall.y; FALLS[i + 6] = fall.z; FALLS[i + 7] = smooth(at / 0.15f) * smooth((1 - at) / 0.4f);
        }
        return n;
    }

    private static float smooth(float x) { x = Math.max(0, Math.min(1, x)); return x * x * (3 - 2 * x); }

    /** Within 1024 blocks, so the ripples stay fine far away from the middle of the world. */
    private static float part(double x) { return (float) (x - Math.floor(x / 1024) * 1024); }
}
//?} else {
/*public final class WorldEffect {
    private WorldEffect() {}
    public static boolean hidesClouds() { return false; }
    public static boolean covers() { return false; }
    public static void tintFog(org.joml.Vector4f fog) {}
    public static net.minecraft.client.Camera camera() { return net.minecraft.client.Minecraft.getInstance().gameRenderer.getMainCamera(); }
}
*///?}
