package dev.crystal.client.render;

//? if >=1.21.6 {
import com.mojang.blaze3d.platform.NativeImage;
import dev.crystal.client.CrystalClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.Arrays;
import java.util.Comparator;

/**
 * The loaded world from above, for the sky that mirrors it: one pixel per column with the map's colour
 * and the height in alpha (0 = not loaded). A column's place is its coordinates modulo {@link #SIZE}, so
 * walking never moves the picture. Read a few chunks per tick, nearest first, and only while that sky is on.
 */
final class WorldMap {

    static final int SIZE = 512;
    /** Alpha 1 is this height. */
    static final int LOWEST = -65;
    private static final int CHUNKS = SIZE / 16, PER_TICK = 16, FIRST = 64;
    private static final Identifier PLACE = Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "textures/effect/world_map.png");

    private static DynamicTexture texture;
    private static ClientLevel level;
    private static int next, sweeps;
    private static boolean changed;
    /** Highest place of this sweep and of the last one: the shader starts looking there. */
    private static int highest = -64, before = -64;
    /** Chunk offsets from the player's chunk, by distance. */
    private static final int[][] ORDER = new int[CHUNKS * CHUNKS][];
    static {
        for (int i = 0; i < ORDER.length; i++) ORDER[i] = new int[]{i % CHUNKS - CHUNKS / 2, i / CHUNKS - CHUNKS / 2};
        Arrays.sort(ORDER, Comparator.comparingInt(o -> o[0] * o[0] + o[1] * o[1]));
    }

    private WorldMap() {}

    /** The post effect looks its texture up once when it is loaded, so it has to be there before. */
    static void prepare() {
        if (texture != null) return;
        texture = new DynamicTexture(() -> "Blossom world map", new NativeImage(SIZE, SIZE, true));
        Minecraft.getInstance().getTextureManager().register(PLACE, texture);
        texture.upload();
    }

    static float highest() { return Math.max(highest, before); }

    static void tick(Minecraft mc) {
        if (texture == null || mc.level == null || mc.player == null) return;
        NativeImage image = texture.getPixels();
        if (image == null) return;
        if (level != mc.level) {
            level = mc.level;
            next = 0;
            sweeps = 0;
            highest = before = -64;
            image.fillRect(0, 0, SIZE, SIZE, 0);
        }
        int cx = mc.player.getBlockX() >> 4, cz = mc.player.getBlockZ() >> 4;
        for (int n = sweeps == 0 ? FIRST : PER_TICK; n > 0; n--) {
            read(image, cx + ORDER[next][0], cz + ORDER[next][1]);
            if (++next == ORDER.length) {
                next = 0;
                sweeps++;
                before = highest;
                highest = -64;
            }
        }
        changed = true;
        if (sweeps == 0 || next % 256 == 0) upload();
    }

    private static void upload() {
        if (changed) texture.upload();
        changed = false;
    }

    private static void read(NativeImage image, int chunkX, int chunkZ) {
        LevelChunk chunk = level.getChunkSource().getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
        var at = new BlockPos.MutableBlockPos();
        for (int x = 0; x < 16; x++) for (int z = 0; z < 16; z++) {
            int worldX = chunkX * 16 + x, worldZ = chunkZ * 16 + z, pixel = 0;
            if (chunk != null) {
                int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, x, z), color = 0;
                // Glass and the like have no colour on a map: look a little deeper.
                for (int down = 0; down < 4 && color == 0; down++)
                    color = chunk.getBlockState(at.set(worldX, y - down, worldZ)).getMapColor(level, at).col;
                if (color != 0) highest = Math.max(highest, y);
                if (color != 0) pixel = Math.max(1, Math.min(255, y - LOWEST)) << 24 | color & 0xFFFFFF;
            }
            image.setPixel(worldX & SIZE - 1, worldZ & SIZE - 1, pixel);
        }
    }
}
//?} else {
/*final class WorldMap {
    private WorldMap() {}
}
*///?}
