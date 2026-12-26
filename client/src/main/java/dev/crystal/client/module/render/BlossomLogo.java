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
    private static final String LOGO_CHAR = "\uE000";

    public BlossomLogo() {
        super("BlossomLogo", "Das Blossom-Logo neben den Namen von Blossom-Spielern und in Kisten, immer an", ModuleCategory.RENDER);
        setEnabled(true);
    }

    /** Whether this player plays Blossom. */
    public static boolean usesCrystal(UUID player) {
        var self = Minecraft.getInstance().player;
        return self != null && self.getUUID().equals(player) || dev.crystal.client.net.PeerRegistry.get(player) != null;
    }

    /** The logo, a space, then the name. */
    public static Component withLogo(Component name) {
        MutableComponent logo = Component.literal(LOGO_CHAR).withStyle(style -> style.withFont(ICON_FONT).withColor(0xFFFFFF));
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
