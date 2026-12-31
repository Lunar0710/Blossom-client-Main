package dev.crystal.client.module.render;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.gui.GuiRender;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
//? if >=1.21.9
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;

import java.util.UUID;

/**
 * The Blossom logo in front of the names of Blossom players, in their nametag
 * and in the tab list (like Lunar Client's icon). The logo is a character of
 * Blossom's own icon font, so it lines up with the text wherever names show.
 *
 * Others are known through the Blossom server, which reports who plays Blossom
 * on the same Minecraft server.
 */
public class BlossomLogo extends Module {

    //? if >=1.21.9 {
    private static final FontDescription ICON_FONT =
            new FontDescription.Resource(Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "icons"));
    //?} else {
    /*private static final Identifier ICON_FONT = Identifier.fromNamespaceAndPath(CrystalClient.MOD_ID, "icons");
    *///?}
    /** Both are white and take the colour of the rank; the second one wears a crown. */
    private static final String LOGO_CHAR = "\uE001", CROWN_CHAR = "\uE002";

    /** What an owner can show instead of their own rank, by name and as the server calls it. */
    private static final java.util.Map<String, String> SHOWN = new java.util.LinkedHashMap<>();
    static {
        SHOWN.put("Owner", "owner");
        SHOWN.put("Co-Owner", "co_owner");
        SHOWN.put("Admin", "admin");
        SHOWN.put("Staff", "staff");
        SHOWN.put("Developer", "developer");
        SHOWN.put("Media", "media");
        SHOWN.put("Blossom+", "crystal_plus");
        SHOWN.put("Ohne Rang", "member");
    }

    private static String shown = "Owner";

    /** The rank the player shows: an owner may look like any other, everyone else like what they are. */
    public static String ownRank() {
        String rank = dev.crystal.client.util.CrystalProfile.rank();
        return "owner".equals(rank) ? SHOWN.getOrDefault(shown, rank) : rank;
    }

    @Override
    public java.util.List<dev.crystal.client.module.Setting<?>> getSettings() {
        return java.util.List.of(new dev.crystal.client.module.EnumSetting("Rang zeigen als", () -> shown, v -> shown = v, java.util.List.copyOf(SHOWN.keySet())) {
            // Asked anew each time: the rank is read in the background after the start.
            @Override public boolean isHidden() { return !"owner".equals(dev.crystal.client.util.CrystalProfile.rank()); }
        });
    }

    public BlossomLogo() {
        super("BlossomLogo", "Das Blossom-Logo neben den Namen von Blossom-Spielern und in Kisten, immer an", ModuleCategory.RENDER);
        setEnabled(true);
    }

    /** Whether this player plays Blossom. */
    public static boolean usesCrystal(UUID player) {
        var self = Minecraft.getInstance().player;
        return self != null && self.getUUID().equals(player) || dev.crystal.client.net.PeerRegistry.get(player) != null;
    }

    private static String rankOf(UUID player) {
        var self = Minecraft.getInstance().player;
        var peer = dev.crystal.client.net.PeerRegistry.get(player);
        return self != null && self.getUUID().equals(player) ? ownRank() : peer == null ? null : peer.rank();
    }

    /** The colour of a rank (the launcher's ranks.ts), or -1 for a normal member. */
    public static int rankColor(String rank) {
        return switch (rank == null ? "" : rank) {
            case "owner", "co_owner" -> 0xFFD54D;
            case "admin" -> 0xF5455B;
            case "staff" -> 0x34D399;
            case "developer" -> 0xD97757;
            case "media", "crystal_plus" -> 0xFF4FAB;
            default -> -1;
        };
    }

    /** What the rank is called, or null for a normal member. */
    public static String rankLabel(String rank) {
        return switch (rank == null ? "" : rank) {
            case "owner" -> "Owner";
            case "co_owner" -> "Co-Owner";
            case "admin" -> "Admin";
            case "staff" -> "Staff";
            case "developer" -> "Developer";
            case "media" -> "Media";
            case "crystal_plus" -> "Blossom+";
            default -> null;
        };
    }

    /** The logo in the colour of the rank (white without one, with a crown for owners), a space, then the name in the colour of the rank. A colour the server gave the name, like a team's, stays. */
    public static Component withLogo(Component name, UUID player) {
        String rank = rankOf(player);
        int color = rankColor(rank);
        if (color != -1) name = Component.empty().withStyle(style -> style.withColor(color)).append(name);
        MutableComponent logo = Component.literal("owner".equals(rank) ? CROWN_CHAR : LOGO_CHAR)
                .withStyle(style -> style.withFont(ICON_FONT).withColor(color == -1 ? 0xFFFFFF : color));
        return Component.empty().append(logo).append(" ").append(name);
    }

    /** The logo is part of Blossom: always on, whatever an older config says. */
    @Override
    public void setEnabled(boolean enabled) { super.setEnabled(true); }

    @Override
    public void toggle() {}

    /** Logo and name in the lower right corner of chests, the inventory and the like. */
    public static void watermark(GuiGraphics ctx, int width, int height) {
        String name = "Blossom";
        int x = width - 8 - GuiRender.width(name), y = height - 20;
        GuiRender.mark(ctx, x - 18, y - 1, 14, 0xE6FFFFFF);
        GuiRender.text(ctx, name, x, y + 2, 0xE6FFFFFF);
    }
}
