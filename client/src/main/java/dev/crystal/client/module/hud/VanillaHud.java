package dev.crystal.client.module.hud;

import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;

/** Minecraft's own hotbar, hearts and hunger bar as elements of the HUD editor. Applied by MixinVanillaHud. */
public class VanillaHud extends Module {

    public final Part hotbar = new Part("Hotbar", -91, 29, 182, 29);
    public final Part hearts = new Part("Herzen", -91, 49, 81, 19);
    public final Part hunger = new Part("Hunger", 10, 49, 81, 19);
    public final List<Part> parts = List.of(hotbar, hearts, hunger);

    public VanillaHud() {
        super("MinecraftHUD", "Hotbar, Herzen und Hunger verschieben: einschalten, dann im HUD-Editor ziehen", ModuleCategory.HUD);
    }

    @Override
    public List<Setting<?>> getSettings() {
        List<Setting<?>> all = new ArrayList<>();
        for (Part part : parts) {
            all.add(new SliderSetting(part.getName() + " Größe", part::getScale, part::setScale, 0.5f, HudModule.LARGEST, 0.1f, 1));
            all.add(new Offset(part.getName() + " X", part, true));
            all.add(new Offset(part.getName() + " Y", part, false));
        }
        return all;
    }

    /** Where the editor put a part, saved but not shown as a row. */
    private static final class Offset extends SliderSetting {
        Offset(String name, Part part, boolean x) {
            super(name, () -> (float) (x ? part.dx : part.dy), v -> { if (x) part.dx = Math.round(v); else part.dy = Math.round(v); }, -4000f, 4000f, 1f, 0);
        }

        @Override
        public boolean isHidden() { return true; }
    }

    /** One movable piece. It keeps its distance to Minecraft's own spot, so another window size moves it along. */
    public static final class Part extends HudModule {
        private final int fromMiddle, fromBottom, w, h;
        private int dx, dy;

        private Part(String name, int fromMiddle, int fromBottom, int w, int h) {
            super(name, "", 0, 0);
            this.fromMiddle = fromMiddle;
            this.fromBottom = fromBottom;
            this.w = w;
            this.h = h;
        }

        private int homeX() { return mc.getWindow().getGuiScaledWidth() / 2 + fromMiddle; }
        private int homeY() { return mc.getWindow().getGuiScaledHeight() - fromBottom; }

        @Override
        protected boolean isLine() { return false; }

        public int width() { return Math.round(w * getScale()); }
        public int height() { return Math.round(h * getScale()); }

        @Override
        public int getX() { return Math.max(0, Math.min(mc.getWindow().getGuiScaledWidth() - width(), homeX() + dx)); }

        @Override
        public int getY() { return Math.max(0, Math.min(mc.getWindow().getGuiScaledHeight() - height(), homeY() + dy)); }

        @Override
        public void setPosition(int x, int y) {
            dx = x - homeX();
            dy = y - homeY();
        }

        /** The editor's minus button: back to where Minecraft has it. */
        @Override
        public void setEnabled(boolean on) {
            if (on) return;
            dx = dy = 0;
            setScale(1f);
        }

        @Override
        public String getText() { return ""; }

        /** From here on the piece lands at its new place. */
        public void apply(GuiGraphics ctx) {
            float s = getScale();
            ctx.pose().translate(getX(), getY());
            ctx.pose().scale(s, s);
            ctx.pose().translate(-homeX(), -homeY());
        }

        /** Takes {@link #apply} back, for pieces Minecraft draws inside this one. */
        public void undo(GuiGraphics ctx) {
            float s = 1f / getScale();
            ctx.pose().translate(homeX(), homeY());
            ctx.pose().scale(s, s);
            ctx.pose().translate(-getX(), -getY());
        }
    }
}
