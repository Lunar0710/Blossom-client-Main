#version 330

// Second step of world.fsh, in half the size: how dark the corners between blocks are (red) and how
// far away they lie (green and blue), so the big picture knows what belongs to what.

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

vec3 worldAt(vec2 uv, float depth) {
    vec4 p = ToWorld * vec4(uv * 2.0 - 1.0, depth * Depths.y + Depths.z, 1.0);
    return p.xyz / p.w;
}
bool isSky(float depth) { return abs(depth - Depths.x) < 1e-7; }
/** Which way a surface looks: from the nearer neighbour on both axes, so edges stay sharp. */
vec3 surface(vec3 p, vec2 here) {
    vec2 e = 1.0 / vec2(textureSize(DepthSampler, 0));
    vec3 r = worldAt(here + vec2(e.x, 0.0), textureLod(DepthSampler, here + vec2(e.x, 0.0), 0.0).r) - p;
    vec3 l = p - worldAt(here - vec2(e.x, 0.0), textureLod(DepthSampler, here - vec2(e.x, 0.0), 0.0).r);
    vec3 u = worldAt(here + vec2(0.0, e.y), textureLod(DepthSampler, here + vec2(0.0, e.y), 0.0).r) - p;
    vec3 b = p - worldAt(here - vec2(0.0, e.y), textureLod(DepthSampler, here - vec2(0.0, e.y), 0.0).r);
    vec3 n = cross(dot(r, r) < dot(l, l) ? r : l, dot(u, u) < dot(b, b) ? u : b);
    float size = length(n);
    if (!(size > 1e-12)) return vec3(0.0, 1.0, 0.0);
    n /= size;
    if (dot(n, p) > 0.0) n = -n;
    // Nearly everything here is a block: its sides look exactly one way.
    vec3 a = abs(n);
    if (a.x > 0.93) return vec3(sign(n.x), 0.0, 0.0);
    if (a.y > 0.93) return vec3(0.0, sign(n.y), 0.0);
    if (a.z > 0.93) return vec3(0.0, 0.0, sign(n.z));
    return n;
}

/** One step of a sunflower: the next of many places evenly spread over a disc. */
const mat2 GOLDEN = mat2(-0.737369, 0.675490, -0.675490, -0.737369);

/** Darker where blocks meet. */
float corners(vec3 p, vec3 n, float grain, bool quick, vec2 here) {
    vec4 clip = ToScreen * vec4(p, 1.0);
    vec2 size = vec2(textureSize(DepthSampler, 0));
    float scale = length(vec3(ToScreen[0][1], ToScreen[1][1], ToScreen[2][1])) * 0.5 / clip.w;
    float wide = min(0.7 * scale, 0.25), closed = 0.0; int taps = quick ? 4 : Depths.w > 3.5 ? 6 : 8;
    vec2 turn = vec2(cos(grain * 6.2832), sin(grain * 6.2832)), shape = vec2(size.y / size.x, 1.0);
    for (int i = 0; i < taps; i++) {
        vec2 uv = here + turn * shape * sqrt((float(i) + 0.5) / float(taps)) * wide; turn = GOLDEN * turn;
        float depth = textureLod(DepthSampler, uv, 0.0).r;
        if (isSky(depth)) continue;
        vec3 v = worldAt(uv, depth) - p; float len = length(v) + 1e-4;
        closed += max(dot(v, n) / len - 0.12, 0.0) * smoothstep(1.2, 0.3, len);
    }
    return clamp(1.0 - closed / float(taps) * 1.9, 0.0, 1.0);
}

void main() {
    fragColor = vec4(1.0, 1.0, 1.0, 1.0);
    if (Look.z <= 0.0) return;
    vec2 size = vec2(textureSize(DepthSampler, 0)), here = (floor(texCoord * size) + 0.5) / size;
    float depth = textureLod(DepthSampler, here, 0.0).r;
    if (isSky(depth)) return;
    vec3 p = worldAt(here, depth); float far = length(p);
    if (far >= 62.0) return;
    // Nine different turns, one for each place in a square of three by three.
    vec2 nine = mod(floor(gl_FragCoord.xy), 3.0); float noise = mod(nine.x * 6.0 + nine.y * 2.0, 9.0) / 9.0, fine = far * 4.0;
    fragColor = vec4(corners(p, surface(p, here), noise, Depths.w > 1.5 && Depths.w < 3.5, here), floor(fine) / 255.0, fract(fine), 1.0);
}
