package dev.crystal.client.util;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Launcher data folder, passed in as -Dcrystal.root; falls back to ~/.crystal when launched some other way. */
public final class CrystalPaths {

    private CrystalPaths() {}

    public static Path root() {
        String configured = System.getProperty("crystal.root");
        if (configured != null && !configured.isBlank()) return Path.of(configured);
        Path home = Path.of(System.getProperty("user.home")), old = home.resolve(".crystal");
        return Files.isDirectory(old) ? old : home.resolve(".blossom");
    }

    /** Blossom's own folder inside the game folder. It used to be called .crystal and is renamed once. */
    public static Path inGame() {
        Path game = FabricLoader.getInstance().getGameDir(), now = game.resolve(".blossom"), old = game.resolve(".crystal");
        if (Files.exists(now) || !Files.isDirectory(old)) return now;
        try {
            return Files.move(old, now);
        } catch (IOException e) {
            return old;
        }
    }
}
