package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.ColorSetting;
import dev.crystal.client.module.ItemsSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.Setting;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/** Ticks items for a setting: the creative menu's own groups as tabs, a search over all of them, and what is ticked so far. */
public class ItemPickScreen extends PanelScreen {

    private static final int SLOT = 20, FOOT = 26;

    private record Entry(String id, String name, ItemStack stack) {}
    private record Group(String name, ItemStack icon, List<Entry> items) {}

    private final Screen back;
    private final ItemsSetting setting;
    /** The colour that belongs to these items, or null. */
    private final ColorSetting color;
    private final Set<String> chosen;
    private final List<Group> groups = new ArrayList<>();
    private final Map<String, Entry> all = new LinkedHashMap<>();
    private List<Entry> shown = List.of();
    private final List<Box> groupBoxes = new ArrayList<>();
    private Box grid, colorBox, clearBox, doneBox;
    /** 0 is what is ticked, then the groups. */
    private int group = 1, columns = 1;
    private float scroll, scrollTarget;
    private long lastFrame = System.currentTimeMillis();

    public ItemPickScreen(Screen back, Module module, ItemsSetting setting) {
        super(dev.crystal.client.util.Lang.literal("Items auswählen"));
        this.back = back;
        this.setting = setting;
        this.chosen = setting.ids();
        ColorSetting own = null;
        for (Setting<?> s : module.settings()) if (s instanceof ColorSetting c && s.getName().equals("Eigene")) own = c;
        this.color = own;
    }

    @Override int railIndex() { return -1; }

    @Override
    protected void init() {
        if (groups.isEmpty() && minecraft.level != null) {
            CreativeModeTabs.tryRebuildTabContents(minecraft.level.enabledFeatures(), false, minecraft.level.registryAccess());
            for (CreativeModeTab tab : CreativeModeTabs.allTabs()) {
                if (tab.getType() != CreativeModeTab.Type.CATEGORY) continue;
                // Every potion and every book is the same item: one of each is enough.
                Map<String, Entry> items = new LinkedHashMap<>();
                for (ItemStack stack : tab.getDisplayItems()) {
                    String id = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
                    if (items.containsKey(id)) continue;
                    Entry entry = all.computeIfAbsent(id, key -> new Entry(key, new ItemStack(stack.getItem()).getHoverName().getString(), new ItemStack(stack.getItem())));
                    items.put(id, entry);
                }
                if (!items.isEmpty()) groups.add(new Group(tab.getDisplayName().getString(), tab.getIconItem(), List.copyOf(items.values())));
            }
            if (!chosen.isEmpty()) group = 0;
        }
        refresh();
    }

    private void refresh() {
        String words = search.toString().toLowerCase(Locale.ROOT).trim();
        if (!words.isEmpty()) shown = all.values().stream().filter(e -> e.name.toLowerCase(Locale.ROOT).contains(words) || e.id.contains(words.replace(' ', '_'))).toList();
        else if (group == 0) shown = chosen.stream().map(all::get).filter(java.util.Objects::nonNull).toList();
        else shown = group <= groups.size() ? groups.get(group - 1).items : List.of();
        scroll = scrollTarget = 0;
    }

    /** For the test run: how many items and groups there are. */
    public int[] sizes() { return new int[]{all.size(), groups.size()}; }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        long now = System.currentTimeMillis();
        float dt = Math.min(0.1f, (now - lastFrame) / 1000f);
        lastFrame = now;
        double[] p = toPanel(mouseX, mouseY);
        int mx = (int) p[0], my = (int) p[1];
        beginPanel(ctx);
        renderRail(ctx, mx, my);
        boolean looking = search.length() > 0;
        String below = looking ? "Suche in allen Items" : group == 0 ? "Ausgewählt" : group <= groups.size() ? groups.get(group - 1).name : "";
        renderHeader(ctx, "Items auswählen", below, new String[0], null, -1, mx, my, dt);

        int x1 = panelX() + PAD, x2 = panelX() + panelW() - PAD, y = panelY() + 34, bottom = panelY() + panelH();
        // The groups, each with the picture the creative menu gives it.
        groupBoxes.clear();
        int n = groups.size() + 1, step = Math.min(24, (x2 - x1) / n);
        String over = null;
        for (int i = 0; i < n; i++) {
            Box box = new Box(x1 + i * step, y, x1 + i * step + Math.min(22, step), y + 20);
            groupBoxes.add(box);
            boolean hover = box.contains(mx, my), on = !looking && i == group;
            GuiRender.roundedRect(ctx, box.x1, box.y1, box.x2, box.y2, 6, on ? GuiRender.withAlpha(colAccent, 0x59) : hover ? 0x1CFFFFFF : 0x0AFFFFFF);
            if (on) GuiRender.roundedOutline(ctx, box.x1, box.y1, box.x2, box.y2, 6, colAccent);
            int ix = (box.x1 + box.x2) / 2 - 8;
            if (i == 0) drawIcon(ctx, ICON_STAR, ix + 4, box.y1 + 6, on ? colText : colMuted, 1);
            else ctx.renderItem(groups.get(i - 1).icon, ix, box.y1 + 2);
            if (hover) over = i == 0 ? dev.crystal.client.util.Lang.t("Ausgewählt") : groups.get(i - 1).name;
        }

        grid = new Box(x1, y + 26, x2, bottom - FOOT - 4);
        columns = Math.max(1, (grid.x2 - grid.x1 - 6) / SLOT);
        scrollTarget = Mth.clamp(scrollTarget, 0, most());
        scroll = Mth.clamp(GuiRender.approach(scroll, scrollTarget, dt, 18f), 0, most());
        ctx.enableScissor(grid.x1, grid.y1, grid.x2, grid.y2);
        int mark = 0xFF000000 | (color == null ? colAccent : color.getValue());
        for (int i = Math.max(0, (int) (scroll / SLOT) * columns); i < shown.size(); i++) {
            int sx = grid.x1 + i % columns * SLOT, sy = grid.y1 + i / columns * SLOT - Math.round(scroll);
            if (sy > grid.y2) break;
            Entry e = shown.get(i);
            boolean on = chosen.contains(e.id), hover = grid.contains(mx, my) && mx >= sx && mx < sx + SLOT && my >= sy && my < sy + SLOT;
            GuiRender.roundedRect(ctx, sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 4, on ? GuiRender.withAlpha(mark, 0x4D) : hover ? 0x24FFFFFF : 0x0CFFFFFF);
            ctx.renderItem(e.stack, sx + 2, sy + 2);
            if (on) GuiRender.roundedOutline(ctx, sx + 1, sy + 1, sx + SLOT - 1, sy + SLOT - 1, 4, mark);
            if (hover) over = e.name;
        }
        ctx.disableScissor();
        if (most() > 0) {
            int h = grid.y2 - grid.y1, bar = Math.max(14, h * h / (h + (int) most())), at = grid.y1 + Math.round((h - bar) * scroll / most());
            GuiRender.pill(ctx, grid.x2 - 3, at, grid.x2, at + bar, GuiRender.withAlpha(colAccent, 0x99));
        }
        if (shown.isEmpty()) {
            String none = minecraft.level == null ? "Geh erst in eine Welt, dann sind alle Items da" : looking ? "Kein Item gefunden" : "Noch nichts ausgewählt";
            GuiRender.text(ctx, none, (x1 + x2 - GuiRender.width(none)) / 2, (grid.y1 + grid.y2) / 2 - 4, colMuted);
        }

        int fy = bottom - FOOT;
        ctx.fill(x1, fy - 1, x2, fy, 0x12FFFFFF);
        GuiRender.text(ctx, chosen.size() == 1 ? "1 Item" : chosen.size() + " Items", x1, fy + 8, colText);
        doneBox = foot(ctx, "Fertig", x2, fy, true, mx, my);
        clearBox = foot(ctx, "Leeren", doneBox.x1 - 5, fy, false, mx, my);
        colorBox = color == null ? null : foot(ctx, "Farbe", clearBox.x1 - 5, fy, false, mx, my);
        if (colorBox != null) {
            GuiRender.circle(ctx, colorBox.x1 - 9, fy + 12, 6, mark);
            GuiRender.roundedOutline(ctx, colorBox.x1 - 15, fy + 6, colorBox.x1 - 3, fy + 18, 6, 0x59FFFFFF);
        }

        if (over != null) {
            // Item names come translated from the game.
            var name = net.minecraft.network.chat.Component.literal(over);
            int w = GuiRender.width(name) + 12, tx = Math.min(mx + 8, x2 - w), ty = my - 16;
            GuiRender.roundedRect(ctx, tx, ty, tx + w, ty + 15, 5, 0xF4101012);
            GuiRender.roundedOutline(ctx, tx, ty, tx + w, ty + 15, 5, 0x2EFFFFFF);
            GuiRender.text(ctx, name, tx + 6, ty + 4, colText);
        }
        endPanel(ctx);
    }

    private Box foot(GuiGraphics ctx, String label, int right, int y, boolean main, int mx, int my) {
        Box box = new Box(right - GuiRender.width(label) - 18, y + 4, right, y + 20);
        chip(ctx, box, label, main, box.contains(mx, my), colAccent);
        return box;
    }

    private float most() { return grid == null ? 0 : Math.max(0, (shown.size() + columns - 1) / columns * SLOT - (grid.y2 - grid.y1)); }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double[] p = toPanel(click.x(), click.y());
        double mx = p[0], my = p[1];
        searchFocused = searchBox != null && searchBox.contains(mx, my);
        if (searchFocused || grid == null) return true;
        if (!insideWindow(mx, my) || closeBox.contains(mx, my) || doneBox.contains(mx, my)) { onClose(); return true; }
        if (clickRail(mx, my)) { save(); return true; }
        if (colorBox != null && colorBox.contains(mx, my)) { save(); minecraft.setScreen(new ColorPickScreen(this, color)); return true; }
        if (clearBox.contains(mx, my)) {
            chosen.clear();
            if (group == 0) refresh();
            return true;
        }
        for (int i = 0; i < groupBoxes.size(); i++) if (groupBoxes.get(i).contains(mx, my)) {
            group = i;
            search.setLength(0);
            refresh();
            return true;
        }
        if (grid.contains(mx, my)) {
            int column = (int) (mx - grid.x1) / SLOT, i = (int) (my - grid.y1 + Math.round(scroll)) / SLOT * columns + column;
            if (column < columns && i >= 0 && i < shown.size()) {
                String id = shown.get(i).id;
                if (!chosen.remove(id)) chosen.add(id);
                minecraft.getSoundManager().play(net.minecraft.client.resources.sounds.SimpleSoundInstance.forUI(net.minecraft.sounds.SoundEvents.UI_BUTTON_CLICK, 1f));
            }
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scrollTarget = Mth.clamp(scrollTarget - (float) vertical * SLOT * 2, 0, most());
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        char chr = (char) input.codepoint();
        if (!input.isAllowedChatCharacter() || chr < 32 || search.length() == 0 && chr == ' ') return true;
        searchFocused = true;
        if (search.length() < 32) search.append(chr);
        refresh();
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        if (key == GLFW.GLFW_KEY_BACKSPACE && search.length() > 0) {
            search.deleteCharAt(search.length() - 1);
            refresh();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE && search.length() > 0) {
            search.setLength(0);
            searchFocused = false;
            refresh();
            return true;
        }
        if (key == GLFW.GLFW_KEY_ESCAPE) { onClose(); return true; }
        return super.keyPressed(input);
    }

    private void save() {
        setting.setIds(chosen);
        CrystalClient.getInstance().getConfigManager().save();
    }

    @Override
    public void onClose() {
        save();
        minecraft.setScreen(back);
    }
}
