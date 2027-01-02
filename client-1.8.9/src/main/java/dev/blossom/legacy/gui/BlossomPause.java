package dev.blossom.legacy.gui;

import dev.blossom.legacy.Blossom;
import dev.blossom.legacy.Draw;
import net.minecraft.client.gui.screen.OpenToLanScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.SettingsScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.resource.language.I18n;
import org.lwjgl.input.Keyboard;

/** Blossom's pause menu, straight on the game. */
public class BlossomPause extends EntryScreen {
    private float left, logoY, logoH, column;

    @Override
    public void init() {
        entries.clear();
        final Screen here = this;
        add("chevrons_right", I18n.translate("menu.returnToGame"), Kind.FIRST, new Runnable() { public void run() { resume(); } });
        add("box", "Modules", Kind.TILE, new Runnable() { public void run() { client.setScreen(new ModuleMenu(null)); } });
        add("move", "Move HUD", Kind.TILE, new Runnable() { public void run() { client.setScreen(new HudEditor(null)); } });
        add("settings", I18n.translate("menu.options"), Kind.TILE, new Runnable() { public void run() { client.setScreen(new SettingsScreen(here, client.options)); } });
        if (client.isInSingleplayer() && !client.getServer().isPublished())
            add("globe", I18n.translate("menu.shareToLan"), Kind.TILE, new Runnable() { public void run() { client.setScreen(new OpenToLanScreen(here)); } });
        // Achievements, statistics and what other mods put there.
        add("ellipsis", "Original menu", Kind.TILE, new Runnable() { public void run() { Blossom.openOriginalPause(client); } });
        add("arrow_left", I18n.translate(client.isIntegratedServerRunning() ? "menu.returnToMenu" : "menu.disconnect"), Kind.LEAVE, new Runnable() { public void run() { leave(); } });
        column = Math.min(200, width - 32);
        left = (width - column) / 2f;
        logoH = column * 0.7f * 214f / 1040f;
        float row = Math.max(14, Math.min(25, (height - 24 - logoH - 34 + GAP) / lines() - GAP));
        logoY = Math.max(8, (height - logoH - 34 - lines() * (row + GAP) + GAP) / 2f);
        stack(left, logoY + logoH + 34, column, row);
    }

    private void resume() {
        client.setScreen(null);
        client.closeScreen();
    }

    /** As the game's own button does it. */
    private void leave() {
        boolean own = client.isIntegratedServerRunning();
        client.world.disconnect();
        client.connect(null);
        client.setScreen(own ? null : new MultiplayerScreen(new BlossomTitle()));
    }

    @Override
    public void render(int mx, int my, float delta) {
        Draw.begin();
        float in = appear(0, 260f);
        Draw.fade(in);
        // Darkest behind the entries, lighter to both sides, so the game stays in view.
        Draw.sideways(0, 0, width / 2f, height, 0x500A0408, 0xD00A0408);
        Draw.sideways(width / 2f, 0, width, height, 0xD00A0408, 0x500A0408);
        if (Blossom.CLIENT.petals.on) Draw.petals(width, height, 0.6f * in);
        Draw.logo(width / 2f, logoY, column * 0.7f);
        String where = client.isInSingleplayer() ? client.getServer().getLevelName()
                : client.getCurrentServerEntry() != null ? client.getCurrentServerEntry().name : "Server";
        if (where == null) where = "Server";
        where = Draw.trim(where, column - 14);
        float x = (width - Draw.width(where) - 11) / 2f, y = logoY + logoH + 14;
        Draw.circle(x + 3, y + 3.8f, 3, 0xFF3DBE7A);
        Draw.text(where, x + 11, y, 0xFFE9DCE3);
        drawEntries(mx, my);
        Entry bottom = entries.get(entries.size() - 1);
        if (bottom.y + bottom.h < height - 24) account((width - accountWidth()) / 2f, height - 20, in);
    }

    @Override
    protected void keyPressed(char typed, int code) { if (code == Keyboard.KEY_ESCAPE) resume(); }
}
