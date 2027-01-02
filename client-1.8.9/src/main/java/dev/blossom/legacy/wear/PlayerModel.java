package dev.blossom.legacy.wear;

import net.minecraft.client.render.entity.model.BiPedModel;

/** The game's figure in the shape the shared emotes expect. */
final class PlayerModel {
    final ModelPart head = new ModelPart(), body = new ModelPart(), rightArm = new ModelPart(), leftArm = new ModelPart(), rightLeg = new ModelPart(), leftLeg = new ModelPart();
    final ModelPart[] all = {head, body, rightArm, leftArm, rightLeg, leftLeg};

    void read(BiPedModel m) {
        head.read(m.head); body.read(m.body);
        rightArm.read(m.rightArm); leftArm.read(m.leftArm);
        rightLeg.read(m.rightLeg); leftLeg.read(m.leftLeg);
    }

    void write() { for (ModelPart p : all) p.write(); }
}
