package dev.blossom.legacy.gui;

import dev.blossom.legacy.Blossom;
import dev.blossom.legacy.Draw;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SettingsScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.resource.language.I18n;

/** Blossom's main menu in front of the cherry grove. */
public class BlossomTitle extends EntryScreen {
    private float left, logoY, column;

    @Override
    public void init() {
        // What was said on the last server doesn't belong in the next world.
        client.inGameHud.getChatHud().clear();
        entries.clear();
        final Screen here = this;
        add("user", I18n.translate("menu.singleplayer"), Kind.FIRST, new Runnable() { public void run() { client.setScreen(new SelectWorldScreen(here)); } });
        add("globe", I18n.translate("menu.multiplayer"), Kind.ROW, new Runnable() { public void run() { client.setScreen(new MultiplayerScreen(here)); } });
        add("box", "Modules", Kind.TILE, new Runnable() { public void run() { client.setScreen(new ModuleMenu(here)); } });
        add("move", "Move HUD", Kind.TILE, new Runnable() { public void run() { client.setScreen(new HudEditor(here)); } });
        add("settings", I18n.translate("menu.options"), Kind.TILE, new Runnable() { public void run() { client.setScreen(new SettingsScreen(here, client.options)); } });
        add("x", I18n.translate("menu.quit"), Kind.TILE, new Runnable() { public void run() { client.scheduleStop(); } });
        column = Math.min(212, width - 32);
        left = (width - column) / 2f;
        float logoH = column * 214f / 1040f, row = Math.max(14, Math.min(28, (height - 62 - logoH + GAP) / lines() - GAP));
        logoY = Math.max(8, (height - 30 - logoH - 18 - lines() * (row + GAP) + GAP) / 2f);
        stack(left, logoY + logoH + 18, column, row);
    }

    @Override
    public void render(int mx, int my, float delta) {
        Draw.begin();
        Draw.grove(width, height, mx, my, 0f);
        float in = appear(0, 700f);
        if (Blossom.CLIENT.petals.on) Draw.petals(width, height, in);
        Draw.fade(in);
        Draw.logo(left + column / 2f, logoY, column);
        Draw.fade(1f);
        drawEntries(mx, my);
        account((width - accountWidth()) / 2f, height - 20, in);
        String version = "Blossom " + Blossom.version() + "  \u00b7  Minecraft 1.8.9", rights = "Copyright Mojang AB. Do not distribute!";
        Draw.fade(in);
        Draw.text(version, width - Draw.width(version, 0.85f) - 10, height - 17, 0.85f, 0xFFC9B4C0);
        if (width > 420) Draw.text(rights, 10, height - 17, 0.85f, 0x90C9B4C0);
        Draw.fade(1f);
    }

    /** The root: Escape has nowhere to go. */
    @Override protected void keyPressed(char typed, int code) { }

    @Override public boolean shouldPauseGame() { return false; }
}
