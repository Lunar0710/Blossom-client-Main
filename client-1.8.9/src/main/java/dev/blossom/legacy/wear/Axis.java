package dev.blossom.legacy.wear;

/** A turn around an axis, in radians, as the newer game writes it. */
enum Axis {
    XP(1f, 0f, 0f), YP(0f, 1f, 0f), ZP(0f, 0f, 1f);

    final float x, y, z;

    Axis(float x, float y, float z) { this.x = x; this.y = y; this.z = z; }

    Turn rotation(float radians) { return new Turn(this, radians); }

    static final class Turn {
        final Axis axis;
        final float radians;

        Turn(Axis axis, float radians) { this.axis = axis; this.radians = radians; }
    }
}
