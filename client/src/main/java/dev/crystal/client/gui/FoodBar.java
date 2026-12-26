package dev.crystal.client.gui;

import dev.crystal.client.module.player.SaturationDisplay;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
//? if >=1.21.9 {
import net.minecraft.network.chat.FontDescription;
//?}
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What the Saturation module adds to the hunger bar and to food tooltips. */
public final class FoodBar {

    private static final int GOLD = 0xFFC41F;
    private static final Identifier EMPTY = Identifier.withDefaultNamespace("hud/food_empty");
    private static final Identifier HALF = Identifier.withDefaultNamespace("hud/food_half");
    private static final Identifier FULL = Identifier.withDefaultNamespace("hud/food_full");
    /** The outline of a drumstick, in white. */
    private static final Identifier RIM = Identifier.fromNamespaceAndPath("crystal", "textures/gui/food_rim.png");

    //? if >=1.21.9 {
    private static final FontDescription FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("crystal", "food"));
    //?} else {
    /*private static final Identifier FONT = Identifier.fromNamespaceAndPath("crystal", "food");
    *///?}

    private FoodBar() {}

    /** Over the finished vanilla bar; {@code right} is its right edge, as the game passes it. */
    public static void overlay(GuiGraphics ctx, Player player, int right, int y, SaturationDisplay module) {
        int food = player.getFoodData().getFoodLevel();
        float saturation = player.getFoodData().getSaturationLevel();
        if (module.isRim()) rim(ctx, right, y, 0f, saturation, 1f);
        if (!module.isPreview()) return;

        FoodProperties held = player.getMainHandItem().get(DataComponents.FOOD);
        if (held == null) held = player.getOffhandItem().get(DataComponents.FOOD);
        if (held == null || food >= 20 && !held.canAlwaysEat()) return;
        int foodAfter = Math.min(20, food + held.nutrition());
        float saturationAfter = Math.min(foodAfter, saturation + held.saturation());
        float pulse = 0.45f + 0.3f * (float) Math.sin(System.currentTimeMillis() % 1200 / 1200.0 * 2 * Math.PI);
        icons(ctx, right, y, food, foodAfter, pulse);
        if (module.isRim()) rim(ctx, right, y, saturation, saturationAfter, pulse);
    }

    /** A made-up bar for the settings page: 12 hunger, 8 saturation, a steak in the hand. */
    public static void sample(GuiGraphics ctx, int right, int y, SaturationDisplay module) {
        for (int i = 0; i < 10; i++) ctx.blitSprite(RenderPipelines.GUI_TEXTURED, EMPTY, right - i * 8 - 9, y, 9, 9);
        icons(ctx, right, y, 0, 12, 1f);
        if (module.isPreview()) icons(ctx, right, y, 12, 20, 0.45f);
        if (module.isRim()) rim(ctx, right, y, 0f, 8f, 1f);
        if (module.isTooltip()) ctx.drawString(Minecraft.getInstance().font, tooltip(new ItemStack(Items.COOKED_BEEF)), right - 81, y + 14, 0xFFFFFFFF, false);
    }

    private static void icons(GuiGraphics ctx, int right, int y, int from, int to, float alpha) {
        int color = GuiRender.withAlpha(0xFFFFFF, Math.round(alpha * 255));
        for (int i = from / 2; i * 2 < to; i++) {
            ctx.blitSprite(RenderPipelines.GUI_TEXTURED, i * 2 + 1 == to ? HALF : FULL, right - i * 8 - 9, y, 9, 9, color);
        }
    }

    /** Rims from one saturation value to another; a drumstick fills from its right side, like the hunger does. */
    private static void rim(GuiGraphics ctx, int right, int y, float from, float to, float alpha) {
        int color = GuiRender.withAlpha(GOLD, Math.round(alpha * 255));
        for (int i = (int) (from / 2); i < 10 && i * 2 < to; i++) {
            int end = Math.round(Math.min(1f, to / 2f - i) * 9);
            int start = Math.round(Math.max(0f, from / 2f - i) * 9);
            if (end <= start) continue;
            ctx.blit(RenderPipelines.GUI_TEXTURED, RIM, right - i * 8 - end, y, 9 - end, 0f, end - start, 9, end - start, 9, 9, 9, color);
        }
    }

    /**
     * Hunger and saturation of a food as drumsticks in one tooltip line, or null
     * for anything else. The glyphs (font/food.json) are the game's own pictures,
     * so they follow the resource pack.
     */
    public static Component tooltip(ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (food == null) return null;
        return Component.literal(glyphs(food.nutrition(), food.saturation()))
                .withStyle(st -> st.withFont(FONT).withColor(0xFFFFFF).withShadowColor(0));
    }

    /**
     * Every drumstick moves the line on by 8 pixels: the empty one and the rims
     * are 10 wide, the filled ones 9; E1F0 and E1F1 go back by 10 and 9.
     */
    static String glyphs(int nutrition, float saturation) {
        int count = Math.min(10, Math.max((nutrition + 1) / 2, (int) Math.ceil(saturation / 2f)));
        StringBuilder out = new StringBuilder();
        for (int i = count - 1; i >= 0; i--) {
            out.append("\uE100\uE1F0");
            if (nutrition >= i * 2 + 2) out.append("\uE101\uE1F1");
            else if (nutrition == i * 2 + 1) out.append("\uE102\uE1F1");
            float rim = saturation / 2f - i;
            if (rim >= 0.75f) out.append("\uE103\uE1F0");
            else if (rim >= 0.25f) out.append("\uE104\uE1F0");
            out.append("\uE1F3");
        }
        return out.toString();
    }
}
