package dev.blossom.legacy.wear;

final class Vec3 {
    final double x, y, z;

    Vec3(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }

    Vec3 add(Vec3 o) { return new Vec3(x + o.x, y + o.y, z + o.z); }
    Vec3 add(double x, double y, double z) { return new Vec3(this.x + x, this.y + y, this.z + z); }
    Vec3 scale(double by) { return new Vec3(x * by, y * by, z * by); }
    Vec3 cross(Vec3 o) { return new Vec3(y * o.z - z * o.y, z * o.x - x * o.z, x * o.y - y * o.x); }

    static Vec3 directionFromRotation(float pitch, float yaw) {
        double p = Math.toRadians(pitch), a = Math.toRadians(yaw);
        return new Vec3(-Math.sin(a) * Math.cos(p), -Math.sin(p), Math.cos(a) * Math.cos(p));
    }
}
