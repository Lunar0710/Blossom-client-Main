package dev.crystal.client.module.render;

import dev.crystal.client.module.Setting;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.hud.HudModule;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import java.util.List;

/** "What Am I Looking At" — a HUD line naming whatever's under the crosshair. */
public class WAILA extends HudModule {

    private boolean health = true, distance = false, position = false;

    public WAILA() {
        super("WAILA", "Zeigt, welchen Block oder Mob du gerade ansiehst", 4, 304);
    }

    @Override
    public String getText() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.hitResult instanceof EntityHitResult hit) {
            Entity entity = hit.getEntity();
            String text = entity.getName().getString();
            if (health && entity instanceof LivingEntity living) text += String.format(" (%.1f/%.1f HP)", living.getHealth(), living.getMaxHealth());
            return text + where(mc, hit, entity.blockPosition());
        }
        if (mc.hitResult instanceof BlockHitResult hit && hit.getType() == HitResult.Type.BLOCK && mc.level != null) {
            Block block = mc.level.getBlockState(hit.getBlockPos()).getBlock();
            return block.getName().getString() + where(mc, hit, hit.getBlockPos());
        }
        return "";
    }

    private String where(Minecraft mc, HitResult hit, BlockPos pos) {
        String text = "";
        if (distance && mc.player != null) text += String.format("  %.1f m", mc.player.getEyePosition().distanceTo(hit.getLocation()));
        if (position) text += "  " + pos.getX() + " " + pos.getY() + " " + pos.getZ();
        return text;
    }

    @Override
    protected List<Setting<?>> getExtraSettings() {
        return List.of(
                new BooleanSetting("Leben zeigen", () -> health, v -> health = v, true),
                new BooleanSetting("Entfernung zeigen", () -> distance, v -> distance = v, false),
                new BooleanSetting("Koordinaten zeigen", () -> position, v -> position = v, false));
    }
}
