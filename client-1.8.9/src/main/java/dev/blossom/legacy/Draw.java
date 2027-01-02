package dev.blossom.legacy;

import com.mojang.blaze3d.platform.GlStateManager;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.DiffuseLighting;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.client.util.Window;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Identifier;
import org.lwjgl.opengl.GL11;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws the big client's look with what 1.8.9 has: smooth rounded shapes, its typeface, its icons.
 * Everything goes through an own offset and scale, so edges can sit on whole screen pixels.
 */
public final class Draw {
    public static final int INK = 0xFFF4F3F5, MUTED = 0xFFA3A1A8, DANGER = 0xFFD9605A, ON = 0xFF1FC95B, OFF = 0xFFE5333F;
    private static final int ON_ACCENT = 0xFF1C0411;

    private static final Map<String, Identifier> IMAGES = new HashMap<String, Identifier>();
    private static float ox, oy, scale = 1f, alpha = 1f;
    /** Screen pixels per unit of Minecraft's menus. */
    private static float gui = 2f;
    private static float[] px = new float[128], py = new float[128];
    private static int points;

    private Draw() { }

    // ------------------------------------------------------------ place and size

    /** Once before anything is drawn in a frame. */
    public static void begin() {
        gui = new Window(MinecraftClient.getInstance()).getScaleFactor();
        ox = oy = 0f;
        scale = alpha = 1f;
    }

    public static void place(float x, float y, float s) { ox = snapped(x); oy = snapped(y); scale = s; }

    public static void reset() { ox = oy = 0f; scale = 1f; }

    /** Everything drawn after it is this much see-through. */
    public static void fade(float amount) { alpha = clamp(amount); }

    private static float snapped(float v) { return Math.round(v * gui) / gui; }

    private static float sx(float x) { return snapped(ox + x * scale); }

    private static float sy(float y) { return snapped(oy + y * scale); }

    /** One screen pixel, in the units things are drawn in now. */
    private static float pixel() { return 1f / (gui * scale); }

    static float pixels() { return gui * scale; }

    // ------------------------------------------------------------ colours and motion

    public static int accent() { return Blossom.CLIENT == null ? 0xFFFF4FA3 : Blossom.CLIENT.accent.value | 0xFF000000; }

    public static int blend(int from, int to, float t) {
        t = clamp(t);
        int out = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int a = from >>> shift & 255, b = to >>> shift & 255;
            out |= Math.round(a + (b - a) * t) << shift;
        }
        return out;
    }

    public static int alpha(int color, int a) { return a << 24 | color & 0xFFFFFF; }

    public static int tone(int accent, float amount) {
        int grey = blend(0xFF0C0C0E, 0xFFFFFFFF, amount * 0.55f);
        return blend(grey, blend(0xFF0C0C0E, accent, amount), (amount - 0.24f) / 0.16f);
    }

    /** Dark or white text, whichever reads on the accent. */
    public static int onAccent(int accent) {
        float luma = 0.299f * (accent >> 16 & 255) + 0.587f * (accent >> 8 & 255) + 0.114f * (accent & 255);
        return luma > 135 ? ON_ACCENT : 0xFFFFFFFF;
    }

    public static float clamp(float v) { return Math.max(0f, Math.min(1f, v)); }

    public static float spring(float t) {
        float inv = 1f - clamp(t);
        return 1f - inv * inv * inv * inv * inv;
    }

    public static float approach(float current, float target, float dt, float speed) {
        float next = current + (target - current) * (1f - (float) Math.exp(-speed * dt));
        return Math.abs(next - target) < 0.002f ? target : next;
    }

    // ------------------------------------------------------------ shapes

    private static void point(float x, float y) {
        if (points > 0 && Math.abs(px[points - 1] - x) + Math.abs(py[points - 1] - y) < 0.001f) return;
        px[points] = x;
        py[points++] = y;
    }

    private static void corner(float cx, float cy, float r, double from) {
        if (r <= 0f) { point(cx, cy); return; }
        int steps = Math.max(3, Math.min(14, Math.round((float) Math.sqrt(r * gui) * 2.2f)));
        for (int i = 0; i <= steps; i++) {
            double a = from + Math.PI / 2 * i / steps;
            point(cx + (float) Math.cos(a) * r, cy + (float) Math.sin(a) * r);
        }
    }

    private static void rect(float x1, float y1, float x2, float y2, float top, float bottom) {
        x1 = sx(x1); y1 = sy(y1); x2 = sx(x2); y2 = sy(y2);
        float most = Math.max(0f, Math.min(x2 - x1, y2 - y1) / 2f), t = Math.min(top * scale, most), b = Math.min(bottom * scale, most);
        points = 0;
        corner(x1 + t, y1 + t, t, Math.PI);
        corner(x2 - t, y1 + t, t, -Math.PI / 2);
        corner(x2 - b, y2 - b, b, 0);
        corner(x1 + b, y2 - b, b, Math.PI / 2);
        close();
    }

    private static void close() {
        if (points > 1 && Math.abs(px[points - 1] - px[0]) + Math.abs(py[points - 1] - py[0]) < 0.001f) points--;
    }

    private static BufferBuilder start(int mode) {
        GlStateManager.enableBlend();
        GlStateManager.disableTexture();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        // Low alpha would be thrown away by the alpha test.
        GlStateManager.disableAlphaTest();
        GlStateManager.disableCull();
        GlStateManager.shadeModel(7425);
        BufferBuilder buffer = Tessellator.getInstance().getBuffer();
        buffer.begin(mode, VertexFormats.POSITION_COLOR);
        return buffer;
    }

    private static void end() {
        Tessellator.getInstance().draw();
        GlStateManager.shadeModel(7424);
        GlStateManager.enableCull();
        GlStateManager.enableAlphaTest();
        GlStateManager.enableTexture();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }

    /** While a shape is drawn that changes colour from left to right: where it starts and ends, and both colours. */
    private static float runFrom, runTo;
    private static int runLeft, runRight;

    private static void vertex(BufferBuilder b, float x, float y, int color, float strength) {
        if (runTo > runFrom) color = blend(runLeft, runRight, (x - runFrom) / (runTo - runFrom));
        b.vertex(x, y, 0).color(color >> 16 & 255, color >> 8 & 255, color & 255, Math.round((color >>> 24) * alpha * strength)).next();
    }

    /** Point {@code i} moved outwards by {@code by}; both neighbouring edges keep their distance. */
    private static void moved(int i, float by, float[] to) {
        int before = (i + points - 1) % points, after = (i + 1) % points;
        float ax = px[i] - px[before], ay = py[i] - py[before], bx = px[after] - px[i], by2 = py[after] - py[i];
        float al = (float) Math.sqrt(ax * ax + ay * ay), bl = (float) Math.sqrt(bx * bx + by2 * by2);
        float n1x = ay / al, n1y = -ax / al, n2x = by2 / bl, n2y = -bx / bl;
        float k = by / Math.max(0.3f, 1f + n1x * n2x + n1y * n2y);
        to[0] = px[i] + (n1x + n2x) * k;
        to[1] = py[i] + (n1y + n2y) * k;
    }

    private static final float[] A = new float[2], B = new float[2], C = new float[2], D = new float[2];

    /** A band around the shape between two distances from its edge. */
    private static void band(BufferBuilder b, float in, float out, int color, float strengthIn, float strengthOut) {
        for (int i = 0; i < points; i++) {
            int j = (i + 1) % points;
            moved(i, in, A);
            moved(j, in, B);
            moved(j, out, C);
            moved(i, out, D);
            vertex(b, A[0], A[1], color, strengthIn);
            vertex(b, B[0], B[1], color, strengthIn);
            vertex(b, C[0], C[1], color, strengthOut);
            vertex(b, D[0], D[1], color, strengthOut);
        }
    }

    /** Fills the shape, its edge smooth over one screen pixel. {@code bottom}: the colour it runs to at its lower edge. */
    private static void shape(int color, int bottom) {
        if (points < 3 || (color | bottom) >>> 24 == 0) return;
        float half = 0.5f / gui, y1 = Float.MAX_VALUE, y2 = -Float.MAX_VALUE;
        for (int i = 0; i < points; i++) { y1 = Math.min(y1, py[i]); y2 = Math.max(y2, py[i]); }
        BufferBuilder b = start(7);
        moved(0, -half, A);
        for (int i = 1; i + 1 < points; i += 2) {
            moved(i, -half, B);
            moved(i + 1, -half, C);
            moved(i + 2 < points ? i + 2 : i + 1, -half, D);
            shaded(b, A, color, bottom, y1, y2);
            shaded(b, B, color, bottom, y1, y2);
            shaded(b, C, color, bottom, y1, y2);
            shaded(b, D, color, bottom, y1, y2);
        }
        if (color == bottom) band(b, -half, half, color, 1f, 0f);
        end();
    }

    private static void shaded(BufferBuilder b, float[] at, int color, int bottom, float y1, float y2) {
        vertex(b, at[0], at[1], color == bottom ? color : blend(color, bottom, (at[1] - y1) / Math.max(0.01f, y2 - y1)), 1f);
    }

    private static void line(int color, float width) {
        if (points < 3 || color >>> 24 == 0) return;
        float one = 1f / gui, w = Math.max(one, Math.round(width * scale * gui) * one), half = one / 2f;
        BufferBuilder b = start(7);
        band(b, -half, half, color, 1f, 0f);
        if (w > one) band(b, half - w, -half, color, 1f, 1f);
        band(b, -half - w, half - w, color, 0f, 1f);
        end();
    }

    public static void fill(float x1, float y1, float x2, float y2, int color) { gradient(x1, y1, x2, y2, color, color); }

    /** A plain box; no smooth edge, so two of them meet without a seam. */
    public static void gradient(float x1, float y1, float x2, float y2, int top, int bottom) {
        if ((top | bottom) >>> 24 == 0) return;
        x1 = sx(x1); y1 = sy(y1); x2 = sx(x2); y2 = sy(y2);
        BufferBuilder b = start(7);
        vertex(b, x1, y1, top, 1f);
        vertex(b, x1, y2, bottom, 1f);
        vertex(b, x2, y2, bottom, 1f);
        vertex(b, x2, y1, top, 1f);
        end();
    }

    public static void sideways(float x1, float y1, float x2, float y2, int left, int right) {
        x1 = sx(x1); y1 = sy(y1); x2 = sx(x2); y2 = sy(y2);
        BufferBuilder b = start(7);
        vertex(b, x1, y1, left, 1f);
        vertex(b, x1, y2, left, 1f);
        vertex(b, x2, y2, right, 1f);
        vertex(b, x2, y1, right, 1f);
        end();
    }

    public static void round(float x1, float y1, float x2, float y2, float r, int color) { rect(x1, y1, x2, y2, r, r); shape(color, color); }

    /** Round corners, one colour on the left running to another on the right. */
    public static void round(float x1, float y1, float x2, float y2, float r, int left, int right) {
        rect(x1, y1, x2, y2, r, r);
        runFrom = sx(x1); runTo = sx(x2); runLeft = left; runRight = right;
        shape(left, left);
        runFrom = runTo = 0f;
    }

    /** Rounded at the top or at the bottom only. */
    public static void part(float x1, float y1, float x2, float y2, float r, boolean top, int color) {
        rect(x1, y1, x2, y2, top ? r : 0f, top ? 0f : r);
        shape(color, color);
    }

    public static void outline(float x1, float y1, float x2, float y2, float r, int color) { rect(x1, y1, x2, y2, r, r); line(color, 0.5f); }

    public static void outline(float x1, float y1, float x2, float y2, float r, float width, int color) { rect(x1, y1, x2, y2, r, r); line(color, width); }

    public static void pill(float x1, float y1, float x2, float y2, int color) { round(x1, y1, x2, y2, (y2 - y1) / 2f, color); }

    public static void pillOutline(float x1, float y1, float x2, float y2, int color) { outline(x1, y1, x2, y2, (y2 - y1) / 2f, color); }

    public static void circle(float cx, float cy, float r, int color) {
        points = 0;
        float x = ox + cx * scale, y = oy + cy * scale;
        for (int i = 0; i < 4; i++) corner(x, y, r * scale, Math.PI / 2 * i);
        close();
        shape(color, color);
    }

    /** A button's box, brighter under the pointer; the main entry is filled in the accent. */
    public static void entry(float x1, float y1, float x2, float y2, float hover, int tint, boolean filled) {
        round(x1, y1, x2, y2, (y2 - y1) / 6f, filled ? blend(tint, 0xFFFFFFFF, 0.16f * hover) : alpha(blend(tone(tint, 0.09f), tone(tint, 0.24f), hover), 0xED));
    }

    /** An entry of a menu: colours from left to right, a lit top edge and a border that glows under the pointer. */
    public static void menuEntry(float x1, float y1, float x2, float y2, float hover, int tint, boolean filled) {
        float r = (y2 - y1) / 6f;
        int left = filled ? blend(tint, 0xFFFFFFFF, 0.1f * hover) : alpha(blend(0xFF110C0F, tint, 0.06f + 0.2f * hover), 0xED);
        int right = filled ? blend(tint, 0xFFFFFFFF, 0.34f + 0.12f * hover) : alpha(blend(0xFF110C0F, tint, 0.17f + 0.43f * hover), 0xED);
        if (!filled) outline(x1 - 1, y1 - 1, x2 + 1, y2 + 1, r + 1, 1f, alpha(tint, Math.round(90 * hover)));
        round(x1, y1, x2, y2, r, left, right);
        if (!filled) outline(x1, y1, x2, y2, r, 1f, alpha(tint, Math.round(51 + 191 * hover)));
        fill(x1 + r, y1, x2 - r, y1 + 0.75f, alpha(0xFFFFFFFF, filled ? 115 : Math.round(41 + 36 * hover)));
    }

    /** A cherry blossom, or one loose petal, turned by {@code angle} around its middle. */
    public static void flower(boolean whole, float cx, float cy, float size, float angle, int color) {
        picture(image(whole ? "flower.png" : "loose_petal.png"), ox + cx * scale, oy + cy * scale, size * scale, size * scale, angle, color);
    }

    /** Loose petals at the right end of an entry; under the pointer a blossom opens in the corner, the first entry always has one. */
    public static void bloom(float x1, float y1, float x2, float y2, float hover, int tint, boolean first, boolean low, boolean loose) {
        float k = (y2 - y1) / 28f, open = first ? 1f : hover;
        float sway = (float) Math.sin(System.currentTimeMillis() % 6283185L / 1000.0 + x1 + (low ? 0 : 2));
        int petal = blend(tint, 0xFFFFFFFF, first ? 0.75f : 0.35f);
        float shown = 255 * (first ? 0.95f : 0.8f * (1f - hover));
        if (loose) flower(false, x2 - (first ? 33f : 13f) * k, y1 + (first || low ? 18f : 11f) * k + sway * 0.5f, 10f * k, (low ? -0.65f : 0.45f) + sway * 0.12f, alpha(petal, Math.round(shown)));
        if (x2 - x1 > 130) flower(false, x2 - (first ? 47f : 26f) * k, y1 + (first || low ? 9f : 19f) * k - sway * 0.5f, 6.5f * k, (low ? 1.2f : -1.4f) - sway * 0.15f, alpha(petal, Math.round(shown * 0.65f)));
        if (open < 0.02f) return;
        float size = (first ? 29f + 2f * hover : 25f * open) * k, angle = 0.3f + sway * 0.05f + (first ? 0.35f * hover : -1.6f * (1f - open));
        float cx = x2 - 9f * k, cy = y1 + 6.5f * k;
        flower(true, cx + 0.5f, cy + 1.2f, size * 1.04f, angle, alpha(0xFF000000, Math.round(76 * open)));
        flower(true, cx, cy, size, angle, alpha(blend(tint, 0xFFFFFFFF, first ? 0.72f : 0.5f), Math.round(255 * open)));
    }

    public static void toggle(float x1, float y1, float x2, float y2, float on) {
        pill(x1, y1, x2, y2, blend(0x24FFFFFF, accent(), on));
        float r = (y2 - y1) / 2f;
        circle(x1 + r + (x2 - x1 - 2 * r) * on, (y1 + y2) / 2f, r - 2f, blend(0xFFC9C5CB, 0xFFFFFFFF, on));
    }

    public static void surface(float x1, float y1, float x2, float y2, float r) {
        round(x1, y1, x2, y2, r, 0xD6080809);
        outline(x1, y1, x2, y2, r, 0x24FFFFFF);
    }

    /** Only what lies inside is drawn until {@link #unclip}. */
    public static void clip(float x1, float y1, float x2, float y2) {
        int left = Math.round(sx(x1) * gui), top = Math.round(sy(y1) * gui), right = Math.round(sx(x2) * gui), bottom = Math.round(sy(y2) * gui);
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(left, MinecraftClient.getInstance().height - bottom, Math.max(0, right - left), Math.max(0, bottom - top));
    }

    public static void unclip() { GL11.glDisable(GL11.GL_SCISSOR_TEST); }

    // ------------------------------------------------------------ words

    public static final float SIZE = 9.2f;

    public static float width(String text) { return Type.width(text, false) * SIZE; }

    public static float width(String text, float size) { return width(text) * size; }

    public static void text(String text, float x, float y, int color) { text(text, x, y, 1f, color, false); }

    public static void text(String text, float x, float y, float size, int color) { text(text, x, y, size, color, false); }

    public static void bold(String text, float x, float y, float size, int color) { text(text, x, y, size, color, true); }

    private static void text(String text, float x, float y, float size, int color, boolean bold) {
        if (text.isEmpty() || Math.round((color >>> 24) * alpha) < 4) return;
        Type.draw(text, bold, Math.round((ox + x * scale) * gui), Math.round((oy + (y + 7f * size) * scale) * gui), SIZE * size * scale * gui, gui,
                color & 0xFFFFFF | Math.round((color >>> 24) * alpha) << 24);
    }

    /** With a soft shadow, for words straight on the game. */
    public static void shadowed(String text, float x, float y, float size, int color) {
        text(text.replaceAll("\u00a7.", ""), x + 0.6f * size, y + 0.6f * size, size, (color >>> 24) * 2 / 3 << 24, false);
        text(text, x, y, size, color, false);
    }

    public static void centered(String text, float x, float y, float size, int color) { text(text, x - width(text) * size / 2f, y, size, color, false); }

    public static String trim(String text, float room) {
        if (width(text) <= room) return text;
        String cut = text;
        while (!cut.isEmpty() && width(cut + "\u2026") > room) cut = cut.substring(0, cut.length() - 1);
        return cut.trim() + "\u2026";
    }

    // ------------------------------------------------------------ pictures

    /** Read by hand: without Fabric API the game does not look into mods for pictures. */
    private static Identifier image(String name) {
        Identifier id = IMAGES.get(name);
        if (id != null) return id;
        BufferedImage image = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB);
        try (InputStream in = Draw.class.getResourceAsStream("/assets/blossom/textures/" + name)) {
            BufferedImage read = ImageIO.read(in);
            if (read == null) throw new java.io.IOException("not a picture");
            image = read;
        } catch (Exception e) {
            Blossom.LOG.warn("The picture " + name + " could not be read", e);
        }
        if (name.startsWith("icon/")) {
            BufferedImage white = new BufferedImage(image.getWidth(), image.getHeight(), BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < image.getHeight(); y++) for (int x = 0; x < image.getWidth(); x++) white.setRGB(x, y, image.getRGB(x, y) | 0xFFFFFF);
            image = white;
        }
        return register(name, image);
    }

    private static Identifier register(String name, BufferedImage image) {
        Identifier id = MinecraftClient.getInstance().getTextureManager()
                .registerDynamicTexture("blossom_" + name.replaceAll("\\W", "_"), new NativeImageBackedTexture(image));
        IMAGES.put(name, id);
        return id;
    }

    /** The picture around a point, turned by {@code angle}. */
    private static void picture(Identifier id, float cx, float cy, float w, float h, float angle, int color) {
        MinecraftClient.getInstance().getTextureManager().bindTexture(id);
        // Smooth, since most are drawn far smaller than they are.
        GL11.glTexParameteri(3553, 10241, 9729);
        GL11.glTexParameteri(3553, 10240, 9729);
        GlStateManager.enableBlend();
        GlStateManager.blendFuncSeparate(770, 771, 1, 0);
        GlStateManager.disableAlphaTest();
        GlStateManager.disableCull();
        GlStateManager.color((color >> 16 & 255) / 255f, (color >> 8 & 255) / 255f, (color & 255) / 255f, (color >>> 24) / 255f * alpha);
        float c = (float) Math.cos(angle), s = (float) Math.sin(angle);
        BufferBuilder b = Tessellator.getInstance().getBuffer();
        b.begin(7, VertexFormats.POSITION_TEXTURE);
        for (int i = 0; i < 4; i++) {
            float u = i == 1 || i == 2 ? 1f : 0f, v = i < 2 ? 1f : 0f, dx = (u - 0.5f) * w, dy = (v - 0.5f) * h;
            b.vertex(cx + dx * c - dy * s, cy + dx * s + dy * c, 0).texture(u, v).next();
        }
        Tessellator.getInstance().draw();
        GlStateManager.color(1f, 1f, 1f, 1f);
        GlStateManager.enableCull();
        GlStateManager.enableAlphaTest();
    }

    public static void icon(String name, float x, float y, float size, int color) {
        float x1 = sx(x), y1 = sy(y), s = size * scale;
        picture(image("icon/" + name + (s * gui > 34 ? "" : "_s") + ".png"), x1 + s / 2f, y1 + s / 2f, s, s, 0f, color);
    }

    /** The logo, centred on x; says how high it is. */
    public static float logo(float x, float y, float w) {
        float h = w * 214f / 1040f;
        picture(image("logo.png"), ox + x * scale, oy + (y + h / 2f) * scale, w * scale, h * scale, 0f, 0xFFFFFFFF);
        return h;
    }

    private static boolean inBlossom(double x, double y) {
        double step = Math.PI * 2 / 5, angle = Math.atan2(x, -y), r = Math.hypot(x, y);
        angle -= Math.round(angle / step) * step;
        double along = r * Math.cos(angle), across = Math.abs(r * Math.sin(angle));
        if (r < 0.14) return true;
        if (along < 0.2 || along > 1) return false;
        return across < (along > 0.7 ? 0.355 * Math.sqrt(1 - Math.pow((along - 0.7) / 0.3, 2)) : 0.355 * Math.pow((along - 0.2) / 0.5, 0.7));
    }

    /** The five petals of the sign. */
    public static void flower(float cx, float cy, float size, int color) {
        int n = Math.max(8, Math.min(256, Math.round(size * scale * gui)));
        String name = "flower" + n;
        Identifier id = IMAGES.get(name);
        if (id == null) {
            BufferedImage image = new BufferedImage(n, n, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < n; y++) for (int x = 0; x < n; x++) {
                int in = 0;
                for (int i = 0; i < 16; i++) if (inBlossom((x + (i % 4 + 0.5) / 4) / n * 2 - 1, (y + (i / 4 + 0.5) / 4) / n * 2 - 1)) in++;
                image.setRGB(x, y, in * 255 / 16 << 24 | 0xFFFFFF);
            }
            id = register(name, image);
        }
        float s = n / gui;
        picture(id, snapped(ox + cx * scale - s / 2f) + s / 2f, snapped(oy + cy * scale - s / 2f) + s / 2f, s, s, 0f, color);
    }

    public static void sign(float x, float y, float size) {
        round(x, y, x + size, y + size, size / 4f, accent());
        flower(x + size / 2f, y + size / 2f, size * 0.74f, 0xFFFFFFFF);
    }

    /** Petals drifting over the whole window. */
    public static void petals(float width, float height, float strength) {
        double now = System.nanoTime() / 1e9;
        for (int i = 0; i < 26; i++) {
            boolean near = i % 9 == 4;
            double seconds = (near ? 11 : 17) + i * 7 % 9, t = (now / seconds + i * 0.381966) % 1.0;
            float size = near ? 1.9f + i % 3 * 0.35f : 0.55f + i % 5 * 0.12f;
            double gust = Math.sin(now * 0.37 + t * 3) * 14;
            double x = (i * 0.618034 % 1.0) * (width + 80) - 80 + Math.sin(now * 0.8 + i * 2.1) * 9 * size + gust * size + t * 90;
            double edge = Math.min(1, Math.min(t, 1 - t) * 7);
            int a = (int) Math.round((near ? 70 : 165) * strength * edge * edge * (3 - 2 * edge));
            if (a < 3) continue;
            picture(image(near ? "icon/petal.png" : "icon/petal_s.png"), (float) x, (float) (t * (height + 40) - 20), 10 * size,
                    10 * size * (float) (0.72 + 0.28 * Math.sin(now * 1.1 + i * 1.7)),
                    (float) (i * 1.3 + now * (i % 2 == 0 ? 0.35 : -0.28) + Math.sin(now * 0.9 + i) * 0.5), alpha(accent(), a));
        }
    }

    private static float pointerX, pointerY;
    private static long backdropAt, backdropBegin;

    /** The cherry grove, turning slowly, with blossoms hanging in front of it. */
    public static void grove(float width, float height, float mx, float my, float dark) {
        long now = System.nanoTime();
        if (backdropBegin == 0) backdropBegin = now;
        float dt = Math.min(0.1f, (now - backdropAt) / 1e9f);
        backdropAt = now;
        pointerX = approach(pointerX, clamp(mx / width) - 0.5f, dt, 5f);
        pointerY = approach(pointerY, clamp(my / height) - 0.5f, dt, 5f);
        double seconds = (now - backdropBegin) / 1e9, turned = (140 / 4096.0 + seconds / 420) % 1;
        float s = Math.max(height * 1.06f / 900f, width / 4096f), w = 4096 * s, h = 900 * s;
        float left = (float) (-turned * w) - pointerX * 6, middle = height / 2f - pointerY * height * 0.04f;
        for (int i = -1; i <= 1; i++) {
            float x = left + i * w;
            if (x + w > -8 && x < width + 8) picture(image("cherry_grove.jpg"), x + w / 2f, middle, w, h, 0f, 0xFFFFFFFF);
        }
        // Darker in the middle, behind the entries; both sides stay bright.
        float half = width * 0.42f;
        int steps = 24;
        for (int i = 0; i < steps; i++) {
            float a = 1f - i / (float) steps, b = 1f - (i + 1) / (float) steps, from = half * i / steps, to = half * (i + 1) / steps;
            int in = Math.round(0x8C * a * a * (3 - 2 * a)) << 24 | 0x12060F, out = Math.round(0x8C * b * b * (3 - 2 * b)) << 24 | 0x12060F;
            sideways(width / 2f + from, 0, width / 2f + to, height, in, out);
            sideways(width / 2f - to, 0, width / 2f - from, height, out, in);
        }
        float cover = Math.max(width / 1920f, height / 1080f) * 1.1f, nw = 1920 * cover, nh = 1080 * cover;
        picture(image("night_near.png"), width - nw / 2f + height * (0.04f - pointerX * 0.06f) + width * 0.05f, height * (0.5f - pointerY * 0.06f), nw, nh,
                0.012f * (float) Math.sin(seconds * 2 * Math.PI / 7), 0xFFFFFFFF);
        gradient(0, 0, width, 60, 0x55000000, 0);
        gradient(0, height - 70, width, height, 0, 0x66000000);
        if (dark > 0) fill(0, 0, width, height, Math.round(255 * dark) << 24 | 0x070307);
    }

    /** What the game's own menus have behind them instead of dirt. */
    static Identifier plain() {
        BufferedImage image = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
        for (int i = 0; i < 256; i++) image.setRGB(i & 15, i >> 4, 0xFF553346);
        return register("plain", image);
    }

    // ------------------------------------------------------------ things

    public static void item(ItemStack stack, float x, float y) {
        GlStateManager.pushMatrix();
        GlStateManager.translate(sx(x), sy(y), 0f);
        GlStateManager.scale(scale, scale, 1f);
        GlStateManager.enableRescaleNormal();
        DiffuseLighting.enable();
        GlStateManager.enableDepthTest();
        MinecraftClient.getInstance().getItemRenderer().renderInGuiWithOverrides(stack, 0, 0);
        DiffuseLighting.disable();
        GlStateManager.disableRescaleNormal();
        GlStateManager.disableDepthTest();
        GlStateManager.popMatrix();
        GlStateManager.enableAlphaTest();
        GlStateManager.color(1f, 1f, 1f, 1f);
    }
}
