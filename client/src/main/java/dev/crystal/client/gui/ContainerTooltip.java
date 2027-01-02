package dev.crystal.client.gui;

import java.util.List;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.core.NonNullList;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.world.inventory.tooltip.TooltipComponent;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.ShulkerBoxBlock;

/** ShulkerPreview: the 27 slots of a shulker box, framed in the box's own colour. */
public record ContainerTooltip(List<ItemStack> items, int color) implements TooltipComponent, ClientTooltipComponent {

    private static final int W = 9 * 18 + 6, H = 3 * 18 + 6;

    /** Null for anything but a shulker box with something in it. */
    public static ContainerTooltip of(ItemStack stack) {
        if (!(stack.getItem() instanceof BlockItem item) || !(item.getBlock() instanceof ShulkerBoxBlock box)) return null;
        var contents = stack.get(DataComponents.CONTAINER);
        if (contents == null) return null;
        NonNullList<ItemStack> items = NonNullList.withSize(27, ItemStack.EMPTY);
        contents.copyInto(items);
        if (items.stream().allMatch(ItemStack::isEmpty)) return null;
        DyeColor dye = box.getColor();
        return new ContainerTooltip(items, dye == null ? 0xFF9B6BA0 : 0xFF000000 | dye.getTextureDiffuseColor());
    }

    /** Minecraft's own "Stein x64 ... und 3 weitere": the picture says it better. */
    public static boolean isListLine(Component line) {
        return line.getContents() instanceof TranslatableContents t
                && (t.getKey().startsWith("item.container.") || t.getKey().startsWith("container.shulkerBox."));
    }

    @Override
    public int getHeight(Font font) { return H + 3; }

    @Override
    public int getWidth(Font font) { return W; }

    @Override
    public void renderImage(Font font, int x, int y, int width, int height, GuiGraphics ctx) {
        GuiRender.roundedRect(ctx, x, y, x + W, y + H, 4, 0xC0080809);
        GuiRender.roundedOutline(ctx, x, y, x + W, y + H, 4, color);
        for (int i = 0; i < 27; i++) {
            ItemStack stack = items.get(i);
            int sx = x + 4 + i % 9 * 18, sy = y + 4 + i / 9 * 18;
            GuiRender.roundedRect(ctx, sx, sy, sx + 16, sy + 16, 2, 0x12FFFFFF);
            if (stack.isEmpty()) continue;
            ctx.renderItem(stack, sx, sy);
            ctx.renderItemDecorations(font, stack, sx, sy);
        }
    }
}
