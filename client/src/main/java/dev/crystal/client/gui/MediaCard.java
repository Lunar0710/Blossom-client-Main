package dev.crystal.client.gui;

import dev.crystal.client.module.hud.MediaPlayer;
import dev.crystal.client.util.Lyrics;
import dev.crystal.client.util.NowPlaying;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * The media player's card: the cover, title, artist and how far in you are, and under them the lyrics.
 * The line being sung is large and lights up word by word; the one before and the ones to come are
 * fainter, and all of them move up together. The card takes its colour from the cover.
 */
final class MediaCard {
    static final int W = 196;
    private static final int HEAD = 46, ROW = 11, BIG = 14, PINK = 0xFFFF4FAB;
    private static final float LARGE = 1.12f, SMALL = 0.85f;
    private static final int TEXT_W = W - 24;

    /** What stands there in the editor and the menu while nothing plays. */
    private static final Lyrics.Found SAMPLE;
    static {
        String[] text = {"Hier läuft dein Songtext mit", "jedes Wort leuchtet im Takt", "die nächste Zeile wartet schon", "und rückt dann einfach nach", "so sieht das im Spiel aus"};
        List<Lyrics.Line> lines = new ArrayList<>();
        for (int i = 0; i < text.length; i++) {
            List<Lyrics.Word> words = new ArrayList<>();
            String[] parts = dev.crystal.client.util.Lang.t(text[i]).split(" ");
            for (int k = 0; k < parts.length; k++) words.add(new Lyrics.Word(i * 3000L + k * 480L, i * 3000L + (k + 1) * 480L, parts[k] + " "));
            lines.add(new Lyrics.Line(i * 3000L, dev.crystal.client.util.Lang.t(text[i]), words));
        }
        SAMPLE = new Lyrics.Found(lines, true);
    }

    private MediaCard() {}

    private static boolean inMenu() {
        var screen = Minecraft.getInstance().screen;
        return screen instanceof HudEditorScreen || screen instanceof CrystalClientScreen || screen instanceof SetupScreen;
    }

    private static Lyrics.Found lyrics(MediaPlayer module, NowPlaying.Track track) {
        if (!module.showLyrics()) return Lyrics.Found.NONE;
        return track == null ? inMenu() ? SAMPLE : Lyrics.Found.NONE : NowPlaying.lyrics();
    }

    /** As high as it is with the song that plays now. */
    static int height(MediaPlayer module) {
        return HEAD + (lyrics(module, module.track()).lines().isEmpty() ? 0 : textHeight(module));
    }

    private static int textHeight(MediaPlayer module) { return 5 + (module.showBefore() ? ROW : 0) + BIG + module.rowsAfter() * ROW + 6; }

    static void draw(GuiGraphics ctx, MediaPlayer module) {
        NowPlaying.Track track = module.track();
        boolean sample = track == null;
        if (sample && !inMenu()) return;
        Lyrics.Found lyrics = lyrics(module, track);
        int h = HEAD + (lyrics.lines().isEmpty() ? 0 : textHeight(module));
        Identifier cover = sample ? null : NowPlaying.cover();
        int accent = module.coverColors() && cover != null && NowPlaying.coverColor() != 0 ? NowPlaying.coverColor() : PINK;
        int text = module.getEffectiveTextColor() | 0xFF000000;
        float s = module.getScale();
        ctx.pose().pushMatrix();
        ctx.pose().translate(module.getX(), module.getY());
        ctx.pose().scale(s, s);

        GuiRender.shadow(ctx, 0, 0, W, h, 12, 8, 3, 0.8f);
        if (module.hasBackground()) GuiRender.roundedRect(ctx, 0, 0, W, h, 12, module.getBackgroundColor());
        else GuiRender.roundedGradient(ctx, 0, 0, W, h, 12, GuiRender.withAlpha(GuiRender.blend(0xFF0A0A0C, 0xFF000000 | accent, 0.34f), 0xEA), GuiRender.withAlpha(GuiRender.blend(0xFF070708, 0xFF000000 | accent, 0.08f), 0xEA));
        GuiRender.roundedOutline(ctx, 0, 0, W, h, 12, GuiRender.withAlpha(GuiRender.blend(0xFFFFFFFF, 0xFF000000 | accent, 0.5f), 0x30));

        head(ctx, module, track, cover, accent, text);
        if (!lyrics.lines().isEmpty()) {
            ctx.fill(12, HEAD, W - 12, HEAD + 1, 0x18FFFFFF);
            long position = (sample ? System.currentTimeMillis() % 15_000 : track.position()) + module.lyricsShift();
            text(ctx, module, lyrics, position, accent, text);
        }
        ctx.pose().popMatrix();
    }

    private static void head(GuiGraphics ctx, MediaPlayer module, NowPlaying.Track track, Identifier cover, int accent, int text) {
        boolean sample = track == null, playing = sample || track.playing();
        String title = sample ? "Nichts läuft gerade" : track.title();
        String artist = sample ? "Spotify, SoundCloud, YouTube \u2026" : track.artist().isEmpty() ? track.source() : track.source().isEmpty() ? track.artist() : track.artist() + " (" + track.source() + ")";
        int muted = GuiRender.withAlpha(text, 0xA0);
        // Without a cover: a coloured square with an equaliser in it.
        int cx = 6, cy = 6, cs = HEAD - 12;
        if (cover != null) ctx.blit(RenderPipelines.GUI_TEXTURED, cover, cx, cy, 0f, 0f, cs, cs, cs, cs);
        else GuiRender.roundedGradient(ctx, cx, cy, cx + cs, cy + cs, 8, 0xFF000000 | accent, GuiRender.blend(0xFF000000 | accent, 0xFF000000, 0.55f));
        long now = System.currentTimeMillis();
        for (int i = 0; cover == null && i < 4; i++) {
            float wave = playing ? (float) (0.35 + 0.65 * Math.abs(Math.sin(now / (170.0 + i * 37) + i * 1.3))) : 0.25f;
            int bh = Math.max(2, Math.round((cs - 14) * wave)), bx = cx + 8 + i * 5;
            GuiRender.roundedRect(ctx, bx, cy + cs - 7 - bh, bx + 3, cy + cs - 7, 1, 0xF0FFFFFF);
        }

        int tx = cx + cs + 8, tw = W - tx - 10;
        ctx.drawString(Minecraft.getInstance().font, GuiRender.uiBold(GuiRender.trimToWidth(title, tw)), tx, 8, text, false);
        GuiRender.text(ctx, GuiRender.trimToWidth(artist, tw - 14), tx, 19, muted);
        // Paused: two small bars after the artist.
        if (!playing) {
            int px = W - 14;
            ctx.fill(px, 20, px + 2, 26, muted);
            ctx.fill(px + 4, 20, px + 6, 26, muted);
        }
        if (module.showProgress() && !sample && track.durationMs() > 0) {
            long pos = track.position();
            int by = HEAD - 11, filled = Math.round(tw * Math.min(1f, pos / (float) track.durationMs()));
            GuiRender.pill(ctx, tx, by, tx + tw, by + 3, 0x26FFFFFF);
            if (filled > 2) GuiRender.pill(ctx, tx, by, tx + filled, by + 3, 0xFF000000 | accent);
            String times = clock(pos) + " / " + clock(track.durationMs());
            GuiRender.scaledText(ctx, times, tx + tw - GuiRender.scaledWidth(times, 0.7f), by - 7, 0.7f, GuiRender.withAlpha(text, 0x80));
        }
    }

    private static String clock(long ms) {
        long s = Math.max(0, ms / 1000);
        return s / 60 + ":" + (s % 60 < 10 ? "0" : "") + s % 60;
    }

    private static void text(GuiGraphics ctx, MediaPlayer module, Lyrics.Found lyrics, long position, int accent, int text) {
        List<Lyrics.Line> lines = lyrics.lines();
        int now = lyrics.at(position), end = HEAD + textHeight(module) - 5;
        float ease = now < 0 ? 1f : GuiRender.spring(Math.min(1f, (position - lines.get(now).from()) / 380f));
        int y = HEAD + 5 + Math.round((1f - ease) * ROW);

        if (module.showBefore()) {
            // It fades while the next one takes its place.
            if (now > 0 && !lines.get(now - 1).text().isEmpty())
                GuiRender.scaledText(ctx, GuiRender.trimToWidth(lines.get(now - 1).text(), Math.round(TEXT_W / SMALL)), 12, y, SMALL, GuiRender.withAlpha(text, Math.round(0xB0 - 0x70 * ease)));
            y += ROW;
        }

        Lyrics.Line line = now < 0 ? null : lines.get(now);
        if (line == null || line.text().isEmpty()) {
            // An intro or a break: three dots that breathe.
            for (int i = 0; i < 3; i++) {
                float breath = (float) (0.5 + 0.5 * Math.sin(System.currentTimeMillis() / 320.0 - i * 0.9));
                GuiRender.roundedRect(ctx, 12 + i * 8, y + 4, 16 + i * 8, y + 8, 2, GuiRender.withAlpha(accent, Math.round(0x50 + 0xA0 * breath)));
            }
            y += BIG;
        } else {
            int dim = GuiRender.withAlpha(text, lyrics.timed() ? 0x60 : 0xD0), bright = lyrics.timed() ? GuiRender.blend(text, 0xFFFFFFFF, 0.5f) : dim;
            boolean words = module.lightWords() && !line.words().isEmpty();
            float x = 12;
            int rows = 1;
            for (Lyrics.Word word : words ? line.words() : whole(line)) {
                float w = GuiRender.boldWidth(word.text()) * LARGE;
                if (x > 12 && x + GuiRender.boldWidth(word.text().stripTrailing()) * LARGE > 12 + TEXT_W) {
                    if (rows == 2 || y + BIG * 2 > end) break;
                    x = 12;
                    y += BIG - 1;
                    rows++;
                }
                float sung = words ? Math.max(0f, Math.min(1f, (position - word.from()) / (float) Math.max(80, word.to() - word.from()))) : ease;
                // The word being sung lifts a little and carries the cover's colour.
                float lift = words ? (float) Math.sin(sung * Math.PI) : 0f;
                int color = GuiRender.blend(GuiRender.blend(dim, bright, sung), 0xFF000000 | GuiRender.blend(0xFF000000 | accent, 0xFFFFFFFF, 0.35f), lift * 0.8f);
                GuiRender.heading(ctx, word.text(), x, y + 1 - lift, LARGE, color);
                x += w;
            }
            y += BIG;
        }

        for (int i = now + 1, k = 0; i < lines.size() && y + 9 <= end; i++) {
            if (lines.get(i).text().isEmpty()) continue;
            GuiRender.scaledText(ctx, GuiRender.trimToWidth(lines.get(i).text(), Math.round(TEXT_W / SMALL)), 12, y + 1, SMALL, GuiRender.withAlpha(text, Math.max(0x38, 0x90 - k++ * 0x24)));
            y += ROW;
        }
    }

    /** A line without times for its words, cut at the spaces so that it can wrap. */
    private static List<Lyrics.Word> whole(Lyrics.Line line) {
        List<Lyrics.Word> words = new ArrayList<>();
        for (String part : line.text().split("\\s+")) words.add(new Lyrics.Word(line.from(), line.from(), part + " "));
        return words;
    }
}
