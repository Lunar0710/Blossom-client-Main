package dev.crystal.client.net;

import com.mojang.blaze3d.platform.NativeImage;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.compat.TextureCompat;
import dev.crystal.client.util.CrystalPaths;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * Capes of other Blossom players. Only the cape's id travels between them; the
 * image comes from cosmetics/cape-cache/<id>.png, which the launcher draws for
 * every built-in cape. Community capes ("cc-...", handed in by players, approved
 * by the team) come from the Blossom server the first time someone wears one.
 * Their id follows from the picture, so nothing else can be passed off as it.
 */
public final class PeerCapes {

    private static final ScheduledExecutorService LOADER = Executors.newSingleThreadScheduledExecutor(r -> {
        Thread t = new Thread(r, "Blossom-PeerCapes");
        t.setDaemon(true);
        return t;
    });
    private static final Map<String, Identifier> LOADED = new ConcurrentHashMap<>();
    /** Ids being loaded or known to have no cache file, so each is tried once. */
    private static final Set<String> TRIED = ConcurrentHashMap.newKeySet();

    /** The front of a community cape in pixels, and how many times 10x16 that is. */
    private static final int FACE_W = 160, FACE_H = 256, K = 16;
    private static final int MAX_BYTES = 200 * 1024;

    private PeerCapes() {}

    /** An approved community cape: its id, its name and who handed it in. */
    public record Shared(String id, String name, String by) {}

    /** The community capes, newest first; empty without a server or when it doesn't answer. */
    public static CompletableFuture<List<Shared>> community() {
        URI address = CrystalNet.page("/capes");
        if (address == null) return CompletableFuture.completedFuture(List.of());
        return http().sendAsync(HttpRequest.newBuilder(address).timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString())
                .thenApply(response -> {
                    List<Shared> out = new ArrayList<>();
                    if (response.statusCode() != 200) return out;
                    for (JsonElement e : JsonParser.parseString(response.body()).getAsJsonObject().getAsJsonArray("capes")) {
                        JsonObject c = e.getAsJsonObject();
                        String id = c.get("id").getAsString();
                        if (id.matches("cc-[0-9a-f]{20}")) out.add(new Shared(id, c.get("name").getAsString(), c.get("by").getAsString()));
                    }
                    return out;
                })
                .exceptionally(error -> List.of());
    }

    /** Writes a community cape as a whole cape texture, for wearing it; false while its picture isn't here yet. */
    public static boolean writeSheet(String capeId, Path target) throws IOException {
        Path file = CrystalPaths.root().resolve("cosmetics").resolve("cape-cache").resolve(capeId + ".png");
        if (!Files.exists(file)) return false;
        try (NativeImage image = sheet(NativeImage.read(Files.readAllBytes(file)))) {
            if (image == null) return false;
            image.writeToFile(target);
            return true;
        }
    }

    // HTTP/1.1: over plain http Java asks for an upgrade to HTTP/2, which a WebSocket server turns down with 400.
    private static HttpClient http() {
        return HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(8)).build();
    }

    /** The texture for a cape id, or null while it loads or if the launcher has no picture of it. */
    public static Identifier texture(String capeId) {
        if (capeId == null || !capeId.matches("[a-z]+-[a-z0-9]{1,24}")) return null;
        Identifier loaded = LOADED.get(capeId);
        if (loaded != null || !TRIED.add(capeId)) return loaded;
        LOADER.execute(() -> load(capeId, 1));
        return null;
    }

    private static void load(String capeId, int attempt) {
        Path file = CrystalPaths.root().resolve("cosmetics").resolve("cape-cache").resolve(capeId + ".png");
        try {
            NativeImage image;
            if (capeId.startsWith("cc-")) {
                byte[] face = community(capeId, file);
                if (face == null) return;
                image = sheet(NativeImage.read(face));
                if (image == null) return;
            } else {
                if (!Files.exists(file)) return;
                image = NativeImage.read(Files.readAllBytes(file));
            }
            Identifier id = Identifier.fromNamespaceAndPath("crystal", "peer_cape/" + capeId);
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                mc.getTextureManager().register(id, TextureCompat.create(id::toString, image));
                LOADED.put(capeId, id);
            });
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] Cape {} anderer Spieler nicht ladbar: {}", capeId, e.getMessage());
            // The network can be back in a moment.
            if (e instanceof IOException && attempt < 4) LOADER.schedule(() -> load(capeId, attempt + 1), 20L * attempt, TimeUnit.SECONDS);
        }
    }

    /** The picture of a community cape: kept from last time, else from the server. Null when it is gone or not the right one. */
    private static byte[] community(String capeId, Path file) throws IOException, InterruptedException, GeneralSecurityException {
        if (Files.exists(file)) {
            byte[] kept = Files.readAllBytes(file);
            if (matches(capeId, kept)) return kept;
        }
        URI address = CrystalNet.page("/cape/" + capeId);
        if (address == null) return null;
        HttpResponse<java.io.InputStream> response = http().send(HttpRequest.newBuilder(address).timeout(Duration.ofSeconds(15)).build(), HttpResponse.BodyHandlers.ofInputStream());
        byte[] face;
        try (java.io.InputStream in = response.body()) { face = in.readNBytes(MAX_BYTES + 1); }
        if (response.statusCode() != 200 || face.length > MAX_BYTES || !matches(capeId, face)) return null;
        Files.createDirectories(file.getParent());
        Files.write(file, face);
        return face;
    }

    private static boolean matches(String capeId, byte[] picture) throws GeneralSecurityException {
        return capeId.equals("cc-" + HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(picture), 0, 10));
    }

    /** Lays the front out as a cape texture, like the launcher does (capes.ts, sheetCanvas): edges in matching colours, the inside mirrored. */
    private static NativeImage sheet(NativeImage face) {
        try (face) {
            if (face.getWidth() != FACE_W || face.getHeight() != FACE_H) return null;
            int w = 64 * K, h = 32 * K;
            NativeImage sheet = new NativeImage(w, h, false);
            for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) sheet.setPixel(x, y, face.getPixel(x * FACE_W / w, y * FACE_H / h));
            for (int y = 0; y < FACE_H; y++) for (int x = 0; x < FACE_W; x++) {
                int color = face.getPixel(x, y);
                sheet.setPixel(K + x, K + y, color);
                sheet.setPixel(22 * K - 1 - x, K + y, color);
            }
            return sheet;
        }
    }
}
