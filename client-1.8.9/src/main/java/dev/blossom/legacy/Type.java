package dev.blossom.legacy;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.awt.Color;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.font.FontRenderContext;
import java.awt.font.GlyphVector;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;

/** The big client's typeface (Geist). Every letter is drawn exactly as large as it ends up on the screen. */
final class Type {
    private static final FontRenderContext SMOOTH = new FontRenderContext(null, true, true);
    private static final Font MEDIUM = read("geist-medium.ttf"), SEMIBOLD = read("geist-semibold.ttf"), OTHER = new Font(Font.SANS_SERIF, Font.PLAIN, 1);
    private static final int[] CODES = new int[16];
    /** How wide each letter is at size 1, normal and bold. */
    @SuppressWarnings("unchecked")
    private static final Map<Character, Float>[] ADVANCE = new Map[]{new HashMap<Character, Float>(), new HashMap<Character, Float>()};
    private static final int MOST = 24;
    private static final LinkedHashMap<Integer, Page> PAGES = new LinkedHashMap<Integer, Page>(32, 0.75f, true);

    static {
        for (int i = 0; i < 16; i++) {
            int low = (i >> 3 & 1) * 85, r = (i >> 2 & 1) * 170 + low, g = (i >> 1 & 1) * 170 + low, b = (i & 1) * 170 + low;
            CODES[i] = (i == 6 ? 255 : r) << 16 | g << 8 | b;
        }
    }

    private Type() { }

    private static Font read(String name) {
        try (InputStream in = Type.class.getResourceAsStream("/assets/blossom/font/" + name)) {
            return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception e) {
            Blossom.LOG.warn("The typeface " + name + " could not be read", e);
            return new Font(Font.SANS_SERIF, Font.PLAIN, 1);
        }
    }

    private static Font font(char c, boolean bold) {
        Font own = bold ? SEMIBOLD : MEDIUM;
        return own.canDisplay(c) ? own : OTHER;
    }

    private static float advance(char c, boolean bold) {
        Map<Character, Float> known = ADVANCE[bold ? 1 : 0];
        Float w = known.get(c);
        if (w == null) {
            w = (float) font(c, bold).deriveFont(100f).getStringBounds(String.valueOf(c), SMOOTH).getWidth() / 100f;
            known.put(c, w);
        }
        return w;
    }

    /** The width at size 1; Minecraft's colour codes take no room. */
    static float width(String text, boolean bold) {
        float w = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7') { i++; continue; }
            w += advance(c, bold);
        }
        return w;
    }

    private static final class Glyph {
        int x, y, w, h, left, top;
    }

    /** All letters of one size in one picture; new ones join when they are first needed. */
    private static final class Page {
        final Font medium, other;
        final int side;
        final NativeImageBackedTexture texture;
        final Identifier id;
        final Map<Character, Glyph> glyphs = new HashMap<Character, Glyph>();
        final boolean bold;
        int x = 1, y = 1, row;
        boolean changed;

        Page(float size, boolean bold) {
            this.bold = bold;
            medium = (bold ? SEMIBOLD : MEDIUM).deriveFont(size);
            other = OTHER.deriveFont(size);
            side = size > 34 ? 1024 : 512;
            texture = new NativeImageBackedTexture(side, side);
            id = MinecraftClient.getInstance().getTextureManager().registerDynamicTexture("blossom_type", texture);
            for (char c = 33; c < 127; c++) glyph(c);
        }

        Glyph glyph(char c) {
            Glyph g = glyphs.get(c);
            if (g != null) return g;
            GlyphVector shape = (font(c, bold) == OTHER ? other : medium).createGlyphVector(SMOOTH, new char[]{c});
            Rectangle2D box = shape.getVisualBounds();
            g = new Glyph();
            g.left = (int) Math.floor(box.getX()) - 1;
            g.top = (int) Math.floor(box.getY()) - 1;
            g.w = Math.min(side - 2, (int) Math.ceil(box.getMaxX()) + 1 - g.left);
            g.h = Math.min(side - 2, (int) Math.ceil(box.getMaxY()) + 1 - g.top);
            if (box.isEmpty()) { g.w = g.h = 0; glyphs.put(c, g); return g; }
            if (x + g.w + 1 > side) { x = 1; y += row + 1; row = 0; }
            if (y + g.h + 1 > side) { // Full: start again, what is needed comes back by itself.
                java.util.Arrays.fill(texture.getPixels(), 0);
                glyphs.clear();
                x = y = 1;
                row = 0;
            }
            g.x = x;
            g.y = y;
            x += g.w + 1;
            row = Math.max(row, g.h);
            BufferedImage image = new BufferedImage(g.w, g.h, BufferedImage.TYPE_INT_ARGB);
            Graphics2D pen = image.createGraphics();
            pen.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            pen.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
            pen.setColor(Color.WHITE);
            pen.translate(-g.left, -g.top);
            pen.fill(shape.getOutline());
            pen.dispose();
            int[] pixels = texture.getPixels();
            for (int py = 0; py < g.h; py++) for (int px = 0; px < g.w; px++) pixels[(g.y + py) * side + g.x + px] = image.getRGB(px, py) & 0xFF000000 | 0xFFFFFF;
            changed = true;
            glyphs.put(c, g);
            return g;
        }
    }

    private static Page page(float size, boolean bold) {
        int key = Math.round(size * 4) * 2 + (bold ? 1 : 0);
        Page page = PAGES.get(key);
        if (page == null) {
            page = new Page(Math.round(size * 4) / 4f, bold);
            PAGES.put(key, page);
            if (PAGES.size() > MOST) {
                Iterator<Page> oldest = PAGES.values().iterator();
                MinecraftClient.getInstance().getTextureManager().close(oldest.next().id);
                oldest.remove();
            }
        }
        return page;
    }

    /** {@code x}, {@code base} and {@code size} in screen pixels, {@code gui} of them to a unit. */
    static void draw(String text, boolean bold, int x, int base, float size, float gui, int color) {
        if (size < 3f) return;
        Page page = page(Math.min(size, 150f), bold);
        // All letters first: a full page starting over must not happen halfway through the words.
        for (int pass = 0; pass < 2; pass++) for (int i = 0; i < text.length(); i++) if (text.charAt(i) != '\u00a7') page.glyph(text.charAt(i)); else i++;
        if (page.changed) { page.texture.upload(); page.changed = false; }
        MinecraftClient.getInstance().getTextureManager().bindTexture(page.id);
        GlStateManager.enableTexture();
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableAlphaTest();
        GlStateManager.color(1f, 1f, 1f, 1f);
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(7, VertexFormats.POSITION_TEXTURE_COLOR);
        float at = x, side = page.side;
        int now = color;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\u00a7') {
                if (++i < text.length()) {
                    int code = "0123456789abcdef".indexOf(Character.toLowerCase(text.charAt(i)));
                    if (code >= 0) now = color & 0xFF000000 | CODES[code];
                    else if (Character.toLowerCase(text.charAt(i)) == 'r') now = color;
                }
                continue;
            }
            Glyph g = page.glyph(c);
            if (g.w > 0) {
                float x1 = (Math.round(at) + g.left) / gui, y1 = (base + g.top) / gui, x2 = x1 + g.w / gui, y2 = y1 + g.h / gui;
                float u1 = g.x / side, v1 = g.y / side, u2 = (g.x + g.w) / side, v2 = (g.y + g.h) / side;
                int r = now >> 16 & 255, gr = now >> 8 & 255, bl = now & 255, a = now >>> 24;
                b.vertex(x1, y2, 0).texture(u1, v2).color(r, gr, bl, a).next();
                b.vertex(x2, y2, 0).texture(u2, v2).color(r, gr, bl, a).next();
                b.vertex(x2, y1, 0).texture(u2, v1).color(r, gr, bl, a).next();
                b.vertex(x1, y1, 0).texture(u1, v1).color(r, gr, bl, a).next();
            }
            at += advance(c, bold) * size;
        }
        Tessellator.getInstance().draw();
        GlStateManager.enableAlphaTest();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }
}
