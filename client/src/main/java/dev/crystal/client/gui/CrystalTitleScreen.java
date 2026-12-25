package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.util.CrystalProfile;
import org.lwjgl.glfw.GLFW;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.options.OptionsScreen;
import net.minecraft.client.gui.screens.worldselection.SelectWorldScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.Component;

/**
 * Blossom's main menu, replacing vanilla's title screen while the
 * CustomMainMenu module is on. The entries stand on the left, the cherry tree
 * in front of the moon has the rest of the picture to itself.
 *
 * Labels use vanilla's translation keys, so they follow the game language.
 */
public class CrystalTitleScreen extends MenuScreen {

    private int left, logoY, column;

    public CrystalTitleScreen() {
        super(Component.translatable("narrator.screen.title"));
    }

    @Override
    protected void init() {
        openedAt = System.currentTimeMillis();
        entries.clear();
        add("user", Component.translatable("menu.singleplayer"), Kind.FIRST, this::openWorlds);
        add("globe", Component.translatable("menu.multiplayer"), Kind.ROW, this::openServers);
        add("box", Component.literal("Module"), Kind.TILE, () -> minecraft.setScreen(new CrystalClientScreen()));
        // Blossom Lite has no cosmetics.
        if (!dev.crystal.client.Lite.ON) add("shirt", Component.literal("Cosmetics"), Kind.TILE, () -> minecraft.setScreen(new CosmeticsScreen()));
        add("settings", Component.translatable("menu.options"), Kind.TILE, this::openOptions);
        add("x", Component.translatable("menu.quit"), Kind.TILE, minecraft::stop);

        // Flatter rows in a low window; the account line keeps the bottom.
        column = Math.min(212, width - 32);
        left = Math.max(16, Math.min(Math.round(width * 0.08f), 60));
        int logoH = Math.round(column * 214f / 1040f);
        int row = Math.max(14, Math.min(28, (height - 36 - 12 - logoH - 14 + GAP) / 4 - GAP));
        int all = logoH + 18 + stackHeight(row);
        logoY = Math.max(8, (height - 30 - all) / 2);
        stack(left, logoY + logoH + 18, column, row);
    }

    private void openWorlds() { minecraft.setScreen(new SelectWorldScreen(this)); }

    private void openServers() { minecraft.setScreen(new JoinMultiplayerScreen(this)); }

    private void openOptions() {
        minecraft.setScreen(new OptionsScreen(this, minecraft.options/*? if >=26 {*//*, false*//*?}*/));
    }

    @Override
    public boolean shouldCloseOnEsc() {
        // It's the root screen; Escape has nowhere to go back to.
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        BlossomBackground.draw(context, width, height);
    }

    @Override
    public void render(GuiGraphics context, int mouseX, int mouseY, float delta) {
        super.render(context, mouseX, mouseY, delta);
        int accent = accent();
        // Everything settles in with the spring curve, the rows one after another.
        float appear = Math.max(0f, Math.min(1f, GuiRender.spring((System.currentTimeMillis() - openedAt) / 700f)));
        int alpha = Math.round(255 * appear);

        GuiRender.petals(context, width, height, accent, appear);
        int logoH = GuiRender.logo(context, left + column / 2, logoY, column, appear);
        if (dev.crystal.client.Lite.ON) {
            String lite = "Minecraft Lite Edition";
            GuiRender.text(context, lite, left + (column - GuiRender.width(lite)) / 2, logoY + logoH + 5, GuiRender.withAlpha(0xFFE9DCE3, alpha));
        }
        drawEntries(context, mouseX, mouseY, accent);

        // Who is signed in, under the entries.
        String account = minecraft.getUser() != null ? minecraft.getUser().getName() : "";
        int y = height - 18;
        GuiRender.circle(context, left + 4, y + 4, 3, GuiRender.withAlpha(0xFF3DBE7A, alpha));
        GuiRender.text(context, account, left + 13, y, GuiRender.withAlpha(0xFFE9DCE3, alpha));
        if (CrystalProfile.hasPerks()) {
            int tx = left + 13 + GuiRender.width(account) + 7;
            int tagW = GuiRender.scaledWidth("Blossom+", 0.8f) + 10;
            GuiRender.pill(context, tx, y - 2, tx + tagW, y + 10, GuiRender.withAlpha(accent, alpha));
            GuiRender.scaledText(context, "Blossom+", tx + 5, y + 1, 0.8f, GuiRender.withAlpha(GuiRender.onAccent(accent), alpha));
        }
        String version = "Blossom " + CrystalClient.DISPLAY_VERSION + "  ·  Minecraft " + net.minecraft.SharedConstants.getCurrentVersion()
                //? if >=1.21.6 {
                .name();
                //?} else {
                /*.getName();
                *///?}
        GuiRender.scaledText(context, version, width - GuiRender.scaledWidth(version, 0.85f) - 10, height - 17, 0.85f,
                GuiRender.withAlpha(0xFFC9B4C0, alpha));
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        // Keyboard shortcuts in place of Tab focus, which hand-drawn buttons don't get.
        switch (input.key()) {
            case GLFW.GLFW_KEY_S -> { openWorlds(); return true; }
            case GLFW.GLFW_KEY_M -> { openServers(); return true; }
            case GLFW.GLFW_KEY_O -> { openOptions(); return true; }
            default -> { return super.keyPressed(input); }
        }
    }
}
