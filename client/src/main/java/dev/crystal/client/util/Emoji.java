package dev.crystal.client.util;

import dev.crystal.client.CrystalClient;
import dev.crystal.client.gui.GuiRender;
import dev.crystal.client.module.misc.ChatMod;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
//? if >=1.21.9 {
import net.minecraft.network.chat.FontDescription;
//?}
import net.minecraft.resources.Identifier;

/**
 * ":gg:" and its friends in the chat. They are sent as they are typed, so players
 * without Blossom read the word; only the line on the screen gets the picture
 * (font/emoji.json, one private character each).
 */
public final class Emoji {
    private static final Map<String, Character> ALL = new LinkedHashMap<>();
    static {
        ALL.put("gg", '\uE1FF');
        char c = '\uE200';
        // The order of the pictures in textures/font/emoji.png.
        for (String name : ("heart blossom skull fire star smile lol cry angry cool sword crown creeper turtle cat yes no eyes sad love").split(" "))
            ALL.put(name, c++);
    }

    private static final Pattern TOKEN = Pattern.compile(":([a-z]{2,8}):");
    private static final Pattern TYPING = Pattern.compile("(?:^|\\s|:):([a-z]{0,8})$");

    //? if >=1.21.9 {
    private static final FontDescription FONT = new FontDescription.Resource(Identifier.fromNamespaceAndPath("crystal", "emoji"));
    //?} else {
    /*private static final Identifier FONT = Identifier.fromNamespaceAndPath("crystal", "emoji");
    *///?}

    private static boolean held;

    private Emoji() {}

    private static boolean on() {
        CrystalClient client = CrystalClient.getInstance();
        ChatMod chat = client == null ? null : client.getModuleManager().getEnabled(ChatMod.class);
        return chat != null && chat.isEmojis();
    }

    private static MutableComponent picture(char c, Style style) {
        return Component.literal(String.valueOf(c)).withStyle(style.withFont(FONT).withColor(0xFFFFFF)
                .withBold(false).withItalic(false).withObfuscated(false));
    }

    /** The line with pictures for the words it knows; the same object when there are none. */
    public static Component replace(Component line) {
        if (!on() || !known(line.getString())) return line;
        MutableComponent out = Component.empty();
        line.visit((style, text) -> {
            Matcher m = TOKEN.matcher(text);
            int done = 0;
            while (m.find()) {
                Character c = ALL.get(m.group(1));
                // ":no:gg:": the last colon may open the next one.
                if (c == null) { m.region(m.end() - 1, text.length()); continue; }
                if (m.start() > done) out.append(Component.literal(text.substring(done, m.start())).withStyle(style));
                out.append(picture(c, style));
                done = m.end();
            }
            if (done < text.length()) out.append(Component.literal(text.substring(done)).withStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return out;
    }

    private static boolean known(String text) {
        Matcher m = TOKEN.matcher(text);
        int from = 0;
        while (m.find(from)) {
            if (ALL.containsKey(m.group(1))) return true;
            from = m.end() - 1;
        }
        return false;
    }

    /** What is being typed after the colon, or null. */
    private static String typing(EditBox input) {
        if (input == null || !on()) return null;
        String text = input.getValue();
        if (text.startsWith("/")) return null;
        Matcher m = TYPING.matcher(text.substring(0, Math.min(input.getCursorPosition(), text.length())));
        return m.find() ? m.group(1) : null;
    }

    private static List<String> matches(String start) {
        List<String> found = new ArrayList<>();
        for (String name : ALL.keySet()) if (name.startsWith(start)) found.add(name);
        return found;
    }

    private static void insert(EditBox input, String typed, String name) {
        String text = input.getValue();
        int cursor = Math.min(input.getCursorPosition(), text.length());
        String before = text.substring(0, cursor - typed.length()) + name + ": ";
        input.setValue(before + text.substring(cursor));
        input.moveCursorTo(before.length(), false);
    }

    /** Tab takes the first one. */
    public static boolean tab(EditBox input) {
        String typed = typing(input);
        if (typed == null) return false;
        List<String> found = matches(typed);
        if (found.isEmpty()) return false;
        insert(input, typed, found.get(0));
        return true;
    }

    /** The pictures that fit, over the chat's input line; a click puts one in. */
    public static void draw(GuiGraphics ctx, EditBox input, int width, int height, int mouseX, int mouseY) {
        boolean down = Keys.leftDown(Minecraft.getInstance()), click = down && !held;
        held = down;
        String typed = typing(input);
        if (typed == null) return;
        List<String> found = matches(typed);
        if (found.isEmpty()) return;
        var font = Minecraft.getInstance().font;
        // With few left there is room for their names.
        boolean names = found.size() <= 5;
        int[] at = new int[found.size() + 1];
        at[0] = 6;
        for (int i = 0; i < found.size(); i++) {
            int w = found.get(i).equals("gg") ? 23 : 17;
            at[i + 1] = at[i] + w + (names ? GuiRender.width(found.get(i)) + 5 : 0);
        }
        int y = height - 36, right = Math.min(width - 2, at[found.size()] + 4);
        GuiRender.roundedRect(ctx, 2, y, right, y + 19, 6, 0xF0151217);
        GuiRender.roundedOutline(ctx, 2, y, right, y + 19, 6, 0x50FF4FAB);
        for (int i = 0; i < found.size() && at[i + 1] < right; i++) {
            String name = found.get(i);
            boolean over = mouseX >= at[i] && mouseX < at[i + 1] && mouseY >= y && mouseY < y + 19;
            if (over || i == 0) GuiRender.roundedRect(ctx, at[i], y + 2, at[i + 1], y + 17, 4, over ? 0x60FF4FAB : 0x24FFFFFF);
            ctx.drawString(font, picture(ALL.get(name), Style.EMPTY), at[i] + 4, y + 5, 0xFFFFFFFF, false);
            if (names) GuiRender.text(ctx, name, at[i] + (name.equals("gg") ? 23 : 17), y + 6, GuiRender.INK);
            if (over && click) { insert(input, typed, name); return; }
        }
    }
}
