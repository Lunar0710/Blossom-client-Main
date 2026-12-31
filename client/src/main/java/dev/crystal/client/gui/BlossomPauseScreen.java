package dev.crystal.client.gui;

import dev.crystal.client.util.EssentialBridge;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Blossom's pause menu: logo, world and entries in the middle of the screen,
 * straight on the game, which stays visible around them.
 */
public class BlossomPauseScreen extends MenuScreen {

    private int left, logoY, column, logoH;
    private long askedAt;

    public BlossomPauseScreen() {
        super(Component.translatable("menu.game"));
    }

    @Override
    protected void init() {
        opened();
        rises = true;
        add("chevrons_right", Component.translatable("menu.returnToGame"), Kind.FIRST, this::resume);
        add("box", dev.crystal.client.util.Lang.literal("Module"), Kind.TILE, () -> minecraft.setScreen(new CrystalClientScreen()));
        add("move", dev.crystal.client.util.Lang.literal("HUD"), Kind.TILE, () -> minecraft.setScreen(new HudEditorScreen()));
        // The in-game Cosmetics menu; Blossom Lite has no cosmetics.
        add("shirt", dev.crystal.client.util.Lang.literal("Cosmetics"), Kind.TILE, () -> minecraft.setScreen(new CosmeticsScreen()));
        add("settings", Component.translatable("menu.options"), Kind.TILE,
                () -> minecraft.setScreen(new OptionsScreen(this, minecraft.options/*? if >=26 {*//*, false*//*?}*/)));
        addModMenu();
        addEssential();
        // Only vanilla's pause menu can open a world for others, and this one stands in for it.
        var world = minecraft.getSingleplayerServer();
        if (world != null && !world.isPublished()) add("globe", Component.translatable("menu.shareToLan"), Kind.TILE,
                () -> minecraft.setScreen(new net.minecraft.client.gui.screens.ShareToLanScreen(this)));
        // Other mods put their buttons into the game's own menu; there it is, with all of them.
        add("ellipsis", dev.crystal.client.util.Lang.literal("Original"), Kind.TILE, this::openOriginal);
        add("arrow_left", Component.translatable("menu.returnToMenu"), Kind.LEAVE, this::askOrLeave);

        column = Math.min(190, width - 32);
        left = (width - column) / 2;
        logoH = Math.round(column * 0.7f * 214f / 1040f);
        int lines = 1 + (stackHeight(0) + GAP) / GAP;
        int row = Math.max(14, Math.min(25, (height - 24 - logoH - 34 + GAP) / (lines - 1) - GAP));
        logoY = Math.max(8, (height - logoH - 34 - stackHeight(row)) / 2);
        stack(left, logoY + logoH + 34, column, row);
    }

    /** Essential's friends, wardrobe, pictures and invite, if the mod is there. */
    private void addEssential() {
        essential("user", "Freunde", EssentialBridge.FRIENDS);
        essential("shirt", "Garderobe", EssentialBridge.WARDROBE);
        essential("image", "Screenshots", EssentialBridge.SCREENSHOTS);
        essential("globe", "Einladen", EssentialBridge.INVITE);
    }

    private void essential(String icon, String label, String id) {
        if (!EssentialBridge.has(id)) return;
        add(icon, dev.crystal.client.util.Lang.literal(label), Kind.TILE, () -> {
            resume();
            EssentialBridge.run(id);
        });
    }

    private static PauseScreen original;

    /** Whether this is the game's own menu as opened from here, which then stays (MixinScreenHost). */
    public static boolean isOriginal(PauseScreen screen) { return screen == original; }

    public void openOriginal() {
        original = new PauseScreen(true);
        minecraft.setScreen(original);
    }

    /** SmartDisconnect: the first click only asks, for three seconds. */
    private void askOrLeave() {
        var ask = dev.crystal.client.CrystalClient.getInstance().getModuleManager().getEnabled(dev.crystal.client.module.misc.SmartDisconnect.class);
        if (ask == null || !ask.asks() || System.currentTimeMillis() - askedAt < 3000) {
            leaveWorld();
            return;
        }
        askedAt = System.currentTimeMillis();
        entries.getLast().label = dev.crystal.client.util.Lang.literal("Wirklich verlassen?");
    }

    /**
     * Leaves the world the way vanilla's own button does. The first step is
     * telling the server the player has gone: a singleplayer world only stops
     * once it hears that, and the client waits on "Saving world" until it has
     * stopped. Skipping that step, as this button once did, left every world
     * on "Saving world" for good.
     */
    public void leaveWorld() { leaveWorld(minecraft); }

    public static void leaveWorld(net.minecraft.client.Minecraft minecraft) {
        //? if >=1.21.9 {
        minecraft.disconnectFromWorld(net.minecraft.client.multiplayer.ClientLevel.DEFAULT_QUIT_MESSAGE);
        //?} else if >=1.21.6 {
        /*boolean local = minecraft.isLocalServer();
        if (minecraft.level != null) minecraft.level.disconnect(Component.translatable("multiplayer.status.quitting"));
        finishLeaving(minecraft, local);
        *///?} else {
        /*boolean local = minecraft.isLocalServer();
        if (minecraft.level != null) minecraft.level.disconnect();
        finishLeaving(minecraft, local);
        *///?}
    }

    /** The rest of leaving on versions without disconnectFromWorld: wait for the save, then the title screen. */
    private static void finishLeaving(net.minecraft.client.Minecraft minecraft, boolean local) {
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
            entries.getLast().label = GuiRender.clean(Component.translatable("menu.returnToMenu"));
        }
        int accent = accent();
        float appear = appear(0, 260f);
        // Darkest behind the entries, lighter to both sides, so the game stays in view.
        int step = Math.max(2, width / 96);
        for (int x = 0; x < width; x += step) {
            float f = 1f - Math.min(1f, Math.abs(x + step / 2f - width / 2f) / (width * 0.5f));
            context.fill(x, 0, Math.min(width, x + step), height, GuiRender.withAlpha(0x0A0408, Math.round((0x50 + 0x80 * f * f * (3 - 2 * f)) * appear)));
        }
        GuiRender.petals(context, width, height, accent, 0.6f * appear);

        int alpha = Math.round(255 * appear), logoW = Math.round(column * 0.7f);
        GuiRender.logo(context, width / 2, logoY, logoW, appear);
        String where = GuiRender.trimToWidth(where(), column - 14);
        int whereX = (width - GuiRender.width(where) - 13) / 2;
        GuiRender.circle(context, whereX + 4, logoY + logoH + 18, 3, GuiRender.withAlpha(0xFF3DBE7A, alpha));
        GuiRender.text(context, where, whereX + 13, logoY + logoH + 14, GuiRender.withAlpha(0xFFE9DCE3, alpha));
        drawEntries(context, mouseX, mouseY, accent);
        Entry last = entries.getLast();
        if (last.y + last.h < height - 24) drawAccount(context, (width - GuiRender.width(minecraft.getUser().getName()) - 28) / 2, height - 17, mouseX, mouseY, accent, appear);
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
