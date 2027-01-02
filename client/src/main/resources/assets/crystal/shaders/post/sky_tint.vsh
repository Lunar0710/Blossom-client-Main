#version 330

// The same colour everywhere, so it is worked out here. See sky.fsh.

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

out vec3 dye;

float hash1(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.x + p.y) * p.z); }
// When it strikes: every few seconds one flash that flickers, in a place of its own.
float strike(float t, out float seed) {
    float slot = floor(t / 2.6), since = t - slot * 2.6; seed = hash1(vec3(slot, 3.0, 7.0));
    float start = hash1(vec3(slot, 9.0, 1.0)) * 1.4, a = since - start;
    if (a < 0.0 || seed < 0.35) return 0.0;
    return exp(-a * 5.0) * (0.65 + 0.35 * sin(a * 45.0));
}
/** The colour the sky throws on the world. */
vec3 skyDye() {
    if (Amounts.w <= 0.0) return vec3(1.0);
    vec3 look = First.w < 1.5 ? mix(vec3(0.05, 0.08, 0.35), First.rgb, 0.18)
                      : First.w < 2.5 ? mix(vec3(0.15, 0.08, 0.4), Second.rgb, 0.2)
                      : First.w < 3.5 ? mix(vec3(0.95, 0.8, 0.85), Second.rgb, 0.3)
                      : First.w < 4.5 ? vec3(1.06, 1.0, 0.93) : First.w < 5.5 ? vec3(0.75, 0.8, 1.1) : First.w < 6.5 ? vec3(1.0) : First.w < 7.5 ? vec3(0.3, 0.36, 0.5)
                      : First.w < 8.5 || First.w > 18.5 ? mix(vec3(1.0), Second.rgb, 0.3) : mix(vec3(0.55, 0.58, 0.72), mix(First.rgb, Second.rgb, 0.6), 0.35);
    if (First.w > 6.5 && First.w < 7.5) { float seed; look += vec3(0.5, 0.52, 0.7) * strike(Second.w, seed) * Extra.x; }
    return mix(vec3(1.0), look, Amounts.w);
}

void main() {
    vec2 at = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    dye = skyDye();
    // Without a tint there is nothing to draw.
    gl_Position = vec4(Amounts.w > 0.0 ? at * 2.0 - 1.0 : vec2(-2.0), 0.0, 1.0);
}
