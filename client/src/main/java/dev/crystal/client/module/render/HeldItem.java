package dev.crystal.client.module.render;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.crystal.client.module.Module;
import dev.crystal.client.module.ModuleCategory;
import dev.crystal.client.module.Setting;
import dev.crystal.client.module.SliderSetting;
import java.util.List;
import net.minecraft.world.entity.HumanoidArm;

/** Size and place of the items in your hands, first person only. Called from MixinItemInHandRenderer. */
public class HeldItem extends Module {

    private float size = 1f, inward = 0f, height = 0f, depth = 0f;

    public HeldItem() {
        super("HeldItem", "Größe und Position der Items in deiner Hand", ModuleCategory.RENDER);
    }

    public void transform(PoseStack pose, HumanoidArm arm) {
        pose.translate(arm == HumanoidArm.RIGHT ? -inward : inward, height, -depth);
        pose.scale(size, size, size);
    }

    @Override
    public List<Setting<?>> getSettings() {
        return List.of(
                new SliderSetting("Size", () -> size, v -> size = v, 0.3f, 1.5f, 0.05f, 2),
                new SliderSetting("Zur Mitte", () -> inward, v -> inward = v, -0.5f, 0.5f, 0.02f, 2),
                new SliderSetting("Höhe", () -> height, v -> height = v, -0.5f, 0.5f, 0.02f, 2),
                new SliderSetting("Weiter weg", () -> depth, v -> depth = v, -0.5f, 1f, 0.02f, 2)
        );
    }
}
