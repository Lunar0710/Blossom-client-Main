package dev.crystal.client.util;

import dev.crystal.client.CrystalClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.levelgen.Heightmap;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Photographs a cherry grove for the menu's panorama, used only by
 * launcher/scripts/pano.cjs (-Dcrystal.pano=scout or faces).
 *
 * scout: finds the grove spots with the best view in this world and takes a
 * ring of four pictures at each. faces: goes to crystal.pano.spots
 * ("x,y,z;x,y,z") and takes the six sides of the cube, in vanilla's order.
 */
public final class PanoShot {

    private static final String MODE = System.getProperty("crystal.pano", "");
    public static final boolean ON = !MODE.isBlank();
    private static final boolean FACES = MODE.equals("faces");
    private static final int SETTLE = Integer.getInteger("crystal.pano.settle", 30);
    private static final int FOV = Integer.getInteger("crystal.pano.fov", FACES ? 96 : 60);
    private static final int WAIT_MS = Integer.getInteger("crystal.pano.wait", 40) * 1000;

    private record Shot(String name, float yaw, float pitch, long time) {}
    private record Spot(double x, double y, double z, double score) {}

    private static final List<Shot> SHOTS = new ArrayList<>();
    private static volatile List<Spot> spots;
    private static int spot = -1, shot = -1, frames = 0, ticks = 0;
    private static long spotAt = 0, loadedAt = 0;
    private static volatile long time = 6000;
    private static boolean refined, done, asked;

    private PanoShot() {}

    /** Once per drawn frame, from GameRenderer.render. */
    public static void frame() { frames++; }

    public static void register() {
        String[] times = System.getProperty("crystal.pano.times", "23600,12500").split(",");
        for (String t : times) {
            long at = Long.parseLong(t.trim());
            for (int i = 0; i < (FACES ? 6 : 4); i++) {
                float yaw = i < 4 ? i * 90f : 0f, pitch = i < 4 ? (FACES ? 0f : 4f) : i == 4 ? -90f : 90f;
                SHOTS.add(new Shot("t" + at + "-" + i, yaw, pitch, at));
            }
        }
        ClientTickEvents.END_CLIENT_TICK.register(PanoShot::tick);
        log("active, mode " + MODE);
    }

    private static void log(String s) { CrystalClient.LOGGER.info("[Pano] {}", s); }

    private static void tick(Minecraft mc) {
        var server = mc.getSingleplayerServer();
        if (done || mc.level == null || mc.player == null || server == null) return;
        ticks++;
        server.execute(() -> server.overworld().setDayTime(time));
        if (ticks < 40) return;
        if (!asked) {
            asked = true;
            mc.options.hideGui = true;
            mc.options.setCameraType(CameraType.FIRST_PERSON);
            mc.options.fov().set(FOV);
            var uuid = mc.player.getUUID();
            server.execute(() -> {
                ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
                if (sp == null) return;
                sp.setGameMode(net.minecraft.world.level.GameType.SPECTATOR);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "weather clear 1000000");
                try {
                    spots = given() != null ? given() : search(server.overworld(), sp.blockPosition());
                } catch (Throwable t) {
                    CrystalClient.LOGGER.error("[Pano] search failed", t);
                    spots = List.of();
                }
            });
            return;
        }
        if (spots == null) return;
        if (spot < 0) { nextSpot(mc); return; }
        if (done) return;

        // Keep still, looking exactly along the axis.
        if (shot >= 0) aim(mc, SHOTS.get(shot));

        if (loadedAt == 0) {
            int cx = mc.player.chunkPosition().x, cz = mc.player.chunkPosition().z;
            int r = mc.options.renderDistance().get() - 1, have = 0, want = 0;
            for (int x = -r; x <= r; x++) for (int z = -r; z <= r; z++) {
                if (x * x + z * z > r * r) continue;
                want++;
                if (mc.level.getChunkSource().hasChunk(cx + x, cz + z)) have++;
            }
            long waited = System.currentTimeMillis() - spotAt;
            if (ticks % 200 == 0) log("chunks " + have + "/" + want + " after " + waited / 1000 + " s, frames " + frames);
            Spot s = spots.get(spot);
            boolean there = Math.abs(mc.player.getX() - s.x) < 40 && Math.abs(mc.player.getZ() - s.z) < 40;
            if (there && (have >= want * 0.98 || waited > 420_000)) {
                if (!refined && !FACES && System.getProperty("crystal.pano.spots", "").isBlank()) { refined = true; refine(mc); }
                loadedAt = System.currentTimeMillis();
                frames = 0;
            }
            return;
        }
        if (shot < 0) {
            // Meshes and shadows build in the background.
            if (System.currentTimeMillis() - loadedAt < WAIT_MS || frames < 40) return;
            startShot(mc, 0);
            return;
        }
        if (frames < (shot % (FACES ? 6 : 4) == 0 ? SETTLE * 2 : SETTLE)) return;
        String name = "s" + spot + "-" + SHOTS.get(shot).name + ".png";
        Screenshot.grab(mc.gameDirectory, name, mc.getMainRenderTarget(), 1, msg -> log("saved " + msg.getString()));
        log("shot " + name);
        if (shot + 1 < SHOTS.size()) startShot(mc, shot + 1);
        else nextSpot(mc);
    }

    private static void startShot(Minecraft mc, int index) {
        shot = index;
        time = SHOTS.get(index).time;
        aim(mc, SHOTS.get(index));
        frames = 0;
    }

    private static void aim(Minecraft mc, Shot s) {
        var p = mc.player;
        p.setYRot(s.yaw); p.setXRot(s.pitch);
        p.yRotO = s.yaw; p.xRotO = s.pitch;
        p.setYHeadRot(s.yaw); p.yHeadRotO = s.yaw;
        p.setDeltaMovement(0, 0, 0);
    }

    private static void nextSpot(Minecraft mc) {
        spot++;
        shot = -1;
        loadedAt = 0;
        refined = false;
        if (spot >= spots.size()) {
            done = true;
            log("done");
            CrystalClient.LOGGER.info("CRYSTAL_SMOKE_WORLD_DONE");
            // Screenshots are written by a background thread.
            Thread.ofVirtual().start(() -> { try { Thread.sleep(8000); } catch (InterruptedException ignored) {} mc.execute(mc::stop); });
            return;
        }
        Spot s = spots.get(spot);
        log(String.format(Locale.ROOT, "spot %d: %.1f,%.1f,%.1f score %.2f", spot, s.x, s.y, s.z, s.score));
        go(mc, s.x, s.y, s.z);
    }

    private static void go(Minecraft mc, double x, double y, double z) {
        spotAt = System.currentTimeMillis();
        var server = mc.getSingleplayerServer();
        var uuid = mc.player.getUUID();
        server.execute(() -> {
            ServerPlayer sp = server.getPlayerList().getPlayer(uuid);
            if (sp != null) sp.teleportTo(x, y, z);
        });
    }

    private static List<Spot> given() {
        String text = System.getProperty("crystal.pano.spots", "");
        if (text.isBlank()) return null;
        List<Spot> list = new ArrayList<>();
        for (String part : text.split(";")) {
            String[] n = part.split(",");
            list.add(new Spot(Double.parseDouble(n[0]), Double.parseDouble(n[1]), Double.parseDouble(n[2]), 0));
        }
        return list;
    }

    // ---- finding a view ----

    private static boolean cherry(ServerLevel level, int x, int y, int z) {
        return level.getUncachedNoiseBiome(x >> 2, y >> 2, z >> 2).is(Biomes.CHERRY_GROVE);
    }

    private static int height(ServerLevel level, int x, int z, Heightmap.Types type) {
        return level.getChunkSource().getGenerator().getBaseHeight(x, z, type, level, level.getChunkSource().randomState());
    }

    private static List<Spot> search(ServerLevel level, BlockPos from) {
        List<int[]> found = new ArrayList<>();
        int reach = 5000;
        for (int x = -reach; x <= reach; x += 40) for (int z = -reach; z <= reach; z += 40) {
            int wx = from.getX() + x, wz = from.getZ() + z;
            for (int y = 80; y <= 160; y += 20) if (cherry(level, wx, y, wz)) { found.add(new int[]{wx, wz}); break; }
        }
        log("cherry points " + found.size());
        java.util.Collections.shuffle(found, new Random(7));
        List<Spot> rated = new ArrayList<>();
        for (int i = 0; i < Math.min(500, found.size()); i++) rated.add(rate(level, found.get(i)[0], found.get(i)[1]));
        rated.sort((a, b) -> Double.compare(b.score, a.score));
        List<Spot> best = new ArrayList<>();
        int count = Integer.getInteger("crystal.pano.count", 4);
        for (Spot s : rated) {
            if (s.score <= 0 || best.size() >= count) break;
            if (best.stream().allMatch(b -> Math.hypot(b.x - s.x, b.z - s.z) > 200)) best.add(s);
        }
        return best;
    }

    /** A grove around, an open side with land falling away (water at best), mountains on another side. */
    private static Spot rate(ServerLevel level, int x, int z) {
        int ground = height(level, x, z, Heightmap.Types.WORLD_SURFACE_WG);
        double near = 0, open = 0, water = 0, peak = 0, drop = 0;
        for (int d = 0; d < 12; d++) {
            double a = d * Math.PI / 6;
            for (int r : new int[]{20, 45}) {
                int px = x + (int) (Math.cos(a) * r), pz = z + (int) (Math.sin(a) * r);
                if (cherry(level, px, ground, pz)) near += 1 / 24.0;
            }
            boolean clear = true;
            for (int r : new int[]{50, 100, 170, 250}) {
                int px = x + (int) (Math.cos(a) * r), pz = z + (int) (Math.sin(a) * r);
                int h = height(level, px, pz, Heightmap.Types.WORLD_SURFACE_WG);
                if (h > ground + 4) clear = false;
                peak = Math.max(peak, h - ground);
                drop = Math.max(drop, ground - h);
                if (h <= 63 && height(level, px, pz, Heightmap.Types.OCEAN_FLOOR_WG) < 61) water += 1 / 48.0;
            }
            if (clear) open += 1 / 12.0;
        }
        double score = near < 0.55 ? 0 : near * 2 + (1 - Math.abs(open - 0.5) * 1.6) * 1.5
                + Math.min(1, peak / 60.0) * 1.6 + Math.min(1, drop / 45.0) * 0.8 + Math.min(0.25, water) * 6;
        return new Spot(x + 0.5, ground + 12, z + 0.5, score);
    }

    /** Now that the trees are there: free air, blossoms close by on some sides, a far view on the others. */
    private static void refine(Minecraft mc) {
        BlockPos at = mc.player.blockPosition();
        double best = -1;
        BlockPos pick = null;
        for (int dx = -24; dx <= 24; dx += 3) for (int dz = -24; dz <= 24; dz += 3) {
            int ground = mc.level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, at.getX() + dx, at.getZ() + dz);
            for (int up = 3; up <= 13; up += 2) {
                BlockPos p = new BlockPos(at.getX() + dx, ground + up, at.getZ() + dz);
                if (!free(mc, p)) continue;
                double framed = 0, far = 0, blocked = 0;
                for (int d = 0; d < 24; d++) for (int e = -1; e <= 2; e++) {
                    double a = d * Math.PI / 12, t = e * 0.16;
                    int hit = 64; boolean leaf = false;
                    for (int r = 3; r < 64; r++) {
                        BlockPos q = p.offset((int) Math.round(Math.cos(a) * r), (int) Math.round(Math.tan(t) * r), (int) Math.round(Math.sin(a) * r));
                        var state = mc.level.getBlockState(q);
                        if (state.isAir()) continue;
                        hit = r;
                        leaf = state.is(net.minecraft.world.level.block.Blocks.CHERRY_LEAVES);
                        break;
                    }
                    if (hit < 5) blocked++;
                    else if (hit <= 28 && leaf) framed++;
                    else if (hit > 50) far++;
                }
                double score = 1 - Math.abs(framed / 96 - 0.38) * 2 + 1 - Math.abs(far / 96 - 0.4) * 2 - blocked / 96 * 5;
                if (score > best) { best = score; pick = p; }
            }
        }
        if (pick == null) return;
        log("refined to " + pick.getX() + ".5," + pick.getY() + "," + pick.getZ() + ".5 view " + String.format(Locale.ROOT, "%.2f", best));
        go(mc, pick.getX() + 0.5, pick.getY(), pick.getZ() + 0.5);
    }

    private static boolean free(Minecraft mc, BlockPos p) {
        for (BlockPos q : BlockPos.betweenClosed(p.offset(-2, 0, -2), p.offset(2, 3, 2))) if (!mc.level.getBlockState(q).isAir()) return false;
        return true;
    }
}
