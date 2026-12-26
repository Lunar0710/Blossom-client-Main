package dev.crystal.client.packs;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;

/**
 * Resource packs from Modrinth: search, and download a pack from where its
 * creator published it. Nobody's pack ships with Blossom.
 */
public final class Modrinth {

    private static final String API = "https://api.modrinth.com/v2/";
    private static final long LARGEST_PACK = 40L * 1024 * 1024;
    static final HttpClient HTTP = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10))
            .followRedirects(HttpClient.Redirect.NORMAL).build();

    public record Hit(String id, String title, String author, long downloads, String iconUrl) {}

    private Modrinth() {}

    private static HttpRequest get(String url, int seconds) {
        return HttpRequest.newBuilder(URI.create(url)).header("User-Agent", "Blossom Client").timeout(Duration.ofSeconds(seconds)).build();
    }

    private static String encode(String s) { return URLEncoder.encode(s, StandardCharsets.UTF_8); }

    /** Best matches for the query, or the most downloaded packs when it is blank. */
    public static CompletableFuture<List<Hit>> search(String query) {
        String url = API + "search?limit=30&index=" + (query.isBlank() ? "downloads" : "relevance")
                + "&facets=" + encode("[[\"project_type:resourcepack\"]]") + "&query=" + encode(query.trim());
        return HTTP.sendAsync(get(url, 20), HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
            if (r.statusCode() != 200) throw new IllegalStateException("Modrinth antwortet nicht (" + r.statusCode() + ")");
            List<Hit> hits = new ArrayList<>();
            for (JsonElement e : JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonArray("hits")) {
                JsonObject o = e.getAsJsonObject();
                hits.add(new Hit(str(o, "project_id"), str(o, "title"), str(o, "author"), o.get("downloads").getAsLong(), str(o, "icon_url")));
            }
            return hits;
        });
    }

    /** Resource packs by project id; anything else behind an id is left out, so that a combo can't bring a mod. */
    public static CompletableFuture<java.util.Map<String, Hit>> byIds(java.util.Collection<String> ids) {
        List<CompletableFuture<Void>> parts = new ArrayList<>();
        java.util.Map<String, Hit> found = new java.util.concurrent.ConcurrentHashMap<>();
        List<String> all = List.copyOf(ids);
        for (int from = 0; from < all.size(); from += 100) {
            String list = "[\"" + String.join("\",\"", all.subList(from, Math.min(all.size(), from + 100))) + "\"]";
            parts.add(HTTP.sendAsync(get(API + "projects?ids=" + encode(list), 20), HttpResponse.BodyHandlers.ofString()).thenAccept(r -> {
                if (r.statusCode() != 200) throw new IllegalStateException("Modrinth antwortet nicht (" + r.statusCode() + ")");
                for (JsonElement e : JsonParser.parseString(r.body()).getAsJsonArray()) {
                    JsonObject o = e.getAsJsonObject();
                    if (str(o, "project_type").equals("resourcepack")) found.put(str(o, "id"), new Hit(str(o, "id"), str(o, "title"), "", o.get("downloads").getAsLong(), str(o, "icon_url")));
                }
            }));
        }
        return CompletableFuture.allOf(parts.toArray(CompletableFuture[]::new)).thenApply(done -> found);
    }

    private static String str(JsonObject o, String key) {
        JsonElement e = o.get(key);
        return e == null || e.isJsonNull() ? "" : e.getAsString();
    }

    /** Fetches the pack's file for the running Minecraft version, or its newest one, and returns the file name. */
    static CompletableFuture<String> download(Hit hit, Path folder) {
        return HTTP.sendAsync(get(API + "project/" + hit.id() + "/version", 20), HttpResponse.BodyHandlers.ofString()).thenCompose(r -> {
            if (r.statusCode() != 200) throw new IllegalStateException("Modrinth antwortet nicht (" + r.statusCode() + ")");
            JsonObject file = pick(JsonParser.parseString(r.body()).getAsJsonArray(), gameVersion());
            if (file.has("size") && file.get("size").getAsLong() > LARGEST_PACK) throw new IllegalStateException("Pack zu groß (über 40 MB)");
            String plain = file.get("filename").getAsString().replaceAll("\u00a7.", "").replaceAll("[^\\p{L}\\p{N} .,!+'()&-]", "_").trim();
            String name = plain.toLowerCase(Locale.ROOT).endsWith(".zip") ? plain : plain + ".zip";
            Path target = folder.resolve(name), part = folder.resolve(name + "." + ProcessHandle.current().pid() + ".part");
            return HTTP.sendAsync(get(file.get("url").getAsString(), 180), HttpResponse.BodyHandlers.ofFile(part)).thenApply(done -> {
                try {
                    if (done.statusCode() != 200) throw new IllegalStateException("Download fehlgeschlagen (" + done.statusCode() + ")");
                    JsonObject hashes = file.getAsJsonObject("hashes");
                    if (hashes != null && hashes.has("sha512") && !hashes.get("sha512").getAsString().equals(sha512(part))) throw new IllegalStateException("Download beschädigt");
                    Files.move(part, target, StandardCopyOption.REPLACE_EXISTING);
                    return name;
                } catch (IOException e) {
                    throw new IllegalStateException(e.getMessage(), e);
                } finally {
                    try {
                        Files.deleteIfExists(part);
                    } catch (IOException ignored) {
                        // Only a leftover; never offered as a pack.
                    }
                }
            });
        });
    }

    private static String gameVersion() {
        return FabricLoader.getInstance().getModContainer("minecraft").map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("");
    }

    /** The main file of the first version made for {@code game}, else of the newest one. */
    static JsonObject pick(JsonArray versions, String game) {
        JsonObject chosen = null;
        for (JsonElement v : versions) {
            boolean fits = v.getAsJsonObject().getAsJsonArray("game_versions").contains(new com.google.gson.JsonPrimitive(game));
            if (chosen == null || fits) chosen = v.getAsJsonObject();
            if (fits) break;
        }
        JsonObject file = null;
        if (chosen != null) for (JsonElement f : chosen.getAsJsonArray("files")) {
            if (file == null || f.getAsJsonObject().get("primary").getAsBoolean()) file = f.getAsJsonObject();
        }
        if (file == null) throw new IllegalStateException("Keine Datei bei diesem Pack");
        return file;
    }

    private static String sha512(Path file) throws IOException {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-512").digest(Files.readAllBytes(file)));
        } catch (java.security.NoSuchAlgorithmException e) {
            throw new IOException(e);
        }
    }

    /** A project's icon as a small png. Modrinth serves webp, which the game can't read: the public proxy wsrv.nl converts it. */
    static byte[] icon(String url) throws IOException {
        if (url.isBlank()) throw new IOException("no icon");
        try {
            var r = HTTP.send(get("https://wsrv.nl/?output=png&w=64&url=" + encode(url), 20), HttpResponse.BodyHandlers.ofByteArray());
            if (r.statusCode() != 200) throw new IOException("icon " + r.statusCode());
            return r.body();
        } catch (InterruptedException e) {
            throw new IOException(e);
        }
    }
}
