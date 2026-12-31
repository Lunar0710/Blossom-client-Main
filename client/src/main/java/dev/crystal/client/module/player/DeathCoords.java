package dev.crystal.client.module.player;

import dev.crystal.client.module.Setting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;

import java.util.function.Consumer;
import java.util.List;

/**
 * Where you died, as a chat line the moment it happens: coordinates and
 * dimension, and a click copies them. Your items are still lying there.
 */
public class DeathCoords extends Module {

    private boolean reported = false;
    private boolean copies = false, time = false;
    private final Consumer<TickEvent> tickListener = this::onTick;

    public DeathCoords() {
        super("DeathCoords", "Sagt dir, wo du gestorben bist. Klick kopiert die Koordinaten", ModuleCategory.PLAYER);
        setEnabled(true);
    }

    @Override
    public void onEnable() {
        CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, tickListener);
    }

    @Override
    public void onDisable() {
        CrystalClient.getInstance().getEventBus().unsubscribe(TickEvent.class, tickListener);
    }

    private void onTick(TickEvent event) {
        Minecraft mc = event.getClient();
        if (mc.player == null || mc.level == null) { reported = false; return; }
        if (!mc.player.isDeadOrDying()) { reported = false; return; }
        if (reported) return;
        reported = true;
        int x = mc.player.getBlockX(), y = mc.player.getBlockY(), z = mc.player.getBlockZ();
        String coords = x + " " + y + " " + z;
        String dimension = mc.level.dimension() == net.minecraft.world.level.Level.NETHER ? "Nether"
                : mc.level.dimension() == net.minecraft.world.level.Level.END ? "End" : "Oberwelt";
        Component line = dev.crystal.client.util.Lang.literal("[Blossom] ").withStyle(ChatFormatting.RED)
                .append(dev.crystal.client.util.Lang.literal("Gestorben bei ").withStyle(ChatFormatting.GRAY))
                .append(dev.crystal.client.util.Lang.literal(coords).withStyle(s -> s.withColor(ChatFormatting.WHITE).withUnderlined(true)
                        //? if >=1.21.5 {
                        .withClickEvent(new ClickEvent.CopyToClipboard(coords))))
                        //?} else {
                        /*.withClickEvent(new ClickEvent(ClickEvent.Action.COPY_TO_CLIPBOARD, coords))))
                        *///?}
                .append(dev.crystal.client.util.Lang.literal(" (" + dimension + ")").withStyle(ChatFormatting.GRAY));
        if (time) line = line.copy().append(dev.crystal.client.util.Lang.literal(" um " + java.time.LocalTime.now().format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))).withStyle(ChatFormatting.GRAY));
        if (copies) mc.keyboardHandler.setClipboard(coords);
        mc.player.displayClientMessage(line, false);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Gleich kopieren", () -> copies, v -> copies = v, false),
                new BooleanSetting("Uhrzeit dazu", () -> time, v -> time = v, false));
    }
}
