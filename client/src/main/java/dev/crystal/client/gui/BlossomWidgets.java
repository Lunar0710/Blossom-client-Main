package dev.crystal.client.gui;

import dev.crystal.client.CrystalClient;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/**
 * The look Blossom gives to plain vanilla buttons, so the screens behind the
 * menu - worlds, servers, options - match Blossom's own: a flat row that lights
 * up under the pointer, no stone texture.
 */
public final class BlossomWidgets {

    private BlossomWidgets() {}

    /** Blossom's own menu look is switched on. */
    public static boolean enabled() {
        if (CrystalClient.getInstance() == null) return false;
        var menu = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.misc.CustomMainMenu.class);
        return menu != null && menu.isEnabled();
    }

    /** A menu in Blossom's look is open: not the chat, not a container. */
    public static boolean onMenu() {
        var screen = net.minecraft.client.Minecraft.getInstance().screen;
        if (screen == null || CrystalClient.getInstance() == null || screen instanceof net.minecraft.client.gui.screens.ChatScreen
                || screen instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen) return false;
        var menu = CrystalClient.getInstance().getModuleManager().get(dev.crystal.client.module.misc.CustomMainMenu.class);
        return menu != null && menu.isEnabled();
    }

    private static final java.util.Map<String, String> OPTION_ICONS = java.util.Map.ofEntries(
            java.util.Map.entry("options.online", "globe"),
            java.util.Map.entry("options.skinCustomisation", "shirt"),
            java.util.Map.entry("options.sounds", "volume_2"),
            java.util.Map.entry("options.video", "eye"),
            java.util.Map.entry("options.controls", "keyboard"),
            java.util.Map.entry("options.language", "globe"),
            java.util.Map.entry("options.chat", "message_square"),
            java.util.Map.entry("options.chat.title", "message_square"),
            java.util.Map.entry("options.resourcepack", "layers"),
            java.util.Map.entry("options.accessibility", "user"),
            java.util.Map.entry("options.accessibility.title", "user"),
            java.util.Map.entry("options.telemetry", "bar_chart_3"),
            java.util.Map.entry("options.credits_and_attribution", "heart"));

    private static int accent() {
        return CrystalClient.getInstance().getThemeManager().getAccent();
    }

    /** The cards of the module menu: solid, so they read on any backdrop. */
    private static void surface(GuiGraphics ctx, int x, int y, int width, int height, int radius, boolean hovered, boolean active, float alpha) {
        int accent = accent();
        int fill = GuiRender.tone(accent, !active ? 0.01f : hovered ? 0.24f : 0.08f);
        int line = GuiRender.tone(accent, !active ? 0.07f : hovered ? 0.75f : 0.22f);
        GuiRender.roundedRect(ctx, x, y, x + width, y + height, radius, GuiRender.withAlpha(fill, Math.round((active ? 0xF2 : 0x99) * alpha)));
        GuiRender.roundedOutline(ctx, x, y, x + width, y + height, radius, GuiRender.withAlpha(line, Math.round(0xFF * alpha)));
    }

    public static void button(GuiGraphics ctx, int x, int y, int width, int height,
                              Component label, boolean hovered, boolean active, float alpha) {
        int a = Math.round(Math.max(0f, Math.min(1f, alpha)) * 255f);
        int radius = Math.min(height / 2, 6);
        surface(ctx, x, y, width, height, radius, hovered, active, a / 255f);

        int textY = y + (height - 8) / 2;
        int strong = !active ? 0xFF6E6E70 : hovered ? 0xFFFFFFFF : 0xFFE8E8EA;
        int weak = !active ? 0xFF58585A : hovered ? 0xFFC8C8CC : 0xFF9A9A9F;

        String plain = GuiRender.clean(label.getString());
        int split = plain.indexOf(": ");

        // "Setting: value" is what most option buttons say. Wide enough rows put
        // the name on the left and the value on the right, the way a settings
        // list reads, instead of running both together in the middle.
        if (split > 0 && width >= 90 && GuiRender.width(plain) <= width - 24) {
            String name = plain.substring(0, split);
            String value = plain.substring(split + 2);
            GuiRender.text(ctx, name, x + 10, textY, GuiRender.withAlpha(weak, a));
            GuiRender.text(ctx, value, x + width - 10 - GuiRender.width(value), textY, GuiRender.withAlpha(strong, a));
            return;
        }

        // The options menu: an icon in front of every page, like the main menu's rows.
        String icon = label.getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                ? OPTION_ICONS.get(t.getKey()) : null;
        if (icon != null && width >= 90) {
            GuiRender.icon(ctx, icon, x + 8, y + height / 2 - 4, 8, GuiRender.withAlpha(active ? accent() : weak, a));
            GuiRender.text(ctx, GuiRender.trimToWidth(plain.replace("...", "").replace("…", ""), width - 40), x + 22, textY, GuiRender.withAlpha(strong, a));
            GuiRender.icon(ctx, "chevron_right", x + width - 16, y + height / 2 - 4, 8, GuiRender.withAlpha(weak, a));
            return;
        }

        // A row that opens another screen ends in dots; it gets an arrow on the
        // right instead, and its name sits on the left.
        boolean leadsOn = plain.endsWith("...") || plain.endsWith("…");
        if (leadsOn && width >= 90) {
            String name = plain.substring(0, plain.length() - (plain.endsWith("…") ? 1 : 3)).trim();
            GuiRender.text(ctx, name, x + 10, textY, GuiRender.withAlpha(strong, a));
            GuiRender.icon(ctx, "chevron_right", x + width - 16, y + height / 2 - 4, 8, GuiRender.withAlpha(weak, a));
            return;
        }

        String shown = GuiRender.trimToWidth(plain, width - 8);
        GuiRender.text(ctx, shown, x + (width - GuiRender.width(shown)) / 2, textY, GuiRender.withAlpha(strong, a));
    }

    /** The option sliders that sit next to those buttons, in the same language. */
    public static void slider(GuiGraphics ctx, int x, int y, int width, int height,
                              Component label, double value, boolean hovered, boolean active) {
        surface(ctx, x, y, width, height, Math.min(height / 2, 6), hovered, active, 1f);
        int accent = accent();

        // A thin track along the bottom of the row rather than a block filling
        // it: the value belongs with the name, and the bar only says how far
        // along it sits.
        int trackY = y + height - 5;
        int left = x + 8, right = x + width - 8;
        GuiRender.pill(ctx, left, trackY, right, trackY + 2, active ? 0x26FFFFFF : 0x14FFFFFF);
        int filled = (int) Math.round(Math.max(0, Math.min(1, value)) * (right - left));
        if (filled > 1) GuiRender.pill(ctx, left, trackY, left + filled, trackY + 2, active ? (hovered ? GuiRender.blend(accent, 0xFFFFFFFF, 0.25f) : accent) : 0xFF58585A);
        int knob = left + filled;
        GuiRender.circle(ctx, knob, trackY + 1, hovered ? 3 : 2, active ? 0xFFFFFFFF : 0xFF6E6E70);

        // A touch above centre, to leave the track its room.
        int textY = y + (height - 8) / 2 - 2;
        int strong = active ? 0xFFFFFFFF : 0xFF6E6E70;
        int weak = active ? (hovered ? 0xFFC8C8CC : 0xFF9A9A9F) : 0xFF58585A;

        // Same reading as the option rows: name on the left, value on the right.
        String plain = GuiRender.clean(label.getString());
        int split = plain.indexOf(": ");
        if (split > 0 && width >= 90) {
            GuiRender.text(ctx, plain.substring(0, split), x + 10, textY, weak);
            String shown = plain.substring(split + 2);
            GuiRender.text(ctx, shown, x + width - 10 - GuiRender.width(shown), textY, strong);
            return;
        }
        GuiRender.text(ctx, plain, x + (width - GuiRender.width(plain)) / 2, textY, strong);
    }
}
