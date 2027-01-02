#version 330

// Blossom's sky on its own, without WorldShader: laid right over the finished picture, so the world is
// neither read nor copied. The same skies as in world.fsh, keep both alike.

uniform sampler2D DepthSampler;
uniform sampler2D DomeSampler; // the painted sky, see world_dome.fsh
uniform sampler2D MapSampler; // the loaded world from above, height in alpha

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

in vec2 texCoord;
in vec3 toward;
out vec4 fragColor;

bool rough = false;
float hash1(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.x + p.y) * p.z); }
vec3 hash3(vec3 p) { return vec3(hash1(p), hash1(p + 17.3), hash1(p + 41.7)); }
// The eight corners share most of hash1: the same numbers for half the work.
float noise3(vec3 p) {
    vec3 i = floor(p), f = p - i; f = f * f * (3.0 - 2.0 * f);
    vec3 k = vec3(1031.0, 1030.0, 973.0), a = mod(i * k, 10000.0) / 10000.0, b = mod(i * k + k, 10000.0) / 10000.0; // whole numbers: neighbours agree to the last bit, or cracks show
    vec4 x = vec4(a.x, b.x, a.x, b.x), y = vec4(a.y, a.y, b.y, b.y), flat_ = x * (y + 33.33) + y * (x + 33.33), sum = x + y;
    vec2 z = vec2(a.z, b.z), up = z * (z + 33.33);
    vec4 low = flat_ + up.x, high = flat_ + up.y;
    vec4 v = mix(fract((sum + low * 2.0) * (z.x + low)), fract((sum + high * 2.0) * (z.y + high)), f.z);
    vec2 w = mix(v.xy, v.zw, f.y); return mix(w.x, w.y, f.x);
}
// The loaded world upside down: the ray goes on from a second camera high above, looking down.
vec3 skyMirror(vec3 d, float t) {
    vec3 haze = mix(vec3(0.05, 0.07, 0.16), vec3(0.62, 0.8, 1.0), Extra.w), top = mix(vec3(0.02, 0.03, 0.1), vec3(0.3, 0.56, 0.98), Extra.w);
    vec3 sky = mix(haze, top, clamp(d.y * 1.6, 0.0, 1.0));
    if (d.y < 0.06 || length(d.xz) / d.y * (Extra.y - 60.0) > 250.0) return sky;
    vec3 r = vec3(d.x, -d.y, d.z), o = vec3(Camera.x, Extra.z + Extra.y, Camera.z);
    float roof = min(Mirror.x + 1.5, o.y - 4.0), T = max(0.0, (roof - o.y) / r.y), reach = min(250.0, Camera.w) , side = 0.0;
    vec3 p = o + r * T; vec2 c = floor(p.xz), s = sign(r.xz), dd = 1.0 / max(abs(r.xz), vec2(1e-5)), n = ((s * (c - o.xz)) + s * 0.5 + 0.5) * dd;
    for (int i = 0; i < (rough ? 110 : 220); i++) {
        float leave = min(n.x, n.y);
        if (T * length(r.xz) > reach) break;
        vec4 m = texelFetch(MapSampler, ivec2(mod(c, 512.0)), 0);
        if (m.a > 0.0) {
            float h = floor(m.a * 255.0 + 0.5) - 64.0, ground = (h - o.y) / r.y;
            if (ground <= leave) {
                float at = max(T, ground); bool wall = T > ground;
                vec3 q = o + r * at, k = m.rgb * (wall ? (side > 0.5 ? 0.62 : 0.74) : 1.0);
                k *= 0.88 + 0.12 * hash1(vec3(c, h)) + 0.08 * hash1(floor(q * 8.0));
                k *= mix(vec3(0.22, 0.26, 0.45), vec3(1.05), Extra.w);
                return mix(k, sky, smoothstep(0.45, 1.0, at * length(r.xz) / reach) * 0.92 + 0.08);
            }
        }
        T = leave;
        if (n.x < n.y) { c.x += s.x; n.x += dd.x; side = 1.0; } else { c.y += s.y; n.y += dd.y; side = 0.0; }
    }
    return sky;
}
// When it strikes: every few seconds one flash that flickers, in a place of its own.
float strike(float t, out float seed) {
    float slot = floor(t / 2.6), since = t - slot * 2.6; seed = hash1(vec3(slot, 3.0, 7.0));
    float start = hash1(vec3(slot, 9.0, 1.0)) * 1.4, a = since - start;
    if (a < 0.0 || seed < 0.35) return 0.0;
    return exp(-a * 5.0) * (0.65 + 0.35 * sin(a * 45.0));
}
/** Lightning: n is how thick the clouds are here. */
vec3 lightning(vec3 d, float t, float n) {
    vec3 c = vec3(0.0);
    float seed, flash = strike(t, seed) * Extra.x;
    if (flash > 0.004) {
        float turn = seed * 40.0; vec2 to = vec2(cos(turn), sin(turn)); float ahead = dot(d.xz, to), across = d.x * to.y - d.z * to.x;
        c += vec3(0.6, 0.65, 0.9) * flash * (0.12 + 0.6 * pow(max(ahead, 0.0), 3.0)) * (0.35 + n);
        if (ahead > 0.0) {
            float x = across / ahead, y = d.y / ahead;
            float way = (noise3(vec3(y * 5.0, seed * 90.0, 1.0)) - 0.5) * 0.42 + (noise3(vec3(y * 17.0, seed * 50.0, 4.0)) - 0.5) * 0.12 + (noise3(vec3(y * 60.0, seed * 20.0, 8.0)) - 0.5) * 0.03;
            float bolt = abs(x - way), arm = abs(x - way - (0.62 - y) * (seed > 0.68 ? 0.55 : -0.55) - (noise3(vec3(y * 24.0, seed * 70.0, 5.0)) - 0.5) * 0.14);
            float high = smoothstep(0.95, 0.8, y);
            c += (vec3(1.0) * smoothstep(0.011, 0.004, bolt) * 2.5 + vec3(0.55, 0.6, 1.0) * 0.012 / (bolt + 0.012)) * flash * high;
            if (y < 0.62 && y > 0.16) c += (vec3(1.0) * smoothstep(0.006, 0.002, arm) * 1.6 + vec3(0.5, 0.55, 1.0) * 0.004 / (arm + 0.008)) * flash;
        }
    }
    return c;
}
vec3 meteors(vec3 d, vec3 b) {
    vec3 c = vec3(0.0);
    for (int i = 0; i < int(Mirror.y); i++) {
        vec4 from = Falls[i * 2], fall = Falls[i * 2 + 1]; float ahead = dot(d, from.xyz);
        if (ahead < 0.3) continue;
        vec3 v = d / ahead - from.xyz - fall.xyz * from.w; float near = dot(v, v);
        if (near > 0.3) continue;
        float along = -dot(v, fall.xyz), off = length(v + fall.xyz * along), tail = 0.46;
        if (along > 0.0 && along < tail) { float left = 1.0 - along / tail; c += mix(b, vec3(1.0), left * left) * left * left * smoothstep(0.0065 * left + 0.0010, 0.0, off) * 1.6 * fall.w; }
        c += (vec3(1.0) * smoothstep(0.006, 0.0, sqrt(near)) + b * 0.0003 / (near + 0.0012)) * fall.w;
    }
    return c;
}
/** One layer of the sky's picture, see world_dome.fsh. */
vec4 layer(vec2 at, float which) { vec4 v = textureLod(DomeSampler, vec2((at.x + which) / 3.0, at.y), 0.0); return vec4(v.rgb * v.rgb * 2.0, v.a); }
vec3 blossomSky(int style, vec3 d, float t) {
    if (style == 6) return skyMirror(d, t);
    vec2 p = d.xz / (abs(d.x) + d.y + abs(d.z)), edge = vec2(0.5) / float(textureSize(DomeSampler, 0).y);
    vec2 at = clamp(vec2(p.x + p.y, p.x - p.y) * 0.5 + 0.5, edge, 1.0 - edge);
    vec4 c = mix(layer(at, Dome.x), layer(at, Dome.y), Dome.z);
    if (style == 7) c.rgb += lightning(d, t, c.a);
    if (style == 12) c.rgb += meteors(d, Second.rgb);
    return c.rgb;
}

vec3 painted(vec3 d) {
    vec3 c = blossomSky(int(First.w + 0.5), normalize(vec3(d.x, abs(d.y), d.z)), Second.w);
    if (First.w > 3.5 && First.w < 4.5 && Sun.w > 0.5) {
        float s = max(dot(d, Sun.xyz), 0.0);
        c += vec3(1.0, 0.92, 0.75) * (smoothstep(0.9990, 0.9996, s) + 0.35 * pow(s, 60.0));
    }
    return c;
}

void main() {
    float depth = textureLod(DepthSampler, texCoord, 0.0).r, share = 1.0;
    rough = Depths.w > 1.5;
    if (abs(depth - Depths.x) >= 1e-7) {
        // The distance fades into the sky, everything nearer stays as it is.
        float w = ToWorld[2][3] * (depth * Depths.y + Depths.z) + ToWorld[3][3];
        if (Depths.w - (rough ? 2.0 : 0.0) < 0.5 || w * Camera.w * 0.2 > 1.0) discard;
        vec4 p = ToWorld * vec4(texCoord * 2.0 - 1.0, depth * Depths.y + Depths.z, 1.0);
        share = smoothstep(0.72, 1.0, length(p.xyz / p.w) / Camera.w);
        if (share < 0.004) discard;
    }
    fragColor = vec4(painted(normalize(toward)), share);
}
