#version 330

// A triangle around the rows of the sky picture that are painted in this frame.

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
    vec4 Mirror;    // highest place in the mirrored world
    vec4 Look;      // shadows, sunlight, corners, air
    vec4 Grade;     // colours, how much of the open sky reaches the camera
    vec4 Dome;      // the painted sky: layer before, layer now, how far from one to the other, seconds of the layer being painted
    vec4 Tile;      // the part of the sky picture painted in this frame
};

out vec2 place;

void main() {
    vec2 corner = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    place = Tile.xy + corner * (Tile.zw - Tile.xy);
    gl_Position = vec4(place * 2.0 - 1.0, 0.0, 1.0);
}
