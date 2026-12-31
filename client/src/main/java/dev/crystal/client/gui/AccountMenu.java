package dev.crystal.client.gui;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.util.AccountSwitch;
import dev.crystal.client.util.CrystalPaths;
import dev.crystal.client.util.SkinFetcher;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.PlayerFaceRenderer;

/**
 * The account line of the main and the pause menu; a click opens the other
 * accounts of the launcher.
 *
 * The game knows their names only (.blossom/accounts.json, written by the
 * launcher) and never a login. Picking one leaves a note next to that file and
 * closes the game; the launcher then starts it again on that account, straight
 * back onto the same server.
 */
final class AccountMenu {

    private static final int ROW = 22, WIDTH = 176;

    private record Account(String uuid, String name, boolean active) {}
    private record Spot(int x1, int y1, int x2, int y2, Account account) {
        boolean contains(double mx, double my) { return mx >= x1 && mx < x2 && my >= y1 && my < y2; }
    }

    private final List<Spot> rows = new ArrayList<>();
    private List<Account> accounts;
    private Spot line, panel;
    private boolean open;
    /** The account that is being switched to, and what went wrong last time. */
    private String waiting, problem;
    private float shown;
    private long lastFrame;

    /** Draws the line at x, y and the open list above it; returns where the line ends. */
    int draw(GuiGraphics ctx, int x, int y, int mouseX, int mouseY, int accent, float appear) {
        long now = System.nanoTime();
        shown = GuiRender.approach(shown, open ? 1f : 0f, lastFrame == 0 ? 0.016f : Math.min(0.1f, (now - lastFrame) / 1e9f), 16f);
        lastFrame = now;

        Minecraft mc = Minecraft.getInstance();
        String name = mc.getUser() != null ? mc.getUser().getName() : "";
        int alpha = Math.round(255 * appear), end = x + 15 + GuiRender.width(name) + 13;
        line = new Spot(x - 4, y - 5, end + 3, y + 13, null);
        boolean hover = line.contains(mouseX, mouseY);
        if (hover || open) GuiRender.roundedRect(ctx, line.x1, line.y1, line.x2, line.y2, 6, GuiRender.withAlpha(0xFFFFFFFF, Math.round(0x1C * appear)));
        face(ctx, name, x, y - 2, 11, accent, alpha);
        GuiRender.text(ctx, name, x + 15, y, GuiRender.withAlpha(hover ? 0xFFFFFFFF : 0xFFE9DCE3, alpha));
        ctx.pose().pushMatrix();
        ctx.pose().translate(end - 5f, y + 4f);
        // Points up at the list, down again once it is open.
        GuiRender.rotate(ctx, (float) (Math.PI / 2 * (2 * shown - 1)));
        GuiRender.icon(ctx, "chevron_right", -4, -4, 8, GuiRender.withAlpha(hover ? accent : 0xFFC9B4C0, alpha));
        ctx.pose().popMatrix();
        if (shown > 0.01f) list(ctx, x, y, mouseX, mouseY, accent, shown * appear);
        return end;
    }

    private void list(GuiGraphics ctx, int x, int y, int mouseX, int mouseY, int accent, float show) {
        if (accounts == null) accounts = read();
        int a = Math.round(255 * show), h = accounts.size() * ROW + 34;
        int x1 = x - 4, y2 = y - 9 + Math.round((1 - show) * 6), y1 = y2 - h, x2 = x1 + WIDTH;
        panel = new Spot(x1, y1, x2, y2, null);
        GuiRender.roundedRect(ctx, x1, y1, x2, y2, 9, GuiRender.withAlpha(0xFF0F0D10, Math.round(0xF4 * show)));
        GuiRender.roundedOutline(ctx, x1, y1, x2, y2, 9, GuiRender.withAlpha(GuiRender.tone(accent, 0.5f), a));
        rows.clear();
        int ry = y1 + 5;
        for (Account account : accounts) {
            Spot row = new Spot(x1 + 5, ry, x2 - 5, ry + ROW - 2, account);
            boolean over = open && !account.active && row.contains(mouseX, mouseY);
            if (over || account.active) GuiRender.roundedRect(ctx, row.x1, row.y1, row.x2, row.y2, 6,
                    GuiRender.withAlpha(over ? accent : 0xFFFFFFFF, Math.round((over ? 0x3C : 0x12) * show)));
            face(ctx, account.name, row.x1 + 5, ry + 4, 12, accent, a);
            GuiRender.text(ctx, GuiRender.trimToWidth(account.name, WIDTH - 78), row.x1 + 23, ry + 6, GuiRender.withAlpha(0xFFF4EDF1, a));
            String state = account.uuid.equals(waiting) ? "Moment…" : account.active ? "Aktiv" : over && waiting == null ? "Wechseln" : "";
            GuiRender.scaledText(ctx, state, row.x2 - 6 - GuiRender.scaledWidth(state, 0.85f), ry + 7, 0.85f, GuiRender.withAlpha(account.active ? 0xFF3DBE7A : 0xFFFFFFFF, a));
            rows.add(row);
            ry += ROW;
        }
        boolean more = accounts.size() > 1;
        GuiRender.scaledText(ctx, problem != null ? GuiRender.trimToWidth(problem, Math.round((WIDTH - 20) / 0.8f)) : more ? AccountSwitch.possible() ? "Wechselt sofort, ohne Neustart." : "Minecraft startet dafür neu und bringt" : "Weitere Konten fügst du im Launcher", x1 + 10, ry + 4, 0.8f, GuiRender.withAlpha(0xFFA3929C, a));
        GuiRender.scaledText(ctx, more ? AccountSwitch.possible() ? "Auf Servern verbindest du dich neu." : "dich zurück auf deinen Server." : "oben rechts hinzu.", x1 + 10, ry + 14, 0.8f, GuiRender.withAlpha(0xFFA3929C, a));
    }

    /** The head from Mojang's skin server; the initial until it is there, or for a name it doesn't know. */
    private static void face(GuiGraphics ctx, String name, int x, int y, int size, int accent, int alpha) {
        var skin = alpha > 200 ? SkinFetcher.getOrFetch(name) : null;
        if (skin != null) {
            PlayerFaceRenderer.draw(ctx, skin, x, y, size);
            return;
        }
        GuiRender.roundedRect(ctx, x, y, x + size, y + size, 3, GuiRender.withAlpha(accent, alpha));
        String letter = name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        GuiRender.scaledText(ctx, letter, x + (size - GuiRender.scaledWidth(letter, 0.8f)) / 2, y + (size - 6) / 2, 0.8f, GuiRender.withAlpha(GuiRender.onAccent(accent), alpha));
    }

    /** True when the click was meant for the line or the list. */
    boolean click(double mx, double my) {
        if (open && panel != null && panel.contains(mx, my)) {
            for (Spot row : rows) if (row.contains(mx, my) && !row.account.active) switchTo(row.account);
            return true;
        }
        if (line != null && line.contains(mx, my)) {
            open = !open;
            if (open) { accounts = null; problem = null; }
            return true;
        }
        boolean was = open;
        open = false;
        return was;
    }

    private static List<Account> read() {
        List<Account> list = new ArrayList<>();
        Minecraft mc = Minecraft.getInstance();
        String self = mc.getUser() != null ? mc.getUser().getName() : "";
        try {
            JsonArray saved = JsonParser.parseString(Files.readString(CrystalPaths.inGame().resolve("accounts.json"))).getAsJsonArray();
            for (JsonElement e : saved) {
                JsonObject o = e.getAsJsonObject();
                String name = o.get("name").getAsString();
                list.add(new Account(o.get("uuid").getAsString(), name, name.equals(self)));
                if (list.size() == 8) break;
            }
        } catch (Exception e) {
            // Not started by a launcher that knows this: only the own account is shown.
        }
        if (list.isEmpty()) list.add(new Account("", self, true));
        return list;
    }

    private void switchTo(Account account) {
        if (AccountSwitch.possible()) {
            if (waiting != null) return;
            waiting = account.uuid;
            problem = null;
            AccountSwitch.to(account.uuid, error -> {
                waiting = null;
                problem = error;
                accounts = null;
                if (error == null) open = false;
            });
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        JsonObject wish = new JsonObject();
        wish.addProperty("uuid", account.uuid);
        var server = mc.getCurrentServer();
        if (server != null && mc.level != null) wish.addProperty("server", server.ip);
        try {
            Path file = CrystalPaths.inGame().resolve("switch-account.json");
            Files.createDirectories(file.getParent());
            Files.writeString(file, wish.toString());
            mc.stop();
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] Kontowechsel nicht möglich: {}", e.getMessage());
        }
    }
}
