package dev.crystal.client.gui;

import dev.crystal.client.module.ModuleManager;
import dev.crystal.client.module.hud.ArmorDisplay;
import dev.crystal.client.module.hud.FpsBench;
import dev.crystal.client.module.hud.FrameGraph;
import dev.crystal.client.module.hud.HudModule;
import dev.crystal.client.module.player.DurabilityWarning;
import dev.crystal.client.module.player.LowHealthWarning;
import dev.crystal.client.util.ColorUtil;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import dev.crystal.client.module.hud.HudRenderable;
import dev.crystal.client.module.hud.Keystrokes;

public class CrystalHUD {

    private final ModuleManager moduleManager;

    public CrystalHUD(ModuleManager moduleManager) {
        this.moduleManager = moduleManager;
    }

    public void render(GuiGraphics context, float tickDelta) {
        // Once per frame; a constant false outside the steady frame rate bench. From 1.21.6 on HudReuse counts.
        //? if <1.21.6 {
        /*if (dev.crystal.client.util.BenchClock.COUNT) dev.crystal.client.util.BenchClock.frame();
        *///?}
        // The module menu is see-through; the HUD would sit right behind its text.
        if (Minecraft.getInstance().screen instanceof PanelScreen) return;
        ScreenshotToast.draw(context);
        if (HudProfiler.ON) { renderProfiled(context); return; }
        for (dev.crystal.client.module.Module module : moduleManager.getModules()) {
            if (module.isEnabled()) drawOnScreen(context, module);
        }
        dev.crystal.client.module.render.HitMarker marker = moduleManager.getEnabled(dev.crystal.client.module.render.HitMarker.class);
        if (marker != null) marker.draw(context, context.guiWidth(), context.guiHeight());
        dev.crystal.client.module.render.HitDirection direction = moduleManager.getEnabled(dev.crystal.client.module.render.HitDirection.class);
        if (direction != null) direction.draw(context, context.guiWidth(), context.guiHeight());
        dev.crystal.client.module.render.Zoom zoom = moduleManager.getEnabled(dev.crystal.client.module.render.Zoom.class);
        if (zoom != null) zoom.drawFactor(context);
    }

    /** Same as render, timing each element (see HudProfiler). */
    private void renderProfiled(GuiGraphics context) {
        for (dev.crystal.client.module.Module module : moduleManager.getModules()) {
            if (!module.isEnabled()) continue;
            long t = System.nanoTime();
            drawOnScreen(context, module);
            HudProfiler.add(module.getName(), System.nanoTime() - t);
        }
        dev.crystal.client.module.render.HitMarker marker = moduleManager.getEnabled(dev.crystal.client.module.render.HitMarker.class);
        if (marker != null) marker.draw(context, context.guiWidth(), context.guiHeight());
        dev.crystal.client.module.render.HitDirection direction = moduleManager.getEnabled(dev.crystal.client.module.render.HitDirection.class);
        if (direction != null) direction.draw(context, context.guiWidth(), context.guiHeight());
        dev.crystal.client.module.render.Zoom zoom = moduleManager.getEnabled(dev.crystal.client.module.render.Zoom.class);
        if (zoom != null) zoom.drawFactor(context);
        HudProfiler.frame();
    }

    /**
     * Positions are fixed numbers from the corner. With a smaller window or a bigger GUI scale they can lie
     * outside the picture; the element then sits at the edge instead of being on and nowhere to be seen.
     */
    private void drawOnScreen(GuiGraphics context, dev.crystal.client.module.Module module) {
        if (module instanceof HudModule element && !element.showsNow()) return;
        int[] by = module instanceof HudModule hud ? outside(hud, context.guiWidth(), context.guiHeight()) : null;
        if (by == null) {
            drawModule(context, module);
            return;
        }
        context.pose().pushMatrix();
        context.pose().translate(by[0], by[1]);
        drawModule(context, module);
        context.pose().popMatrix();
    }

    /** How far {x, y} an element has to move to be fully on the screen, or null if it is. */
    private int[] outside(HudModule module, int width, int height) {
        int[] b = bounds(module);
        int dx = Math.max(-b[0], Math.min(0, width - b[2])), dy = Math.max(-b[1], Math.min(0, height - b[3]));
        return dx == 0 && dy == 0 ? null : new int[]{dx, dy};
    }

    /** The editor works with the real positions, so there the move is for good. */
    public void bringBack(HudModule module, int width, int height) {
        int[] by = outside(module, width, height);
        if (by != null) module.setPosition(module.getX() + by[0], module.getY() + by[1]);
    }

    /**
     * Draws one module at its own position. Keystrokes, the icon Armor HUD and
     * the warnings have their own drawing; everything else styled through
     * HudModule gets the same treatment, so a new HUD module needs nothing here.
     */
    public void drawModule(GuiGraphics context, dev.crystal.client.module.Module module) {
        // Text inside an enlarged element needs the bigger letters (GuiRender.styled).
        float before = GuiRender.scalePixels(module instanceof HudModule hud ? hud.getScale() : 1f);
        try {
            draw(context, module);
        } finally {
            GuiRender.setPixels(before);
        }
    }

    private void draw(GuiGraphics context, dev.crystal.client.module.Module module) {
            if (module instanceof Keystrokes keys) {
                drawKeystrokes(context, keys);
            } else if (module instanceof ArmorDisplay armor && armor.isIconStyle()) {
                drawArmor(context, armor);
            } else if (module instanceof LowHealthWarning warning) {
                drawLowHealth(context, warning);
            } else if (module instanceof DurabilityWarning warning) {
                drawDurabilityWarning(context, warning);
            } else if (module instanceof FrameGraph graph) {
                drawFrameGraph(context, graph);
            } else if (module instanceof FpsBench bench) {
                drawFpsBench(context, bench);
            } else if (module instanceof dev.crystal.client.module.hud.InventoryHUD inventory) {
                drawInventory(context, inventory);
            } else if (module instanceof dev.crystal.client.module.hud.TargetHUD target) {
                drawTarget(context, target);
            } else if (module instanceof dev.crystal.client.module.hud.FightReport report) {
                FightCard.draw(context, report, inEditor());
            } else if (module instanceof dev.crystal.client.module.hud.KillBanner banner) {
                KillBannerCard.draw(context, banner, inEditor());
            } else if (module instanceof dev.crystal.client.module.player.PotionEffectsDisplay effects) {
                drawEffects(context, effects);
            } else if (module instanceof dev.crystal.client.module.hud.PickupLog pickups) {
                drawPickups(context, pickups);
            } else if (module instanceof dev.crystal.client.module.player.Cooldowns cooldowns) {
                drawCooldowns(context, cooldowns);
            } else if (module instanceof dev.crystal.client.module.hud.MediaPlayer spotify) {
                MediaCard.draw(context, spotify);
            } else if (module instanceof HudModule hud && itemRow(hud) != null) {
                drawItemRow(context, hud, itemRow(hud));
            } else if (module instanceof HudModule hud) {
                drawStyledText(context, hud);
            } else if (module instanceof HudRenderable renderable) {
                drawPlainText(context, renderable.getText(), renderable.getX(), renderable.getY());
            }
    }

    /**
     * Screen rectangle {x1, y1, x2, y2} a HUD module occupies, including its
     * background padding and scale. Used by the HUD editor for hit testing and
     * outlines. Elements that currently show nothing get a small stand-in box
     * so they can still be grabbed.
     */
    public int[] bounds(HudModule module) {
        Minecraft mc = Minecraft.getInstance();
        int x = module.getX(), y = module.getY();
        if (module instanceof Keystrokes keys) {
            int size = keys.getKeySize(), gap = keys.getGap();
            int w = 3 * size + 2 * gap;
            int h = 2 * size + gap;
            if (keys.isShowClicks()) h += size + gap;
            if (keys.showsSpace()) h += Keystrokes.SPACE_H + gap;
            return new int[]{x, y, x + w, y + h};
        }
        if (module instanceof dev.crystal.client.module.hud.VanillaHud.Part part) {
            return new int[]{x, y, x + part.width(), y + part.height()};
        }
        float s = module.getScale();
        if (module instanceof dev.crystal.client.module.hud.InventoryHUD) {
            return new int[]{x - Math.round(2 * s), y - Math.round(2 * s), x + Math.round((INV_W + 2) * s), y + Math.round((INV_H + 2) * s)};
        }
        if (module instanceof dev.crystal.client.module.hud.TargetHUD) {
            return new int[]{x, y, x + Math.round(TGT_W * s), y + Math.round(TGT_H * s)};
        }
        if (module instanceof dev.crystal.client.module.hud.KillBanner) {
            return new int[]{x, y, x + Math.round(KillBannerCard.W * s), y + Math.round(KillBannerCard.H * s)};
        }
        if (module instanceof dev.crystal.client.module.hud.FightReport) {
            return new int[]{x, y, x + Math.round(FightCard.W * s), y + Math.round(FightCard.H * s)};
        }
        if (module instanceof dev.crystal.client.module.player.PotionEffectsDisplay) {
            return new int[]{x, y, x + Math.round(FX_W * s), y + Math.round(Math.max(1, lastEffectCount) * FX_ROW * s)};
        }
        if (module instanceof dev.crystal.client.module.hud.PickupLog) {
            return new int[]{x, y, x + Math.round(pickupWidth * s), y + Math.round(pickupRows * PICK_ROW * s)};
        }
        if (module instanceof dev.crystal.client.module.player.Cooldowns cooldowns) {
            int n = Math.max(1, lastCooldownCount);
            return new int[]{x - Math.round(2 * s), y - Math.round(2 * s), x + Math.round((n * CD_SLOT + 2) * s), y + Math.round((CD_H + 2) * s)};
        }
        if (module instanceof dev.crystal.client.module.hud.MediaPlayer media) {
            return new int[]{x, y, x + Math.round(MediaCard.W * s), y + Math.round(MediaCard.height(media) * s)};
        }
        if (module instanceof FpsBench) {
            return new int[]{x - Math.round(6 * s), y - Math.round(5 * s), x + Math.round((BENCH_W + 6) * s), y + Math.round((BENCH_H + 5) * s)};
        }
        if (module instanceof FrameGraph graph) {
            int[] size = frameGraphSize(graph);
            return new int[]{x - Math.round(3 * s), y - Math.round(2 * s), x + Math.round((size[0] + 3) * s), y + Math.round((size[1] + 2) * s)};
        }
        if (module instanceof ArmorDisplay armor && armor.isIconStyle()) {
            int[] size = armorSize(armor);
            return new int[]{x - Math.round(3 * s), y - Math.round(3 * s), x + Math.round((size[0] + 3) * s), y + Math.round((size[1] + 3) * s)};
        }
        var row = itemRow(module);
        if (row != null) {
            return new int[]{x - Math.round(2 * s), y - Math.round(2 * s), x + Math.round((Math.max(24, rowWidth(row)) + 3) * s), y + Math.round(18 * s)};
        }
        String text = module.getDisplayText();
        int w = text == null || text.isEmpty() ? 40 : line(module, text).width;
        int pad = module.padding();
        if ((module.isCrystalLook() || module.isClean()) && !module.hasBackground()) {
            return new int[]{x - Math.round((3 + pad) * s), y - Math.round((2 + pad) * s), x + Math.round((w + 3 + pad) * s), y + Math.round((9 + pad) * s)};
        }
        return new int[]{x - Math.round((4 + pad) * s), y - Math.round((3 + pad) * s), x + Math.round((w + 4 + pad) * s), y + Math.round((11 + pad) * s)};
    }

    /** Unscaled {width, height} of the icon Armor HUD; a stand-in size when nothing is worn. */
    private int[] armorSize(ArmorDisplay module) {
        Minecraft mc = Minecraft.getInstance();
        List<ItemStack> stacks = module.getShownStacks();
        int count = Math.max(1, stacks.size());
        int labelWidth = stacks.isEmpty() ? 24 : 0;
        for (ItemStack stack : stacks) labelWidth = Math.max(labelWidth, mc.font.width(module.labelFor(stack)));
        int cellW = 16 + (labelWidth > 0 ? 3 + labelWidth : 0);
        int w = module.isHorizontal() ? count * cellW + (count - 1) * 6 : cellW;
        int h = module.isHorizontal() ? 16 : count * 16 + (count - 1) * 2;
        return new int[]{w, h};
    }

    /**
     * Draws a HUD module centred in a box (the menu's live preview), by moving it
     * there for this one draw and putting it straight back.
     */
    public void drawCentered(GuiGraphics context, HudModule module, int boxX1, int boxY1, int boxX2, int boxY2) {
        int oldX = module.getX(), oldY = module.getY();
        module.setPosition(0, 0);
        int[] b = bounds(module);
        int w = b[2] - b[0], h = b[3] - b[1];
        module.setPosition((boxX1 + boxX2) / 2 - w / 2 - b[0], (boxY1 + boxY2) / 2 - h / 2 - b[1]);
        try {
            drawModule(context, module);
        } finally {
            module.setPosition(oldX, oldY);
        }
    }

    /**
     * Red edge that pulses while health is low, stronger the lower it gets.
     * Built from bands because DrawContext only has vertical gradients.
     */
    private void drawLowHealth(GuiGraphics context, LowHealthWarning module) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.player.isCreative() || mc.player.isSpectator()) return;
        float health = mc.player.getHealth();
        if (health <= 0 || health > module.getThreshold()) return;

        float severity = 1f - (health - 1f) / Math.max(1f, module.getThreshold());
        float pulse = module.pulse(severity);
        int edge = module.colorAt(severity);
        int maxAlpha = Math.round(170 * module.getIntensity() * Math.max(0.35f, severity) * pulse);

        int w = context.guiWidth();
        int h = context.guiHeight();
        int depth = Math.max(12, Math.min(w, h) / 6);
        int bands = 10;
        for (int i = 0; i < bands; i++) {
            float t = 1f - i / (float) bands;
            int color = GuiRender.withAlpha(edge, Math.round(maxAlpha * t * t / 2.2f));
            int inset = depth * i / bands;
            int next = depth * (i + 1) / bands;
            context.fill(0, inset, w, next, color);                 // top
            context.fill(0, h - next, w, h - inset, color);         // bottom
            context.fill(inset, next, next, h - next, color);       // left
            context.fill(w - next, next, w - inset, h - next, color); // right
        }
    }

    /** "Chestplate at 7%" above the hotbar, with the item icon, blinking gently. */
    private void drawDurabilityWarning(GuiGraphics context, DurabilityWarning module) {
        ItemStack stack = module.findWornItem();
        if (stack == null) return;
        Minecraft mc = Minecraft.getInstance();

        int percent = Math.round((1f - (float) stack.getDamageValue() / stack.getMaxDamage()) * 100);
        String text = stack.getHoverName().getString() + " " + percent + "%";
        int textW = mc.font.width(text);
        int totalW = 16 + 4 + textW;
        int x = (context.guiWidth() - totalW) / 2;
        int y = context.guiHeight() - 72;

        boolean blinkOn = System.currentTimeMillis() / 450 % 2 == 0;
        GuiRender.roundedRect(context, x - 5, y - 3, x + totalW + 5, y + 19, 0x99000000);
        GuiRender.roundedOutline(context, x - 5, y - 3, x + totalW + 5, y + 19, blinkOn ? 0xFFC94F49 : 0x66C94F49);
        context.renderItem(stack, x, y);
        context.drawString(mc.font, text, x + 20, y + 4, blinkOn ? 0xFFE3938E : 0xFFC94F49, true);
    }

    private static final int GRAPH_H = 24;
    private static final int INV_W = 9 * 18, INV_H = 3 * 18;

    /** The 27 main inventory slots (inventory slots 9 to 35), with counts. */
    private void drawInventory(GuiGraphics context, dev.crystal.client.module.hud.InventoryHUD module) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        float scale = module.getScale();
        context.pose().pushMatrix();
        context.pose().translate(module.getX(), module.getY());
        context.pose().scale(scale, scale);
        if (module.hasPanel()) GuiRender.roundedRect(context, -2, -2, INV_W + 2, INV_H + 2, module.panelCorners(5), module.panelColor(0xA8080809));
        var inventory = mc.player.getInventory();
        for (int i = 0; i < 27; i++) {
            ItemStack stack = inventory.getItem(9 + i);
            int sx = (i % 9) * 18 + 1, sy = (i / 9) * 18 + 1;
            GuiRender.roundedRect(context, sx, sy, sx + 16, sy + 16, 2, 0x12FFFFFF);
            if (stack.isEmpty()) continue;
            context.renderItem(stack, sx, sy);
            if (stack.getCount() > 1) {
                String count = String.valueOf(stack.getCount());
                // Drawn on top of the item, bottom right like the vanilla slot number.
                context.drawString(mc.font, count, sx + 17 - mc.font.width(count), sy + 9, 0xFFFFFFFF, true);
            }
        }
        context.pose().popMatrix();
    }

    private static final int TGT_W = 150, TGT_H = 40, FX_W = 132, FX_ROW = 14;
    private int lastEffectCount = 1;

    /** Health from full to empty: green, then yellow, then red. */
    private static int healthColor(float fraction) {
        fraction = Math.max(0f, Math.min(1f, fraction));
        return fraction > 0.5f ? GuiRender.blend(0xFFE8C547, 0xFF3DBE7A, (fraction - 0.5f) * 2f)
                : GuiRender.blend(0xFFE5484D, 0xFFE8C547, fraction * 2f);
    }

    /**
     * TargetHUD: the target's name, a health bar in green to red, their health
     * and armour (and yours next to it), and how far away they are.
     */
    private void drawTarget(GuiGraphics context, dev.crystal.client.module.hud.TargetHUD module) {
        Minecraft mc = Minecraft.getInstance();
        net.minecraft.world.entity.LivingEntity target = module.target();
        boolean sample = target == null && inEditor();
        if (target == null && !sample) return;
        String name = sample ? "Steve_PvP" : target.getName().getString();
        float hp = sample ? 13f : target.getHealth() + target.getAbsorptionAmount();
        float max = sample ? 20f : Math.max(1f, target.getMaxHealth());
        int armor = sample ? 15 : target.getArmorValue();
        float dist = sample ? 3.2f : (float) Math.sqrt(mc.player.distanceToSqr(target));
        int text = module.getEffectiveTextColor() | 0xFF000000;
        float s = module.getScale();
        context.pose().pushMatrix();
        context.pose().translate(module.getX(), module.getY());
        context.pose().scale(s, s);
        GuiRender.roundedRect(context, 0, 0, TGT_W, TGT_H, module.panelCorners(8), module.panelColor(0xE0070708));
        if (!module.isClean()) GuiRender.roundedOutline(context, 0, 0, TGT_W, TGT_H, 8, 0x14FFFFFF);
        // Initial in a round well, then name and distance.
        GuiRender.circle(context, 16, 16, 10, 0x14FFFFFF);
        var info = target instanceof net.minecraft.world.entity.player.Player player && mc.player.connection != null
                ? mc.player.connection.getPlayerInfo(player.getUUID()) : null;
        if (info != null) net.minecraft.client.gui.components.PlayerFaceRenderer.draw(context, info.getSkin(), 8, 8, 16);
        String initial = info != null ? "" : name.isEmpty() ? "?" : name.substring(0, 1).toUpperCase(java.util.Locale.ROOT);
        GuiRender.boldText(context, initial, 16 - GuiRender.boldWidth(initial) / 2, 12, text);
        context.drawString(mc.font, GuiRender.uiBold(GuiRender.trimToWidth(name, 86)), 32, 7, text, false);
        String d = String.format(java.util.Locale.ROOT, "%.1f m", dist);
        GuiRender.scaledText(context, d, TGT_W - 8 - GuiRender.scaledWidth(d, 0.8f), 8, 0.8f, dist <= 3f ? 0xFF5BE08C : GuiRender.withAlpha(text, 0x99));
        // Health: bar, value; armour next to it; yours in grey for the comparison.
        String hpText = String.format(java.util.Locale.ROOT, "%.1f", hp / 2f) + " \u2764";
        GuiRender.scaledText(context, hpText, 32, 18, 0.85f, healthColor(hp / max));
        String armorText = armor + " \u26E8";
        GuiRender.scaledText(context, armorText, 32 + GuiRender.scaledWidth(hpText, 0.85f) + 8, 18, 0.85f, GuiRender.withAlpha(text, 0xB0));
        if (module.hands()) {
            // What they hold: the sword or crystal, and whether there is a totem in the other hand.
            int hx = 32 + GuiRender.scaledWidth(hpText, 0.85f) + 8 + GuiRender.scaledWidth(armorText, 0.85f) + 5;
            for (ItemStack held : sample ? List.of(new ItemStack(net.minecraft.world.item.Items.DIAMOND_SWORD), new ItemStack(net.minecraft.world.item.Items.TOTEM_OF_UNDYING))
                    : List.of(target.getMainHandItem(), target.getOffhandItem())) {
                if (held.isEmpty()) continue;
                context.pose().pushMatrix();
                context.pose().translate(hx, 16);
                context.pose().scale(0.72f, 0.72f);
                context.renderItem(held, 0, 0);
                context.pose().popMatrix();
                hx += 13;
            }
        }
        if (module.compare() && mc.player != null && !sample) {
            float mine = mc.player.getHealth() + mc.player.getAbsorptionAmount();
            String you = "Du " + String.format(java.util.Locale.ROOT, "%.1f", mine / 2f);
            int color = mine >= hp ? 0xFF3DBE7A : 0xFFE5484D;
            GuiRender.scaledText(context, you, TGT_W - 8 - GuiRender.scaledWidth(you, 0.8f), 19, 0.8f, color);
        }
        int bx = 8, bw = TGT_W - 16, by = TGT_H - 8;
        GuiRender.pill(context, bx, by, bx + bw, by + 3, 0x1FFFFFFF);
        int fill = Math.round(bw * Math.max(0f, Math.min(1f, hp / max)));
        // What the last hits took stays white for a moment and then runs after the bar.
        int trail = Math.round(bw * Math.min(1f, module.trail(target, hp) / max));
        if (trail > fill + 1) GuiRender.pill(context, bx, by, bx + trail, by + 3, 0xD0FFFFFF);
        if (fill > 2) GuiRender.pill(context, bx, by, bx + fill, by + 3, healthColor(hp / max));
        context.pose().popMatrix();
    }

    /**
     * PotionEffects: one row per effect, a dot in its colour, name and level,
     * the time left on the right and a thin bar under it that runs down.
     */
    private void drawEffects(GuiGraphics context, dev.crystal.client.module.player.PotionEffectsDisplay module) {
        List<dev.crystal.client.module.player.PotionEffectsDisplay.Entry> list = module.entries();
        if (list.isEmpty() && inEditor()) list = List.of(new dev.crystal.client.module.player.PotionEffectsDisplay.Entry("Stärke", 2, 0xFFFFC700, 1260, 0.7f),
                new dev.crystal.client.module.player.PotionEffectsDisplay.Entry("Schnelligkeit", 2, 0xFF33EBFF, 160, 0.1f));
        if (list.isEmpty()) return;
        lastEffectCount = list.size();
        int text = module.getEffectiveTextColor() | 0xFF000000;
        float s = module.getScale();
        boolean blinkOn = System.currentTimeMillis() / 400 % 2 == 0;
        context.pose().pushMatrix();
        context.pose().translate(module.getX(), module.getY());
        context.pose().scale(s, s);
        String[] roman = {"", "I", "II", "III", "IV", "V", "VI", "VII", "VIII", "IX", "X"};
        for (int i = 0; i < list.size(); i++) {
            var e = list.get(i);
            int y = i * FX_ROW;
            boolean ending = e.ticks() >= 0 && e.ticks() < 200;
            int alpha = ending && module.blinkEnding() && !blinkOn ? 0x70 : 0xFF;
            GuiRender.roundedRect(context, 0, y, FX_W, y + FX_ROW - 2, module.panelCorners(4), module.panelColor(0xB0070708));
            GuiRender.circle(context, 6, y + 6, 3, GuiRender.withAlpha(e.color(), alpha));
            String label = GuiRender.trimToWidth(e.name() + (e.level() > 1 ? " " + (e.level() < roman.length ? roman[e.level()] : e.level()) : ""), FX_W - 50);
            GuiRender.scaledText(context, label, 13, y + 2, 0.85f, GuiRender.withAlpha(text, alpha));
            String time = e.ticks() < 0 ? "\u221E" : String.format(java.util.Locale.ROOT, "%d:%02d", e.ticks() / 1200, e.ticks() / 20 % 60);
            GuiRender.scaledText(context, time, FX_W - 5 - GuiRender.scaledWidth(time, 0.85f), y + 2, 0.85f, ending ? GuiRender.withAlpha(0xFFE5484D, alpha) : GuiRender.withAlpha(text, 0xB0));
            if (module.showBar() && e.ticks() >= 0) {
                int w = Math.round((FX_W - 16) * e.left());
                if (w > 0) context.fill(13, y + FX_ROW - 4, 13 + w, y + FX_ROW - 3, GuiRender.withAlpha(e.color(), 0xC0));
            }
        }
        context.pose().popMatrix();
    }

    private record Row(long at, boolean sample, List<dev.crystal.client.module.hud.ItemRow.Entry> items) {}
    private final java.util.Map<HudModule, Row> rows = new java.util.IdentityHashMap<>();

    /** An element's items, counted ten times a second like the lines of text; null if it is a line of text. */
    private List<dev.crystal.client.module.hud.ItemRow.Entry> itemRow(HudModule module) {
        if (!(module instanceof dev.crystal.client.module.hud.ItemRow source)) return null;
        long now = System.currentTimeMillis();
        // With the chat open it is there as well, to be moved.
        boolean sample = inEditor() || Minecraft.getInstance().screen instanceof CrystalClientScreen || Minecraft.getInstance().screen instanceof net.minecraft.client.gui.screens.ChatScreen;
        Row row = rows.get(module);
        if (row == null || row.sample != sample || now - row.at >= 100) rows.put(module, row = new Row(now, sample, source.row(sample)));
        return row.items;
    }

    private static int rowWidth(List<dev.crystal.client.module.hud.ItemRow.Entry> row) {
        int w = 0;
        for (var e : row) w += 18 + Minecraft.getInstance().font.width(String.valueOf(e.count())) + 6;
        return Math.max(0, w - 6);
    }

    /** Arrows and supplies: each item's picture and its number, nothing else; a panel only if switched on. */
    private void drawItemRow(GuiGraphics context, HudModule module, List<dev.crystal.client.module.hud.ItemRow.Entry> row) {
        if (row.isEmpty()) return;
        var font = Minecraft.getInstance().font;
        context.pose().pushMatrix();
        context.pose().translate(module.getX(), module.getY());
        context.pose().scale(module.getScale(), module.getScale());
        if (module.hasBackground()) drawStyled(context, module, -3, -3, rowWidth(row) + 4, 19, module.getBackgroundColor());
        int x = 0;
        for (var e : row) {
            String count = String.valueOf(e.count());
            context.renderItem(e.stack(), x, 0);
            context.drawString(font, count, x + 18, 4, e.color() != 0 ? e.color() : module.getEffectiveTextColor(), module.hasShadow());
            x += 18 + font.width(count) + 6;
        }
        context.pose().popMatrix();
    }

    private static final int PICK_ROW = 18;
    private int pickupRows = 3, pickupWidth = 90;

    /** PickupLog: one row per item, its icon and "+12 Diamant"; old rows fade out. */
    private void drawPickups(GuiGraphics context, dev.crystal.client.module.hud.PickupLog module) {
        var list = module.entries();
        if (list.isEmpty() && inEditor()) list = dev.crystal.client.module.hud.PickupLog.sample();
        if (!list.isEmpty()) drawPickups(context, module, list, module.getX(), module.getY());
    }

    public void drawPickups(GuiGraphics context, dev.crystal.client.module.hud.PickupLog module, List<dev.crystal.client.module.hud.PickupLog.Entry> list, int x, int y) {
        int text = module.getEffectiveTextColor() | 0xFF000000, widest = 40;
        context.pose().pushMatrix();
        context.pose().translate(x, y);
        context.pose().scale(module.getScale(), module.getScale());
        for (int i = 0; i < list.size(); i++) {
            var e = list.get(i);
            float seen = module.shown(e);
            if (seen < 0.05f) continue;
            String label = module.label(e);
            int top = i * PICK_ROW, w = 24 + GuiRender.width(label);
            widest = Math.max(widest, w);
            GuiRender.roundedRect(context, 0, top, w, top + PICK_ROW - 2, module.panelCorners(4), ColorUtil.scaleAlpha(module.panelColor(0xB0070708), seen));
            // The game draws item icons without transparency: they go a moment before the row.
            if (seen > 0.5f) context.renderItem(e.stack, 1, top);
            GuiRender.text(context, label, 19, top + 4, ColorUtil.scaleAlpha(text, seen));
        }
        context.pose().popMatrix();
        pickupRows = list.size();
        pickupWidth = widest;
    }

    private static final int CD_SLOT = 22, CD_H = 30;
    private int lastCooldownCount = 1;

    /**
     * Cooldowns: each item on cooldown as its icon, a dark shade over it that
     * drains away as the wait runs out, and the seconds left under it; the
     * attack charge as a thin bar under all of them while it refills.
     */
    private void drawCooldowns(GuiGraphics context, dev.crystal.client.module.player.Cooldowns module) {
        List<dev.crystal.client.module.player.Cooldowns.Entry> entries = module.entries();
        boolean sample = entries.isEmpty() && inEditor();
        if (sample) entries = List.of(new dev.crystal.client.module.player.Cooldowns.Entry(new ItemStack(net.minecraft.world.item.Items.ENDER_PEARL), 0.6f, 0.6f));
        float charge = module.showAttack() ? module.attackCharge() : 1f;
        if (entries.isEmpty() && charge >= 1f) return;
        lastCooldownCount = Math.max(1, entries.size());
        float s = module.getScale();
        context.pose().pushMatrix();
        context.pose().translate(module.getX(), module.getY());
        context.pose().scale(s, s);
        for (int i = 0; i < entries.size(); i++) {
            var e = entries.get(i);
            int x = i * CD_SLOT;
            GuiRender.roundedRect(context, x, 0, x + 20, 20, module.panelCorners(5), module.panelColor(0xA8080809));
            context.renderItem(e.stack(), x + 2, 2);
            // The shade covers the part of the wait still to come, from the top down.
            int shade = Math.round(20 * Math.max(0f, Math.min(1f, e.left())));
            if (shade > 0) context.fill(x, 20 - shade, x + 20, 20, 0x99000000);
            if (module.showSeconds()) {
                String label = e.seconds() < 0 ? "…" : e.seconds() >= 10 ? String.valueOf(Math.round(e.seconds())) + "s" : String.format(java.util.Locale.ROOT, "%.1fs", e.seconds());
                int lw = GuiRender.scaledWidth(label, 0.8f);
                GuiRender.scaledText(context, label, x + (20 - lw) / 2, 22, 0.8f, 0xFFF4F4F5);
            }
        }
        if (charge < 1f) {
            int w = Math.max(20, entries.size() * CD_SLOT - 2);
            int y = entries.isEmpty() ? 0 : CD_H - 1;
            GuiRender.pill(context, 0, y, w, y + 3, 0x40000000);
            GuiRender.pill(context, 0, y, Math.max(3, Math.round(w * charge)), y + 3, charge > 0.9f ? 0xFF3DBE7A : 0xFFF4F4F5);
        }
        context.pose().popMatrix();
    }


    private static boolean inEditor() {
        return Minecraft.getInstance().screen instanceof HudEditorScreen;
    }

    private static net.minecraft.client.gui.Font font() {
        return Minecraft.getInstance().font;
    }

    private static final int BENCH_W = 150, BENCH_H = 86;

    /** The frame rate test: the big number and the curve while it runs, afterwards the result next to the one before. */
    private void drawFpsBench(GuiGraphics context, FpsBench bench) {
        bench.frame();
        float scale = bench.getScale();
        int text = bench.getEffectiveTextColor(), dim = GuiRender.withAlpha(text, 0x99);
        int accent = dev.crystal.client.CrystalClient.getInstance().getThemeManager().getAccent();
        context.pose().pushMatrix();
        context.pose().translate(bench.getX(), bench.getY());
        context.pose().scale(scale, scale);
        GuiRender.roundedRect(context, -6, -5, BENCH_W + 6, BENCH_H + 5, 6, 0xB8080809);
        FpsBench.Phase phase = bench.phase();
        var result = bench.result();
        boolean done = phase == FpsBench.Phase.DONE;
        String right = switch (phase) {
            case RUNNING -> (int) bench.elapsed() + " / " + bench.length() + " s";
            case DONE -> result.seconds() + " s";
            default -> "";
        };
        context.drawString(font(), "FPS-Bench", 0, 0, accent, false);
        context.drawString(font(), right, BENCH_W - font().width(right), 0, dim, false);
        if (phase == FpsBench.Phase.IDLE) {
            GuiRender.scaledText(context, "Aus- und einschalten zum Starten", 0, 16, 0.85f, dim);
        } else if (phase == FpsBench.Phase.COUNTDOWN) {
            GuiRender.scaledText(context, "Start in " + bench.countdown(), 0, 14, 2f, text);
            GuiRender.scaledText(context, "Danach normal weiterspielen", 0, 38, 0.85f, dim);
        } else {
            String fps = String.valueOf(Math.round(done ? result.avg() : bench.liveAverage()));
            GuiRender.scaledText(context, fps, 0, 13, 2f, text);
            GuiRender.scaledText(context, "FPS im Schnitt", GuiRender.scaledWidth(fps, 2f) + 5, 21, 0.85f, dim);
            // One bar per second.
            int[] seconds = bench.perSecond();
            int top = 1, bottom = 54, shown = done ? seconds.length : (int) bench.elapsed();
            for (int fpsThen : seconds) top = Math.max(top, fpsThen);
            for (int i = 0; i < Math.min(shown, seconds.length); i++) {
                int x0 = i * BENCH_W / seconds.length, x1 = Math.max(x0 + 1, (i + 1) * BENCH_W / seconds.length - (seconds.length <= 60 ? 1 : 0));
                context.fill(x0, bottom - Math.max(1, seconds[i] * 20 / top), x1, bottom, GuiRender.withAlpha(accent, 0xCC));
            }
            context.fill(0, bottom, BENCH_W, bottom + 1, 0x33FFFFFF);
            if (done) {
                GuiRender.scaledText(context, "1%-Tief " + Math.round(result.low1()) + "    0,1%-Tief " + Math.round(result.low01()), 0, 59, 0.85f, text);
                var before = bench.before();
                if (before != null) {
                    String old = "Davor " + Math.round(before.avg()) + " (" + before.label() + ")";
                    String change = FpsBench.change(before.avg(), result.avg());
                    GuiRender.scaledText(context, old, 0, 70, 0.85f, dim);
                    GuiRender.scaledText(context, change, BENCH_W - GuiRender.scaledWidth(change, 0.85f), 21, 0.85f, result.avg() >= before.avg() ? 0xFF5FD38D : 0xFFE5484D);
                }
                if (bench.capped()) GuiRender.scaledText(context, "VSync oder FPS-Grenze war an", 0, 80, 0.75f, 0xFFF08C3A);
            } else {
                GuiRender.scaledText(context, bench.capped() ? "VSync oder FPS-Grenze ist an" : "Menüs zählen nicht mit", 0, 59, 0.85f, bench.capped() ? 0xFFF08C3A : dim);
            }
        }
        context.pose().popMatrix();
    }

    /** Unscaled {width, height} of the frame graph: the text line, then the bars. */
    private int[] frameGraphSize(FrameGraph graph) {
        int textW = Minecraft.getInstance().font.width(graph.getText());
        return new int[]{Math.max(graph.getBars(), textW), 10 + GRAPH_H};
    }

    /**
     * The frame graph: one 1px bar per frame, as tall as the frame took against
     * the "Top" setting. A frame twice as long as the typical one is orange, one
     * over 50 ms (a real hitch) red.
     */
    private void drawFrameGraph(GuiGraphics context, FrameGraph graph) {
        graph.frame();
        int[] size = frameGraphSize(graph);
        float scale = graph.getScale();
        context.pose().pushMatrix();
        context.pose().translate(graph.getX(), graph.getY());
        context.pose().scale(scale, scale);

        GuiRender.roundedRect(context, -3, -2, size[0] + 3, size[1] + 2, graph.panelCorners(4), graph.panelColor(0xA8080809));
        context.drawString(Minecraft.getInstance().font, graph.getText(), 0, 0, graph.getEffectiveTextColor(), false);

        float[] frames = graph.recent(graph.getBars());
        float[] sorted = frames.clone();
        java.util.Arrays.sort(sorted);
        float typical = sorted.length == 0 ? 0 : sorted[sorted.length / 2];
        int accent = dev.crystal.client.CrystalClient.getInstance().getThemeManager().getAccent();
        int bottom = size[1];
        // A faint line at half the scale, so bar heights can be read.
        context.fill(0, bottom - GRAPH_H / 2, size[0], bottom - GRAPH_H / 2 + 1, 0x22FFFFFF);
        int x0 = size[0] - frames.length;
        for (int i = 0; i < frames.length; i++) {
            float ms = frames[i];
            int h = Math.max(1, Math.round(Math.min(1f, ms / graph.getCeilingMs()) * GRAPH_H));
            int color = ms > 50f ? 0xFFE5484D : ms > typical * 2f && ms > 8f ? 0xFFF08C3A : GuiRender.withAlpha(accent, 0xCC);
            // A bright top with the colour fading out below reads as a curve, not as a wall.
            context.fillGradient(x0 + i, bottom - h, x0 + i + 1, bottom, GuiRender.withAlpha(color, 0x70), GuiRender.withAlpha(color, 0x10));
            context.fill(x0 + i, bottom - h, x0 + i + 1, bottom - h + 1, color | 0xFF000000);
        }
        context.pose().popMatrix();
    }

    /** Space an icon (like the server logo) takes in front of a HUD line: 9px image plus a gap. */
    private static final int ICON_W = 11;

    /** A HUD line taken apart: icon, grey labels, bright values. */
    private static final class Line {
        String text, icon, own;
        boolean crystalLook, clean, image, bar, labels;
        final java.util.List<Part> parts = new java.util.ArrayList<>();
        int width, shift;
    }

    private record Part(String text, int x, boolean label, boolean main) {}

    private static final int BAR_W = 30;
    /** "120 FPS" reads better than "FPS 120". */
    private static final java.util.Set<String> UNITS = java.util.Set.of("FPS", "CPS", "TPS");
    /** The clean look puts these behind the number too, or has another word for them; "43 ms" needs none. */
    private static final java.util.Map<String, String> CLEAN_UNITS = java.util.Map.of("FPS", "FPS", "CPS", "CPS", "TPS", "TPS", "Combo", "Combo", "Reach", "Blöcke", "Ping", "");
    private static final int CLEAN_W = 54;
    private final java.util.Map<HudModule, Line> lines = new java.util.IdentityHashMap<>();

    /** Measured only when the text or the look changed. */
    private Line line(HudModule module, String text) {
        if (module.inCapitals()) text = text.toUpperCase(java.util.Locale.GERMAN);
        String own = module.ownLabel();
        Line line = lines.get(module);
        boolean symbol = module.hasSymbol(), clean = module.isClean(), look = module.isCrystalLook() || clean, image = module.getIcon() != null;
        if (line != null && line.text.equals(text) && line.crystalLook == look && line.clean == clean && line.image == image
                && line.labels == module.showsLabels() && line.own.equals(own)
                && (line.icon != null) == (symbol && !image)) return line;

        net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
        line = new Line();
        line.text = text;
        line.crystalLook = look;
        line.clean = clean;
        line.own = own;
        line.labels = module.showsLabels();
        line.image = image;
        line.icon = symbol && !image ? CrystalClientScreen.iconFor(module) : null;
        int x = image || line.icon != null ? ICON_W : 0;
        if (!look) {
            int split = text.indexOf(": ");
            if (split > 0 && text.indexOf(": ", split + 1) < 0) {
                if (!line.labels) text = text.substring(split + 2);
                else if (!own.isEmpty()) text = own + text.substring(split);
            }
            line.parts.add(new Part(text, x, false, false));
            x += font.width(text);
        } else {
            // "Hits: 1  Combo: 0": every pair on its own, a wider gap in between.
            String[] pairs = text.split(" {2,}");
            for (int i = 0; i < pairs.length; i++) {
                if (i > 0) x += 8;
                int split = pairs[i].indexOf(": ");
                String label = split > 0 ? pairs[i].substring(0, split) : null;
                String value = split > 0 ? pairs[i].substring(split + 2) : pairs[i];
                boolean named = label != null, unit = named && UNITS.contains(label);
                if (clean && named && line.labels && (i > 0 || own.isEmpty()) && CLEAN_UNITS.containsKey(label)) {
                    label = dev.crystal.client.util.Lang.t(CLEAN_UNITS.get(label));
                    unit = !label.isEmpty();
                    if (!unit) label = null;
                }
                if (!line.labels) label = null;
                else if (named && i == 0 && !own.isEmpty()) label = own;
                if (label != null && !unit) {
                    line.parts.add(new Part(label, x, true, false));
                    x += font.width(label) + 4;
                }
                line.parts.add(new Part(value, x, false, i == 0 && named));
                x += font.width(value);
                if (unit && label != null) {
                    line.parts.add(new Part(label, x + 3, true, false));
                    x += 3 + font.width(label);
                }
            }
            line.bar = !clean && module.share() >= 0f;
        }
        line.width = x + (line.bar ? 5 + BAR_W : 0);
        if (clean && line.width < CLEAN_W) {
            // Short lines share one width, so a column of them has straight edges.
            int shift = (CLEAN_W - line.width) / 2;
            line.parts.replaceAll(p -> new Part(p.text, p.x + shift, p.label, p.main));
            line.shift = shift;
            line.width = CLEAN_W;
        }
        lines.put(module, line);
        return line;
    }

    private static void hudText(GuiGraphics context, String text, int x, int color, boolean shadow) {
        net.minecraft.client.gui.Font font = Minecraft.getInstance().font;
        if (shadow) context.drawString(font, text, x + 1, 1, 0x90000000, false);
        context.drawString(font, text, x, 0, color, false);
    }

    /** Draws a HUD module using its own position, colour, scale, shadow and background settings. */
    private void drawStyledText(GuiGraphics context, HudModule module) {
        String text = module.getDisplayText();
        if (text == null || text.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        float scale = module.getScale();
        int x = module.getX();
        int y = module.getY();
        Line line = line(module, text);
        int textWidth = line.width;

        context.pose().pushMatrix();
        context.pose().translate(x, y);
        context.pose().scale(scale, scale);
        float pop = module.pop();
        if (pop != 1f) {
            context.pose().translate(textWidth / 2f, 4f);
            context.pose().scale(pop, pop);
            context.pose().translate(-textWidth / 2f, -4f);
        }

        boolean clean = module.isClean(), crystalLook = module.isCrystalLook();
        int pad = module.padding();
        if (module.hasBackground()) {
            int fill = module.getBackgroundColor();
            drawStyled(context, module, -4 - pad, -3 - pad, textWidth + 4 + pad, 11 + pad, fill);
        } else if (!module.hasUsualPanel()) {
            // Only the letters.
        } else if (clean) {
            context.fill(-3 - pad, -2 - pad, textWidth + 3 + pad, 9 + pad, HudModule.CLEAN_PANEL);
        } else if (crystalLook) {
            // 11px tall, so HUD lines on the default 12px rows keep a 1px gap.
            GuiRender.roundedRect(context, -3 - pad, -2 - pad, textWidth + 3 + pad, 9 + pad, module.corners(), 0xA8080809);
        }
        if (module.borderColor() != 0) {
            GuiRender.roundedOutline(context, -3 - pad, -2 - pad, textWidth + 3 + pad, (module.hasBackground() ? 10 : 9) + pad, module.corners(), module.borderColor());
        }

        int color = module.getEffectiveTextColor();
        Integer good = module.trafficLight() && (!clean || module.colouredWhenClean()) ? module.valueColor() : null;
        int valueColor = good != null ? good : color;
        Identifier image = module.getIcon();
        if (image != null) {
            context.blit(RenderPipelines.GUI_TEXTURED, image, line.shift, -1, 0f, 0f, 9, 9, 9, 9);
        } else if (line.icon != null) {
            // Pink stays with the small picture; the words are grey and the value is what you read.
            int accent = module.symbolColor() != 0 ? module.symbolColor() : dev.crystal.client.CrystalClient.getInstance().getThemeManager().getAccent() | 0xFF000000;
            GuiRender.icon(context, line.icon, 0, 0, 8, color == module.getTextColor() ? accent : color);
        }
        for (Part part : line.parts) {
            hudText(context, part.text(), part.x(), part.label() ? clean ? color : module.labelColor() : part.main() ? valueColor : color, module.hasShadow());
        }
        if (line.bar) {
            int x1 = line.width - BAR_W, filled = Math.round(BAR_W * Math.min(1f, Math.max(0f, module.share())));
            GuiRender.roundedRect(context, x1, 2, line.width, 6, 2, 0x40FFFFFF);
            if (filled > 0) GuiRender.roundedRect(context, x1, 2, x1 + Math.max(3, filled), 6, Math.min(2, filled / 2), valueColor);
        }

        context.pose().popMatrix();
    }

    /**
     * A module's background in its style. The box is the styled one; the plain
     * flat fill sits one pixel inside it, and the pill two pixels wider for its round ends.
     */
    private void drawStyled(GuiGraphics context, HudModule module, int x1, int y1, int x2, int y2, int fill) {
        switch (module.getEffectiveStyle()) {
            case HudModule.STYLE_GLASS -> drawGlass(context, x1, y1, x2, y2, fill);
            case HudModule.STYLE_NEON -> drawNeon(context, x1, y1, x2, y2, fill);
            case HudModule.STYLE_PILL -> drawPill(context, x1 - 2, y1, x2 + 2, y2, fill);
            case HudModule.STYLE_GRADIENT -> drawGradient(context, x1, y1, x2, y2, fill);
            case HudModule.STYLE_SPLIT -> drawSplit(context, x1, y1, x2, y2, fill);
            case HudModule.STYLE_RAINBOW -> drawRainbow(context, module, x1, y1, x2, y2, fill);
            default -> GuiRender.roundedRect(context, x1 + 1, y1 + 1, x2 - 1, y2 - 1, module.corners(), fill);
        }
    }

    /** "gradient": the accent colour fading down into the panel colour. */
    private void drawGradient(GuiGraphics context, int x1, int y1, int x2, int y2, int fill) {
        int accent = dev.crystal.client.CrystalClient.getInstance().getThemeManager().getAccent();
        int alpha = fill >>> 24;
        int top = (Math.max(alpha, 0x60) << 24) | (accent & 0x00FFFFFF);
        GuiRender.roundedRect(context, x1, y1, x2, y2, fill);
        context.fillGradient(x1 + 1, y1 + 1, x2 - 1, y2 - 1, top, fill);
    }

    /** "split": a solid accent bar on the left, the panel beside it. */
    private void drawSplit(GuiGraphics context, int x1, int y1, int x2, int y2, int fill) {
        int accent = dev.crystal.client.CrystalClient.getInstance().getThemeManager().getAccent();
        context.fill(x1 + 2, y1, x2, y2, fill);
        context.fill(x1, y1, x1 + 2, y2, GuiRender.withAlpha(accent, 0xFF));
    }

    /**
     * "rainbow": the panel with an outline whose hue keeps turning,
     * offset by the module's position like chroma text so several lines flow.
     */
    private void drawRainbow(GuiGraphics context, HudModule module, int x1, int y1, int x2, int y2, int fill) {
        long period = 3000;
        float hue = ((System.currentTimeMillis() + (long) (module.getY() * 12 + module.getX() * 4)) % period) / (float) period;
        int color = 0xFF000000 | dev.crystal.client.util.ColorUtil.hsbToRgb(hue, 0.7f, 1f);
        GuiRender.roundedRect(context, x1, y1, x2, y2, fill);
        GuiRender.roundedOutline(context, x1, y1, x2, y2, color);
    }

    /** "neon": dark panel, accent outline and a soft accent bloom one pixel outside it. */
    private void drawNeon(GuiGraphics context, int x1, int y1, int x2, int y2, int fill) {
        int accent = dev.crystal.client.CrystalClient.getInstance().getThemeManager().getAccent();
        GuiRender.roundedOutline(context, x1 - 1, y1 - 1, x2 + 1, y2 + 1, GuiRender.withAlpha(accent, 0x30));
        GuiRender.roundedRect(context, x1, y1, x2, y2, fill);
        GuiRender.roundedOutline(context, x1, y1, x2, y2, GuiRender.withAlpha(accent, 0xE0));
        // Short accent underline, like a lit edge.
        context.fill(x1 + 3, y2 - 1, x1 + 3 + Math.max(4, (x2 - x1) / 3), y2, GuiRender.withAlpha(accent, 0xFF));
    }

    /**
     * "pill": fully rounded ends. roundedRect only cuts single corner
     * pixels, so the ends are stepped by hand for a height of 14.
     */
    private void drawPill(GuiGraphics context, int x1, int y1, int x2, int y2, int fill) {
        int h = y2 - y1;
        int[] inset = {3, 2, 1, 1};
        for (int row = 0; row < h; row++) {
            int fromEdge = Math.min(row, h - 1 - row);
            int in = fromEdge < inset.length ? inset[fromEdge] : 0;
            context.fill(x1 + in, y1 + row, x2 - in, y1 + row + 1, fill);
        }
    }

    /**
     * "glass" panel: rounded, a lighter band along the top edge, and
     * a thin outline in the launcher theme's accent colour.
     */
    private void drawGlass(GuiGraphics context, int x1, int y1, int x2, int y2, int fill) {
        int accent = dev.crystal.client.CrystalClient.getInstance().getThemeManager().getAccent();
        GuiRender.roundedRect(context, x1, y1, x2, y2, fill);
        context.fill(x1 + 2, y1 + 1, x2 - 2, y1 + 2, 0x22FFFFFF);
        GuiRender.roundedOutline(context, x1, y1, x2, y2, GuiRender.withAlpha(accent, 0x70));
    }

    /**
     * Armor status: a 16px item icon per piece with its durability beside it.
     * Uses the module's scale, shadow, background and text colour settings;
     * the label turns from green to red as the piece wears down.
     */
    private void drawArmor(GuiGraphics context, ArmorDisplay module) {
        List<ItemStack> stacks = module.getShownStacks();
        if (stacks.isEmpty()) return;

        Minecraft mc = Minecraft.getInstance();
        boolean horizontal = module.isHorizontal();
        int icon = 16;
        int gap = 2;

        // Widest label decides the row width, so the background doesn't jitter.
        int labelWidth = 0;
        String[] labels = new String[stacks.size()];
        for (int i = 0; i < stacks.size(); i++) {
            labels[i] = module.labelFor(stacks.get(i));
            labelWidth = Math.max(labelWidth, mc.font.width(labels[i]));
        }
        int cellW = icon + (labelWidth > 0 ? 3 + labelWidth : 0);
        int cellH = icon;
        int totalW = horizontal ? stacks.size() * cellW + (stacks.size() - 1) * (gap + 4) : cellW;
        int totalH = horizontal ? cellH : stacks.size() * cellH + (stacks.size() - 1) * gap;

        context.pose().pushMatrix();
        context.pose().translate(module.getX(), module.getY());
        context.pose().scale(module.getScale(), module.getScale());

        if (module.hasBackground()) {
            int fill = module.getBackgroundColor();
            drawStyled(context, module, -3, -3, totalW + 3, totalH + 3, fill);
        }

        for (int i = 0; i < stacks.size(); i++) {
            ItemStack stack = stacks.get(i);
            int cx = horizontal ? i * (cellW + gap + 4) : 0;
            int cy = horizontal ? 0 : i * (cellH + gap);

            context.renderItem(stack, cx, cy);
            if (labels[i].isEmpty()) continue;

            int color = module.getEffectiveTextColor();
            if (module.isColorByDurability() && stack.isDamageableItem()) {
                color = ColorUtil.healthGradient(module.durabilityFraction(stack));
            }
            int tx = cx + icon + 3;
            int ty = cy + (icon - 8) / 2;
            if (module.hasShadow()) context.drawString(mc.font, labels[i], tx + 1, ty + 1, 0x90000000, false);
            context.drawString(mc.font, labels[i], tx, ty, color, false);
        }

        context.pose().popMatrix();
    }

    private void drawPlainText(GuiGraphics context, String german, int x, int y) {
        String text = dev.crystal.client.util.Lang.t(german);
        Minecraft mc = Minecraft.getInstance();
        context.drawString(mc.font, text, x + 1, y + 1, 0x80000000, false);
        context.drawString(mc.font, text, x, y, 0xFFE8E8EA, false);
    }

    /** A 3x2 WASD grid plus jump/attack/use indicators, each box lit while the key is held. */
    private void drawKeystrokes(GuiGraphics context, Keystrokes keys) {
        int x = keys.getX();
        int y = keys.getY();
        int size = keys.getKeySize();
        int gap = keys.getGap();

        drawKey(context, keys, "W", x + size + gap, y, size, keys.forward());
        drawKey(context, keys, "A", x, y + size + gap, size, keys.left());
        drawKey(context, keys, "S", x + size + gap, y + size + gap, size, keys.back());
        drawKey(context, keys, "D", x + (size + gap) * 2, y + size + gap, size, keys.right());

        int row = y + (size + gap) * 2, all = 3 * size + 2 * gap;
        if (keys.isShowClicks()) {
            int half = (all - gap) / 2;
            drawKey(context, keys, keys.clicks(true), x, row, half, size, keys.attack(), 5);
            drawKey(context, keys, keys.clicks(false), x + all - half, row, half, size, keys.use(), 6);
            row += size + gap;
        }
        if (keys.showsSpace()) {
            drawKey(context, keys, "", x, row, all, Keystrokes.SPACE_H, keys.jump(), 4);
            float lit = keys.lit(4, keys.jump());
            context.fill(x + all / 3, row + Keystrokes.SPACE_H / 2, x + all - all / 3, row + Keystrokes.SPACE_H / 2 + 1, GuiRender.blend(keys.getIdleTextColor(), keys.getPressedTextColor(), lit));
        }
    }

    private void drawKey(GuiGraphics context, Keystrokes keys, String label, int x, int y, int size, boolean active) {
        drawKey(context, keys, label, x, y, size, size, active, "WASD".indexOf(label));
    }

    private void drawKey(GuiGraphics context, Keystrokes keys, String label, int x, int y, int width, int height, boolean active, int key) {
        Minecraft mc = Minecraft.getInstance();
        float lit = keys.lit(key, active);
        int bg = GuiRender.blend(keys.getIdleColor(), keys.getPressedColor(), lit);
        int fg = GuiRender.blend(keys.getIdleTextColor(), keys.getPressedTextColor(), lit);

        GuiRender.roundedRect(context, x, y, x + width, y + height, keys.panelCorners(keys.getCorners()), bg);
        int textX = x + (width - mc.font.width(label) + 1) / 2;
        int textY = y + (height - 7) / 2;
        context.drawString(mc.font, label, textX, textY, fg, false);
    }
}
