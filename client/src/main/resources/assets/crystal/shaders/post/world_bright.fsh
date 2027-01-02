#version 330

// First step of world.fsh, in a small picture: what glows, and where the open sky is. The big one
// looks at both in many places for every pixel, which is far cheaper from here.

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;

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

in vec2 texCoord;
out vec4 fragColor;

bool isSky(float depth) { return abs(depth - Depths.x) < 1e-7; }
float luma(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }

void main() {
    fragColor = vec4(0.0);
    if (Amounts.y <= 0.0 && (Amounts.z <= 0.0 || Sun.w < 0.5)) return;
    vec2 cell = 0.25 / vec2(480.0, 270.0);
    for (int i = 0; i < 4; i++) {
        vec2 uv = texCoord + cell * (vec2(i & 1, i >> 1) * 2.0 - 1.0); bool open = isSky(textureLod(DepthSampler, uv, 0.0).r);
        vec3 c = textureLod(InSampler, uv, 0.0).rgb;
        // Under a painted sky the game's own sun is still in the picture: it must not glow through.
        fragColor += vec4(open && First.w > 0.5 ? vec3(0.0) : c * smoothstep(0.62, 1.0, luma(c)), open ? 1.0 : 0.0) * 0.25;
    }
}
