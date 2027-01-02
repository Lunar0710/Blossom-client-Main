package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.render.Crosshair;
import dev.crystal.client.module.render.CrosshairPreset;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;

/** All ready-made crosshairs side by side, as they look in the game. A click takes one and goes back. */
public class CrosshairGalleryScreen extends Screen {

    private static final int COLUMNS = 5, GAP = 6, TILE_W = 74, TILE_H = 54;

    private final Crosshair crosshair;
    private final int accent = CrystalClient.getInstance().getThemeManager().getAccent();
    private final List<String> names = List.copyOf(CrosshairPreset.ALL.keySet());
    private final List<PanelScreen.Box> tiles = new ArrayList<>();

    public CrosshairGalleryScreen(Crosshair crosshair) {
        super(dev.crystal.client.util.Lang.literal("Fadenkreuz-Vorlagen"));
        this.crosshair = crosshair;
    }

    @Override
    public boolean isPauseScreen() { return false; }

    @Override
    public void renderBackground(GuiGraphics context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xC4050506);
    }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        super.render(ctx, mouseX, mouseY, delta);
        int rows = (names.size() + COLUMNS - 1) / COLUMNS;
        int tileW = Math.min(TILE_W, (width - 40) / COLUMNS - GAP), tileH = Math.min(TILE_H, (height - 70) / rows - GAP);
        int w = COLUMNS * (tileW + GAP) - GAP, h = rows * (tileH + GAP) - GAP;
        int left = (width - w) / 2, top = (height - h) / 2 + 14;
        PanelScreen.surface(ctx, left - 12, top - 38, left + w + 12, top + h + 12, 10, accent);
        GuiRender.sign(ctx, left - 2, top - 30, 16, accent);
        GuiRender.heading(ctx, "Fadenkreuz", left + 20, top - 31, 1f, GuiRender.INK);
        GuiRender.scaledText(ctx, "Klick eins an. Farbe und Größe stellst du danach ein", left + 20, top - 20, 0.85f, GuiRender.ASH);
        tiles.clear();
        for (int i = 0; i < names.size(); i++) {
            int x = left + i % COLUMNS * (tileW + GAP), y = top + i / COLUMNS * (tileH + GAP);
            PanelScreen.Box box = new PanelScreen.Box(x, y, x + tileW, y + tileH);
            tiles.add(box);
            boolean chosen = names.get(i).equals(crosshair.getShape()), hover = box.contains(mouseX, mouseY);
            GuiRender.scene(ctx, x, y, x + tileW, y + tileH);
            crosshair.drawPreset(ctx, names.get(i), x + tileW / 2, y + (tileH - 10) / 2);
            ctx.fill(x, y + tileH - 11, x + tileW, y + tileH, 0xB0080809);
            float s = Math.min(0.8f, (tileW - 4f) / GuiRender.width(names.get(i)));
            GuiRender.scaledText(ctx, names.get(i), Math.round(x + (tileW - GuiRender.scaledWidth(names.get(i), s)) / 2f), y + tileH - 9, s, chosen ? accent : GuiRender.INK);
            GuiRender.roundedOutline(ctx, x, y, x + tileW, y + tileH, 2, chosen ? accent : hover ? 0x90FFFFFF : 0x26FFFFFF);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        for (int i = 0; i < tiles.size(); i++) {
            if (!tiles.get(i).contains(click.x(), click.y())) continue;
            crosshair.usePreset(names.get(i));
            if (!crosshair.isEnabled()) crosshair.setEnabled(true);
            CrystalClient.getInstance().getConfigManager().save();
            onClose();
            return true;
        }
        return super.mouseClicked(click, doubled);
    }

    @Override
    public void onClose() {
        CrystalClientScreen menu = new CrystalClientScreen();
        menu.openSettingsFor(crosshair);
        minecraft.setScreen(menu);
    }
}
