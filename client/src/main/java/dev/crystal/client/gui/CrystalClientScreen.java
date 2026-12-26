package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.misc.CrystalMenu;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.EnumSetting;
import dev.crystal.client.module.KeybindSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import dev.crystal.client.module.TextSetting;
import dev.crystal.client.module.hud.HudModule;
import dev.crystal.client.module.player.DurabilityWarning;
import dev.crystal.client.module.player.LowHealthWarning;
import dev.crystal.client.module.render.BlockOutline;
import dev.crystal.client.module.render.ColorSaturation;
import dev.crystal.client.module.render.Crosshair;
import dev.crystal.client.module.render.Zoom;
import dev.crystal.client.util.ColorUtil;
import dev.crystal.client.util.CrystalProfile;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * The module menu, opened from the HUD editor's "MODS" button.
 *
 * Two views in one panel:
 *  - tiles: category tabs along the top and the modules as tiles whose lower
 *    edge switches them, or as rows with a switch;
 *  - settings: the chosen module's settings on the left and a live preview of
 *    what they do on the right (the real HUD element, the crosshair, the colour
 *    grade, ...).
 *
 * Layout is rebuilt every frame into hit boxes shared by drawing and clicks,
 * so a click can never land somewhere nothing was drawn.
 */
public class CrystalClientScreen extends PanelScreen {

    private static final int TILE_W = 150;
    private static final int TILE_H = 54, BAR_H = 15;
    private static final int TILE_GAP = 8;
    private static final int ROW_H = 24;
    private static final int DETAIL_H = 34;

    /** null = every module. */
    private ModuleCategory category = null;
    /** Which list the tiles show: a category (or all), the active modules, the starred ones, or the last used. */
    private static final int MODE_CATEGORY = 0, MODE_ACTIVE = 1, MODE_FAVOURITES = 2, MODE_RECENT = 3;
    private int listMode = MODE_CATEGORY;
    private Module openModule = null;
    private float scroll = 0f, scrollTarget = 0f;
    private int contentHeight = 0;

    private boolean capturingModuleKey = false;
    private Module captureTileModule = null;
    private KeybindSetting capturingSetting = null;
    private TextSetting editingText = null;
    private StringBuilder textBuffer = null;
    private SliderSetting draggingSlider = null;
    private int dragX, dragW;

    private long lastFrame = System.currentTimeMillis();
    private final Map<Object, Float> hoverAnim = new HashMap<>();
    private final Map<Object, Float> toggleAnim = new HashMap<>();

    private record Tab(ModuleCategory category, int mode, Box box) {}
    private record TileHit(Module module, Box box, Box bar, Box gear, Box key, Box star) {}
    private record RowHit(Setting<?> setting, Box box, Box control, boolean locked) {}

    private final List<Tab> tabs = new ArrayList<>();
    private final List<TileHit> tileHits = new ArrayList<>();
    private final List<RowHit> rowHits = new ArrayList<>();
    private Box gridBox, listBox, backBox, bigToggleBox, resetBox, moduleKeyBox, contentBox;

    public CrystalClientScreen() {
        super(Component.literal("Blossom Client"));
    }

    /** Opens straight on a module's settings page (right-click in the HUD editor). */
    public void openSettingsFor(Module module) {
        MenuMemory.used(module.getName());
        openModule = module;
        scroll = scrollTarget = 0;
    }

    @Override
    public void onClose() {
        if (editingText != null) commitText();
        CrystalClient.getInstance().getConfigManager().save();
        super.onClose();
    }

    // ================================================================ render

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;

        beginPanel(ctx);
        int px = panelX(), py = panelY(), pw = panelW(), ph = panelH();
        double[] p = toPanel(mouseX, mouseY);
        int mx = (int) Math.round(p[0]), my = (int) Math.round(p[1]);

        scroll += (scrollTarget - scroll) * Math.min(1f, dt * 16f);

        renderRail(ctx, mx, my);
        if (openModule != null) renderSettings(ctx, px, py, pw, ph, mx, my, dt);
        else renderTiles(ctx, px, py, pw, ph, mx, my, dt);

        endPanel(ctx);
    }

    @Override
    int railIndex() { return openModule != null && "BlossomMenu".equals(openModule.getName()) ? 5 : 0; }

    // ---------------------------------------------------------------- header

    private void renderHeader(GuiGraphics ctx, int mx, int my, float dt) {
        List<Tab> order = new ArrayList<>();
        List<String> labels = new ArrayList<>(List.of("Alle"));
        order.add(new Tab(null, MODE_CATEGORY, null));
        for (ModuleCategory c : ModuleCategory.values()) {
            order.add(new Tab(c, MODE_CATEGORY, null));
            labels.add(German.of(c.getDisplayName()));
        }
        for (int mode = MODE_ACTIVE; mode <= MODE_RECENT; mode++) order.add(new Tab(null, mode, null));
        labels.addAll(List.of("Aktiv", "Favoriten", "Zuletzt"));
        int selected = -1;
        int[] counts = new int[order.size()];
        for (int i = 0; i < order.size(); i++) {
            Tab tab = order.get(i);
            counts[i] = (int) allModules().filter(m -> inTab(m, tab.mode, tab.category)).count();
            if (search.length() == 0 && tab.mode == listMode && (listMode != MODE_CATEGORY || tab.category == category)) selected = i;
        }
        String title = search.length() > 0 ? "Suche" : selected <= 0 ? "Alle Module" : labels.get(selected);
        int shown = visibleModules().size();
        renderHeader(ctx, title, shown == 1 ? "1 Modul" : shown + " Module", labels.toArray(new String[0]), counts, selected, mx, my, dt);

        // Tiles or rows, beside the search.
        boolean rows = MenuMemory.rows();
        int listW = GuiRender.width("Liste") + 14, gridW = GuiRender.width("Kacheln") + 14, x = headerRight() - listW - gridW, y = searchBox.y1;
        gridBox = new Box(x, y, x + gridW, y + 18);
        listBox = new Box(x + gridW, y, x + gridW + listW, y + 18);
        GuiRender.pill(ctx, gridBox.x1, y, listBox.x2, y + 18, 0x0AFFFFFF);
        GuiRender.pillOutline(ctx, gridBox.x1, y, listBox.x2, y + 18, 0x1CFFFFFF);
        Box on = rows ? listBox : gridBox;
        GuiRender.pill(ctx, on.x1, on.y1, on.x2, on.y2, colAccent);
        GuiRender.text(ctx, "Kacheln", gridBox.x1 + 7, y + 5, rows ? gridBox.contains(mx, my) ? colText : colMuted : GuiRender.onAccent(colAccent));
        GuiRender.text(ctx, "Liste", listBox.x1 + 7, y + 5, rows ? GuiRender.onAccent(colAccent) : listBox.contains(mx, my) ? colText : colMuted);
        tabs.clear();
        for (int i = 0; i < tabBoxes.size(); i++) tabs.add(new Tab(order.get(i).category, order.get(i).mode, tabBoxes.get(i)));
    }

    // ---------------------------------------------------------------- tiles view

    private void renderTiles(GuiGraphics ctx, int px, int py, int pw, int ph, int mx, int my, float dt) {
        tileHits.clear();
        rowHits.clear();
        backBox = bigToggleBox = resetBox = moduleKeyBox = null;
        renderHeader(ctx, mx, my, dt);

        contentBox = new Box(px, py + HEADER_H, px + pw, py + ph);
        boolean list = MenuMemory.rows();
        int tileH = list ? 26 : TILE_H, gap = list ? 4 : TILE_GAP;
        List<Module> modules = visibleModules();

        ctx.enableScissor(contentBox.x1, contentBox.y1, contentBox.x2, contentBox.y2 - 1);
        int innerW = pw - PAD * 2 - 6;
        int columns = list ? 1 : Math.max(2, (innerW + TILE_GAP) / (TILE_W + TILE_GAP));
        int tileW = (innerW - (columns - 1) * TILE_GAP) / columns;
        int top = contentBox.y1 + 4 - Math.round(scroll);

        if (modules.isEmpty()) {
            String msg = search.length() > 0 ? "Keine Module gefunden."
                    : listMode == MODE_ACTIVE ? "Noch kein Modul an."
                    : listMode == MODE_FAVOURITES ? "Noch keine Favoriten. Fahr über ein Modul und klick den Stern."
                    : listMode == MODE_RECENT ? "Noch nichts benutzt."
                    : "Keine Module.";
            GuiRender.text(ctx, msg, px + PAD + 4, top + 4, colMuted);
        }
        for (int i = 0; i < modules.size(); i++) {
            int tx = px + PAD + (i % columns) * (tileW + TILE_GAP);
            int ty = top + (i / columns) * (tileH + gap);
            if (list) renderRow(ctx, modules.get(i), tx, ty, tileW, mx, my, dt);
            else renderTile(ctx, modules.get(i), tx, ty, tileW, mx, my, dt);
        }
        int rows = (modules.size() + columns - 1) / columns;
        contentHeight = 4 + PAD + rows * (tileH + gap);
        ctx.disableScissor();
        renderScrollbar(ctx, px + pw - 5, contentBox.y1 + 4, contentBox.y2 - contentBox.y1 - 8);
    }

    private void renderTile(GuiGraphics ctx, Module module, int x, int y, int w, int mx, int my, float dt) {
        Box box = new Box(x, y, x + w, y + TILE_H);
        boolean enabled = module.isEnabled();
        boolean hasSettings = !module.settings().isEmpty();
        // Icon on the left, name and category next to it, the switch across the bottom.
        // The second line's right end holds the key, the star and the gear.
        Box bar = new Box(x, y + TILE_H - BAR_H, x + w, y + TILE_H);
        Box gear = hasSettings ? new Box(x + w - 18, y + 19, x + w - 5, y + 32) : null;
        int starX2 = gear != null ? gear.x1 - 1 : x + w - 5;
        Box star = new Box(starX2 - 13, y + 19, starX2, y + 32);
        boolean capturing = capturingModuleKey && captureTileModule == module;
        String keyLabel = capturing ? "..." : module.getKeybind() != GLFW.GLFW_KEY_UNKNOWN ? keyName(module.getKeybind()) : "";
        int keyW = keyLabel.isEmpty() ? 0 : GuiRender.scaledWidth(keyLabel, 0.75f) + 6;
        Box key = new Box(star.x1 - 2 - keyW, y + 21, star.x1 - 2, y + 31);
        tileHits.add(new TileHit(module, box, bar, gear, key, star));
        if (box.y2 < contentBox.y1 || box.y1 > contentBox.y2) return;

        boolean hovered = box.contains(mx, my) && contentBox.contains(mx, my);
        float hover = animate(hoverAnim, module, hovered ? 1f : 0f, dt);
        float on = animate(toggleAnim, module, enabled ? 1f : 0f, dt);

        // The lower edge is one wide switch. One rounded card, cut in two: both parts may let the game through.
        String replacedBy = module.replacedBy();
        boolean plus = module.isPlusOnly(), locked = module.isLocked();
        int face = GuiRender.blend(0x59000000, GuiRender.withAlpha(colAccent, 0x30), hover);
        int barColor = locked ? GuiRender.withAlpha(COL_PLUS, 0x2E) : replacedBy != null ? GuiRender.tone(colAccent, 0.15f) : GuiRender.blend(COL_OFF, COL_ON, on);
        if (hovered && bar.contains(mx, my) && replacedBy == null) barColor = GuiRender.blend(barColor, 0xFFFFFFFF, 0.14f);
        GuiRender.roundedPart(ctx, box.x1, box.y1, box.x2, bar.y1, 8, true, face);
        GuiRender.roundedPart(ctx, box.x1, bar.y1, box.x2, box.y2, 8, false, barColor);
        GuiRender.roundedOutline(ctx, box.x1, box.y1, box.x2, box.y2, 8, GuiRender.blend(GuiRender.blend(0x26FFFFFF, GuiRender.withAlpha(colAccent, 0x80), on), GuiRender.blend(colAccent, 0xFFFFFFFF, 0.5f), hover));

        // A module that is off has a grey icon, one that is on a coloured one.
        GuiRender.roundedRect(ctx, x + 7, y + 8, x + 31, y + 32, 7, GuiRender.blend(0xFF29262A, GuiRender.tone(colAccent, 0.62f), on));
        drawIcon(ctx, iconFor(module), x + 11, y + 12, GuiRender.blend(colMuted, 0xFFFFFFFF, Math.max(on, hover * 0.7f)), 2);

        GuiRender.text(ctx, GuiRender.trimToWidth(pretty(module.getName()), w - 37 - 6), x + 37, y + 10, colText);

        // Second line: the category, or that the module belongs to Blossom+.
        int subX = x + 37 + (plus && locked ? 7 : 0);
        if (plus && locked) drawIcon(ctx, ICON_LOCK, x + 36, y + 21, COL_PLUS, 1);
        int subW = (keyW > 0 ? key.x1 : star.x1) - 2 - subX;
        String sub = plus ? "Blossom+" : German.of(module.getCategory().getDisplayName());
        GuiRender.scaledText(ctx, GuiRender.trimToWidth(sub, Math.round(subW / 0.85f)), subX, y + 22, 0.85f, plus ? COL_PLUS : colMuted);

        if (keyW > 0) {
            GuiRender.pill(ctx, key.x1, key.y1, key.x2, key.y2, 0x40000000);
            GuiRender.pillOutline(ctx, key.x1, key.y1, key.x2, key.y2, GuiRender.tone(colAccent, 0.3f));
            GuiRender.scaledText(ctx, keyLabel, key.x1 + 3, key.y1 + 3, 0.75f, capturing ? colAccent : colMuted);
        }
        boolean favourite = MenuMemory.isFavourite(module.getName());
        if (hovered || favourite) {
            boolean starHover = hovered && star.contains(mx, my);
            if (starHover) GuiRender.roundedRect(ctx, star.x1, star.y1, star.x2, star.y2, 0x1AFFFFFF);
            drawIcon(ctx, ICON_STAR, star.x1 + 3, star.y1 + 3, favourite ? COL_PLUS : starHover ? colText : colMuted, 1);
        }
        if (gear != null && hovered) {
            boolean gearHover = gear.contains(mx, my);
            if (gearHover) GuiRender.roundedRect(ctx, gear.x1, gear.y1, gear.x2, gear.y2, 0x1AFFFFFF);
            drawIcon(ctx, ICON_GEAR, gear.x1 + 3, gear.y1 + 3, gearHover ? colText : colMuted, 1);
        }

        // Another mod does this module's job (ModCompat): it stays off and the bar says which.
        String status = replacedBy != null ? GuiRender.trimToWidth("Über " + replacedBy, bar.x2 - bar.x1 - 6)
                : locked ? "Nur Blossom+" : enabled ? "AN" : "AUS";
        int statusColor = replacedBy != null ? colMuted : locked ? COL_PLUS : 0xFFFFFFFF;
        GuiRender.text(ctx, status, bar.x1 + (bar.x2 - bar.x1 - GuiRender.width(status)) / 2, bar.y1 + 3, statusColor);
    }

    /** The same as a flat row: icon, name and category on the left, star, gear and switch on the right. */
    private void renderRow(GuiGraphics ctx, Module module, int x, int y, int w, int mx, int my, float dt) {
        Box box = new Box(x, y, x + w, y + 26);
        boolean hasSettings = !module.settings().isEmpty(), locked = module.isLocked(), favourite = MenuMemory.isFavourite(module.getName());
        String replacedBy = module.replacedBy();
        Box bar = new Box(x + w - 34, y + 7, x + w - 8, y + 19);
        Box gear = hasSettings ? new Box(bar.x1 - 20, y + 6, bar.x1 - 6, y + 20) : null;
        Box star = new Box(bar.x1 - 36, y + 6, bar.x1 - 22, y + 20);
        tileHits.add(new TileHit(module, box, bar, gear, new Box(0, 0, 0, 0), star));
        if (box.y2 < contentBox.y1 || box.y1 > contentBox.y2) return;

        boolean hovered = box.contains(mx, my) && contentBox.contains(mx, my);
        float hover = animate(hoverAnim, module, hovered ? 1f : 0f, dt), on = animate(toggleAnim, module, module.isEnabled() ? 1f : 0f, dt);
        GuiRender.roundedRect(ctx, box.x1, box.y1, box.x2, box.y2, 8, GuiRender.blend(0x59000000, GuiRender.withAlpha(colAccent, 0x30), hover));
        GuiRender.roundedRect(ctx, x + 4, y + 4, x + 22, y + 22, 6, GuiRender.blend(0xFF29262A, GuiRender.tone(colAccent, 0.62f), on));
        GuiRender.icon(ctx, iconFor(module), x + 8, y + 8, 10, GuiRender.blend(colMuted, 0xFFFFFFFF, Math.max(on, hover * 0.7f)));
        String name = pretty(module.getName());
        GuiRender.text(ctx, name, x + 29, y + 9, colText);
        int subX = x + 29 + GuiRender.width(name) + 8;
        String sub = replacedBy != null ? "Über " + replacedBy : module.isPlusOnly() ? "Blossom+" : German.of(module.getCategory().getDisplayName());
        GuiRender.scaledText(ctx, GuiRender.trimToWidth(sub, Math.max(0, Math.round((star.x1 - 6 - subX) / 0.85f))), subX, y + 10, 0.85f, module.isPlusOnly() ? COL_PLUS : colMuted);
        if (hovered || favourite) drawIcon(ctx, ICON_STAR, star.x1 + 3, star.y1 + 3, favourite ? COL_PLUS : star.contains(mx, my) ? colText : colMuted, 1);
        if (gear != null) drawIcon(ctx, ICON_GEAR, gear.x1 + 3, gear.y1 + 3, hovered && gear.contains(mx, my) ? colText : colMuted, 1);
        if (locked) drawIcon(ctx, ICON_LOCK, bar.x1 + 9, bar.y1 + 2, COL_PLUS, 1);
        else GuiRender.switchPill(ctx, bar.x1, bar.y1, bar.x2, bar.y2, replacedBy != null ? 0f : on, COL_ON);
    }

    // ---------------------------------------------------------------- settings view

    private void renderSettings(GuiGraphics ctx, int px, int py, int pw, int ph, int mx, int my, float dt) {
        tabs.clear();
        tileHits.clear();
        rowHits.clear();
        searchBox = gridBox = listBox = null;
        Module module = openModule;

        // Header: back, name, toggle, close
        backBox = new Box(px + 8, py + 8, px + 26, py + 26);
        boolean backHover = backBox.contains(mx, my);
        roundButton(ctx, backBox, backHover, 0x1FFFFFFF);
        drawIcon(ctx, ICON_BACK, backBox.x1 + 5, backBox.y1 + 5, backHover ? colText : colMuted, 1);
        GuiRender.circle(ctx, px + 42, py + 17, 9, GuiRender.withAlpha(colAccent, 0x26));
        drawIcon(ctx, iconFor(module), px + 38, py + 13, colAccent == 0xFFFFFFFF ? colText : colAccent, 1);
        GuiRender.heading(ctx, pretty(module.getName()), px + 56, py + 11, 1.15f, colText);

        renderCloseButton(ctx, px, py, pw, mx, my);
        bigToggleBox = new Box(closeBox.x1 - 40, py + 11, closeBox.x1 - 10, py + 23);
        String replacedBy = module.replacedBy();
        if (replacedBy != null) {
            // Off and greyed out: another mod does the job, the switch can't turn it on.
            GuiRender.switchPill(ctx, bigToggleBox.x1, bigToggleBox.y1, bigToggleBox.x2, bigToggleBox.y2, 0f, colMuted);
            GuiRender.roundedRect(ctx, bigToggleBox.x1, bigToggleBox.y1, bigToggleBox.x2, bigToggleBox.y2, 6, 0x66000000);
        } else {
            drawSwitch(ctx, bigToggleBox, animate(toggleAnim, module, module.isEnabled() ? 1f : 0f, dt));
        }
        ctx.fill(px + 10, py + DETAIL_H, px + pw - 10, py + DETAIL_H + 1, 0x10FFFFFF);

        // Right: live preview and description
        int split = px + Math.round(pw * 0.56f);
        int previewX1 = split + 8, previewX2 = px + pw - PAD;
        int previewY1 = py + DETAIL_H + PAD, previewY2 = previewY1 + Math.min(150, (ph - DETAIL_H) / 2 + 20);
        renderPreview(ctx, module, previewX1, previewY1, previewX2, previewY2);
        List<String> desc = wrap(module.getDescription(), previewX2 - previewX1, 4);
        for (int i = 0; i < desc.size(); i++) {
            GuiRender.text(ctx, desc.get(i), previewX1, previewY2 + 8 + i * 10, colMuted);
        }
        if (replacedBy != null) {
            List<String> note = wrap(replacedBy + " ist installiert und übernimmt das schon. " + pretty(module.getName())
                    + " bleibt deshalb aus, damit die Arbeit nicht doppelt läuft. Deine Einstellungen bleiben gespeichert"
                    + " und gelten wieder, sobald " + replacedBy + " entfernt ist.", previewX2 - previewX1, 6);
            int noteY = previewY2 + 14 + desc.size() * 10;
            for (int i = 0; i < note.size(); i++) {
                GuiRender.text(ctx, note.get(i), previewX1, noteY + i * 10, COL_PLUS);
            }
        }

        // Left: settings list
        contentBox = new Box(px, py + DETAIL_H + 1, split, py + ph);
        ctx.enableScissor(contentBox.x1, contentBox.y1, contentBox.x2, contentBox.y2 - 1);
        int rowX = px + PAD;
        int rowW = split - px - PAD - 4;
        int top = contentBox.y1 + PAD - Math.round(scroll);

        moduleKeyBox = drawKeyRow(ctx, module.getKeybind(), capturingModuleKey && captureTileModule == null, rowX, top, rowW, mx, my);
        top += ROW_H + 6;

        List<Setting<?>> settings = module.settings().stream().filter(st -> !st.isHidden()).toList();
        if (!settings.isEmpty()) {
            GuiRender.card(ctx, rowX, top, rowX + rowW, top + settings.size() * ROW_H, 10, 0f, 0);
        }
        for (int i = 0; i < settings.size(); i++) {
            renderSettingRow(ctx, settings.get(i), rowX, top + i * ROW_H, rowW, i > 0, mx, my, dt);
        }
        top += settings.size() * ROW_H + 8;

        resetBox = new Box(rowX, top, rowX + GuiRender.width("Zurücksetzen") + 16, top + 16);
        boolean resetHover = resetBox.contains(mx, my) && contentBox.contains(mx, my);
        GuiRender.pill(ctx, resetBox.x1, resetBox.y1, resetBox.x2, resetBox.y2, resetHover ? GuiRender.withAlpha(COL_DANGER, 0x2A) : 0x0AFFFFFF);
        GuiRender.pillOutline(ctx, resetBox.x1, resetBox.y1, resetBox.x2, resetBox.y2, resetHover ? GuiRender.withAlpha(COL_DANGER, 0x66) : 0x14FFFFFF);
        GuiRender.text(ctx, "Zurücksetzen", resetBox.x1 + 8, resetBox.y1 + 4, resetHover ? COL_DANGER : colMuted);
        top += 24;

        contentHeight = top + Math.round(scroll) - contentBox.y1;
        ctx.disableScissor();
        renderScrollbar(ctx, split - 4, contentBox.y1 + 4, contentBox.y2 - contentBox.y1 - 8);
        ctx.fill(split, contentBox.y1 + 10, split + 1, contentBox.y2 - 10, 0x10FFFFFF);
    }

    /** A small game scene with what the module does drawn into it. */
    private void renderPreview(GuiGraphics ctx, Module module, int x1, int y1, int x2, int y2) {
        int h = y2 - y1;
        GuiRender.scene(ctx, x1, y1, x2, y2);
        GuiRender.roundedOutline(ctx, x1, y1, x2, y2, 0x26FFFFFF);
        int cx = (x1 + x2) / 2, cy = (y1 + y2) / 2;

        ctx.enableScissor(x1 + 1, y1 + 1, x2 - 1, y2 - 1);
        CrystalHUD hud = CrystalClient.getInstance().getHud();
        if (module instanceof dev.crystal.client.module.hud.PickupLog pickups) {
            hud.drawPickups(ctx, pickups, dev.crystal.client.module.hud.PickupLog.sample(), cx - 45, cy - 26);
        } else if (module instanceof dev.crystal.client.module.render.DamageNumbers numbers) {
            numbers.drawSample(ctx, cx, cy);
        } else if (module instanceof dev.crystal.client.module.render.TargetRing ring) {
            ring.drawSample(ctx, cx, cy);
        } else if (module instanceof dev.crystal.client.module.render.JumpRings rings) {
            rings.drawSample(ctx, cx, cy);
        } else if (module instanceof HudModule hudModule) {
            hud.drawCentered(ctx, hudModule, x1, y1, x2, y2);
        } else if (module instanceof Crosshair crosshair) {
            crosshair.draw(ctx, cx, cy);
        } else if (module instanceof dev.crystal.client.module.render.AttackIndicator attack) {
            // A sword's cooldown, then a moment ready.
            attack.draw(ctx, System.currentTimeMillis() % 1600 / 900f, cx, cy);
            Crosshair crosshair = CrystalClient.getInstance().getModuleManager().get(Crosshair.class);
            if (crosshair != null) crosshair.draw(ctx, cx, cy);
        } else if (module instanceof dev.crystal.client.module.render.HitColor hit) {
            renderHitPreview(ctx, hit, cx, cy);
        } else if (module instanceof dev.crystal.client.module.player.SaturationDisplay saturation) {
            ctx.pose().pushMatrix();
            ctx.pose().translate(cx - 81, cy - 9);
            ctx.pose().scale(2f, 2f);
            FoodBar.sample(ctx, 81, 0, saturation);
            ctx.pose().popMatrix();
        } else if (module instanceof dev.crystal.client.module.misc.ShulkerPreview) {
            ItemStack[] inside = {new ItemStack(Items.END_CRYSTAL, 64), new ItemStack(Items.OBSIDIAN, 64), new ItemStack(Items.TOTEM_OF_UNDYING),
                    new ItemStack(Items.ENDER_PEARL, 16), new ItemStack(Items.GOLDEN_APPLE, 32), new ItemStack(Items.EXPERIENCE_BOTTLE, 64)};
            List<ItemStack> items = new ArrayList<>(java.util.Collections.nCopies(27, ItemStack.EMPTY));
            for (int i = 0; i < 12; i++) items.set(i, inside[i % inside.length]);
            ContainerTooltip sample = new ContainerTooltip(items, 0xFF000000 | colAccent);
            sample.renderImage(font, cx - sample.getWidth(font) / 2, cy - sample.getHeight(font) / 2, 0, 0, ctx);
        } else if (module instanceof ColorSaturation grade) {
            renderGradePreview(ctx, grade, x1, y1, x2, y2);
        } else if (module instanceof dev.crystal.client.module.player.TotemPops totem) {
            totem.drawSample(ctx, x1, y1, x2, y2);
        } else if (module instanceof dev.crystal.client.module.render.FogCustomizer fog) {
            renderFogPreview(ctx, fog, x1, y1, x2, y2);
        } else if (module instanceof dev.crystal.client.module.render.HitMarker marker) {
            Crosshair crosshair = CrystalClient.getInstance().getModuleManager().get(Crosshair.class);
            if (crosshair != null) crosshair.draw(ctx, cx, cy);
            // Three hits, then the kill.
            long at = System.currentTimeMillis() % 3200;
            float age = at % 800 / (at >= 2400 ? 700f : 400f);
            if (age < 1f) marker.draw(ctx, cx, cy, age, at >= 2400);
        } else if (module instanceof BlockOutline outline) {
            int s = 34;
            GuiRender.block(ctx, "grass_block_side", cx - s / 2, cy - s / 2, s, s, s);
            int c = outline.getOutlineColor(), low = outline.getLowerColor();
            int t = Math.max(1, Math.round(outline.getLineWidth() / 2f));
            ctx.fillGradient(cx - s / 2, cy - s / 2, cx + s / 2, cy + s / 2, dev.crystal.client.util.ColorUtil.withAlphaPercent(c, outline.getFill()),
                    dev.crystal.client.util.ColorUtil.withAlphaPercent(low, outline.getFill()));
            ctx.fill(cx - s / 2 - t, cy - s / 2 - t, cx + s / 2 + t, cy - s / 2, c);
            ctx.fill(cx - s / 2 - t, cy + s / 2, cx + s / 2 + t, cy + s / 2 + t, low);
            ctx.fillGradient(cx - s / 2 - t, cy - s / 2, cx - s / 2, cy + s / 2, c, low);
            ctx.fillGradient(cx + s / 2, cy - s / 2, cx + s / 2 + t, cy + s / 2, c, low);
        } else if (module instanceof LowHealthWarning warning) {
            int depth = Math.min(x2 - x1, h) / 5;
            float severity = 0.5f - 0.5f * (float) Math.cos(System.currentTimeMillis() % 6000 / 6000.0 * Math.PI * 2), beat = warning.pulse(severity, false);
            for (int i = 0; i < 8; i++) {
                float f = 1f - i / 8f;
                int c = GuiRender.withAlpha(warning.colorAt(severity), Math.round(190 * beat * warning.getIntensity() * f * f));
                int in = depth * i / 8, next = depth * (i + 1) / 8;
                ctx.fill(x1, y1 + in, x2, y1 + next, c);
                ctx.fill(x1, y2 - next, x2, y2 - in, c);
                ctx.fill(x1 + in, y1 + next, x1 + next, y2 - next, c);
                ctx.fill(x2 - next, y1 + next, x2 - in, y2 - next, c);
            }
            String hearts = "♥ " + Math.round(warning.getThreshold() / 2f) + " Herzen";
            ctx.drawString(font, hearts, cx - GuiRender.width(hearts) / 2, cy - 4, 0xFFFFFFFF, true);
        } else if (module instanceof DurabilityWarning) {
            ItemStack chest = new ItemStack(Items.DIAMOND_CHESTPLATE);
            String text = "Diamantbrustplatte 7%";
            int tw = GuiRender.width(text) + 20;
            GuiRender.roundedRect(ctx, cx - tw / 2 - 5, cy - 11, cx + tw / 2 + 5, cy + 11, 0x99000000);
            GuiRender.roundedOutline(ctx, cx - tw / 2 - 5, cy - 11, cx + tw / 2 + 5, cy + 11, 0xFFC94F49);
            ctx.renderItem(chest, cx - tw / 2, cy - 8);
            ctx.drawString(font, text, cx - tw / 2 + 20, cy - 4, 0xFFE3938E, true);
        } else if (module instanceof Zoom zoom) {
            String factor = String.format(Locale.ROOT, "%.1f×", zoom.getFactor());
            GuiRender.scaledText(ctx, factor, cx - GuiRender.scaledWidth(factor, 2f) / 2, cy - 8, 2f, 0xFFFFFFFF);
            String hint = zoom.isScrollToZoom() ? "Mausrad zoomt weiter" : "Fester Zoom";
            GuiRender.text(ctx, hint, cx - GuiRender.width(hint) / 2, cy + 14, 0xFF1E1E20);
        } else {
            drawIcon(ctx, iconFor(module), cx - 16, cy - 20, module.isEnabled() ? 0xFFFFFFFF : 0xAAFFFFFF, 4);
            String state = module.isEnabled() ? "Aktiv" : "Aus";
            GuiRender.text(ctx, state, cx - GuiRender.width(state) / 2, cy + 18, module.isEnabled() ? colAccent : 0xFF1E1E20);
        }
        ctx.disableScissor();

        GuiRender.pill(ctx, x1 + 5, y1 + 5, x1 + 5 + GuiRender.scaledWidth("Vorschau", 0.75f) + 10, y1 + 15, 0x99000000);
        GuiRender.scaledText(ctx, "Vorschau", x1 + 10, y1 + 7, 0.75f, 0xFFE2E8F0);
    }

    /** Hills fading into the horizon, under the sky the fog comes with. */
    private static void renderFogPreview(GuiGraphics ctx, dev.crystal.client.module.render.FogCustomizer fog, int x1, int y1, int x2, int y2) {
        int horizon = fog.isCustomColor() ? fog.getColor() : 0xFFC0D8FF, sky = fog.isTintSky() ? fog.getSkyColor() : 0xFF78A7FF;
        int ground = y1 + (y2 - y1) * 3 / 5;
        ctx.fillGradient(x1, y1, x2, ground, sky, horizon);
        ctx.fill(x1, ground, x2, y2, horizon);
        for (int row = 0; row < 4; row++) {
            // The nearer the row, the less of the fog is on it.
            float misty = fog.isDisableFog() ? 0f : fog.end(100f) < 100f ? 0.95f - row * 0.18f : 0.8f - row * 0.26f;
            int c = dev.crystal.client.util.ColorUtil.mix(0xFF4E8A3C, horizon, Math.max(0f, misty)), step = 6 + row * 3;
            for (int x = x1; x < x2; x += step) {
                int top = ground - 7 + row * 9 - (int) Math.round(Math.sin(x * (0.075 - row * 0.012) + row * 2.1) * (6 - row));
                ctx.fill(x, top, Math.min(x + step, x2), y2, c);
            }
        }
    }

    /** A player who is hit every second or so, for as long as the game flashes one. */
    private static void renderHitPreview(GuiGraphics ctx, dev.crystal.client.module.render.HitColor hit, int cx, int cy) {
        boolean hurt = System.currentTimeMillis() % 1200 < 500;
        int skin = 0xFFE0B090, hair = 0xFF5A3A28, eyes = 0xFF352A45, shirt = 0xFFD85C9A, legs = 0xFF434A78;
        int[][] parts = {
                {-8, -32, 8, -16, skin}, {-8, -32, 8, -27, hair}, {-5, -25, -2, -22, eyes}, {2, -25, 5, -22, eyes},
                {-8, -16, 8, 8, shirt}, {-16, -16, -8, 8, skin}, {8, -16, 16, 8, skin}, {-8, 8, 0, 32, legs}, {0, 8, 8, 32, legs}};
        for (int[] p : parts) ctx.fill(cx + p[0], cy + p[1], cx + p[2], cy + p[3], hurt ? hit.tint(p[4]) : p[4]);
    }

    /** The same little landscape twice: as the game draws it and with the look on it. */
    private void renderGradePreview(GuiGraphics ctx, ColorSaturation grade, int x1, int y1, int x2, int y2) {
        float[] values = grade.values();
        int mid = (x1 + x2) / 2, ground = y1 + (y2 - y1) * 3 / 5, cell = 4;
        for (int x = x1; x < x2; x += cell) {
            for (int y = y1; y < y2; y += cell) {
                // Each half shows the whole landscape, so both have the sun, the trees and the flowers.
                int px = x < mid ? x - x1 : x - mid, w = mid - x1;
                int c = landscape(px, y - y1, w, y2 - y1, ground - y1);
                if (x >= mid) {
                    float dx = (px - w / 2f) / (w / 2f), dy = (y - (y1 + y2) / 2f) / ((y2 - y1) / 2f);
                    c = ColorSaturation.grade(c, values, (float) Math.sqrt((dx * dx + dy * dy) / 2f));
                }
                ctx.fill(x, y, Math.min(x + cell, x < mid ? mid : x2), Math.min(y + cell, y2), c);
            }
        }
        ctx.fill(mid, y1, mid + 1, y2, 0xCCFFFFFF);
        ctx.drawString(font, "Vorher", x1 + 8, y2 - 13, 0xFFFFFFFF, true);
        ctx.drawString(font, "Nachher", mid + 8, y2 - 13, 0xFFFFFFFF, true);
    }

    /** One spot of the preview's landscape: sky with a sun, a far ridge, a cherry tree, water and a flower meadow. */
    private static int landscape(int x, int y, int w, int h, int ground) {
        double fx = x / (double) w, sunX = x - w * 0.24, sunY = y - h * 0.3;
        if (sunX * sunX + sunY * sunY < h * h * 0.006) return 0xFFFFF3B8;
        int treeX = (int) (w * 0.7), crown = ground - h / 5;
        double tx = (x - treeX) / (w * 0.17), ty = (y - crown) / (h * 0.16);
        int speck = (x / 4 * 7 + y / 4 * 13) % 11;
        if (tx * tx + ty * ty < 1) return speck < 3 ? 0xFFF7C6DC : speck < 6 ? 0xFFD985B0 : 0xFFEBA3C8;
        if (Math.abs(x - treeX) < 4 && y >= crown && y < ground + 6) return 0xFF5A3A2E;
        if (y < ground - 4 - Math.sin(fx * 9) * h * 0.05 - h * 0.04) return dev.crystal.client.util.ColorUtil.mix(0xFF6CA4EE, 0xFFC4DBF7, y / (float) ground);
        if (y < ground) return 0xFF56734F;
        if (y < ground + h * 0.09 && fx < 0.55) return speck < 2 ? 0xFF6F9BEA : 0xFF3C6CD0;
        if (speck == 0) return x / 4 % 2 == 0 ? 0xFFD9423A : 0xFFF0CF45;
        return speck < 5 ? 0xFF5E9B3A : speck < 9 ? 0xFF6DAA45 : 0xFF4C8231;
    }

    private Box drawKeyRow(GuiGraphics ctx, int key, boolean capturing, int x, int y, int w, int mx, int my) {
        GuiRender.card(ctx, x, y, x + w, y + ROW_H, 10, 0f, 0);
        GuiRender.text(ctx, "Tastenbelegung", x + 9, y + 7, colText);
        String value = capturing ? "Taste drücken..." : key == GLFW.GLFW_KEY_UNKNOWN ? "Keine" : keyName(key);
        int vw = GuiRender.width(value) + 14;
        Box chip = new Box(x + w - vw - 6, y + 4, x + w - 6, y + ROW_H - 4);
        boolean hover = chip.contains(mx, my) && contentBox.contains(mx, my);
        GuiRender.pill(ctx, chip.x1, chip.y1, chip.x2, chip.y2, capturing ? GuiRender.withAlpha(colAccent, 0x33) : hover ? 0x16FFFFFF : 0x0AFFFFFF);
        GuiRender.pillOutline(ctx, chip.x1, chip.y1, chip.x2, chip.y2, capturing ? colAccent : 0x16FFFFFF);
        GuiRender.text(ctx, value, chip.x1 + 7, chip.y1 + 4, key == GLFW.GLFW_KEY_UNKNOWN && !capturing ? colMuted : colText);
        return chip;
    }

    private void renderSettingRow(GuiGraphics ctx, Setting<?> setting, int x, int y, int w, boolean divider, int mx, int my, float dt) {
        if (divider) ctx.fill(x + 10, y, x + w - 10, y + 1, 0x0DFFFFFF);
        String name = setting.getName();
        boolean plusOnly = name.endsWith("(Blossom+)");
        if (plusOnly) name = name.substring(0, name.length() - 11).trim();
        // Also locked while another mod does the module's job (ModCompat); the values stay saved.
        boolean locked = plusOnly && !CrystalProfile.hasPerks() || openModule != null && openModule.replacedBy() != null;

        int controlW = Math.min(120, w / 2 - 4);
        String shownName = GuiRender.trimToWidth(German.of(name), w - controlW - (plusOnly ? 58 : 20));
        GuiRender.text(ctx, shownName, x + 9, y + 7, locked ? colMuted : colText);
        if (plusOnly) {
            int tx = x + 14 + GuiRender.width(shownName);
            GuiRender.pill(ctx, tx, y + 6, tx + 38, y + 16, GuiRender.withAlpha(COL_PLUS, 0x26));
            if (locked) drawIcon(ctx, ICON_LOCK, tx + 2, y + 7, COL_PLUS, 1);
            GuiRender.scaledText(ctx, "Blossom+", tx + (locked ? 10 : 5), y + 9, 0.75f, COL_PLUS);
        }

        Box control = new Box(x + w - controlW - 8, y + 4, x + w - 8, y + ROW_H - 4);
        rowHits.add(new RowHit(setting, new Box(x, y, x + w, y + ROW_H), control, locked));
        boolean hover = control.contains(mx, my) && contentBox.contains(mx, my);
        int alpha = locked ? 0x70 : 0xFF;

        switch (setting.getType()) {
            case BOOLEAN -> drawSwitch(ctx, new Box(control.x2 - 26, y + 6, control.x2, y + ROW_H - 6),
                    animate(toggleAnim, setting, ((BooleanSetting) setting).getValue() ? 1f : 0f, dt));
            case SLIDER -> {
                SliderSetting s = (SliderSetting) setting;
                String value = s.getDisplayValue();
                int valueW = Math.max(26, GuiRender.width(value) + 8);
                int t1 = control.x1, t2 = control.x2 - valueW - 5;
                float fraction = (s.getValue() - s.getMin()) / Math.max(0.0001f, s.getMax() - s.getMin());
                int cy = y + ROW_H / 2;
                GuiRender.pill(ctx, t1, cy - 2, t2, cy + 2, GuiRender.withAlpha(0x1FFFFFFF, Math.round(0x1F * alpha / 255f)));
                int fill = t1 + Math.round((t2 - t1) * Math.max(0f, Math.min(1f, fraction)));
                if (fill > t1 + 3) GuiRender.pill(ctx, t1, cy - 2, fill, cy + 2, GuiRender.withAlpha(colAccent, alpha));
                boolean active = draggingSlider == s || hover;
                int knob = active ? 5 : 4;
                GuiRender.circle(ctx, fill, cy + 1, knob, 0x55000000);
                GuiRender.circle(ctx, fill, cy, knob, GuiRender.withAlpha(0xFFFFFFFF, alpha));
                GuiRender.pill(ctx, t2 + 5, y + 4, control.x2, y + ROW_H - 4, 0x0DFFFFFF);
                GuiRender.pillOutline(ctx, t2 + 5, y + 4, control.x2, y + ROW_H - 4, 0x14FFFFFF);
                GuiRender.text(ctx, value, t2 + 5 + (valueW - GuiRender.width(value)) / 2, y + 7, GuiRender.withAlpha(colText, alpha));
            }
            case ENUM -> {
                if (CrystalMenu.isAccentSetting(setting)) {
                    drawAccentSwatches(ctx, (EnumSetting) setting, control, y);
                    break;
                }
                String value = GuiRender.trimToWidth(German.of(stripPlus(((EnumSetting) setting).getValue())), controlW - 26);
                GuiRender.pill(ctx, control.x1, control.y1, control.x2, control.y2, hover ? 0x16FFFFFF : 0x0AFFFFFF);
                GuiRender.pillOutline(ctx, control.x1, control.y1, control.x2, control.y2, hover ? 0x2AFFFFFF : 0x14FFFFFF);
                drawIcon(ctx, ICON_LEFT, control.x1 + 3, control.y1 + 4, GuiRender.withAlpha(colAccent, alpha), 1);
                drawIcon(ctx, ICON_RIGHT, control.x2 - 11, control.y1 + 4, GuiRender.withAlpha(colAccent, alpha), 1);
                GuiRender.text(ctx, value, control.x1 + (controlW - GuiRender.width(value)) / 2, y + 7, GuiRender.withAlpha(colText, alpha));
            }
            case COLOR -> {
                ColorSetting c = (ColorSetting) setting;
                int[] palette = ColorSetting.PALETTE;
                int size = 9, gap = 3;
                int count = Math.min(palette.length, (controlW + gap) / (size + gap));
                int sx = control.x2 - count * (size + gap) + gap;
                for (int i = 0; i < count; i++) {
                    int bx = sx + i * (size + gap);
                    GuiRender.roundedRect(ctx, bx, y + 7, bx + size, y + 7 + size, GuiRender.withAlpha(palette[i], alpha));
                    if ((palette[i] & 0xFFFFFF) == (c.getValue() & 0xFFFFFF)) GuiRender.roundedOutline(ctx, bx - 2, y + 5, bx + size + 2, y + 9 + size, 0xFFFFFFFF);
                }
            }
            case KEYBIND -> {
                boolean capturing = setting == capturingSetting;
                String value = capturing ? "Taste..." : setting.getDisplayValue();
                int vw = GuiRender.width(value) + 12;
                GuiRender.pill(ctx, control.x2 - vw, control.y1, control.x2, control.y2, capturing ? GuiRender.withAlpha(colAccent, 0x33) : 0x0DFFFFFF);
                GuiRender.pillOutline(ctx, control.x2 - vw, control.y1, control.x2, control.y2, capturing ? colAccent : 0x14FFFFFF);
                GuiRender.text(ctx, value, control.x2 - vw + 6, y + 7, colText);
            }
            case ACTION -> {
                String label = setting.getDisplayValue();
                int bw = Math.min(controlW, GuiRender.width(label) + 16);
                GuiRender.pill(ctx, control.x2 - bw, control.y1, control.x2, control.y2, hover ? colAccent : GuiRender.withAlpha(colAccent, 0x33));
                GuiRender.text(ctx, GuiRender.trimToWidth(label, bw - 8), control.x2 - bw + 8, y + 7, hover ? GuiRender.onAccent(colAccent) : colText);
            }
            case TEXT -> {
                boolean editing = setting == editingText;
                String shown = editing ? textBuffer + (System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "") : setting.getDisplayValue();
                GuiRender.roundedRect(ctx, control.x1, control.y1, control.x2, control.y2, 6, 0x40000000);
                GuiRender.roundedOutline(ctx, control.x1, control.y1, control.x2, control.y2, 6, editing ? colAccent : 0x1AFFFFFF);
                String text = shown.isEmpty() && !editing ? "Klicken" : GuiRender.trimToWidth(shown, controlW - 10);
                GuiRender.text(ctx, text, control.x1 + 5, y + 7, shown.isEmpty() && !editing ? colMuted : colText);
            }
        }
    }

    // Accent swatches: one dot per colour, the launcher option as a ring in the
    // launcher's own accent. Shares its geometry with the click code below.
    private static final int SWATCH = 9, SWATCH_GAP = 3;

    private int swatchStart(EnumSetting setting, Box control) {
        return control.x2 - setting.getOptions().size() * (SWATCH + SWATCH_GAP) + SWATCH_GAP;
    }

    private void drawAccentSwatches(GuiGraphics ctx, EnumSetting setting, Box control, int y) {
        List<String> options = setting.getOptions();
        int sx = swatchStart(setting, control);
        int launcher = CrystalClient.getInstance().getThemeManager().getLauncherAccent();
        for (int i = 0; i < options.size(); i++) {
            int bx = sx + i * (SWATCH + SWATCH_GAP);
            Integer color = CrystalMenu.accentColor(options.get(i));
            if (color == null) {
                GuiRender.roundedOutline(ctx, bx, y + 7, bx + SWATCH, y + 7 + SWATCH, launcher);
                ctx.fill(bx + 3, y + 10, bx + SWATCH - 3, y + 4 + SWATCH, launcher);
            } else {
                GuiRender.roundedRect(ctx, bx, y + 7, bx + SWATCH, y + 7 + SWATCH, color);
            }
            if (options.get(i).equals(setting.getValue())) {
                GuiRender.roundedOutline(ctx, bx - 2, y + 5, bx + SWATCH + 2, y + 9 + SWATCH, 0xFFFFFFFF);
            }
        }
    }

    private void drawSwitch(GuiGraphics ctx, Box box, float on) {
        GuiRender.switchPill(ctx, box.x1, box.y1, box.x2, box.y2, on, colAccent);
    }

    private void renderScrollbar(GuiGraphics ctx, int x, int y, int h) {
        int max = maxScroll();
        if (max <= 0) return;
        int visible = contentBox.y2 - contentBox.y1;
        int thumb = Math.max(18, h * visible / Math.max(1, contentHeight));
        int ty = y + Math.round((h - thumb) * (scroll / max));
        GuiRender.pill(ctx, x, ty, x + 3, ty + thumb, 0x33FFFFFF);
    }

    private int maxScroll() {
        if (contentBox == null) return 0;
        return Math.max(0, contentHeight - (contentBox.y2 - contentBox.y1));
    }

    // ================================================================ data

    private static java.util.stream.Stream<Module> allModules() {
        return CrystalClient.getInstance().getModuleManager().getModules().stream().filter(m -> !(m.isOwnerOnly() && m.isLocked()));
    }

    private static boolean inTab(Module m, int mode, ModuleCategory category) {
        return switch (mode) {
            case MODE_ACTIVE -> m.isEnabled();
            case MODE_FAVOURITES -> MenuMemory.isFavourite(m.getName());
            case MODE_RECENT -> MenuMemory.recentIndex(m.getName()) >= 0;
            default -> category == null || m.getCategory() == category;
        };
    }

    private List<Module> visibleModules() {
        String query = search.toString().trim().toLowerCase(Locale.ROOT);
        List<Module> result = new ArrayList<>();
        for (Module m : allModules().toList()) {
            if (!query.isEmpty()) {
                if (m.getName().toLowerCase(Locale.ROOT).contains(query)
                        || pretty(m.getName()).toLowerCase(Locale.ROOT).contains(query)
                        || m.getDescription().toLowerCase(Locale.ROOT).contains(query)) result.add(m);
            } else if (inTab(m, listMode, category)) {
                result.add(m);
            }
        }
        // The last used list keeps its order, newest first; everything else is alphabetical.
        if (listMode == MODE_RECENT && query.isEmpty()) {
            result.sort(java.util.Comparator.comparingInt(m -> MenuMemory.recentIndex(m.getName())));
        } else {
            result.sort((a, b) -> pretty(a.getName()).compareToIgnoreCase(pretty(b.getName())));
        }
        return result;
    }

    /** "CustomMainMenu" -> "Custom Main Menu"; "FPS" stays "FPS". */
    private static String pretty(String name) {
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < name.length(); i++) {
            char c = name.charAt(i);
            boolean boundary = i > 0 && Character.isUpperCase(c)
                    && (Character.isLowerCase(name.charAt(i - 1))
                        || (i + 1 < name.length() && Character.isLowerCase(name.charAt(i + 1)) && Character.isUpperCase(name.charAt(i - 1))));
            if (boundary) out.append(' ');
            out.append(c);
        }
        return out.toString();
    }

    private static String stripPlus(String value) {
        return value.endsWith("(Blossom+)") ? value.substring(0, value.length() - 11).trim() + " +" : value;
    }

    private List<String> wrap(String text, int maxWidth, int maxLines) {
        List<String> lines = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        for (String word : text.split(" ")) {
            String candidate = line.length() == 0 ? word : line + " " + word;
            if (GuiRender.width(candidate) <= maxWidth) {
                line.setLength(0);
                line.append(candidate);
            } else {
                if (line.length() > 0) lines.add(line.toString());
                if (lines.size() == maxLines) return lines;
                line.setLength(0);
                line.append(word);
            }
        }
        if (line.length() > 0 && lines.size() < maxLines) lines.add(line.toString());
        return lines;
    }

    private String keyName(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return "Keine";
        String name = GLFW.glfwGetKeyName(key, 0);
        if (name != null) return name.toUpperCase(Locale.ROOT);
        return switch (key) {
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "R-SHIFT";
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "L-SHIFT";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "L-STRG";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "R-STRG";
            case GLFW.GLFW_KEY_LEFT_ALT -> "L-ALT";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "R-ALT";
            case GLFW.GLFW_KEY_SPACE -> "LEER";
            case GLFW.GLFW_KEY_TAB -> "TAB";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "CAPS";
            default -> key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25 ? "F" + (key - GLFW.GLFW_KEY_F1 + 1) : "#" + key;
        };
    }

    private static float ease(float t) {
        float inv = 1f - t;
        return 1f - inv * inv * inv;
    }

    private static float animate(Map<Object, Float> store, Object key, float target, float dt) {
        float current = store.getOrDefault(key, target);
        float next = GuiRender.approach(current, target, dt, 16f);
        store.put(key, next);
        return next;
    }

    // ================================================================ icons (textures/gui/icon)

    private static final String ICON_LEFT = "chevron_left";
    private static final String ICON_RIGHT = "chevron_right";
    private static final String ICON_STAR = "star";

    private static final String I_CROSSHAIR = "crosshair";
    private static final String I_ZOOM = "zoom_in";
    private static final String I_EYE = "eye";
    private static final String I_CLOCK = "clock";
    private static final String I_HEART = "heart";
    private static final String I_SHIELD = "shield";
    private static final String I_KEYS = "keyboard";
    private static final String I_SWORD = "swords";
    private static final String I_CHAT = "message_square";
    private static final String I_GLOBE = "globe";
    private static final String I_SUN = "sun";
    private static final String I_STAR = "sparkles";
    private static final String I_PIN = "map_pin";
    private static final String I_SPEED = "chevrons_right";
    private static final String I_CHART = "bar_chart_3";
    private static final String I_CAPE = "shirt";
    private static final String I_IMAGE = "image";
    private static final String I_SOUND = "volume_2";
    private static final String I_COMPASS = "compass";
    private static final String I_BULB = "lightbulb";
    private static final String I_BLOCK = "box";
    private static final String I_MOVE = "move";
    private static final String I_DOTS = "ellipsis";

    static String iconFor(Module module) {
        String n = module.getName().toLowerCase(Locale.ROOT);
        if (n.contains("crosshair") || n.contains("arrow")) return I_CROSSHAIR;
        if (n.equals("attackindicator")) return I_SWORD;
        if (n.contains("memory")) return "layers";
        if (n.contains("shulker")) return I_BLOCK;
        if (n.equals("minecrafthud") || n.equals("helditem")) return I_MOVE;
        if (n.contains("disconnect")) return "arrow_left";
        if (n.contains("potcounter") || n.equals("trail")) return I_STAR;
        if (n.equals("damagenumbers")) return I_SWORD;
        if (n.contains("zoom") || n.contains("fov")) return I_ZOOM;
        if (n.contains("freelook") || n.contains("snaplook") || n.contains("perspective") || n.contains("waila") || n.contains("teamview")) return I_EYE;
        if (n.contains("clock") || n.contains("time") || n.contains("stopwatch") || n.contains("playtime") || n.contains("day") || n.contains("cooldown") || n.contains("tnt")) return I_CLOCK;
        if (n.contains("health") || n.contains("saturation") || n.contains("respawn") || n.contains("hit")) return I_HEART;
        if (n.contains("armor") || n.contains("durability")) return I_SHIELD;
        if (n.contains("keystroke") || n.contains("hotkey") || n.contains("cps")) return I_KEYS;
        if (n.contains("pvp") || n.contains("combo") || n.contains("reach") || n.contains("target") || n.contains("bedwars") || n.contains("autotool")) return I_SWORD;
        if (n.contains("chat") || n.contains("title") || n.contains("actionbar") || n.contains("nick") || n.contains("name")) return I_CHAT;
        if (n.contains("ping") || n.contains("server") || n.contains("reconnect") || n.contains("hypixel") || n.contains("quickplay") || n.contains("player") && n.contains("count") || n.contains("mumble") || n.contains("tab")) return I_GLOBE;
        if (n.contains("light") || n.contains("weather") || n.contains("fog") || n.contains("blur") || n.contains("bright")) return I_SUN;
        if (n.contains("color") || n.contains("glint") || n.contains("particle") || n.contains("shiny") || n.contains("chroma") || n.contains("menu")) return I_STAR;
        if (n.contains("waypoint") || n.contains("coord") || n.contains("biome")) return I_PIN;
        if (n.contains("sprint") || n.contains("speed") || n.contains("momentum") || n.contains("jump") || n.contains("sneak")) return I_SPEED;
        if (n.contains("skin") || n.contains("3d")) return ICON_PERSON;
        if (n.contains("fps") || n.contains("memory") || n.contains("performance") || n.contains("counter") || n.contains("tracker")) return I_CHART;
        if (n.contains("cape")) return I_CAPE;
        if (n.contains("screenshot") || n.contains("pack") || n.contains("2d") || n.contains("replay")) return I_IMAGE;
        if (n.contains("sound")) return I_SOUND;
        if (n.contains("direction") || n.contains("compass")) return I_COMPASS;
        if (n.contains("outline") || n.contains("hitbox") || n.contains("chunk") || n.contains("worldedit") || n.contains("block")) return I_BLOCK;
        if (n.contains("physics") || n.contains("motion") || n.contains("scroll") || n.contains("inventory")) return I_MOVE;
        if (n.contains("scoreboard") || n.contains("boss") || n.contains("potion")) return I_BULB;
        return switch (module.getCategory()) {
            case PLAYER -> ICON_PERSON;
            case MOVEMENT -> I_SPEED;
            case RENDER -> I_EYE;
            case HUD -> I_CHART;
            case MISC -> I_DOTS;
        };
    }

    // ================================================================ input

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double[] p = toPanel(click.x(), click.y());
        double mx = p[0], my = p[1];
        boolean right = click.button() == GLFW.GLFW_MOUSE_BUTTON_RIGHT;

        if (!insideWindow(mx, my)) {
            onClose();
            return true;
        }

        if (editingText != null) commitText();
        capturingModuleKey = false;
        captureTileModule = null;
        capturingSetting = null;

        if (closeBox != null && closeBox.contains(mx, my)) { onClose(); return true; }
        if (clickRail(mx, my)) return true;
        if (gridBox != null && (gridBox.contains(mx, my) || listBox.contains(mx, my))) {
            MenuMemory.setRows(listBox.contains(mx, my));
            scroll = scrollTarget = 0;
            return true;
        }

        boolean inSearch = searchBox != null && searchBox.contains(mx, my);
        searchFocused = inSearch;
        if (inSearch) return true;

        for (Tab tab : tabs) {
            if (tab.box.contains(mx, my)) {
                listMode = tab.mode;
                category = tab.mode == MODE_CATEGORY ? tab.category : null;
                search.setLength(0);
                scroll = scrollTarget = 0;
                return true;
            }
        }

        if (openModule != null) return clickSettings(mx, my, right);
        if (contentBox == null || !contentBox.contains(mx, my)) return true;

        for (TileHit tile : tileHits) {
            if (!tile.box.contains(mx, my)) continue;
            if (tile.star.contains(mx, my)) {
                MenuMemory.toggleFavourite(tile.module.getName());
                return true;
            }
            MenuMemory.used(tile.module.getName());
            boolean hasSettings = !tile.module.settings().isEmpty();
            if (tile.gear != null && tile.gear.contains(mx, my) || (right && hasSettings)) {
                openSettingsFor(tile.module);
            } else if (tile.bar.contains(mx, my)) {
                tile.module.toggle();
            } else if (tile.module.getKeybind() != GLFW.GLFW_KEY_UNKNOWN && tile.key.contains(mx, my)) {
                capturingModuleKey = true;
                captureTileModule = tile.module;
            } else if (hasSettings) {
                // Clicking the tile itself opens its settings with the preview; the bar toggles.
                openSettingsFor(tile.module);
            } else {
                tile.module.toggle();
            }
            return true;
        }
        return true;
    }

    private boolean clickSettings(double mx, double my, boolean right) {
        Module module = openModule;
        if (backBox != null && backBox.contains(mx, my)) {
            openModule = null;
            scroll = scrollTarget = 0;
            return true;
        }
        if (bigToggleBox != null && bigToggleBox.contains(mx, my)) { module.toggle(); return true; }
        if (contentBox == null || !contentBox.contains(mx, my)) return true;

        if (moduleKeyBox != null && moduleKeyBox.contains(mx, my)) {
            capturingModuleKey = true;
            captureTileModule = null;
            return true;
        }
        if (resetBox != null && resetBox.contains(mx, my)) {
            CrystalClient.getInstance().getConfigManager().resetModule(module);
            return true;
        }

        for (RowHit row : rowHits) {
            if (!row.box.contains(mx, my)) continue;
            if (row.locked) return true;
            Setting<?> setting = row.setting;
            Box c = row.control;
            switch (setting.getType()) {
                case BOOLEAN -> ((BooleanSetting) setting).toggle();
                case SLIDER -> {
                    if (!c.contains(mx, my)) return true;
                    SliderSetting s = (SliderSetting) setting;
                    int valueW = Math.max(26, GuiRender.width(s.getDisplayValue()) + 8);
                    dragX = c.x1;
                    dragW = c.x2 - valueW - 5 - c.x1;
                    draggingSlider = s;
                    applySlider(mx);
                }
                case ENUM -> {
                    EnumSetting e = (EnumSetting) setting;
                    if (CrystalMenu.isAccentSetting(e)) {
                        int index = (int) Math.floor((mx - swatchStart(e, c)) / (SWATCH + SWATCH_GAP));
                        if (index >= 0 && index < e.getOptions().size()) e.setValue(e.getOptions().get(index));
                        return true;
                    }
                    if (right || mx < c.x1 + (c.x2 - c.x1) / 3.0) e.previous(); else e.next();
                }
                case COLOR -> {
                    ColorSetting color = (ColorSetting) setting;
                    int[] palette = ColorSetting.PALETTE;
                    int size = 9, gap = 3;
                    int count = Math.min(palette.length, (c.x2 - c.x1 + gap) / (size + gap));
                    int sx = c.x2 - count * (size + gap) + gap;
                    int index = (int) Math.floor((mx - sx) / (size + gap));
                    if (index >= 0 && index < count) color.setValue(palette[index]);
                    else if (right) color.cyclePrevious();
                    else color.cycleNext();
                }
                case KEYBIND -> capturingSetting = (KeybindSetting) setting;
                case ACTION -> ((dev.crystal.client.module.ButtonSetting) setting).press();
                case TEXT -> {
                    editingText = (TextSetting) setting;
                    textBuffer = new StringBuilder(editingText.getValue());
                }
            }
            return true;
        }
        return true;
    }

    private void applySlider(double mx) {
        if (draggingSlider == null || dragW <= 0) return;
        float fraction = (float) Math.max(0, Math.min(1, (mx - dragX) / dragW));
        float raw = draggingSlider.getMin() + fraction * (draggingSlider.getMax() - draggingSlider.getMin());
        float step = draggingSlider.getStep();
        draggingSlider.setValue(Math.round(raw / step) * step);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent click, double deltaX, double deltaY) {
        if (draggingSlider != null) {
            applySlider(toPanel(click.x(), click.y())[0]);
            return true;
        }
        return super.mouseDragged(click, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent click) {
        draggingSlider = null;
        return super.mouseReleased(click);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        double[] p = toPanel(mouseX, mouseY);
        if (contentBox != null && contentBox.contains(p[0], p[1])) {
            scrollTarget = Math.max(0, Math.min(maxScroll(), scrollTarget - (float) verticalAmount * 24f));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    private void commitText() {
        if (editingText == null) return;
        editingText.setValue(textBuffer.toString());
        editingText = null;
        textBuffer = null;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (!input.isAllowedChatCharacter()) return super.charTyped(input);
        char chr = (char) input.codepoint();
        if (chr < 32) return true;
        if (editingText != null) {
            if (textBuffer.length() < editingText.getMaxLength()) textBuffer.append(chr);
            return true;
        }
        // Typing anywhere in the tile list starts a search, no click on the field needed.
        if (!searchFocused && openModule == null && capturingSetting == null && !capturingModuleKey && chr != ' ') searchFocused = true;
        if (searchFocused) {
            search.append(chr);
            openModule = null;
            scroll = scrollTarget = 0;
            return true;
        }
        return super.charTyped(input);
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();

        if (capturingModuleKey) {
            Module target = captureTileModule != null ? captureTileModule : openModule;
            if (target != null) target.setKeybind(key == GLFW.GLFW_KEY_ESCAPE ? GLFW.GLFW_KEY_UNKNOWN : key);
            capturingModuleKey = false;
            captureTileModule = null;
            return true;
        }
        if (capturingSetting != null) {
            capturingSetting.setValue(key == GLFW.GLFW_KEY_ESCAPE ? GLFW.GLFW_KEY_UNKNOWN : key);
            capturingSetting = null;
            return true;
        }
        if (editingText != null) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) commitText();
            else if (key == GLFW.GLFW_KEY_ESCAPE) { editingText = null; textBuffer = null; }
            else if (key == GLFW.GLFW_KEY_BACKSPACE && textBuffer.length() > 0) textBuffer.deleteCharAt(textBuffer.length() - 1);
            return true;
        }
        if (searchFocused) {
            if (key == GLFW.GLFW_KEY_BACKSPACE && search.length() > 0) {
                search.deleteCharAt(search.length() - 1);
                scroll = scrollTarget = 0;
            } else if (key == GLFW.GLFW_KEY_ESCAPE || key == GLFW.GLFW_KEY_ENTER) {
                searchFocused = false;
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_F && input.hasControlDownWithQuirk()) {
            searchFocused = true;
            openModule = null;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && openModule != null) {
            openModule = null;
            scroll = scrollTarget = 0;
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) {
            // Back to the HUD editor, where the menu was opened from.
            minecraft.setScreen(new HudEditorScreen());
            return true;
        }
        if (key == dev.crystal.client.module.misc.CrystalMenu.key()) {
            onClose();
            return true;
        }
        return super.keyPressed(input);
    }

    /** Test hook for the automated screenshot run. */
    public void openSettingsForTest(String moduleName) {
        CrystalClient.getInstance().getModuleManager().getModuleByName(moduleName).ifPresent(this::openSettingsFor);
    }
}
