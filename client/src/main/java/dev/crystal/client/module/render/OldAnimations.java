package dev.crystal.client.module.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.crystal.client.CrystalClient;
import dev.crystal.client.event.events.TickEvent;
import dev.crystal.client.module.BooleanSetting;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import java.util.List;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Hands and camera as they moved in 1.7 and 1.8. Only the picture on this screen changes: nothing is
 * sent to the server and no hit gets faster. Drawn in MixinItemInHandRenderer, the camera in MixinCamera.
 */
public class OldAnimations extends Module {

    private boolean swingWhileUsing = true, steadyItem = true, swordBlock = true, quickSneak = true;

    public OldAnimations() {
        super("OldAnimations", "Hände und Kamera bewegen sich wie in 1.7 und 1.8. Nur Optik, kein Vorteil beim Treffen", ModuleCategory.RENDER);
        if (runsInThisMode()) CrystalClient.getInstance().getEventBus().subscribe(TickEvent.class, e -> tick());
    }

    /** The module while it is on, or null. */
    public static OldAnimations active() {
        CrystalClient client = CrystalClient.getInstance();
        return client == null ? null : client.getModuleManager().getEnabled(OldAnimations.class);
    }

    /** The item stays up after a hit instead of sinking and rising with the cooldown. */
    public boolean steadyItem() { return steadyItem; }

    public boolean quickSneak() { return quickSneak; }

    /** The game stops the arm while an item is being used; the swing is started here, for this screen only. */
    private void tick() {
        if (!isEnabled() || !swingWhileUsing || mc.player == null || mc.screen != null) return;
        if (mc.player.isUsingItem() && mc.options.keyAttack.isDown()) mc.player.swing(InteractionHand.MAIN_HAND, false);
    }

    /** How far the swing is that the item in use has to show as well; 0 for none. */
    public float swing(HumanoidArm arm) {
        Player player = mc.player;
        if (!swingWhileUsing || player == null || !player.isUsingItem() || arm != player.getMainArm()
                || player.getUsedItemHand() != InteractionHand.MAIN_HAND) return 0f;
        return player.getAttackAnim(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
    }

    /** Whether the sword takes the shield's place: the shield is raised and a sword is in the main hand. */
    private boolean swordBlocks() {
        Player player = mc.player;
        return swordBlock && player != null && player.isUsingItem() && player.getUsedItemHand() == InteractionHand.OFF_HAND
                && player.getUseItem().is(Items.SHIELD) && player.getMainHandItem().is(ItemTags.SWORDS);
    }

    public boolean hides(ItemStack stack) { return stack.is(Items.SHIELD) && swordBlocks(); }

    /** Turns the sword across the view, the way it was held to block. */
    public void blockPose(PoseStack pose, HumanoidArm arm) {
        if (!swordBlocks() || arm != mc.player.getMainArm()) return;
        int side = arm == HumanoidArm.RIGHT ? 1 : -1;
        pose.translate(side * -0.14f, 0.08f, 0.14f);
        pose.mulPose(Axis.XP.rotationDegrees(-102f));
        pose.mulPose(Axis.YP.rotationDegrees(side * 13f));
        pose.mulPose(Axis.ZP.rotationDegrees(side * 78f));
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new BooleanSetting("Schlagen beim Essen und Blocken", () -> swingWhileUsing, v -> swingWhileUsing = v, true),
                new BooleanSetting("Item bleibt nach dem Schlag oben", () -> steadyItem, v -> steadyItem = v, true),
                new BooleanSetting("Schwert blockt statt Schild", () -> swordBlock, v -> swordBlock = v, true),
                new BooleanSetting("Sofort ducken", () -> quickSneak, v -> quickSneak = v, true));
    }
}
