package dev.crystal.client.util;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

/**
 * Up to three keys in one number, nine bits each, so whatever remembers a key can hold several and any of
 * them counts. A single key is its plain GLFW number, as it always was in the config; -1 is none.
 * The mouse's buttons are keys as well, from {@link #MOUSE} on.
 */
public final class Keys {
    /** The mouse's button 0; left and right cannot be chosen. */
    public static final int MOUSE = 400;
    private static final int BITS = 9, MASK = (1 << BITS) - 1, MOST = 3;

    private static final boolean[] mouse = new boolean[8];

    private Keys() {}

    /** Whether one of these keys is held. */
    public static boolean down(Minecraft mc, int keys) {
        if (keys == GLFW.GLFW_KEY_UNKNOWN) return false;
        for (int rest = keys; rest > 0; rest >>>= BITS) {
            int key = rest & MASK;
            if (key >= MOUSE ? mouseDown(mc, key - MOUSE) : InputConstants.isKeyDown(mc.getWindow(), key)) return true;
        }
        return false;
    }

    /** The left button right now. The game's own MouseHandler.isLeftPressed stands still while a screen is open. */
    public static boolean leftDown(Minecraft mc) { return mouseDown(mc, 0); }

    private static boolean mouseDown(Minecraft mc, int button) {
        //? if >=1.21.9 {
        long window = mc.getWindow().handle();
        //?} else
        /*long window = mc.getWindow().getWindow();*/
        return GLFW.glfwGetMouseButton(window, button) == GLFW.GLFW_PRESS;
    }

    public static boolean has(int keys, int key) {
        if (keys == GLFW.GLFW_KEY_UNKNOWN || key <= 0) return false;
        for (int rest = keys; rest > 0; rest >>>= BITS) if ((rest & MASK) == key) return true;
        return false;
    }

    public static int count(int keys) {
        int n = 0;
        if (keys != GLFW.GLFW_KEY_UNKNOWN) for (int rest = keys; rest > 0; rest >>>= BITS) n++;
        return n;
    }

    public static boolean canAdd(int keys) { return count(keys) > 0 && count(keys) < MOST; }

    /** These keys and one more. */
    public static int with(int keys, int key) {
        if (count(keys) == 0) return key;
        return key <= 0 || has(keys, key) || !canAdd(keys) ? keys : keys | key << BITS * count(keys);
    }

    /** What each of them is called, "C / Maus 4". */
    public static String names(int keys) {
        if (count(keys) == 0) return "Keine";
        StringBuilder names = new StringBuilder();
        for (int rest = keys; rest > 0; rest >>>= BITS) {
            int key = rest & MASK;
            if (!names.isEmpty()) names.append(" / ");
            names.append(key < MOUSE ? KeyNames.of(key) : key == MOUSE + 2 ? "Mausrad" : "Maus " + (key - MOUSE + 1));
        }
        return names.toString();
    }

    /** Once a tick: tells about each mouse button that went down since the last one. */
    public static void pollMouse(Minecraft mc, java.util.function.IntConsumer pressed) {
        for (int i = 2; i < mouse.length; i++) {
            boolean down = mouseDown(mc, i);
            if (down && !mouse[i]) pressed.accept(MOUSE + i);
            mouse[i] = down;
        }
    }
}
