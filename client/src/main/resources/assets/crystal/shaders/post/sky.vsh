#version 330

// The direction each corner looks in: in between it runs evenly, so no pixel has to work it out.

layout(std140) uniform BlossomWorld {
    mat4 ToWorld;   // screen to camera-relative world
    mat4 ToScreen;  // and back
    vec4 First;     // rgb, sky style (0 = the game's own)
    vec4 Second;    // rgb, seconds
    vec4 Camera;    // position within its 1024 blocks, view distance in blocks
    vec4 Amounts;   // water, glow, rays, tint
    vec4 Sun;       // direction, 1 while its rays may show
    vec4 Depths;    // depth of the sky, factor and offset from depth to clip space, haze (2 more = low quality, 4 more = medium)
    vec4 Extra;     // lightning, height of the mirrored world, the camera's height, daylight
    vec4 Mirror;    // highest place in the mirrored world, how many shooting stars
    vec4 Look;      // shadows, sunlight, corners, air
    vec4 Grade;     // colours, how much of the open sky reaches the camera
    vec4 Dome;      // the painted sky: layer before, layer now, how far from one to the other, seconds of the layer being painted
    vec4 Tile;      // the part of the sky picture painted in this frame
    vec4 Falls[40]; // shooting stars in the air, two each: where from and how far along, where to and how bright
};

out vec2 texCoord;
out vec3 toward;

vec3 worldAt(vec2 at, float depth) {
    vec4 p = ToWorld * vec4(at, depth * Depths.y + Depths.z, 1.0);
    return p.xyz / p.w;
}
void main() {
    texCoord = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    vec2 at = texCoord * 2.0 - 1.0;
    toward = worldAt(at, abs(Depths.x - 0.1)) - worldAt(at, 0.5);
    gl_Position = vec4(at, 0.0, 1.0);
}
