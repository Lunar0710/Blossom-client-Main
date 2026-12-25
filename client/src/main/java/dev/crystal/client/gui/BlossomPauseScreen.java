package dev.crystal.client.gui;

import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Blossom's pause menu, laid out like the main menu: the entries on the left
 * straight on the game, which stays visible, and your player on the right.
 */
public class BlossomPauseScreen extends MenuScreen {

    private int left, logoY, column, logoH;
    private long askedAt;

    public BlossomPauseScreen() {
        super(Component.translatable("menu.game"));
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        entries.clear();
        add("chevrons_right", Component.translatable("menu.returnToGame"), Kind.FIRST, this::resume);
        add("box", Component.literal("Module"), Kind.TILE, () -> minecraft.setScreen(new CrystalClientScreen()));
        add("move", Component.literal("HUD"), Kind.TILE, () -> minecraft.setScreen(new HudEditorScreen()));
        // The in-game Cosmetics menu; Blossom Lite has no cosmetics.
        if (!dev.crystal.client.Lite.ON) add("shirt", Component.literal("Cosmetics"), Kind.TILE, () -> minecraft.setScreen(new CosmeticsScreen()));
        add("settings", Component.translatable("menu.options"), Kind.TILE,
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options/*? if >=26 {*//*, false*//*?}*/)));
        // Only vanilla's pause menu can open a world for others, and this one stands in for it.
        var world = minecraft.getSingleplayerServer();
        if (world != null && !world.isPublished()) add("globe", Component.translatable("menu.shareToLan"), Kind.TILE,
                () -> minecraft.setScreen(new net.minecraft.client.gui.screens.ShareToLanScreen(this)));
        add("arrow_left", Component.translatable("menu.returnToMenu"), Kind.LEAVE, this::askOrLeave);

        column = Math.min(190, width - 32);
        left = Math.max(16, Math.min(Math.round(width * 0.08f), 60));
        logoH = Math.round(column * 0.7f * 214f / 1040f);
        int lines = 1 + (stackHeight(0) + GAP) / GAP;
        int row = Math.max(14, Math.min(25, (height - 24 - logoH - 34 + GAP) / (lines - 1) - GAP));
        logoY = Math.max(8, (height - logoH - 34 - stackHeight(row)) / 2);
        stack(left, logoY + logoH + 34, column, row);
    }

    /** SmartDisconnect: the first click only asks, for three seconds. */
    private void askOrLeave() {
        var ask = dev.crystal.client.CrystalClient.getInstance().getModuleManager().getEnabled(dev.crystal.client.module.misc.SmartDisconnect.class);
        if (ask == null || !ask.asks() || System.currentTimeMillis() - askedAt < 3000) {
            leaveWorld();
            return;
        }
        askedAt = System.currentTimeMillis();
        entries.getLast().label = Component.literal("Wirklich verlassen?");
    }

    /**
     * Leaves the world the way vanilla's own button does. The first step is
     * telling the server the player has gone: a singleplayer world only stops
     * once it hears that, and the client waits on "Saving world" until it has
     * stopped. Skipping that step, as this button once did, left every world
     * on "Saving world" for good.
     */
    public void leaveWorld() {
        //? if >=1.21.9 {
        minecraft.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
        //?} else if >=1.21.6 {
        /*boolean local = minecraft.isLocalServer();
        if (minecraft.level != null) minecraft.level.disconnect(Component.translatable("multiplayer.status.quitting"));
        finishLeaving(local);
        *///?} else {
        /*boolean local = minecraft.isLocalServer();
        if (minecraft.level != null) minecraft.level.disconnect();
        finishLeaving(local);
        *///?}
    }

    /** The rest of leaving on versions without disconnectFromWorld: wait for the save, then the title screen. */
    private void finishLeaving(boolean local) {
        minecraft.disconnect(local
                ? new net.minecraft.client.gui.screens.GenericMessageScreen(Component.translatable("menu.savingLevel"))
                : new TitleScreen(), false);
        minecraft.setScreen(new TitleScreen());
    }

    private void resume() {
        minecraft.setScreen(null);
        minecraft.mouseHandler.grabMouse();
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        if (askedAt != 0 && System.currentTimeMillis() - askedAt >= 3000) {
            askedAt = 0;
            entries.getLast().label = Component.translatable("menu.returnToMenu");
        }
        int accent = accent();
        float appear = Math.max(0f, Math.min(1f, GuiRender.spring((System.currentTimeMillis() - openedAt) / 260f)));
        // Dark behind the entries, fading out to the right so the game stays in view.
        int reach = Math.round(width * 0.62f), step = Math.max(2, reach / 64);
        for (int x = 0; x < reach; x += step) {
            float f = 1f - x / (float) reach;
            context.fill(x, 0, Math.min(reach, x + step), height, GuiRender.withAlpha(0x0A0408, Math.round(0xD8 * f * f * (3 - 2 * f) * appear)));
        }

        // You, as the others see you, looking a little towards the pointer.
        if (minecraft.player != null && width - left - column > 150) {
            int cx = (left + column + width) / 2 + 10, half = Math.min((width - left - column) / 2 - 12, height / 2);
            GuiRender.glow(context, cx, height / 2, Math.round(height * 0.52f), accent, 0.34f * appear);
            float turn = 18f - 26f * (mouseX - cx) / width;
            CosmeticsScreen.renderPlayer(context, minecraft.player, turn, 0f, cx - half, 6, cx + half, height - 6, Math.round(height * 0.36f));
        }
        GuiRender.petals(context, width, height, accent, 0.6f * appear);

        int alpha = Math.round(255 * appear), logoW = Math.round(column * 0.7f);
        GuiRender.logo(context, left + logoW / 2, logoY, logoW, appear);
        GuiRender.circle(context, left + 4, logoY + logoH + 18, 3, GuiRender.withAlpha(0xFF3DBE7A, alpha));
        GuiRender.text(context, GuiRender.trimToWidth(where(), column - 14), left + 13, logoY + logoH + 14, GuiRender.withAlpha(0xFFE9DCE3, alpha));
        drawEntries(context, mouseX, mouseY, accent);
    }

    /** The world's name, or the name the server has in your list (not its address, which a stream would show). */
    private String where() {
        var world = minecraft.getSingleplayerServer();
        if (world != null) return world.getWorldData().getLevelName();
        var server = minecraft.getCurrentServer();
        return server != null && server.name != null && !server.name.isBlank() ? server.name : "Server";
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        if (input.key() == GLFW.GLFW_KEY_ESCAPE) {
            resume();
            return true;
        }
        return super.keyPressed(input);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
