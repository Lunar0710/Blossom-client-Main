package dev.crystal.client.util;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.authlib.minecraft.UserApiService;
import com.mojang.authlib.yggdrasil.YggdrasilAuthenticationService;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.gui.BlossomPauseScreen;
import dev.crystal.client.mixin.MinecraftAccountAccessor;
import dev.crystal.client.net.CrystalNet;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.social.PlayerSocialManager;
import net.minecraft.client.multiplayer.ProfileKeyPairManager;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.chat.report.ReportEnvironment;
import net.minecraft.client.multiplayer.chat.report.ReportingContext;
import net.minecraft.client.multiplayer.resolver.ServerAddress;

/**
 * Another of the launcher's accounts, in the running game. The launcher keeps the logins; it hands over the
 * session of the picked one, on this PC only (launcher: AccountGate.ts). It goes straight into Minecraft's own
 * account and nowhere else: not into a file, not into the log, and not to the Blossom server.
 */
public final class AccountSwitch {

    private static final String PORT = System.getenv("BLOSSOM_ACCOUNT_PORT"), KEY = System.getenv("BLOSSOM_ACCOUNT_KEY");

    private AccountSwitch() {}

    /** Whether it works without a restart. From 26.1 on Minecraft's friends list is tied to the account it started with. */
    public static boolean possible() {
        //? if >=26 {
        /*return false;
        *///?} else {
        return PORT != null && PORT.matches("\\d{2,5}") && KEY != null;
        //?}
    }

    /** Asks the launcher and switches; {@code done} gets null, or what went wrong. Called and answered on the game's thread. */
    public static void to(String uuid, Consumer<String> done) {
        Minecraft mc = Minecraft.getInstance();
        HttpRequest request = HttpRequest.newBuilder(URI.create("http://127.0.0.1:" + PORT + "/switch")).timeout(Duration.ofSeconds(30))
                .header("x-blossom-key", KEY).POST(HttpRequest.BodyPublishers.ofString(uuid)).build();
        HttpClient.newBuilder().version(HttpClient.Version.HTTP_1_1).connectTimeout(Duration.ofSeconds(3)).build()
                .sendAsync(request, HttpResponse.BodyHandlers.ofString())
                .whenComplete((answer, error) -> mc.execute(() -> {
                    if (error != null) { done.accept("Der Launcher antwortet nicht. Ist er noch offen?"); return; }
                    try {
                        JsonObject body = JsonParser.parseString(answer.body()).getAsJsonObject();
                        if (answer.statusCode() != 200) {
                            done.accept(body.has("error") ? body.get("error").getAsString() : "Der Launcher hat den Wechsel abgelehnt.");
                            return;
                        }
                        use(mc, body.get("name").getAsString(), body.get("uuid").getAsString(), body.get("session").getAsString());
                        done.accept(null);
                    } catch (Exception e) {
                        // The type only: a message could quote the answer.
                        CrystalClient.LOGGER.warn("[Blossom] Kontowechsel fehlgeschlagen: {}", e.getClass().getSimpleName());
                        done.accept("Der Wechsel hat nicht geklappt.");
                    }
                }));
    }

    private static void use(Minecraft mc, String name, String id, String session) {
        //? if <26 {
        String hex = id.replace("-", "");
        UUID uuid = new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16), Long.parseUnsignedLong(hex.substring(16), 16));
        //? if >=1.21.9 {
        User user = new User(name, uuid, session, Optional.empty(), Optional.empty());
        //?} else {
        /*User user = new User(name, uuid, session, Optional.empty(), Optional.empty(), session.isEmpty() ? User.Type.LEGACY : User.Type.MSA);
        *///?}
        UserApiService api = session.isEmpty() ? UserApiService.OFFLINE : new YggdrasilAuthenticationService(mc.getProxy()).createUserApiService(session);

        // A server only looks at the account when you join: leave first, and come back as the other one.
        ServerData server = mc.level != null && !mc.hasSingleplayerServer() ? mc.getCurrentServer() : null;
        if (mc.level != null) BlossomPauseScreen.leaveWorld(mc);

        MinecraftAccountAccessor own = (MinecraftAccountAccessor) mc;
        own.crystal$setUser(user);
        own.crystal$setUserApiService(api);
        own.crystal$setUserPropertiesFuture(CompletableFuture.supplyAsync(() -> {
            try { return api.fetchProperties(); } catch (Exception e) { return UserApiService.OFFLINE_PROPERTIES; }
        }));
        own.crystal$setProfileFuture(CompletableFuture.supplyAsync(() -> {
            //? if >=1.21.9 {
            return mc.services().sessionService().fetchProfile(uuid, true);
            //?} else {
            /*return mc.getMinecraftSessionService().fetchProfile(uuid, true);
            *///?}
        }));
        own.crystal$setProfileKeyPairManager(ProfileKeyPairManager.create(api, user, mc.gameDirectory.toPath()));
        own.crystal$setPlayerSocialManager(new PlayerSocialManager(mc, api));
        own.crystal$setReportingContext(ReportingContext.create(ReportEnvironment.local(), api));
        CrystalNet.restart();
        CrystalClient.LOGGER.info("[Blossom] Konto gewechselt zu {}", name);

        if (server != null) ConnectScreen.startConnecting(new TitleScreen(), mc, ServerAddress.parseString(server.ip), server, false, null);
        //?}
    }
}
