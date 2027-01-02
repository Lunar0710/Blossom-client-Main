package dev.crystal.client.util;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.platform.NativeImage;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.compat.TextureCompat;
import dev.crystal.client.module.misc.CrystalMenu;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

import javax.imageio.ImageIO;
import javax.imageio.ImageReadParam;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * The picture behind the Blossom menu, and the accent taken from it. The launcher names the desktop's
 * picture and Wallpaper Engine's others in config/wallpaper.json; without that file it is the copy
 * Windows keeps. Everything is read and cut to size off the render thread, and only when it changed.
 */
public final class Wallpaper {

    /** One to choose from; {@code thumb} is its small preview. */
    public record Picture(String file, String thumb, String title) {}

    /** A texture in the size it is drawn, or still on its way when {@code id} is null. */
    private static final class Texture {
        Identifier id;
        volatile String key = "";
    }

    private static final ExecutorService READER = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "Blossom wallpaper");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });

    private static volatile List<Picture> pictures = List.of();
    private static volatile String desktop = "", desktopTitle = "";
    private static volatile Integer accent;
    private static volatile boolean looking;
    private static String accentKey = "";
    /** Counts how often the picture changed under the same name, as Windows' own copy does. */
    private static volatile int version;
    private static long listRead = -1;

    // Render thread only.
    private static final Texture PANEL = new Texture();
    private static final Map<String, Texture> THUMBS = new HashMap<>();
    private static int count;

    private Wallpaper() {}

    public static List<Picture> pictures() { return pictures; }

    /** The accent of the picture in use, or null while there is none. */
    public static Integer accent() { return accent; }

    /** What the picture in use is called. */
    public static String title() {
        String chosen = CrystalMenu.wallpaperFile();
        if (chosen.isEmpty()) return desktop.isEmpty() ? "" : desktopTitle;
        for (Picture p : pictures) if (chosen(p)) return p.title;
        return new File(chosen).getName();
    }

    /** Whether this is the picked one, also if it was picked before the launcher had a sharp picture of it. */
    public static boolean chosen(Picture picture) {
        String chosen = CrystalMenu.wallpaperFile();
        return !chosen.isEmpty() && (chosen.equals(picture.file) || chosen.equals(picture.thumb));
    }

    /** The picked picture while it is there, else the desktop's; empty for none. */
    private static String file() {
        String chosen = CrystalMenu.wallpaperFile();
        for (Picture p : pictures) if (chosen(p)) { chosen = p.file; break; }
        return chosen.isEmpty() || !new File(chosen).isFile() ? desktop : chosen;
    }

    /** Looks whether anything changed; cheap enough for every few seconds. */
    public static void refresh() {
        if (looking) return;
        looking = true;
        READER.execute(() -> {
            try {
                readList();
                String file = file(), key = keyOf(file);
                if (key.equals(accentKey)) return;
                if (!file.isEmpty() && accentKey.startsWith(file + "|")) version++;
                accentKey = key;
                Integer found = file.isEmpty() ? null : accentOf(rgb(cover(read(new File(file), 192), 96, 96)));
                // A picture that cannot be read leaves the last colour alone.
                if (found != null) accent = found;
            } catch (IOException | RuntimeException e) {
                CrystalClient.LOGGER.warn("[Blossom] Wallpaper not readable: {}", e.toString());
            } finally {
                looking = false;
            }
        });
    }

    /** For the smoke test, whose machine is slow: waits until everything asked for so far is read. */
    static void settle() {
        long from = System.nanoTime();
        try {
            READER.submit(() -> {}).get(60, java.util.concurrent.TimeUnit.SECONDS);
        } catch (Exception e) {
            CrystalClient.LOGGER.warn("[Blossom] Wallpaper still being read: {}", e.toString());
        }
        CrystalClient.LOGGER.info("[Blossom] Wallpaper read, waited {} ms", (System.nanoTime() - from) / 1_000_000);
    }

    private static void readList() throws IOException {
        Path told = CrystalPaths.root().resolve("config").resolve("wallpaper.json");
        long at = told.toFile().lastModified();
        if (at != 0 && at == listRead) return;
        String file = "", title = "";
        List<Picture> found = new ArrayList<>();
        if (at != 0) {
            JsonObject root = JsonParser.parseString(Files.readString(told)).getAsJsonObject();
            file = text(root, "file");
            title = text(root, "title");
            if (root.get("pictures") instanceof JsonArray list) for (JsonElement e : list) {
                if (e instanceof JsonObject p && !text(p, "file").isEmpty()) found.add(new Picture(text(p, "file"), text(p, "thumb"), text(p, "title")));
            }
        }
        if (file.isEmpty()) {
            String appData = System.getenv("APPDATA");
            File windows = appData == null ? null : new File(appData, "Microsoft/Windows/Themes/TranscodedWallpaper");
            if (windows != null && windows.isFile()) file = windows.getPath();
        }
        desktopTitle = title;
        desktop = file;
        pictures = List.copyOf(found);
        listRead = at;
    }

    private static String text(JsonObject from, String key) {
        return from.has(key) && from.get(key).isJsonPrimitive() ? from.get(key).getAsString() : "";
    }

    private static String keyOf(String path) {
        File file = new File(path);
        return path.isEmpty() ? "" : path + "|" + file.lastModified() + "|" + file.length();
    }

    // ------------------------------------------------------------ textures

    /**
     * The picture cut to {@code w} by {@code h} screen pixels with round corners, or null until it is there.
     * After a change the old one stays until the new one is ready.
     */
    public static Identifier panel(int w, int h, int radius) {
        String file = file();
        if (file.isEmpty() || w <= 0 || h <= 0) return null;
        int blur = CrystalMenu.wallpaperBlur();
        return texture(PANEL, file + "|" + version + "|" + w + "x" + h + "|" + radius + "|" + blur, file, w, h, radius, blur);
    }

    public static Identifier thumb(Picture picture, int w, int h, int radius) {
        String file = picture.thumb.isEmpty() ? picture.file : picture.thumb;
        return texture(THUMBS.computeIfAbsent(picture.file, k -> new Texture()), w + "x" + h, file, w, h, radius, 0);
    }

    private static Identifier texture(Texture slot, String key, String file, int w, int h, int radius, int blur) {
        if (key.equals(slot.key)) return slot.id;
        slot.key = key;
        READER.execute(() -> {
            // Dragging a slider asks many times: only the last one counts.
            if (!key.equals(slot.key)) return;
            NativeImage image;
            try {
                BufferedImage read = read(new File(file), w);
                if (read == null) return;
                image = finish(cover(read, w, h), radius, blur * h / 400);
            } catch (IOException | RuntimeException e) {
                CrystalClient.LOGGER.warn("[Blossom] Wallpaper not readable: {}", e.toString());
                return;
            }
            Minecraft mc = Minecraft.getInstance();
            mc.execute(() -> {
                if (!key.equals(slot.key)) {
                    image.close();
                    return;
                }
                Identifier before = slot.id, id = Identifier.fromNamespaceAndPath("crystal", "wallpaper/" + count++);
                mc.getTextureManager().register(id, TextureCompat.create(id::toString, image));
                slot.id = id;
                // Not in the middle of a frame that still draws it.
                if (before != null) mc.execute(() -> mc.getTextureManager().release(before));
            });
        });
        return slot.id;
    }

    // ------------------------------------------------------------ pictures

    /** The first frame, with pixels left out while decoding when it is more than twice as wide as needed. */
    private static BufferedImage read(File file, int width) throws IOException {
        try (ImageInputStream in = ImageIO.createImageInputStream(file)) {
            Iterator<ImageReader> readers = in == null ? null : ImageIO.getImageReaders(in);
            if (readers == null || !readers.hasNext()) return null;
            ImageReader reader = readers.next();
            try {
                reader.setInput(in, true, true);
                int step = Math.max(1, reader.getWidth(0) / (2 * width));
                ImageReadParam param = reader.getDefaultReadParam();
                param.setSourceSubsampling(step, step, 0, 0);
                return reader.read(0, param);
            } finally {
                reader.dispose();
            }
        }
    }

    /** The middle of the picture filling {@code w} by {@code h}; null stays null. */
    private static BufferedImage cover(BufferedImage from, int w, int h) {
        if (from == null) return null;
        float scale = Math.max(w / (float) from.getWidth(), h / (float) from.getHeight());
        int sw = Math.round(from.getWidth() * scale), sh = Math.round(from.getHeight() * scale);
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.drawImage(from, (w - sw) / 2, (h - sh) / 2, sw, sh, null);
        g.dispose();
        return out;
    }

    private static int[] rgb(BufferedImage image) {
        return image == null ? new int[0] : image.getRGB(0, 0, image.getWidth(), image.getHeight(), null, 0, image.getWidth());
    }

    private static NativeImage finish(BufferedImage image, int radius, int blur) {
        int w = image.getWidth(), h = image.getHeight();
        int[] pixels = rgb(image);
        // Three box blurs look like a soft one.
        for (int i = 0; i < 3 && blur > 0; i++) {
            pixels = blurRows(pixels, w, h, blur);
            pixels = blurRows(pixels, h, w, blur);
        }
        NativeImage out = new NativeImage(w, h, false);
        for (int y = 0; y < h; y++) for (int x = 0; x < w; x++) {
            // How far the pixel lies inside the round corner next to it, for a smooth edge.
            double dx = Math.max(0, Math.max(radius - x - 0.5, x + 0.5 - (w - radius))), dy = Math.max(0, Math.max(radius - y - 0.5, y + 0.5 - (h - radius)));
            double inside = dx > 0 && dy > 0 ? Math.max(0, Math.min(1, radius - Math.sqrt(dx * dx + dy * dy) + 0.5)) : 1;
            out.setPixel(x, y, (int) Math.round(255 * inside) << 24 | pixels[y * w + x] & 0xFFFFFF);
        }
        return out;
    }

    /** Averages along the rows and turns the picture on its side, so a second call does the columns. */
    private static int[] blurRows(int[] in, int w, int h, int r) {
        int[] out = new int[in.length];
        int n = 2 * r + 1;
        for (int y = 0; y < h; y++) {
            int row = y * w, red = 0, green = 0, blue = 0;
            for (int i = -r; i <= r; i++) {
                int c = in[row + Math.max(0, Math.min(w - 1, i))];
                red += c >> 16 & 255; green += c >> 8 & 255; blue += c & 255;
            }
            for (int x = 0; x < w; x++) {
                out[x * h + y] = 0xFF000000 | red / n << 16 | green / n << 8 | blue / n;
                int add = in[row + Math.min(w - 1, x + r + 1)], drop = in[row + Math.max(0, x - r)];
                red += (add >> 16 & 255) - (drop >> 16 & 255);
                green += (add >> 8 & 255) - (drop >> 8 & 255);
                blue += (add & 255) - (drop & 255);
            }
        }
        return out;
    }

    // ------------------------------------------------------------ colour

    private static final int BINS = 36;

    /** The same choice the launcher makes (wallpaperColors.ts): the strongest hue, light enough to read on black. */
    static Integer accentOf(int[] argb) {
        if (argb.length == 0) return null;
        double[] weight = new double[BINS], sat = new double[BINS];
        double colour = 0;
        for (int p : argb) {
            double r = (p >> 16 & 255) / 255.0, g = (p >> 8 & 255) / 255.0, b = (p & 255) / 255.0;
            double max = Math.max(r, Math.max(g, b)), chroma = max - Math.min(r, Math.min(g, b)), light = max - chroma / 2;
            if (chroma < 0.08) continue;
            double hue = max == r ? ((g - b) / chroma + 6) % 6 : max == g ? (b - r) / chroma + 2 : (r - g) / chroma + 4;
            int bin = (int) (hue / 6 * BINS) % BINS;
            weight[bin] += chroma * chroma;
            sat[bin] += chroma / (1 - Math.abs(2 * light - 1)) * chroma * chroma;
            colour += chroma * chroma;
        }
        // Black and white.
        if (colour / argb.length < 0.002) return 0xFFF2F2F2;
        int best = 0;
        double most = -1;
        for (int i = 0; i < BINS; i++) {
            // Neighbouring hues belong together: red lies on both ends of the circle.
            double sum = weight[i] + 0.6 * (weight[(i + 1) % BINS] + weight[(i + BINS - 1) % BINS]);
            if (sum > most) { most = sum; best = i; }
        }
        double hue = (best + 0.5) * 360 / BINS;
        double strength = Math.max(0.6, Math.min(0.95, weight[best] == 0 ? 0 : sat[best] / weight[best]));
        return hsl(hue, strength, hue > 215 && hue < 290 ? 0.7 : hue > 40 && hue < 190 ? 0.56 : 0.64);
    }

    private static int hsl(double h, double s, double l) {
        double a = s * Math.min(l, 1 - l);
        int out = 0xFF;
        for (int n : new int[]{0, 8, 4}) {
            double k = (n + h / 30) % 12;
            out = out << 8 | (int) Math.round(255 * (l - a * Math.max(-1, Math.min(Math.min(k - 3, 9 - k), 1))));
        }
        return out;
    }
}
