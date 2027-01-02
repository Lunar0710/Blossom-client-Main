package dev.crystal.client.module.misc;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.util.Calculator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

import java.util.List;

/** "=12*64" in the chat shows its result over the line; Enter keeps it to yourself instead of sending it. */
public class ChatCalculator extends Module {

    private boolean stacks = true, copy = true;

    public ChatCalculator() {
        super("Chat-Rechner", "Schreib =12*64 in den Chat und das Ergebnis steht darüber. Mit s für Stacks, k und m: =5s+3", ModuleCategory.MISC);
        setEnabled(true);
    }

    private static ChatCalculator active() {
        CrystalClient client = CrystalClient.getInstance();
        return client == null ? null : client.getModuleManager().getEnabled(ChatCalculator.class);
    }

    private String answer(String typed) {
        double value = Calculator.solve(typed.substring(1));
        if (Double.isNaN(value) || Double.isInfinite(value)) return null;
        String text = Calculator.format(value);
        long whole = Math.round(value);
        if (stacks && whole == value && whole >= 64 && whole < 1_000_000_000L) {
            text += "  (" + whole / 64 + (whole / 64 == 1 ? " Stack" : " Stacks") + (whole % 64 == 0 ? ")" : " + " + whole % 64 + ")");
        }
        return text;
    }

    /** Over the chat's input line while a sum stands in it. */
    public static void draw(GuiGraphics ctx, String typed, int height) {
        ChatCalculator module = active();
        if (module == null || typed == null || typed.length() < 2 || typed.charAt(0) != '=') return;
        String answer = module.answer(typed);
        if (answer == null) return;
        var font = Minecraft.getInstance().font;
        String line = "= " + answer;
        ctx.fill(2, height - 29, 8 + font.width(line), height - 16, 0xD0000000);
        ctx.drawString(font, line, 5, height - 26, 0xFFFF8CC6, true);
    }

    /** Whether the line was a sum and is dealt with, so that it is not sent. */
    public static boolean take(String typed) {
        ChatCalculator module = active();
        if (module == null || typed == null || !typed.strip().startsWith("=")) return false;
        String sum = typed.strip(), answer = module.answer(sum);
        Minecraft mc = Minecraft.getInstance();
        if (answer == null || mc.player == null) return false;
        if (module.copy) mc.keyboardHandler.setClipboard(Calculator.format(Calculator.solve(sum.substring(1))));
        mc.player.displayClientMessage(dev.crystal.client.util.Lang.literal("§d" + sum.substring(1).strip() + " = §f" + answer + (module.copy ? " §7(kopiert)" : "")), false);
        return true;
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("In Stacks umrechnen", () -> stacks, v -> stacks = v, true),
                new BooleanSetting("Ergebnis kopieren", () -> copy, v -> copy = v, true));
    }
}
