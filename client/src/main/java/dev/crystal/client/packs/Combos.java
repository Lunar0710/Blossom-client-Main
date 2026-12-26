package dev.crystal.client.packs;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.crystal.client.net.CrystalNet;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * The community's pack combos on the Blossom server. A combo only says which
 * part comes from which Modrinth pack; the packs themselves are fetched from
 * their creators. Packs from elsewhere can't be shared, nobody else could get them.
 */
public final class Combos {

    /** {@code parts}: slot id -> Modrinth project. */
    public record Combo(String id, String name, String by, Map<String, String> parts) {
        public Set<String> projects() { return new LinkedHashSet<>(parts.values()); }
    }

    private Combos() {}

    /** Everything that is shared, newest first; fails when the server does not answer. */
    public static CompletableFuture<List<Combo>> list() {
        URI address = CrystalNet.page("/combos");
        if (address == null) return CompletableFuture.failedFuture(new IllegalStateException("Kein Blossom-Server"));
        return Modrinth.HTTP.sendAsync(HttpRequest.newBuilder(address).timeout(Duration.ofSeconds(10)).build(), HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
            if (r.statusCode() != 200) throw new IllegalStateException("Server antwortet nicht (" + r.statusCode() + ")");
            List<Combo> out = new ArrayList<>();
            for (JsonElement e : JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonArray("combos")) {
                JsonObject o = e.getAsJsonObject();
                Map<String, String> parts = new LinkedHashMap<>();
                for (var part : o.getAsJsonObject("parts").entrySet()) {
                    String project = part.getValue().getAsString();
                    // A newer Blossom may know more parts than this one.
                    if (Slot.byId(part.getKey()) != null && project.matches("[A-Za-z0-9]{8}")) parts.put(part.getKey(), project);
                }
                if (!parts.isEmpty()) out.add(new Combo(o.get("id").getAsString(), o.get("name").getAsString(), o.get("by").getAsString(), parts));
            }
            return out;
        });
    }

    /** Hands in a combo under a name; fails with a line for the player. */
    public static CompletableFuture<Void> share(String name, Map<String, String> parts) {
        JsonObject ask = new JsonObject();
        ask.addProperty("t", "combo-share");
        ask.addProperty("name", name);
        JsonObject all = new JsonObject();
        parts.forEach(all::addProperty);
        ask.add("parts", all);
        return CrystalNet.ask(ask);
    }

    public static CompletableFuture<Void> delete(Combo combo) {
        JsonObject ask = new JsonObject();
        ask.addProperty("t", "combo-delete");
        ask.addProperty("combo", combo.id());
        return CrystalNet.ask(ask);
    }

    /** Fetches the packs that are missing, one after the other, then takes the combo as the selection. Not on the render thread. */
    public static void take(Combo combo, Map<String, Modrinth.Hit> known) throws Exception {
        for (String project : combo.projects()) {
            if (Packs.have(project)) continue;
            Modrinth.Hit hit = known.get(project);
            if (hit == null) throw new IllegalStateException("Ein Pack davon gibt es auf Modrinth nicht mehr");
            Packs.add(hit).get();
        }
    }
}
