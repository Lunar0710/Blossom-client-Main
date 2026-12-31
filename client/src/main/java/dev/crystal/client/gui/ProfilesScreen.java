package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.config.ConfigManager;
import dev.crystal.client.module.misc.Profiles;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/**
 * The profiles page of the menu: one row per saved profile, a click loads it.
 * Name and server are typed right in the row.
 */
public class ProfilesScreen extends PanelScreen {

    private static final int ROW = 58, GAP = 6, NAME = 1, SERVER = 2;

    private record Profile(int slot, String name, String server, int on, List<String> icons) {}
    private record Row(Profile profile, Box box, Box name, Box server, Box delete) {}

    private final Profiles module = CrystalClient.getInstance().getModuleManager().get(Profiles.class);
    private final List<Profile> profiles = new ArrayList<>();
    private final List<Row> rows = new ArrayList<>();
    private Box newBox, contentBox;
    /** What is being typed: the slot, which of its two texts, and the text so far. */
    private int editSlot = 0, editField = 0;
    private StringBuilder edit = new StringBuilder();
    /** The profile whose cross was clicked once; the second click deletes it. */
    private int deleting = 0;
    private float scroll = 0;

    public ProfilesScreen() {
        super(dev.crystal.client.util.Lang.literal("Profile"));
        read();
    }

    private static ConfigManager config() { return CrystalClient.getInstance().getConfigManager(); }

    private void read() {
        profiles.clear();
        for (int i = 1; i <= Profiles.SLOTS; i++) {
            String name = config().profileName(i);
            if (name != null) profiles.add(new Profile(i, name, config().profileServer(i), config().profileModulesOn(i), icons(i)));
        }
    }

    /** One picture per different icon of the profile's modules, so it can be told apart at a glance. */
    private static List<String> icons(int slot) {
        var seen = new java.util.LinkedHashSet<String>();
        for (String name : config().profileModuleNames(slot)) {
            CrystalClient.getInstance().getModuleManager().getModuleByName(name).ifPresent(m -> seen.add(CrystalClientScreen.iconFor(m)));
        }
        return List.copyOf(seen);
    }

    @Override
    int railIndex() { return 2; }

    @Override
    public void render(GuiGraphics ctx, int mouseX, int mouseY, float delta) {
        beginPanel(ctx);
        double[] p = toPanel(mouseX, mouseY);
        int mx = (int) Math.round(p[0]), my = (int) Math.round(p[1]);
        int px = panelX(), py = panelY(), pw = panelW(), ph = panelH();
        renderRail(ctx, mx, my);
        renderCloseButton(ctx, px, py, pw, mx, my);
        GuiRender.heading(ctx, "Profile", px + PAD, py + 9, 1.2f, colText);
        GuiRender.scaledText(ctx, "Jedes merkt sich alle Module, ihre Einstellungen und dein HUD.", px + PAD, py + 22, 0.85f, colMuted);

        contentBox = new Box(px, py + 40, px + pw, py + ph - 34);
        ctx.enableScissor(contentBox.x1, contentBox.y1, contentBox.x2, contentBox.y2);
        rows.clear();
        int x1 = px + PAD, x2 = px + pw - PAD, y = contentBox.y1 + 2 - Math.round(scroll);
        for (Profile profile : profiles) {
            renderRow(ctx, profile, x1, y, x2, mx, my);
            y += ROW + GAP;
        }
        if (profiles.isEmpty()) {
            GuiRender.text(ctx, "Noch kein Profil.", x1, y + 8, colText);
            GuiRender.text(ctx, "Stell deine Module ein, wie du sie magst, und speichere sie unten", x1, y + 24, colMuted);
            GuiRender.text(ctx, "zum Beispiel als \"PvP\". Dann das Gleiche nochmal für \"Bauen\".", x1, y + 35, colMuted);
        }
        ctx.disableScissor();

        String label = "Neues Profil aus den jetzigen Einstellungen";
        newBox = new Box(x1, py + ph - 28, x1 + GuiRender.width(label) + 20, py + ph - 10);
        if (profiles.size() < Profiles.SLOTS) chip(ctx, newBox, label, true, newBox.contains(mx, my), colAccent);
        else GuiRender.text(ctx, "Alle " + Profiles.SLOTS + " Plätze sind belegt.", x1, newBox.y1 + 5, colMuted);
        endPanel(ctx);
    }

    private void renderRow(GuiGraphics ctx, Profile profile, int x1, int y, int x2, int mx, int my) {
        boolean active = module.active() == profile.slot, inside = contentBox.contains(mx, my);
        Box box = new Box(x1, y, x2, y + ROW), del = new Box(x2 - 26, y + 9, x2 - 8, y + 27);
        boolean hover = inside && box.contains(mx, my);
        GuiRender.roundedRect(ctx, x1, y, x2, y + ROW, 9, active ? GuiRender.withAlpha(colAccent, 0x30) : hover ? 0x20FFFFFF : 0x59000000);
        if (active || hover) GuiRender.roundedOutline(ctx, x1, y, x2, y + ROW, 9, GuiRender.tone(colAccent, active ? 0.7f : 0.36f));

        GuiRender.roundedRect(ctx, x1 + 8, y + 8, x1 + 32, y + 32, 7, active ? colAccent : GuiRender.tone(colAccent, 0.24f));
        String letter = profile.name.isBlank() ? "?" : profile.name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        GuiRender.heading(ctx, letter, x1 + 20 - GuiRender.boldWidth(letter) * 0.6f, y + 15, 1.2f, active ? GuiRender.onAccent(colAccent) : colText);

        // Right end first, so the texts know their room.
        boolean sure = deleting == profile.slot;
        if (sure) {
            int w = GuiRender.width("Löschen?") + 14;
            del = new Box(x2 - 8 - w, y + 11, x2 - 8, y + 29);
            GuiRender.pill(ctx, del.x1, del.y1, del.x2, del.y2, COL_DANGER);
            GuiRender.text(ctx, "Löschen?", del.x1 + 7, del.y1 + 5, 0xFFFFFFFF);
        } else {
            boolean over = inside && del.contains(mx, my);
            if (hover) drawIcon(ctx, ICON_CLOSE, del.x1 + 5, del.y1 + 5, over ? COL_DANGER : colMuted, 1);
        }
        String state = active ? "Aktiv" : hover ? "Laden" : "";
        int stateX = del.x1 - 8 - GuiRender.width(state);
        GuiRender.text(ctx, state, stateX, y + 16, active ? colAccent : colText);

        int tx = x1 + 41, room = stateX - 8 - tx;
        boolean editName = editSlot == profile.slot && editField == NAME, editServer = editSlot == profile.slot && editField == SERVER;
        String caret = System.currentTimeMillis() / 500 % 2 == 0 ? "_" : "";
        String name = editName ? edit + caret : profile.name;
        Box nameBox = new Box(tx - 3, y + 6, tx + Math.min(room, Math.max(40, GuiRender.width(name))) + 3, y + 20);
        boolean nameHover = hover && nameBox.contains(mx, my);
        if (editName || nameHover) GuiRender.roundedRect(ctx, nameBox.x1, nameBox.y1, nameBox.x2, nameBox.y2, 4, editName ? 0x66000000 : 0x14FFFFFF);
        GuiRender.text(ctx, GuiRender.trimToWidth(name, room), tx, y + 9, colText);

        String on = profile.on + " Module an";
        GuiRender.scaledText(ctx, on, tx, y + 24, 0.85f, colMuted);
        int sx = tx + GuiRender.scaledWidth(on, 0.85f) + 10;
        String server = editServer ? edit + caret : profile.server != null ? "Lädt von selbst auf " + profile.server : hover ? "Server festlegen" : "";
        Box serverBox = new Box(sx - 3, y + 21, sx + Math.max(60, GuiRender.scaledWidth(server, 0.85f)) + 3, y + 34);
        boolean serverHover = hover && serverBox.contains(mx, my);
        if (editServer || serverHover) GuiRender.roundedRect(ctx, serverBox.x1, serverBox.y1, serverBox.x2, serverBox.y2, 4, editServer ? 0x66000000 : 0x14FFFFFF);
        GuiRender.scaledText(ctx, GuiRender.trimToWidth(server, Math.max(0, Math.round((stateX - 8 - sx) / 0.85f))), sx, y + 24, 0.85f, editServer ? colText : profile.server != null ? COL_PLUS : colMuted);

        int size = 13, step = size + 3, fit = Math.max(0, (x2 - 10 - tx) / step), shown = Math.min(fit, profile.icons.size());
        for (int i = 0; i < shown; i++) {
            int ix = tx + i * step, iy = y + 38;
            boolean rest = i == shown - 1 && profile.icons.size() > shown;
            GuiRender.roundedRect(ctx, ix, iy, ix + size, iy + size, 4, active ? GuiRender.withAlpha(colAccent, 0x40) : 0x1CFFFFFF);
            if (rest) GuiRender.scaledText(ctx, "+" + (profile.icons.size() - shown + 1), ix + 2, iy + 4, 0.7f, colMuted);
            else GuiRender.icon(ctx, profile.icons.get(i), ix + 2, iy + 2, 9, active ? colText : colMuted);
        }

        rows.add(new Row(profile, box, nameBox, serverBox, del));
    }

    private void startEdit(Profile profile, int field) {
        editSlot = profile.slot;
        editField = field;
        String now = field == NAME ? profile.name : profile.server;
        edit = new StringBuilder(now == null ? "" : now);
    }

    private void commitEdit() {
        if (editSlot == 0) return;
        for (Profile p : profiles) {
            if (p.slot != editSlot) continue;
            String text = edit.toString().trim();
            config().renameProfile(p.slot, editField == NAME && !text.isEmpty() ? text : p.name, editField == SERVER ? text : p.server);
        }
        editSlot = 0;
        read();
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent click, boolean doubled) {
        double[] p = toPanel(click.x(), click.y());
        double mx = p[0], my = p[1];
        if (closeBox == null || newBox == null) return true; // not drawn yet
        commitEdit();
        int asked = deleting;
        deleting = 0;
        if (closeBox.contains(mx, my) || !insideWindow(mx, my)) { onClose(); return true; }
        if (clickRail(mx, my)) return true;
        if (newBox.contains(mx, my)) {
            int slot = module.create();
            read();
            for (Profile profile : profiles) if (profile.slot == slot) { startEdit(profile, NAME); edit.setLength(0); }
            scroll = maxScroll();
            return true;
        }
        if (!contentBox.contains(mx, my)) return true;
        for (Row row : rows) {
            if (!row.box.contains(mx, my)) continue;
            if (row.delete.contains(mx, my)) {
                if (asked == row.profile.slot) { module.delete(row.profile.slot); read(); }
                else deleting = row.profile.slot;
            }
            else if (row.name.contains(mx, my)) startEdit(row.profile, NAME);
            else if (row.server.contains(mx, my)) startEdit(row.profile, SERVER);
            else if (module.active() != row.profile.slot) { module.load(row.profile.slot); read(); }
            return true;
        }
        return true;
    }

    private float maxScroll() {
        return contentBox == null ? 0 : Math.max(0, profiles.size() * (ROW + GAP) - (contentBox.y2 - contentBox.y1));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (float) vertical * 24f));
        return true;
    }

    @Override
    public boolean charTyped(CharacterEvent input) {
        if (editSlot == 0 || !input.isAllowedChatCharacter()) return super.charTyped(input);
        char c = (char) input.codepoint();
        if (c >= 32 && edit.length() < (editField == NAME ? 24 : 64)) edit.append(c);
        return true;
    }

    @Override
    public boolean keyPressed(KeyEvent input) {
        int key = input.key();
        if (editSlot != 0) {
            if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) commitEdit();
            else if (key == GLFW.GLFW_KEY_ESCAPE) editSlot = 0;
            else if (key == GLFW.GLFW_KEY_BACKSPACE && edit.length() > 0) edit.deleteCharAt(edit.length() - 1);
            return true;
        }
        if (dev.crystal.client.module.misc.CrystalMenu.isKey(key)) { onClose(); return true; }
        return super.keyPressed(input);
    }

    @Override
    public void onClose() {
        commitEdit();
        super.onClose();
    }
}
