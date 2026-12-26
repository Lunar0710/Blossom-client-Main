package dev.crystal.client.util;

import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** What a key is called wherever Blossom shows one. */
public final class KeyNames {

    private KeyNames() {}

    public static String of(int key) {
        if (key == GLFW.GLFW_KEY_UNKNOWN) return "Keine";
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F25) return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        if (key >= GLFW.GLFW_KEY_KP_0 && key <= GLFW.GLFW_KEY_KP_9) return "Num " + (key - GLFW.GLFW_KEY_KP_0);
        return switch (key) {
            case GLFW.GLFW_KEY_LEFT_SHIFT -> "L Shift";
            case GLFW.GLFW_KEY_RIGHT_SHIFT -> "R Shift";
            case GLFW.GLFW_KEY_LEFT_CONTROL -> "L Strg";
            case GLFW.GLFW_KEY_RIGHT_CONTROL -> "R Strg";
            case GLFW.GLFW_KEY_LEFT_ALT -> "L Alt";
            case GLFW.GLFW_KEY_RIGHT_ALT -> "Alt Gr";
            case GLFW.GLFW_KEY_LEFT_SUPER -> "L Win";
            case GLFW.GLFW_KEY_RIGHT_SUPER -> "R Win";
            case GLFW.GLFW_KEY_MENU -> "Menü";
            case GLFW.GLFW_KEY_SPACE -> "Leer";
            case GLFW.GLFW_KEY_TAB -> "Tab";
            case GLFW.GLFW_KEY_CAPS_LOCK -> "Caps";
            case GLFW.GLFW_KEY_ENTER -> "Enter";
            case GLFW.GLFW_KEY_BACKSPACE -> "Rücktaste";
            case GLFW.GLFW_KEY_ESCAPE -> "Esc";
            case GLFW.GLFW_KEY_INSERT -> "Einfg";
            case GLFW.GLFW_KEY_DELETE -> "Entf";
            case GLFW.GLFW_KEY_HOME -> "Pos1";
            case GLFW.GLFW_KEY_END -> "Ende";
            case GLFW.GLFW_KEY_PAGE_UP -> "Bild auf";
            case GLFW.GLFW_KEY_PAGE_DOWN -> "Bild ab";
            case GLFW.GLFW_KEY_UP -> "Pfeil hoch";
            case GLFW.GLFW_KEY_DOWN -> "Pfeil runter";
            case GLFW.GLFW_KEY_LEFT -> "Pfeil links";
            case GLFW.GLFW_KEY_RIGHT -> "Pfeil rechts";
            case GLFW.GLFW_KEY_PRINT_SCREEN -> "Druck";
            case GLFW.GLFW_KEY_SCROLL_LOCK -> "Rollen";
            case GLFW.GLFW_KEY_PAUSE -> "Pause";
            case GLFW.GLFW_KEY_NUM_LOCK -> "Num";
            case GLFW.GLFW_KEY_KP_ENTER -> "Num Enter";
            case GLFW.GLFW_KEY_KP_ADD -> "Num +";
            case GLFW.GLFW_KEY_KP_SUBTRACT -> "Num -";
            case GLFW.GLFW_KEY_KP_MULTIPLY -> "Num *";
            case GLFW.GLFW_KEY_KP_DIVIDE -> "Num /";
            case GLFW.GLFW_KEY_KP_DECIMAL -> "Num ,";
            default -> {
                String name = GLFW.glfwGetKeyName(key, 0);
                yield name != null && !name.isBlank() ? name.toUpperCase(Locale.ROOT) : "Taste " + key;
            }
        };
    }
}
