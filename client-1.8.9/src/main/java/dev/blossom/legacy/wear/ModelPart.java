package dev.blossom.legacy.wear;

/** A part of the player as the shared emotes know it: where its joint is and how it is turned. */
final class ModelPart {
    float x, y, z, xRot, yRot, zRot;

    private net.minecraft.client.render.model.ModelPart real;

    void read(net.minecraft.client.render.model.ModelPart from) {
        real = from;
        x = from.pivotX; y = from.pivotY; z = from.pivotZ;
        xRot = from.posX; yRot = from.posY; zRot = from.posZ;
    }

    void write() {
        real.pivotX = x; real.pivotY = y; real.pivotZ = z;
        real.posX = xRot; real.posY = yRot; real.posZ = zRot;
    }
}
