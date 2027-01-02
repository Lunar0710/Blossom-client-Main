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
 * CustomMainMenu module is on. Logo, entries and account stand in the middle,
 * the cherry grove shows on both sides.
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
        opened();
        rises = true;
        add("user", Component.translatable("menu.singleplayer"), Kind.FIRST, this::openWorlds);
        add("globe", Component.translatable("menu.multiplayer"), Kind.ROW, this::openServers);
        add("box", dev.crystal.client.util.Lang.literal("Module"), Kind.TILE, () -> minecraft.setScreen(new CrystalClientScreen()));
        add("shirt", dev.crystal.client.util.Lang.literal("Cosmetics"), Kind.TILE, () -> minecraft.setScreen(new CosmeticsScreen()));
        addModMenu();
        add("settings", Component.translatable("menu.options"), Kind.TILE, this::openOptions);
        add("x", Component.translatable("menu.quit"), Kind.TILE, minecraft::stop);

        // Flatter rows in a low window; the account line keeps the bottom.
        column = Math.min(212, width - 32);
        left = (width - column) / 2;
        int logoH = Math.round(column * 214f / 1040f);
        int row = Math.max(14, Math.min(28, (height - 36 - 12 - logoH - 14 + GAP) / ((stackHeight(0) + GAP) / GAP) - GAP));
        // Blossom Lite has a line of its own under the logo.
        int under = dev.crystal.client.Lite.ON ? 25 : 18;
        int all = logoH + under + stackHeight(row);
        logoY = Math.max(8, (height - 30 - all) / 2);
        stack(left, logoY + logoH + under, column, row);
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
        float appear = appear(0, 700f);
        int alpha = Math.round(255 * appear);

        GuiRender.petals(context, width, height, accent, appear);
        int logoH = GuiRender.logo(context, left + column / 2, logoY, column, appear);
        if (dev.crystal.client.Lite.ON) GuiRender.liteLine(context, left + column / 2, logoY + logoH + 5, column * 3 / 4, accent, appear);
        drawEntries(context, mouseX, mouseY, accent);

        // Who is signed in, under the entries.
        int y = height - 18;
        String rank = CrystalProfile.rank();
        String tag = dev.crystal.client.module.render.BlossomLogo.rankLabel(rank);
        if (tag == null && CrystalProfile.hasPerks()) tag = "Blossom+";
        int tagW = tag == null ? 0 : GuiRender.scaledWidth(tag, 0.8f) + 10;
        int line = GuiRender.width(minecraft.getUser().getName()) + 28 + (tag != null ? 7 + tagW : 0);
        int end = drawAccount(context, (width - line) / 2, y, mouseX, mouseY, accent, appear);
        if (tag != null) {
            int tx = end + 7;
            int rankColor = dev.crystal.client.module.render.BlossomLogo.rankColor(rank);
            int tagColor = rankColor == -1 ? accent : 0xFF000000 | rankColor;
            GuiRender.pill(context, tx, y - 2, tx + tagW, y + 10, GuiRender.withAlpha(tagColor, alpha));
            GuiRender.scaledText(context, tag, tx + 5, y + 1, 0.8f, GuiRender.withAlpha(GuiRender.onAccent(tagColor), alpha));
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
            case GLFW.GLFW_KEY_S -> { go(this::openWorlds); return true; }
            case GLFW.GLFW_KEY_M -> { go(this::openServers); return true; }
            case GLFW.GLFW_KEY_O -> { go(this::openOptions); return true; }
            default -> { return super.keyPressed(input); }
        }
    }
}
