package dev.crystal.client.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
//? if >=1.21.9
import net.minecraft.network.chat.FontDescription;
import net.minecraft.resources.Identifier;

/**
 * Drawing primitives the Blossom menu is built from.
 *
 * Minecraft only gives us axis-aligned rectangles and text, so rounded corners
 * are faked by notching the corner pixels — at GUI scale that reads as a 2px
 * radius, which is all the Lunar-style card look needs.
 */
public final class GuiRender {

    private GuiRender() {}

    // ================================================================ Blossom UI kit
    //
    // The pieces Blossom's own screens are built from: its own typeface
    // (Geist), dark pills with a pink
    // hairline, surfaces tinted with the theme's accent, and easing curves that
    // settle like a spring instead of sliding linearly.

    /** Geist lives in the ui_font pack (TextStyle.registerPacks). */
    private static Identifier uiFontId(String path) {
        return Identifier.fromNamespaceAndPath("crystal", path);
    }

    //? if >=1.21.9 {
    private static final FontDescription UI_FONT = new FontDescription.Resource(uiFontId("ui"));
    private static final FontDescription UI_BOLD = new FontDescription.Resource(uiFontId("ui_bold"));
    //?} else {
    /*private static final Identifier UI_FONT = uiFontId("ui");
    private static final Identifier UI_BOLD = uiFontId("ui_bold");
    *///?}

    /** Colours shared by every Blossom screen. */
    public static final int INK = 0xFFF4F3F5, ASH = 0xFFA3A1A8, DIM = 0xFF6C6A72;
    public static final int HAIR = 0x14FFFFFF, HAIR_STRONG = 0x24FFFFFF;
    /** Text on a light accent such as the pink: near black with a hint of it. */
    public static final int ON_ACCENT = 0xFF1C0411;

    /**
     * The game samples font pictures without smoothing, so a letter only looks clean when its
     * picture is exactly as big as it ends up on screen. The typeface therefore exists in
     * several sizes (font/ui/<screen pixels per unit x 100>.json); the closest one is used.
     */
    private static final int[] FONT_STEPS = {150, 170, 200, 235, 255, 300, 350, 400, 500, 600};
    //? if >=1.21.9 {
    private static final FontDescription[] SHARP = new FontDescription[FONT_STEPS.length], SHARP_BOLD = new FontDescription[FONT_STEPS.length];
    //?} else {
    /*private static final Identifier[] SHARP = new Identifier[FONT_STEPS.length], SHARP_BOLD = new Identifier[FONT_STEPS.length];
    *///?}
    static {
        for (int i = 0; i < FONT_STEPS.length; i++) {
            //? if >=1.21.9 {
            SHARP[i] = new FontDescription.Resource(Identifier.fromNamespaceAndPath("crystal", "ui/" + FONT_STEPS[i]));
            SHARP_BOLD[i] = new FontDescription.Resource(Identifier.fromNamespaceAndPath("crystal", "ui_bold/" + FONT_STEPS[i]));
            //?} else {
            /*SHARP[i] = Identifier.fromNamespaceAndPath("crystal", "ui/" + FONT_STEPS[i]);
            SHARP_BOLD[i] = Identifier.fromNamespaceAndPath("crystal", "ui_bold/" + FONT_STEPS[i]);
            *///?}
        }
    }

    /** Screen pixels per unit where something is drawn scaled; 0 is Minecraft's GUI scale. */
    private static float pixels = 0;

    static float pixels() {
        return pixels > 0 ? pixels : (float) Minecraft.getInstance().getWindow().getGuiScale();
    }

    static void setPixels(float perUnit) {
        pixels = perUnit;
    }

    /** Draws on in a space {@code scale} times bigger; the result goes back into {@link #setPixels}. */
    static float scalePixels(float scale) {
        float before = pixels;
        pixels = pixels() * scale;
        return before;
    }

    /** Text in Blossom's typeface. */
    public static Component ui(String german) {
        String text = dev.crystal.client.util.Lang.t(german);
        return styled(Component.literal(text), text, 1f, false);
    }

    public static Component ui(Component text) {
        return styled(text.copy(), text.getString(), 1f, false);
    }

    /** Headings: the same face, one weight up. */
    public static Component uiBold(String german) {
        String text = dev.crystal.client.util.Lang.t(german);
        return styled(Component.literal(text), text, 1f, true);
    }

    /** {@code scale}: how much the text is shrunk or enlarged on top of what it is drawn into. */
    private static Component styled(net.minecraft.network.chat.MutableComponent text, String letters, float scale, boolean bold) {
        // The sized fonts hold the typeface's own letters only; hearts, emoji and other scripts need the full one.
        for (int i = 0; i < letters.length(); i++) {
            char c = letters.charAt(i);
            if (c > 0xFF && "\u2013\u2014\u2026\u2022\u201E\u201C\u201D\u201A\u2018\u2019\u2192\u2190\u221E".indexOf(c) < 0) {
                return text.withStyle(st -> st.withFont(bold ? UI_BOLD : UI_FONT));
            }
        }
        float wanted = pixels() * scale * 100;
        int best = 0;
        for (int i = 1; i < FONT_STEPS.length; i++) if (Math.abs(FONT_STEPS[i] - wanted) < Math.abs(FONT_STEPS[best] - wanted)) best = i;
        var font = (bold ? SHARP_BOLD : SHARP)[best];
        return text.withStyle(st -> st.withFont(font));
    }

    /** One of the game's block pictures, in the resource pack that is on; {@code tile} is its size on screen. */
    static void block(GuiGraphics ctx, String name, int x, int y, int w, int h, int tile) {
        ctx.blit(RenderPipelines.GUI_TEXTURED, Identifier.withDefaultNamespace("textures/block/" + name + ".png"), x, y, 0f, 0f, w, h, tile, tile);
    }

    /** Sky over grass, dirt and stone made of the game's own blocks; the backdrop of every preview. */
    static void scene(GuiGraphics ctx, int x1, int y1, int x2, int y2) {
        ctx.fillGradient(x1, y1, x2, y2, 0xFF78A7FF, 0xFFC0D8FF);
        int tile = 16;
        for (int row = 0, y = y1 + (y2 - y1) * 3 / 5; y < y2; row++, y += tile) {
            String name = row == 0 ? "grass_block_side" : row < 3 ? "dirt" : "stone";
            for (int x = x1; x < x2; x += tile) block(ctx, name, x, y, Math.min(tile, x2 - x), Math.min(tile, y2 - y), tile);
        }
    }

    public static void text(GuiGraphics ctx, String text, int x, int y, int color) {
        ctx.drawString(Minecraft.getInstance().font, ui(text), x, y, color, false);
    }

    public static void text(GuiGraphics ctx, Component text, int x, int y, int color) {
        ctx.drawString(Minecraft.getInstance().font, ui(text), x, y, color, false);
    }

    /** Server packs put pictures of their own font into the game's menu words; in ours they are only boxes. */
    private static final java.util.regex.Pattern PICTURES = java.util.regex.Pattern.compile("[\\x{E000}-\\x{F8FF}\\x{F0000}-\\x{10FFFF}]+");

    public static String clean(String text) {
        for (int i = 0; i < text.length(); i++) {
            if (text.charAt(i) >= 0xD800) return PICTURES.matcher(text).replaceAll("").trim();
        }
        return text;
    }

    public static Component clean(Component text) {
        String all = text.getString(), left = clean(all);
        return left.equals(all) ? text : Component.literal(left).withStyle(text.getStyle());
    }

    public static void boldText(GuiGraphics ctx, String text, int x, int y, int color) {
        ctx.drawString(Minecraft.getInstance().font, uiBold(text), x, y, color, false);
    }

    public static int width(String text) {
        return Minecraft.getInstance().font.width(ui(text));
    }

    public static int width(Component text) {
        return Minecraft.getInstance().font.width(ui(text));
    }

    public static int boldWidth(String text) {
        return Minecraft.getInstance().font.width(uiBold(text));
    }

    /** Heading text at any size, drawn from its top left corner. */
    public static void heading(GuiGraphics ctx, String german, float x, float y, float scale, int color) {
        String text = dev.crystal.client.util.Lang.t(german);
        ctx.pose().pushMatrix();
        ctx.pose().translate(x, y);
        ctx.pose().scale(scale, scale);
        ctx.drawString(Minecraft.getInstance().font, styled(Component.literal(text), text, scale, true), 0, 0, color, false);
        ctx.pose().popMatrix();
    }

    /**
     * Ease-out with the feel of cubic-bezier(.32,.72,0,1): quick to start and a
     * long, soft landing. Used for everything that opens or moves into place.
     */
    public static float spring(float t) {
        t = Math.max(0f, Math.min(1f, t));
        float inv = 1f - t;
        return 1f - inv * inv * inv * inv * inv;
    }

    /** Moves {@code current} towards {@code target} a frame at a time, framerate-independent. */
    public static float approach(float current, float target, float dt, float speed) {
        float next = current + (target - current) * (1f - (float) Math.exp(-speed * dt));
        return Math.abs(next - target) < 0.002f ? target : next;
    }

    /** Rounded rectangle whose colour runs from {@code top} to {@code bottom}. */
    public static void roundedGradient(GuiGraphics ctx, int x1, int y1, int x2, int y2, int radius, int top, int bottom) {
        int h = Math.max(1, y2 - y1);
        int r = Math.min(radius, Math.min(x2 - x1, y2 - y1) / 2);
        for (int i = 0; i < r; i++) {
            int in = cornerInset(r, i);
            ctx.fill(x1 + in, y1 + i, x2 - in, y1 + i + 1, blend(top, bottom, i / (float) h));
            ctx.fill(x1 + in, y2 - i - 1, x2 - in, y2 - i, blend(top, bottom, (h - i - 1) / (float) h));
        }
        ctx.fillGradient(x1, y1 + r, x2, y2 - r, blend(top, bottom, r / (float) h), blend(top, bottom, (h - r) / (float) h));
    }

    /**
     * A soft shadow under a rounded shape: rings of faint black growing
     * outwards, so it fades out instead of ending in an edge.
     */
    public static void shadow(GuiGraphics ctx, int x1, int y1, int x2, int y2, int radius, int size, int offsetY, float strength) {
        // At most five rings, spread over the size: the eye can't tell them
        // from one ring per pixel, and each ring is a dozen fills, not one.
        int rings = Math.min(5, size);
        for (int k = rings; k >= 1; k--) {
            int i = Math.round(size * k / (float) rings);
            float f = 1f - k / (float) (rings + 1);
            int a = Math.round(26 * strength * f * f);
            if (a <= 0) continue;
            roundedRect(ctx, x1 - i, y1 - i + offsetY, x2 + i, y2 + i + offsetY, radius + i, a << 24);
        }
    }

    /** A soft round glow of {@code color} centred on (cx, cy). */
    public static void glow(GuiGraphics ctx, int cx, int cy, int radius, int color, float strength) {
        ctx.blit(RenderPipelines.GUI_TEXTURED, GLOW, cx - radius, cy - radius, 0f, 0f, radius * 2, radius * 2, 128, 128, 128, 128,
                withAlpha(color, Math.round(255 * strength)));
    }

    // Round corners are cut out of pictures of a circle (dev/font/shapes.py), four
    // texture pixels to a GUI pixel, so they come out smooth at every GUI scale.
    private static final int SHAPE_MIN = 2, SHAPE_MAX = 33, SHAPE_SCALE = 4;
    private static final Identifier GLOW = shape("glow");
    private static final Identifier[] DISC = new Identifier[SHAPE_MAX + 1], RING = new Identifier[SHAPE_MAX + 1];

    static {
        for (int r = SHAPE_MIN; r <= SHAPE_MAX; r++) {
            DISC[r] = shape("c" + r);
            RING[r] = shape("o" + r);
        }
    }

    private static Identifier shape(String name) {
        return Identifier.fromNamespaceAndPath("crystal", "textures/gui/shape/" + name + ".png");
    }

    /** The four quarters of a circle picture in the corners of a box. */
    private static void corners(GuiGraphics ctx, Identifier[] set, int x1, int y1, int x2, int y2, int r, int color) {
        int q = r * SHAPE_SCALE, full = q * 2;
        ctx.blit(RenderPipelines.GUI_TEXTURED, set[r], x1, y1, 0f, 0f, r, r, q, q, full, full, color);
        ctx.blit(RenderPipelines.GUI_TEXTURED, set[r], x2 - r, y1, (float) q, 0f, r, r, q, q, full, full, color);
        ctx.blit(RenderPipelines.GUI_TEXTURED, set[r], x1, y2 - r, 0f, (float) q, r, r, q, q, full, full, color);
        ctx.blit(RenderPipelines.GUI_TEXTURED, set[r], x2 - r, y2 - r, (float) q, (float) q, r, r, q, q, full, full, color);
    }

    /** The upper or the lower part of a rounded card: two corners of radius {@code r}, the other edge straight. */
    public static void roundedPart(GuiGraphics ctx, int x1, int y1, int x2, int y2, int r, boolean top, int color) {
        int q = r * SHAPE_SCALE, full = q * 2, cy = top ? y1 : y2 - r;
        float v = top ? 0f : q;
        ctx.blit(RenderPipelines.GUI_TEXTURED, DISC[r], x1, cy, 0f, v, r, r, q, q, full, full, color);
        ctx.blit(RenderPipelines.GUI_TEXTURED, DISC[r], x2 - r, cy, (float) q, v, r, r, q, q, full, full, color);
        ctx.fill(x1 + r, cy, x2 - r, cy + r, color);
        if (y2 - y1 > r) ctx.fill(x1, top ? y1 + r : y1, x2, top ? y2 : y2 - r, color);
    }

    /** A white icon picture (textures/gui/icon) drawn {@code size} wide in {@code color}. */
    public static void icon(GuiGraphics ctx, String name, int x, int y, int size, int color) {
        icon(ctx, size > 10 ? name : name + "_s", x, y, size, size > 10 ? 64 : 32, color);
    }

    private static final Identifier MARK = Identifier.fromNamespaceAndPath("crystal", "textures/font/logo.png");

    /** Blossom's own sign, the one in front of player names, at any size. */
    public static void mark(GuiGraphics ctx, int x, int y, int size, int color) {
        ctx.blit(RenderPipelines.GUI_TEXTURED, MARK, x, y, 0f, 0f, size, size, 128, 128, 128, 128, color);
    }

    /** An icon by its exact file name, whose picture is {@code n} pixels wide. */
    private static void icon(GuiGraphics ctx, String name, int x, int y, int size, int n, int color) {
        Identifier id = ICONS.computeIfAbsent(name,
                k -> Identifier.fromNamespaceAndPath("crystal", "textures/gui/icon/" + k + ".png"));
        ctx.blit(RenderPipelines.GUI_TEXTURED, id, x, y, 0f, 0f, size, size, n, n, n, n, color);
    }

    private static final java.util.Map<String, Identifier> ICONS = new java.util.HashMap<>();

    /** Whether the panel being drawn has a picture behind it: its cards are darker then, so they stay readable. */
    static boolean onPicture;

    /** A card inside a panel: faint fill, hairline and lit top edge; brighter as {@code lift} goes to 1. */
    public static void card(GuiGraphics ctx, int x1, int y1, int x2, int y2, int radius, float lift, int tint) {
        int fill = onPicture ? blend(0x70070708, 0x8C1C1C20, lift) : blend(0x0BFFFFFF, 0x16FFFFFF, lift);
        roundedRect(ctx, x1, y1, x2, y2, radius, fill);
        if (tint != 0) roundedRect(ctx, x1, y1, x2, y2, radius, tint);
        roundedOutline(ctx, x1, y1, x2, y2, radius, blend(0x10FFFFFF, 0x2CFFFFFF, lift));
        int r = Math.min(radius, (x2 - x1) / 2);
        ctx.fill(x1 + r, y1, x2 - r, y1 + 1, blend(0x14FFFFFF, 0x30FFFFFF, lift));
    }

    /**
     * A button of the main and the pause menu: a dark pill with a pink hairline
     * and its label in the middle. The primary one is filled with the accent,
     * the one that leaves is red. {@code hover} and {@code appear} run from 0 to 1.
     */
    public static void menuPill(GuiGraphics ctx, int x, int y, int w, int h, Component label, boolean primary, boolean danger,
                                float hover, float appear, int accent) {
        int fill = primary ? blend(accent, 0xFFFFFFFF, 0.18f * hover) : blend(0xBD0C050A, blend(0xE6000000, 0xE6000000 | accent & 0xFFFFFF, 0.27f), hover);
        int line = primary ? withAlpha(0xFFFFFF, 0x50) : blend(withAlpha(blend(0xFFFFFFFF, accent, 0.35f), 0x61), accent, hover);
        int text = primary ? onAccent(accent) : danger ? blend(0xFFFF8A86, 0xFFFFB3B0, hover) : 0xFFFFFFFF;
        pill(ctx, x, y, x + w, y + h, fade(fill, appear));
        pillOutline(ctx, x, y, x + w, y + h, fade(line, appear));
        text(ctx, label, x + (w - width(label)) / 2, y + (h - 7) / 2, fade(text, appear));
    }

    /** The BLOSSOM lettering, {@code w} wide with its top edge at {@code y}; returns its height. */
    public static int logo(GuiGraphics ctx, int cx, int y, int w, float appear) {
        int h = Math.round(w * 214f / 1040f);
        ctx.blit(RenderPipelines.GUI_TEXTURED, LOGO, cx - w / 2, y, 0f, 0f, w, h, 1040, 214, 1040, 214, fade(0xFFFFFFFF, appear));
        return h;
    }

    /** LITE under the logo: four fine letters between two lines that fade out; a light in the accent runs through all of it. */
    public static void liteLine(GuiGraphics ctx, int cx, int y, int w, int accent, float appear) {
        String[] letters = {"L", "I", "T", "E"};
        float scale = 1.1f;
        int gap = 6, inner = -gap;
        for (String l : letters) inner += scaledWidth(l, scale) + gap;
        // From left to right in a good second, then a pause.
        float light = (System.currentTimeMillis() % 4000L) / 1300f * (w + 80) - 40;
        int x = cx - inner / 2, left = cx - w / 2;
        for (String l : letters) {
            scaledText(ctx, l, x, y, scale, fade(blend(0xFFFFFFFF, accent, glow(x - left, light)), appear));
            x += scaledWidth(l, scale) + gap;
        }
        int reach = (w - inner) / 2 - 9;
        for (int i = 0; i < reach; i += 2) {
            float strength = 1f - i / (float) reach;
            int l = cx - inner / 2 - 9 - i, r = cx + inner / 2 + 9 + i;
            ctx.fill(l - 2, y + 4, l, y + 5, fade(blend(0xFFFFFFFF, accent, 0.35f + 0.65f * glow(l - left, light)), appear * strength * 0.8f));
            ctx.fill(r, y + 4, r + 2, y + 5, fade(blend(0xFFFFFFFF, accent, 0.35f + 0.65f * glow(r - left, light)), appear * strength * 0.8f));
        }
    }

    /** How strongly a light at {@code light} shines at {@code at}, 0 to 1. */
    private static float glow(float at, float light) { return Math.max(0f, 1f - Math.abs(at - light) / 32f); }

    private static final Identifier LOGO = Identifier.fromNamespaceAndPath("crystal", "textures/gui/logo.png");

    /** A colour of that much strength: black and greys for surfaces and hairlines, the accent only from about a third on. */
    public static int tone(int accent, float amount) {
        int grey = blend(0xFF0C0C0E, 0xFFFFFFFF, amount * 0.55f);
        return blend(grey, blend(0xFF0C0C0E, 0xFF000000 | accent, amount), Math.max(0f, Math.min(1f, (amount - 0.24f) / 0.16f)));
    }

    /** Dark or white text, whichever reads on the accent. */
    public static int onAccent(int accent) {
        float luma = 0.299f * channel(accent, 16) + 0.587f * channel(accent, 8) + 0.114f * channel(accent, 0);
        return luma > 135 ? ON_ACCENT : 0xFFFFFFFF;
    }

    /** {@code color} with its own alpha multiplied by {@code amount}. */
    private static int fade(int color, float amount) {
        return withAlpha(color, Math.round(channel(color, 24) * Math.max(0f, Math.min(1f, amount))));
    }

    /** A flower on a fill in the accent: {@code light}, or on a pale accent, where that would vanish, a dark one (pink on white). */
    public static int flowerOn(int accent, int light) {
        int r = channel(accent, 16), g = channel(accent, 8), b = channel(accent, 0);
        if (0.299f * r + 0.587f * g + 0.114f * b <= 185) return light;
        return Math.max(r, Math.max(g, b)) - Math.min(r, Math.min(g, b)) < 60 ? 0xFFF0409A : ON_ACCENT;
    }

    /** The Blossom sign: the flower on a tile in the accent. */
    public static void sign(GuiGraphics ctx, int x, int y, int size, int accent) {
        roundedRect(ctx, x, y, x + size, y + size, Math.max(3, size / 4), accent);
        blossomMark(ctx, x + size / 2f, y + size / 2f, size * 0.74f, flowerOn(accent, 0xFFFFFFFF));
    }

    /** A fully round pill. */
    public static void pill(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
        roundedRect(ctx, x1, y1, x2, y2, (y2 - y1) / 2, color);
    }

    public static void pillOutline(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
        roundedOutline(ctx, x1, y1, x2, y2, (y2 - y1) / 2, color);
    }

    /** A filled circle. */
    public static void circle(GuiGraphics ctx, int cx, int cy, int r, int color) {
        if (r < SHAPE_MIN) ctx.fill(cx - r, cy - r, cx + r, cy + r, color);
        else if (r > SHAPE_MAX) roundedRect(ctx, cx - r, cy - r, cx + r, cy + r, r, color);
        else ctx.blit(RenderPipelines.GUI_TEXTURED, DISC[r], cx - r, cy - r, 0f, 0f, r * 2, r * 2,
                r * 2 * SHAPE_SCALE, r * 2 * SHAPE_SCALE, r * 2 * SHAPE_SCALE, r * 2 * SHAPE_SCALE, color);
    }

    /**
     * A switch: a pill track that fills with the accent and a knob with its own
     * small shadow that slides across. {@code on} runs from 0 to 1 while it animates.
     */
    public static void switchPill(GuiGraphics ctx, int x1, int y1, int x2, int y2, float on, int accent) {
        int track = blend(0x1FFFFFFF, accent, on);
        pill(ctx, x1, y1, x2, y2, track);
        pillOutline(ctx, x1, y1, x2, y2, blend(0x1AFFFFFF, 0x30FFFFFF, on));
        int k = y2 - y1 - 4;
        int kx = x1 + 2 + Math.round((x2 - x1 - 4 - k) * on);
        // On a light accent (white, gold) a white knob would vanish into the track.
        float luma = 0.299f * ((accent >> 16) & 0xFF) + 0.587f * ((accent >> 8) & 0xFF) + 0.114f * (accent & 0xFF);
        int knob = luma > 170 ? blend(0xFFFFFFFF, 0xFF0A0A0B, on) : 0xFFFFFFFF;
        roundedRect(ctx, kx, y1 + 3, kx + k, y2 - 1, k / 2, 0x40000000);
        roundedRect(ctx, kx, y1 + 2, kx + k, y2 - 2, k / 2, knob);
    }

    /** Rectangle with 2px-radius corners, built from three bars plus four corner pixels. */
    public static void roundedRect(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
        if (x2 - x1 < 4 || y2 - y1 < 4) {
            ctx.fill(x1, y1, x2, y2, color);
            return;
        }
        ctx.fill(x1 + 2, y1, x2 - 2, y2, color);
        ctx.fill(x1, y1 + 2, x1 + 2, y2 - 2, color);
        ctx.fill(x2 - 2, y1 + 2, x2, y2 - 2, color);
        ctx.fill(x1 + 1, y1 + 1, x1 + 2, y1 + 2, color);
        ctx.fill(x2 - 2, y1 + 1, x2 - 1, y1 + 2, color);
        ctx.fill(x1 + 1, y2 - 2, x1 + 2, y2 - 1, color);
        ctx.fill(x2 - 2, y2 - 2, x2 - 1, y2 - 1, color);
    }

    /** How far row {@code i} (0 = outermost) of a corner with radius {@code r} is pushed inwards. */
    private static int cornerInset(int r, int i) {
        double dy = r - i - 0.5;
        return (int) Math.round(r - Math.sqrt(Math.max(0, r * r - dy * dy)));
    }

    /**
     * Rectangle with round corners of any radius, drawn one row at a time in the
     * corner bands so translucent colours never overlap and darken.
     */
    public static void roundedRect(GuiGraphics ctx, int x1, int y1, int x2, int y2, int radius, int color) {
        int r = Math.min(radius, Math.min(x2 - x1, y2 - y1) / 2);
        if (r <= 1) { ctx.fill(x1, y1, x2, y2, color); return; }
        if (r <= SHAPE_MAX) {
            corners(ctx, DISC, x1, y1, x2, y2, r, color);
            if (x2 - r > x1 + r) ctx.fill(x1 + r, y1, x2 - r, y2, color);
            if (y2 - r > y1 + r) {
                ctx.fill(x1, y1 + r, x1 + r, y2 - r, color);
                ctx.fill(x2 - r, y1 + r, x2, y2 - r, color);
            }
            return;
        }
        // Rows with the same inset are drawn as one fill; the rows next to the
        // straight middle part (inset 0) join the middle fill.
        int i = 0;
        while (i < r) {
            int in = cornerInset(r, i);
            if (in == 0) break;
            int j = i + 1;
            while (j < r && cornerInset(r, j) == in) j++;
            ctx.fill(x1 + in, y1 + i, x2 - in, y1 + j, color);
            ctx.fill(x1 + in, y2 - j, x2 - in, y2 - i, color);
            i = j;
        }
        ctx.fill(x1, y1 + i, x2, y2 - i, color);
    }

    /** A rectangle with round corners whose colour changes from left to right. */
    public static void sideways(GuiGraphics ctx, int x1, int y1, int x2, int y2, int r, int left, int right) {
        int q = r * SHAPE_SCALE, full = q * 2;
        for (int side = 0; r > 0 && side < 2; side++) {
            int x = side == 0 ? x1 : x2 - r, color = side == 0 ? left : right;
            ctx.blit(RenderPipelines.GUI_TEXTURED, DISC[r], x, y1, (float) (q * side), 0f, r, r, q, q, full, full, color);
            ctx.blit(RenderPipelines.GUI_TEXTURED, DISC[r], x, y2 - r, (float) (q * side), (float) q, r, r, q, q, full, full, color);
            ctx.fill(x, y1 + r, x + r, y2 - r, color);
        }
        int from = x1 + r, w = x2 - r - from, steps = Math.max(0, Math.min(32, w));
        for (int i = 0; i < steps; i++) {
            ctx.fill(from + w * i / steps, y1, from + w * (i + 1) / steps, y2, blend(left, right, (i + 0.5f) / steps));
        }
    }

    private static final Identifier FLOWER = Identifier.fromNamespaceAndPath("crystal", "textures/gui/flower.png");
    private static final Identifier LOOSE_PETAL = Identifier.fromNamespaceAndPath("crystal", "textures/gui/loose_petal.png");

    /** A cherry blossom, or one loose petal, turned by {@code angle} around its middle; drawn in client/flowers. */
    public static void flower(GuiGraphics ctx, boolean whole, float cx, float cy, float size, float angle, int color) {
        int n = whole ? 144 : 48;
        ctx.pose().pushMatrix();
        ctx.pose().translate(cx, cy);
        rotate(ctx, angle);
        ctx.pose().scale(size / n, size / n);
        ctx.blit(RenderPipelines.GUI_TEXTURED, whole ? FLOWER : LOOSE_PETAL, -n / 2, -n / 2, 0f, 0f, n, n, n, n, n, n, color);
        ctx.pose().popMatrix();
    }

    /** 1px outline for {@link #roundedRect(GuiGraphics, int, int, int, int, int, int)}. */
    public static void roundedOutline(GuiGraphics ctx, int x1, int y1, int x2, int y2, int radius, int color) {
        int r = Math.min(radius, Math.min(x2 - x1, y2 - y1) / 2);
        if (r <= 1) { roundedOutline(ctx, x1, y1, x2, y2, color); return; }
        if (r <= SHAPE_MAX) {
            corners(ctx, RING, x1, y1, x2, y2, r, color);
            if (x2 - r > x1 + r) {
                ctx.fill(x1 + r, y1, x2 - r, y1 + 1, color);
                ctx.fill(x1 + r, y2 - 1, x2 - r, y2, color);
            }
            if (y2 - r > y1 + r) {
                ctx.fill(x1, y1 + r, x1 + 1, y2 - r, color);
                ctx.fill(x2 - 1, y1 + r, x2, y2 - r, color);
            }
            return;
        }
        for (int i = 0; i < r; i++) {
            int in = cornerInset(r, i);
            // The next row's inset tells how wide this row's visible edge is.
            int next = i + 1 < r ? cornerInset(r, i + 1) : 0;
            int w = Math.max(1, in - next);
            if (i == 0) {
                ctx.fill(x1 + in, y1, x2 - in, y1 + 1, color);
                ctx.fill(x1 + in, y2 - 1, x2 - in, y2, color);
            } else {
                ctx.fill(x1 + in, y1 + i, x1 + in + w, y1 + i + 1, color);
                ctx.fill(x2 - in - w, y1 + i, x2 - in, y1 + i + 1, color);
                ctx.fill(x1 + in, y2 - i - 1, x1 + in + w, y2 - i, color);
                ctx.fill(x2 - in - w, y2 - i - 1, x2 - in, y2 - i, color);
            }
        }
        ctx.fill(x1, y1 + r, x1 + 1, y2 - r, color);
        ctx.fill(x2 - 1, y1 + r, x2, y2 - r, color);
    }

    /** 1px outline following the same rounded shape. */
    public static void roundedOutline(GuiGraphics ctx, int x1, int y1, int x2, int y2, int color) {
        ctx.fill(x1 + 2, y1, x2 - 2, y1 + 1, color);
        ctx.fill(x1 + 2, y2 - 1, x2 - 2, y2, color);
        ctx.fill(x1, y1 + 2, x1 + 1, y2 - 2, color);
        ctx.fill(x2 - 1, y1 + 2, x2, y2 - 2, color);
        ctx.fill(x1 + 1, y1 + 1, x1 + 2, y1 + 2, color);
        ctx.fill(x2 - 2, y1 + 1, x2 - 1, y1 + 2, color);
        ctx.fill(x1 + 1, y2 - 2, x1 + 2, y2 - 1, color);
        ctx.fill(x2 - 2, y2 - 2, x2 - 1, y2 - 1, color);
    }

    /** Lunar-style pill toggle. Returns nothing — hit testing uses {@link #TOGGLE_W}/{@link #TOGGLE_H}. */
    public static final int TOGGLE_W = 18;
    public static final int TOGGLE_H = 10;

    public static void toggle(GuiGraphics ctx, int x, int y, boolean on, int accent, int offTrack, int knobColor) {
        roundedRect(ctx, x, y, x + TOGGLE_W, y + TOGGLE_H, on ? accent : offTrack);
        int knobX = on ? x + TOGGLE_W - 8 : x + 2;
        roundedRect(ctx, knobX, y + 2, knobX + 6, y + TOGGLE_H - 2, knobColor);
    }

    /** Horizontal slider track with a filled portion and a knob at the current value. */
    public static void slider(GuiGraphics ctx, int x, int y, int width, float fraction, int trackColor, int fillColor, int knobColor) {
        int centerY = y + 3;
        roundedRect(ctx, x, centerY, x + width, centerY + 3, trackColor);

        int filled = Math.round(width * Math.max(0f, Math.min(1f, fraction)));
        if (filled > 0) roundedRect(ctx, x, centerY, x + filled, centerY + 3, fillColor);

        int knobX = x + filled;
        roundedRect(ctx, knobX - 2, centerY - 2, knobX + 3, centerY + 5, knobColor);
    }

    /** Draws text shrunk to the given scale, used for the small muted descriptions. */
    public static void scaledText(GuiGraphics ctx, String german, int x, int y, float scale, int color) {
        String text = dev.crystal.client.util.Lang.t(german);
        Font font = Minecraft.getInstance().font;
        ctx.pose().pushMatrix();
        ctx.pose().translate(x, y);
        ctx.pose().scale(scale, scale);
        ctx.drawString(font, styled(Component.literal(text), text, scale, false), 0, 0, color, false);
        ctx.pose().popMatrix();
    }

    public static int scaledWidth(String german, float scale) {
        String text = dev.crystal.client.util.Lang.t(german);
        return Math.round(Minecraft.getInstance().font.width(styled(Component.literal(text), text, scale, false)) * scale);
    }

    /** Trims text to fit a pixel width, adding an ellipsis when it had to cut. */
    public static String trimToWidth(String german, int maxWidth) {
        String text = dev.crystal.client.util.Lang.t(german);
        if (width(text) <= maxWidth) return text;

        String ellipsis = "\u2026";
        int available = maxWidth - width(ellipsis);
        StringBuilder sb = new StringBuilder();
        for (char c : text.toCharArray()) {
            if (width(sb.toString() + c) > available) break;
            sb.append(c);
        }
        return sb + ellipsis;
    }

    /** Blends a colour toward another by the given amount (0–1), used for hover/tint states. */
    public static int blend(int from, int to, float amount) {
        float t = Math.max(0f, Math.min(1f, amount));
        int a = channel(from, 24), r = channel(from, 16), g = channel(from, 8), b = channel(from, 0);
        int a2 = channel(to, 24), r2 = channel(to, 16), g2 = channel(to, 8), b2 = channel(to, 0);
        return (Math.round(a + (a2 - a) * t) << 24)
                | (Math.round(r + (r2 - r) * t) << 16)
                | (Math.round(g + (g2 - g) * t) << 8)
                | Math.round(b + (b2 - b) * t);
    }

    public static int withAlpha(int color, int alpha) {
        return (alpha << 24) | (color & 0x00FFFFFF);
    }

    private static int channel(int color, int shift) {
        return (color >> shift) & 0xFF;
    }

    /** The runs of filled pixels of a mark so many pixels wide, as x1, y, x2 triples; each size is worked out once. */
    private static final java.util.Map<Integer, int[]> MARK_RUNS = new java.util.HashMap<>();

    /**
     * The Blossom mark: five separate cherry petals around a dot. Drawn from
     * rectangles so it needs no texture and takes the theme's colour, on the
     * screen's real pixels so the petals stay round ({@code size} is the width of
     * the whole mark in GUI pixels).
     */
    public static void blossomMark(GuiGraphics ctx, float cx, float cy, float size, int color) {
        float px = Math.max(1f, (float) Minecraft.getInstance().getWindow().getGuiScale());
        int n = Math.max(7, Math.round(size * px));
        int[] runs = MARK_RUNS.computeIfAbsent(n, GuiRender::markRuns);
        float scale = size / n;
        ctx.pose().pushMatrix();
        ctx.pose().translate(cx - size / 2f, cy - size / 2f);
        ctx.pose().scale(scale, scale);
        for (int i = 0; i < runs.length; i += 3) ctx.fill(runs[i], runs[i + 1], runs[i + 2], runs[i + 1] + 1, color);
        ctx.pose().popMatrix();
    }

    private interface Shape { boolean has(double x, double y); }

    private static int[] markRuns(int n) { return runs(n, GuiRender::inBlossom); }

    /** The rows of a shape in a square of {@code n} pixels: start, row, end. */
    private static int[] runs(int n, Shape shape) {
        java.util.List<Integer> out = new java.util.ArrayList<>();
        for (int y = 0; y < n; y++) {
            int start = -1;
            for (int x = 0; x <= n; x++) {
                boolean in = x < n && shape.has((x + 0.5) / n * 2 - 1, (y + 0.5) / n * 2 - 1);
                if (in && start < 0) start = x;
                if (!in && start >= 0) {
                    java.util.Collections.addAll(out, start, y, x);
                    start = -1;
                }
            }
        }
        return out.stream().mapToInt(Integer::intValue).toArray();
    }

    private static final java.util.Map<Integer, int[]> PART_RUNS = new java.util.HashMap<>();
    private static int partSize;

    static void blossomPart(GuiGraphics ctx, int part, float size, int color) { blossomPart(ctx, part, size, size, color); }

    /**
     * One piece of the mark around the point the pose is at, turned so that petal 0 points right and
     * the others follow clockwise; 5 is the dot. Shown in {@code shown}, cut out for {@code size}.
     */
    static void blossomPart(GuiGraphics ctx, int part, float shown, float size, int color) {
        int n = Math.max(7, Math.round(size * pixels()));
        if (n != partSize) { PART_RUNS.clear(); partSize = n; }
        int[] runs = PART_RUNS.computeIfAbsent(part, p -> partRuns(n, p));
        // Rows that reach into the next one leave no seams while it turns; see-through ones would show it.
        int tall = color >>> 24 == 0xFF ? 2 : 1;
        ctx.pose().pushMatrix();
        ctx.pose().scale(shown / n, shown / n);
        ctx.pose().translate(-n / 2f, -n / 2f);
        for (int i = 0; i < runs.length; i += 3) ctx.fill(runs[i], runs[i + 1], runs[i + 2], runs[i + 1] + tall, color);
        ctx.pose().popMatrix();
    }

    private static int[] partRuns(int n, int part) {
        return runs(n, (x, y) -> {
            if (Math.hypot(x, y) < 0.14) return part == 5;
            int petal = (int) Math.round(Math.atan2(y, x) / (Math.PI * 2 / 5));
            double angle = Math.atan2(y, x) - petal * Math.PI * 2 / 5, r = Math.hypot(x, y);
            // Rounder than the small mark, whose petals have a corner at their widest.
            double along = (r * Math.cos(angle) - 0.2) / 0.8, across = Math.abs(r * Math.sin(angle));
            if (Math.floorMod(petal, 5) != part || along < 0 || along > 1) return false;
            return across < 0.36 * (along > 0.6 ? Math.sqrt(1 - Math.pow((along - 0.6) / 0.4, 2)) : Math.sin(Math.PI / 2 * along / 0.6));
        });
    }

    /** Whether a point (both axes -1 to 1, y down) lies on one of the five petals. */
    private static boolean inBlossom(double x, double y) {
        double step = Math.PI * 2 / 5;
        double angle = Math.atan2(x, -y);
        angle -= Math.round(angle / step) * step; // from the middle line of the nearest petal
        double r = Math.hypot(x, y);
        double along = r * Math.cos(angle), across = Math.abs(r * Math.sin(angle));
        if (r < 0.14) return true; // the dot in the middle
        if (along < 0.2 || along > 1) return false;
        double half = along > 0.7
                ? 0.355 * Math.sqrt(1 - Math.pow((along - 0.7) / 0.3, 2))
                : 0.355 * Math.pow((along - 0.2) / 0.5, 0.7);
        return across < half;
    }

    /** Turns everything drawn after it by {@code angle} radians. */
    public static void rotate(GuiGraphics ctx, float angle) {
        //? if >=1.21.6 {
        ctx.pose().rotate(angle);
        //?} else {
        /*ctx.pose().mulPose(com.mojang.math.Axis.ZP.rotation(angle));
        *///?}
    }

    /**
     * Petals drifting down a screen on the wind: small ones far away, a few
     * large faint ones close by. Each turns slowly and tilts as it falls. Their
     * place comes from the clock alone, so there is nothing to tick or keep.
     */
    public static void petals(GuiGraphics ctx, int width, int height, int color, float strength) {
        double now = (System.nanoTime() / 10_000L) / 100_000.0;
        for (int i = 0; i < 26; i++) {
            boolean near = i % 9 == 4;
            double seconds = (near ? 11 : 17) + i * 7 % 9;
            double t = (now / seconds + i * 0.381966) % 1.0;
            float size = near ? 1.9f + i % 3 * 0.35f : 0.55f + i % 5 * 0.12f;
            double gust = Math.sin(now * 0.37 + t * 3) * 14;
            double x = (i * 0.618034 % 1.0) * (width + 80) - 80 + Math.sin(now * 0.8 + i * 2.1) * 9 * size + gust * size + t * 90;
            // Fades in and out over the first and last seventh, without a corner.
            double edge = Math.min(1, Math.min(t, 1 - t) * 7);
            int alpha = (int) Math.round((near ? 70 : 165) * strength * edge * edge * (3 - 2 * edge));
            if (alpha < 3) continue;
            ctx.pose().pushMatrix();
            ctx.pose().translate((float) x, (float) (t * (height + 40) - 20));
            rotate(ctx, (float) (i * 1.3 + now * (i % 2 == 0 ? 0.35 : -0.28) + Math.sin(now * 0.9 + i) * 0.5));
            ctx.pose().scale(size, size * (float) (0.72 + 0.28 * Math.sin(now * 1.1 + i * 1.7)));
            icon(ctx, near ? "petal" : "petal_s", -5, -5, 10, near ? 64 : 32, withAlpha(color, alpha));
            ctx.pose().popMatrix();
        }
    }
}
