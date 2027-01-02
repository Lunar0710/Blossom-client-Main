package dev.crystal.client.render;

//? if >=1.21.11 <26 {
import net.minecraft.client.gui.Font;
import net.minecraft.util.FormattedCharSequence;

import java.util.IdentityHashMap;
import java.util.Map;
//?}

/**
 * Lines of text in the world (holograms, name tags made by a server, signs) as Minecraft laid them out: it does so
 * anew for every letter of every line in every frame, though the lines themselves stay the same objects for as long
 * as their text does. Everything is thrown away every three seconds and whenever the fonts change.
 */
public final class WorldText {

    private WorldText() {}

    /** Only the test turns it off, to see what it saves. */
    public static boolean on = true;

    //? if >=1.21.11 <26 {
    /** More lines than this means someone makes new ones in every frame: keeping them would only cost memory. */
    private static final int MOST = 2048;

    private record Line(Font font, float x, float y, int color, boolean shadow, boolean empty, int background, Font.PreparedText text, Line other) {
        boolean is(Font font, float x, float y, int color, boolean shadow, boolean empty, int background) {
            return this.font == font && this.x == x && this.y == y && this.color == color && this.shadow == shadow && this.empty == empty && this.background == background;
        }
    }

    private static final Map<FormattedCharSequence, Line> LINES = new IdentityHashMap<>();

    public static Font.PreparedText of(Font font, FormattedCharSequence line, float x, float y, int color, boolean shadow, boolean empty, int background) {
        if (!on) return font.prepareText(line, x, y, color, shadow, empty, background);
        Line known = LINES.get(line);
        if (known != null) {
            if (known.is(font, x, y, color, shadow, empty, background)) return known.text;
            // A name tag is drawn twice, once for behind walls and once in front of them.
            Line other = known.other;
            if (other != null && other.is(font, x, y, color, shadow, empty, background)) return other.text;
        }
        Font.PreparedText text = font.prepareText(line, x, y, color, shadow, empty, background);
        // Scrambled letters (§k) are different ones each time.
        if (line.accept((at, style, letter) -> !style.isObfuscated())) {
            if (LINES.size() >= MOST) LINES.clear();
            LINES.put(line, new Line(font, x, y, color, shadow, empty, background, text, known == null ? null : new Line(known.font, known.x, known.y, known.color, known.shadow, known.empty, known.background, known.text, null)));
        }
        return text;
    }
    //?}

    /** The letters' pictures are gone or moved. */
    public static void forget() {
        //? if >=1.21.11 <26 {
        LINES.clear();
        //?}
    }
}
