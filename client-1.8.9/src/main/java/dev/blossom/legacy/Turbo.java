package dev.blossom.legacy;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.world.BuiltChunk;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import com.mojang.blaze3d.platform.GLX;
import com.mojang.blaze3d.platform.GlStateManager;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.ARBCopyBuffer;
import org.lwjgl.opengl.ContextCapabilities;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GLContext;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * The world drawn in a few big pieces. The game has a buffer of its own for every 16 blocks and sets
 * everything up again for each; here all chunks of a region (64 by 64 blocks, the whole height) share one
 * buffer per layer and go out in a single call. The corners are stored relative to the region, so nothing
 * has to be moved in between. The faces of a chunk are kept sorted by where they point, and the ones that
 * point away from the camera are never sent.
 *
 * Hooked in MixinChunkBuilder (filling), MixinBuiltChunk (giving back) and MixinVboChunks (drawing).
 */
public final class Turbo {
    /** What a chunk has stored, one for each layer; on every BuiltChunk. */
    public interface Holder { Piece[] blossom$pieces(); }

    /** Bytes and ints of a corner: position, colour, texture, light. */
    private static final int BYTES = 28, INTS = 7, QUAD = INTS * 4;
    private static final int REGION = 6, SIZE = 1 << REGION;
    /** Sorted so that what is seen from one side lies together: -x, -z, -y, any, +y, +z, +x. */
    private static final int GROUPS = 7, ANY = 3;
    private static final int COPY_READ = 36662, COPY_WRITE = 36663;

    private static final Map<Long, Region> REGIONS = new HashMap<Long, Region>();
    private static Boolean possible;
    /** Whether the chunks that exist now are stored this way; only changes together with all of them. */
    private static boolean active;

    private static int[] in = new int[1 << 16], out = new int[1 << 16];
    private static byte[] group = new byte[1 << 12];
    private static ByteBuffer staging = BufferUtils.createByteBuffer(1 << 18);
    private static IntBuffer firsts = BufferUtils.createIntBuffer(4096), counts = BufferUtils.createIntBuffer(4096);

    /** For the test: calls and corners of the last frame's layers. */
    static long calls, corners, spared;

    private Turbo() { }

    /** A part of a region's buffer. */
    public static final class Piece {
        final Region region;
        final int layer, start, length, x, y, z;
        final int[] sizes = new int[GROUPS];

        Piece(Region region, int layer, int start, int length, BlockPos pos) {
            this.region = region;
            this.layer = layer;
            this.start = start;
            this.length = length;
            x = pos.getX();
            y = pos.getY();
            z = pos.getZ();
        }
    }

    private static final class Region {
        final int x, z;
        final Store[] stores = new Store[RenderLayer.values().length];
        final List<Piece> seen = new ArrayList<Piece>();
        int pieces, far;

        Region(int x, int z) { this.x = x; this.z = z; }
    }

    /** One buffer on the graphics card and what is free in it, counted in corners. */
    private static final class Store {
        int id = GLX.gl15GenBuffers(), size;
        final TreeMap<Integer, Integer> free = new TreeMap<Integer, Integer>();

        int take(int length) {
            for (int tries = 0; ; tries++) {
                for (Map.Entry<Integer, Integer> gap : free.entrySet()) {
                    if (gap.getValue() < length) continue;
                    int at = gap.getKey(), left = gap.getValue() - length;
                    free.remove(at);
                    if (left > 0) free.put(at + length, left);
                    return at;
                }
                grow(length);
            }
        }

        void give(int at, int length) {
            Map.Entry<Integer, Integer> before = free.lowerEntry(at);
            if (before != null && before.getKey() + before.getValue() == at) { at = before.getKey(); length += before.getValue(); }
            Integer after = free.remove(at + length);
            free.put(at, after == null ? length : length + after);
        }

        private void grow(int need) {
            int to = Math.max(Math.max(8192, size + size / 2), size + need), bigger = GLX.gl15GenBuffers();
            GL15.glBindBuffer(COPY_WRITE, bigger);
            GL15.glBufferData(COPY_WRITE, (long) to * BYTES, GL15.GL_DYNAMIC_DRAW);
            if (size > 0) {
                GL15.glBindBuffer(COPY_READ, id);
                ARBCopyBuffer.glCopyBufferSubData(COPY_READ, COPY_WRITE, 0, 0, (long) size * BYTES);
                GL15.glBindBuffer(COPY_READ, 0);
            }
            GL15.glBindBuffer(COPY_WRITE, 0);
            GL15.glDeleteBuffers(id);
            id = bigger;
            int old = size;
            size = to;
            give(old, to - old);
        }
    }

    private static boolean possible() {
        if (possible == null) {
            ContextCapabilities caps = GLContext.getCapabilities();
            possible = GLX.vboSupported && caps.OpenGL15 && caps.GL_ARB_copy_buffer;
            if (!possible) Blossom.LOG.warn("Turbo needs a newer graphics driver, the world is drawn as usual");
        }
        return possible;
    }

    public static boolean on() { return active; }

    /** Switched on or off: every chunk is made anew. */
    static void tick(MinecraftClient mc) {
        boolean want = Blossom.TURBO.enabled && possible();
        if (want == active) return;
        active = want;
        if (mc.world != null) mc.worldRenderer.reload();
    }

    /** Which way four corners look, as a place in the order above. */
    private static int facing(int[] v, int at) {
        float x0 = Float.intBitsToFloat(v[at]), y0 = Float.intBitsToFloat(v[at + 1]), z0 = Float.intBitsToFloat(v[at + 2]);
        // The diagonals, so a corner that lies on another does no harm.
        float ax = Float.intBitsToFloat(v[at + 2 * INTS]) - x0, ay = Float.intBitsToFloat(v[at + 2 * INTS + 1]) - y0, az = Float.intBitsToFloat(v[at + 2 * INTS + 2]) - z0;
        float bx = Float.intBitsToFloat(v[at + 3 * INTS]) - Float.intBitsToFloat(v[at + INTS]);
        float by = Float.intBitsToFloat(v[at + 3 * INTS + 1]) - Float.intBitsToFloat(v[at + INTS + 1]);
        float bz = Float.intBitsToFloat(v[at + 3 * INTS + 2]) - Float.intBitsToFloat(v[at + INTS + 2]);
        float nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        float x = Math.abs(nx), y = Math.abs(ny), z = Math.abs(nz), little = 1e-4f * (x + y + z);
        if (x > little && y <= little && z <= little) return nx < 0 ? 0 : 6;
        if (z > little && x <= little && y <= little) return nz < 0 ? 1 : 5;
        if (y > little && x <= little && z <= little) return ny < 0 ? 2 : 4;
        return ANY;
    }

    /** What a chunk's layer looks like now. On the game's own thread. */
    public static void fill(BuiltChunk chunk, RenderLayer layer, BufferBuilder from) {
        from.reset();
        ByteBuffer data = from.getByteBuffer();
        int length = data.limit() / BYTES / 4 * 4, ints = length * INTS;
        Piece[] pieces = ((Holder) chunk).blossom$pieces();
        int kind = layer.ordinal();
        drop(pieces, kind);
        if (length == 0) return;

        BlockPos pos = chunk.getPos();
        Region region = region(pos);
        Store store = region.stores[kind];
        if (store == null) store = region.stores[kind] = new Store();
        Piece piece = new Piece(region, kind, store.take(length), length, pos);
        region.pieces++;
        pieces[kind] = piece;

        if (in.length < ints) { in = new int[ints * 3 / 2]; out = new int[in.length]; }
        ByteBuffer read = data.duplicate().order(data.order());
        read.position(0);
        read.asIntBuffer().get(in, 0, ints);
        float dx = pos.getX() - region.x, dy = pos.getY(), dz = pos.getZ() - region.z;
        int quads = length / 4;
        // Water and glass keep the order they were sorted in.
        boolean sorted = layer == RenderLayer.TRANSLUCENT;
        if (group.length < quads) group = new byte[quads * 3 / 2];
        for (int q = 0; q < quads; q++) {
            int g = sorted ? ANY : facing(in, q * QUAD);
            group[q] = (byte) g;
            piece.sizes[g] += 4;
        }
        int[] next = new int[GROUPS];
        for (int g = 1; g < GROUPS; g++) next[g] = next[g - 1] + piece.sizes[g - 1] * INTS;
        for (int q = 0; q < quads; q++) {
            int source = q * QUAD, target = next[group[q]];
            next[group[q]] += QUAD;
            System.arraycopy(in, source, out, target, QUAD);
            for (int c = 0; c < 4; c++, target += INTS) {
                out[target] = Float.floatToRawIntBits(Float.intBitsToFloat(out[target]) + dx);
                out[target + 1] = Float.floatToRawIntBits(Float.intBitsToFloat(out[target + 1]) + dy);
                out[target + 2] = Float.floatToRawIntBits(Float.intBitsToFloat(out[target + 2]) + dz);
            }
        }
        if (staging.capacity() < length * BYTES) staging = BufferUtils.createByteBuffer(length * BYTES * 3 / 2);
        staging.clear();
        staging.asIntBuffer().put(out, 0, ints);
        staging.limit(length * BYTES);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, store.id);
        GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, (long) piece.start * BYTES, staging);
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
    }

    private static Region region(BlockPos pos) {
        int x = pos.getX() >> REGION, z = pos.getZ() >> REGION;
        long key = (long) x << 32 | z & 0xFFFFFFFFL;
        Region region = REGIONS.get(key);
        if (region == null) REGIONS.put(key, region = new Region(x << REGION, z << REGION));
        return region;
    }

    /** The chunk is somewhere else from now on, or gone. */
    public static void release(Piece[] pieces) { for (int i = 0; i < pieces.length; i++) drop(pieces, i); }

    private static void drop(Piece[] pieces, int layer) {
        Piece piece = pieces[layer];
        if (piece == null) return;
        pieces[layer] = null;
        Region region = piece.region;
        region.stores[layer].give(piece.start, piece.length);
        if (--region.pieces > 0) return;
        for (Store store : region.stores) if (store != null) GL15.glDeleteBuffers(store.id);
        REGIONS.remove((long) (region.x >> REGION) << 32 | (region.z >> REGION) & 0xFFFFFFFFL);
    }

    private static final Comparator<Region> NEAR = new Comparator<Region>() {
        @Override public int compare(Region a, Region b) { return Integer.compare(a.far, b.far); }
    };
    private static final List<Region> VISIBLE = new ArrayList<Region>();

    /** Draws one layer of these chunks, which are in the order the game wants them. */
    public static void draw(List<BuiltChunk> chunks, RenderLayer layer, double viewX, double viewY, double viewZ) {
        if (layer == RenderLayer.SOLID) calls = corners = spared = 0;
        int kind = layer.ordinal();
        // The eye itself, which is above the feet and in third person far behind.
        Vec3d shift = Camera.getPosition();
        double eyeX = viewX + shift.x, eyeY = viewY + shift.y, eyeZ = viewZ + shift.z;
        int regionX = (int) Math.floor(eyeX) >> REGION, regionZ = (int) Math.floor(eyeZ) >> REGION;
        double fog = fogEnd();

        for (int i = 0, n = chunks.size(); i < n; i++) {
            Piece piece = ((Holder) chunks.get(i)).blossom$pieces()[kind];
            if (piece == null) continue;
            if (fog > 0) {
                double dx = Math.max(0, Math.max(piece.x - eyeX, eyeX - piece.x - 16)), dz = Math.max(0, Math.max(piece.z - eyeZ, eyeZ - piece.z - 16));
                if (dx * dx + dz * dz > fog * fog) { spared += piece.length; continue; }
            }
            Region region = piece.region;
            if (region.seen.isEmpty()) {
                region.far = Math.abs((region.x >> REGION) - regionX) + Math.abs((region.z >> REGION) - regionZ);
                VISIBLE.add(region);
            }
            region.seen.add(piece);
        }
        // Whole regions one after the other: near ones first, but what is seen through from the back.
        Collections.sort(VISIBLE, NEAR);
        if (layer == RenderLayer.TRANSLUCENT) Collections.reverse(VISIBLE);

        boolean faces = Blossom.TURBO.faces.on && layer != RenderLayer.TRANSLUCENT;
        for (int i = 0; i < VISIBLE.size(); i++) {
            Region region = VISIBLE.get(i);
            int runs = gather(region.seen, faces, eyeX, eyeY, eyeZ);
            region.seen.clear();
            if (runs == 0) continue;
            GlStateManager.pushMatrix();
            GlStateManager.translate((float) (region.x - viewX), (float) -viewY, (float) (region.z - viewZ));
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, region.stores[kind].id);
            GL11.glVertexPointer(3, GL11.GL_FLOAT, BYTES, 0L);
            GL11.glColorPointer(4, GL11.GL_UNSIGNED_BYTE, BYTES, 12L);
            GL11.glTexCoordPointer(2, GL11.GL_FLOAT, BYTES, 16L);
            GLX.gl13ClientActiveTexture(GLX.lightmapTextureUnit);
            GL11.glTexCoordPointer(2, GL11.GL_SHORT, BYTES, 24L);
            GLX.gl13ClientActiveTexture(GLX.textureUnit);
            firsts.flip();
            counts.flip();
            GL14.glMultiDrawArrays(GL11.GL_QUADS, firsts, counts);
            calls++;
            GlStateManager.popMatrix();
        }
        VISIBLE.clear();
        GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, 0);
        GlStateManager.clearColor();
    }

    /** Which parts of the buffer are to be drawn; what lies side by side becomes one. */
    private static int gather(List<Piece> pieces, boolean faces, double eyeX, double eyeY, double eyeZ) {
        firsts.clear();
        counts.clear();
        int from = 0, to = 0, runs = 0;
        for (int i = 0, n = pieces.size(); i < n; i++) {
            Piece p = pieces.get(i);
            int at = p.start;
            for (int g = 0; g < GROUPS; g++) {
                int size = p.sizes[g];
                if (size == 0) continue;
                if (faces && away(p, g, eyeX, eyeY, eyeZ)) spared += size;
                else {
                    if (at != to || from == to) {
                        if (to > from) { put(from, to); runs++; }
                        from = at;
                    }
                    to = at + size;
                }
                at += size;
            }
        }
        if (to > from) { put(from, to); runs++; }
        return runs;
    }

    private static void put(int from, int to) {
        if (!firsts.hasRemaining()) {
            firsts = bigger(firsts);
            counts = bigger(counts);
        }
        firsts.put(from);
        counts.put(to - from);
        corners += to - from;
    }

    private static IntBuffer bigger(IntBuffer full) {
        full.flip();
        return BufferUtils.createIntBuffer(full.capacity() * 2).put(full);
    }

    /** Nothing in the chunk that points this way can be seen from here. A block may stick out of it a little. */
    private static boolean away(Piece p, int group, double eyeX, double eyeY, double eyeZ) {
        switch (group) {
            case 0: return eyeX > p.x + 18;
            case 1: return eyeZ > p.z + 18;
            case 2: return eyeY > p.y + 18;
            case 4: return eyeY < p.y - 2;
            case 5: return eyeZ < p.z - 2;
            case 6: return eyeX < p.x - 2;
            default: return false;
        }
    }

    /** Beyond this many blocks everything has the fog's colour; 0 where the fog is no circle around the eye. */
    private static double fogEnd() {
        if (!Blossom.TURBO.fog.on || !GLContext.getCapabilities().GL_NV_fog_distance || !GL11.glIsEnabled(GL11.GL_FOG)) return 0;
        return MinecraftClient.getInstance().options.viewDistance * 16 + 1;
    }

    private static long began;

    /** For the test: around each layer, with Turbo and without. */
    public static void time(boolean start) {
        if (start) began = System.nanoTime(); else Smoke.world += System.nanoTime() - began;
    }

    static int regions() { return REGIONS.size(); }
}
