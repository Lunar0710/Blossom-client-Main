#version 330

// Blossom's own sky and light for the world. Runs after the world and before the hand, so the
// depth still belongs to the world. See dev.crystal.client.render.WorldEffect.

uniform sampler2D InSampler;
uniform sampler2D DepthSampler;
uniform sampler2D MapSampler; // the loaded world from above, height in alpha

layout(std140) uniform BlossomWorld {
    mat4 ToWorld;   // screen to camera-relative world
    mat4 ToScreen;  // and back
    vec4 First;     // rgb, sky style (0 = the game's own)
    vec4 Second;    // rgb, seconds
    vec4 Camera;    // position within its 1024 blocks, view distance in blocks
    vec4 Amounts;   // water, glow, rays, tint
    vec4 Sun;       // direction, 1 while its rays may show
    vec4 Depths;    // depth of the sky, factor and offset from depth to clip space, haze (2 more = quick mode)
    vec4 Extra;     // lightning, height of the mirrored world, the camera's height, daylight
    vec4 Mirror;    // highest place in the mirrored world
    vec4 Look;      // shadows, sunlight, corners, air
    vec4 Grade;     // colours, how much of the open sky reaches the camera
};

in vec2 texCoord;
out vec4 fragColor;

// Blossom skies: every function takes a view direction (y up) and the time in seconds.
// Less of everything in the quick mode.
int octaves = 5, curtain = 18;
float hash1(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.x + p.y) * p.z); }
vec3 hash3(vec3 p) { return vec3(hash1(p), hash1(p + 17.3), hash1(p + 41.7)); }
float noise3(vec3 p) {
    vec3 i = floor(p), f = fract(p); f = f * f * (3.0 - 2.0 * f);
    return mix(mix(mix(hash1(i), hash1(i + vec3(1, 0, 0)), f.x), mix(hash1(i + vec3(0, 1, 0)), hash1(i + vec3(1, 1, 0)), f.x), f.y),
               mix(mix(hash1(i + vec3(0, 0, 1)), hash1(i + vec3(1, 0, 1)), f.x), mix(hash1(i + vec3(0, 1, 1)), hash1(i + vec3(1, 1, 1)), f.x), f.y), f.z);
}
float fbm(vec3 p) { float v = 0.0, a = 0.5; for (int i = 0; i < octaves; i++) { v += a * noise3(p); p = p * 2.03 + 7.1; a *= 0.5; } return v; }
vec3 stars(vec3 d, float t) {
    vec3 sum = vec3(0.0);
    for (int l = 0; l < 2; l++) {
        vec3 p = d * (l == 0 ? 90.0 : 170.0), c = floor(p), r = hash3(c);
        float near = length(fract(p) - 0.25 - 0.5 * r), bright = step(0.9, hash1(c + 5.5)) * (l == 0 ? 1.0 : 0.6);
        sum += bright * smoothstep(0.16, 0.0, near) * (0.7 + 0.3 * sin(t * (1.0 + 3.0 * r.x) + r.y * 40.0)) * mix(vec3(0.75, 0.85, 1.0), vec3(1.0, 0.85, 0.75), r.z);
    }
    return sum * 2.4;
}
vec3 nebula(vec3 d, float t, vec3 one, vec3 two) {
    vec3 p = d * 2.2 + vec3(0.0, t * 0.006, t * 0.004);
    float warp = fbm(p + 3.0), n = fbm(p * 1.4 + warp * 2.4), m = fbm(p * 2.6 - warp * 1.7 + 9.0);
    float cloud = smoothstep(0.42, 0.85, n), core = smoothstep(0.55, 0.9, n * 0.6 + m * 0.55);
    return one * cloud * 0.9 + two * core * 1.1 + vec3(1.0, 0.85, 0.95) * pow(core, 4.0) * 0.8;
}
vec3 night(vec3 d, float t) { return mix(vec3(0.045, 0.05, 0.13), vec3(0.008, 0.01, 0.035), smoothstep(-0.05, 0.6, d.y)) + stars(d, t); }
vec3 aurora(vec3 d, float t, vec3 low, vec3 high) {
    if (d.y < 0.02) return vec3(0.0);
    vec3 sum = vec3(0.0);
    float shift = 0.25 + 0.5 * hash1(d * 917.0), many = float(curtain);
    for (int i = 0; i < curtain; i++) {
        float at = float(i) + shift, h = 0.8 + at * 0.909 / many; vec2 p = d.xz / (d.y + 0.12) * h;
        float wave = p.x * 0.5 + p.y * 0.62 + 0.9 * sin(p.x * 0.8 + t * 0.07) + 0.8 * noise3(vec3(p * 0.55, t * 0.05));
        float band = pow(max(0.0, 1.0 - abs(fract(wave * 0.62 + 0.3) - 0.5) * 4.2), 1.7);
        if (band < 0.004) continue;
        float ray = 0.15 + 0.95 * noise3(vec3(p * 9.0, t * 0.25)), up = at / many;
        sum += mix(low, high, up) * band * ray * exp(-up * 2.2) * 5.2 / many;
    }
    return sum * smoothstep(0.07, 0.34, d.y);
}
vec3 skyAurora(vec3 d, float t, vec3 a, vec3 b) { return night(d, t) + aurora(d, t, a, b); }
vec3 skyGalaxy(vec3 d, float t, vec3 a, vec3 b) {
    float belt = exp(-pow(dot(d, normalize(vec3(0.5, 0.55, -0.67))) * 2.4, 2.0));
    return night(d, t) + nebula(d, t, a, b) * (0.75 + 1.1 * belt) + mix(a, b, 0.4) * belt * 0.22 + stars(d.zxy, t) * (0.4 + belt);
}
vec3 skyDusk(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec3 c = mix(b, a, smoothstep(0.0, 0.38, h)); c = mix(c, a * 0.32, smoothstep(0.25, 0.95, h));
    return c + stars(d, t) * smoothstep(0.12, 0.5, h);
}
float cirrus(vec3 d, float t) {
    if (d.y < 0.02) return 0.0;
    vec2 p = d.xz / (d.y + 0.16); p = mat2(0.82, 0.57, -0.57, 0.82) * p + t * 0.006;
    float w = fbm(vec3(p * 0.8, 1.0)), n = fbm(vec3(p.x * 0.7 + w * 1.6, p.y * 4.2 + w * 3.0, t * 0.008));
    return smoothstep(0.45, 0.85, n + 0.25 * w) * smoothstep(0.02, 0.25, d.y);
}
vec3 skyCinema(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec3 c = mix(b, a, pow(h, 0.55));
    return mix(c, mix(b, vec3(1.0), 0.75), cirrus(d, t) * 0.85);
}
// Day sky as glass that broke open: around the hole lie the shards, behind it is space.
vec3 skyBroken(vec3 d, float t, vec3 a, vec3 b) {
    vec3 day = mix(vec3(0.62, 0.84, 1.0), vec3(0.13, 0.4, 0.95), pow(clamp(d.y, 0.0, 1.0), 0.6));
    vec3 q = d * 6.0, cell = floor(q); float f1 = 9.0, f2 = 9.0; vec3 id = vec3(0.0), at = vec3(0.0);
    for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) for (int z = -1; z <= 1; z++) {
        vec3 c = cell + vec3(x, y, z), p = c + 0.15 + 0.7 * hash3(c); float l = length(p - q);
        if (l < f1) { f2 = f1; f1 = l; id = c; at = p; } else if (l < f2) f2 = l;
    }
    float away = 1.0 - dot(normalize(at), normalize(vec3(0.12, 0.95, -0.2))), r = hash1(id + 2.0);
    float hole = 0.36 + 0.16 * r, edge = f2 - f1;
    float rim = smoothstep(0.10, 0.0, edge), near = smoothstep(1.25, 0.4, away);
    vec3 space = vec3(0.01, 0.0, 0.03) + nebula(d, t, a, b) * 1.1 + stars(d, t);
    vec3 glass = mix(day, vec3(0.05, 0.28, 0.85), near * (0.25 + 0.45 * r)) + vec3(0.55, 0.85, 1.0) * rim * near * 0.9;
    if (away > hole) return glass;
    float drift = 0.5 + 0.5 * sin(t * 0.4 + r * 20.0), bit = step(0.72, hash1(id + 8.0)) * smoothstep(0.30 + 0.12 * drift, 0.32 + 0.12 * drift, edge);
    return mix(space, vec3(0.1, 0.42, 0.95) + vec3(0.5, 0.8, 1.0) * smoothstep(0.42 + 0.12 * drift, 0.32 + 0.12 * drift, edge), bit);
}
// The loaded world upside down: the ray goes on from a second camera high above, looking down.
vec3 skyMirror(vec3 d, float t) {
    vec3 haze = mix(vec3(0.05, 0.07, 0.16), vec3(0.62, 0.8, 1.0), Extra.w), top = mix(vec3(0.02, 0.03, 0.1), vec3(0.3, 0.56, 0.98), Extra.w);
    vec3 sky = mix(haze, top, clamp(d.y * 1.6, 0.0, 1.0));
    if (d.y < 0.06 || length(d.xz) / d.y * (Extra.y - 60.0) > 250.0) return sky;
    vec3 r = vec3(d.x, -d.y, d.z), o = vec3(Camera.x, Extra.z + Extra.y, Camera.z);
    float roof = min(Mirror.x + 1.5, o.y - 4.0), T = max(0.0, (roof - o.y) / r.y), reach = min(250.0, Camera.w) , side = 0.0;
    vec3 p = o + r * T; vec2 c = floor(p.xz), s = sign(r.xz), dd = 1.0 / max(abs(r.xz), vec2(1e-5)), n = ((s * (c - o.xz)) + s * 0.5 + 0.5) * dd;
    for (int i = 0; i < (octaves < 5 ? 110 : 220); i++) {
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
vec3 skyStorm(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec2 p = d.xz / (h + 0.22);
    float w = fbm(vec3(p * 0.9 + t * 0.02, t * 0.015)), n = fbm(vec3(p * 1.9 + w * 2.2 - t * 0.03, t * 0.03));
    vec3 c = mix(a, b, smoothstep(0.25, 0.8, n) * 0.9) * (0.55 + 0.6 * n); c = mix(b * 0.85, c, smoothstep(0.0, 0.25, h));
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
vec3 blossomSky(int style, vec3 d, float t, vec3 a, vec3 b) {
    if (style == 1) return skyAurora(d, t, a, b);
    if (style == 2) return skyGalaxy(d, t, a, b);
    if (style == 3) return skyDusk(d, t, a, b);
    if (style == 4) return skyCinema(d, t, a, b);
    if (style == 5) return skyBroken(d, t, a, b);
    if (style == 6) return skyMirror(d, t);
    return skyStorm(d, t, a, b);
}

vec3 worldAt(vec2 uv, float depth) {
    vec4 p = ToWorld * vec4(uv * 2.0 - 1.0, depth * Depths.y + Depths.z, 1.0);
    return p.xyz / p.w;
}
bool isSky(float depth) { return abs(depth - Depths.x) < 1e-7; }
float luma(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }
vec3 painted(vec3 d) {
    vec3 c = blossomSky(int(First.w + 0.5), normalize(vec3(d.x, abs(d.y), d.z)), Second.w, First.rgb, Second.rgb);
    if (First.w > 3.5 && First.w < 4.5 && Sun.w > 0.5) {
        float s = max(dot(d, Sun.xyz), 0.0);
        c += vec3(1.0, 0.92, 0.75) * (smoothstep(0.9990, 0.9996, s) + 0.35 * pow(s, 60.0));
    }
    return c;
}

/** What a mirror at this place shows: a part of the picture, and how much of the painted sky belongs over it. */
vec4 mirrored(vec3 from, vec3 d, vec3 base) {
    vec2 size = vec2(textureSize(DepthSampler, 0));
    float way = 0.4, before = 0.0; vec3 shore = vec3(-1.0);
    float grow = octaves < 5 ? 1.42 : 1.22;
    for (int i = 0; i < (octaves < 5 ? 14 : 26); i++) {
        vec3 p = from + d * way; vec4 clip = ToScreen * vec4(p, 1.0);
        if (clip.w <= 0.0) break;
        vec2 uv = clip.xy / clip.w * 0.5 + 0.5;
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) break;
        // The middle of the pixel: its depth belongs there, and seen this flat half a pixel is a lot.
        uv = (floor(uv * size) + 0.5) / size;
        float depth = textureLod(DepthSampler, uv, 0.0).r;
        if (!isSky(depth)) {
            vec3 there = worldAt(uv, depth); float behind = length(p) - length(there);
            // The water doesn't mirror itself.
            if (there.y < from.y + 0.02) behind = -1.0;
            if (behind > 0.0 && behind < (way - before) * 2.0 + 0.6) {
                vec2 rim = min(uv, 1.0 - uv);
                float sure = smoothstep(0.0, 0.08, min(rim.x, rim.y)); vec3 seen = textureLod(InSampler, uv, 0.0).rgb;
                return First.w > 0.5 ? vec4(seen, 1.0 - sure) : vec4(mix(base, seen, sure), 0.0);
            }
            // Went past something thin, like a beach: better that than a hole in the mirror.
            else if (behind > 0.0 && behind < way * 0.6 && shore.x < 0.0) shore = textureLod(InSampler, uv, 0.0).rgb;
        }
        before = way; way = way * grow + 0.25;
    }
    if (shore.x >= 0.0) return vec4(shore, 0.0);
    if (First.w > 0.5) return vec4(0.0, 0.0, 0.0, 1.0);
    vec4 clip = ToScreen * vec4(d * Camera.w, 1.0);
    if (clip.w <= 0.0) return vec4(base, 0.0);
    vec2 uv = clamp(clip.xy / clip.w * 0.5 + 0.5, 0.002, 0.998);
    return vec4(isSky(textureLod(DepthSampler, uv, 0.0).r) ? textureLod(InSampler, uv, 0.0).rgb : base, 0.0);
}

/** Which way a surface looks: from the nearer neighbour on both axes, so edges stay sharp. */
vec3 surface(vec3 p) {
    vec2 e = 1.0 / vec2(textureSize(DepthSampler, 0));
    vec3 r = worldAt(texCoord + vec2(e.x, 0.0), textureLod(DepthSampler, texCoord + vec2(e.x, 0.0), 0.0).r) - p;
    vec3 l = p - worldAt(texCoord - vec2(e.x, 0.0), textureLod(DepthSampler, texCoord - vec2(e.x, 0.0), 0.0).r);
    vec3 u = worldAt(texCoord + vec2(0.0, e.y), textureLod(DepthSampler, texCoord + vec2(0.0, e.y), 0.0).r) - p;
    vec3 b = p - worldAt(texCoord - vec2(0.0, e.y), textureLod(DepthSampler, texCoord - vec2(0.0, e.y), 0.0).r);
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

/** 1 where the light reaches, 0 where something in the picture stands in its way. */
float lightReaches(vec3 p, vec3 n, vec3 to, float far, float grain, bool quick) {
    vec3 from = p + n * (0.03 + far * 0.003);
    int steps = quick ? 9 : 22;
    float reach = clamp(far * 0.6, 5.0, 24.0);
    for (int i = 0; i < steps; i++) {
        float part = (float(i) + 0.35 + grain * 0.65) / float(steps), way = part * part * reach + 0.04;
        vec3 q = from + to * way; vec4 clip = ToScreen * vec4(q, 1.0);
        if (clip.w <= 0.0) break;
        vec2 uv = clip.xy / clip.w * 0.5 + 0.5;
        if (uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0) break;
        float depth = textureLod(DepthSampler, uv, 0.0).r;
        if (isSky(depth)) continue;
        float behind = length(q) - length(worldAt(uv, depth));
        if (behind > 0.02 + far * 0.004 && behind < 0.9 + way * 0.6) {
            vec2 rim = min(uv, 1.0 - uv);
            // Softer the further the shadow falls, and none that would pop at the edge of the picture.
            return 1.0 - smoothstep(0.0, 0.06, min(rim.x, rim.y)) * (1.0 - 0.45 * part);
        }
    }
    return 1.0;
}

/** Darker where blocks meet. */
float corners(vec3 p, vec3 n, float grain, bool quick) {
    vec4 clip = ToScreen * vec4(p, 1.0);
    vec2 size = vec2(textureSize(DepthSampler, 0));
    float scale = length(vec3(ToScreen[0][1], ToScreen[1][1], ToScreen[2][1])) * 0.5 / clip.w;
    float wide = min(0.9 * scale, 0.25), closed = 0.0; int taps = quick ? 5 : 12;
    for (int i = 0; i < taps; i++) {
        float r = sqrt((float(i) + 0.5) / float(taps)) * wide, a = 2.39996 * float(i) + grain * 6.2832;
        vec2 uv = texCoord + vec2(cos(a) * size.y / size.x, sin(a)) * r;
        float depth = textureLod(DepthSampler, uv, 0.0).r;
        if (isSky(depth)) continue;
        vec3 v = worldAt(uv, depth) - p; float len = length(v) + 1e-4;
        closed += max(dot(v, n) / len - 0.12, 0.0) * smoothstep(1.8, 0.5, len);
    }
    return clamp(1.0 - closed / float(taps) * 1.9, 0.0, 1.0);
}

vec3 sunColor() { return mix(vec3(1.5, 0.78, 0.40), vec3(1.30, 1.13, 0.90), smoothstep(0.05, 0.55, Sun.y)); }

/** The colour the sky throws on the world. */
vec3 skyDye() {
    if (Amounts.w <= 0.0) return vec3(1.0);
    vec3 look = First.w < 1.5 ? mix(vec3(0.05, 0.08, 0.35), First.rgb, 0.18)
                      : First.w < 2.5 ? mix(vec3(0.15, 0.08, 0.4), Second.rgb, 0.2)
                      : First.w < 3.5 ? mix(vec3(0.95, 0.8, 0.85), Second.rgb, 0.3)
                      : First.w < 4.5 ? vec3(1.06, 1.0, 0.93) : First.w < 5.5 ? vec3(0.75, 0.8, 1.1) : First.w < 6.5 ? vec3(1.0) : vec3(0.3, 0.36, 0.5);
    if (First.w > 6.5) { float seed; look += vec3(0.5, 0.52, 0.7) * strike(Second.w, seed) * Extra.x; }
    return mix(vec3(1.0), look, Amounts.w);
}

void main() {
    bool quick = Depths.w > 1.5; float hazy = quick ? Depths.w - 2.0 : Depths.w;
    if (quick) { octaves = 3; curtain = 9; }
    vec3 dye = skyDye();
    float depth = textureLod(DepthSampler, texCoord, 0.0).r;
    vec3 color = textureLod(InSampler, texCoord, 0.0).rgb;
    // Two places on the ray instead of one: walking sways the camera a little off its centre.
    vec3 ray = normalize(worldAt(texCoord, abs(Depths.x - 0.1)) - worldAt(texCoord, 0.5));
    // The sky is worked out once, at the end: in this direction, and this much of it.
    vec3 toSky = ray; float share = 0.0;
    if (isSky(depth)) {
        if (First.w > 0.5) { share = 1.0; color = vec3(0.0); }
    } else {
        vec3 p = worldAt(texCoord, depth); float far = length(p);
        vec3 base = color; color *= dye;
        float noise = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
        float near = 1.0 - smoothstep(90.0, 150.0, far);
        if (Look.x + Look.y + Look.z > 0.0 && near > 0.0) {
            vec3 n = surface(p);
            if (Look.z > 0.0 && far < 60.0) color *= mix(1.0, corners(p, n, noise, quick), Look.z * 0.8 * (1.0 - smoothstep(35.0, 60.0, far)));
            // The sun by day, the moon by night; a little from the side, or noon would have no shadows.
            float day = Sun.w * smoothstep(-0.05, 0.12, Sun.y), moon = (1.0 - Sun.w) * smoothstep(0.05, 0.3, -Sun.y) * 0.45;
            float power = (day + moon) * Grade.y * near;
            if (power > 0.01) {
                vec3 to = normalize((Sun.y > 0.0 ? Sun.xyz : -Sun.xyz) + vec3(0.0, 0.0, 0.38));
                vec3 a = abs(n); float facing = dot(n, to);
                // Grass and flowers let the light through from both sides.
                if (max(a.x, max(a.y, a.z)) < 0.93) facing = max(facing, 0.35);
                float lit = smoothstep(-0.02, 0.30, facing);
                float open = Look.x > 0.0 && lit > 0.0 ? mix(1.0, lightReaches(p, n, to, far, noise, quick), Look.x) : 1.0;
                vec3 bright = day > 0.0 ? sunColor() : vec3(1.02, 1.08, 1.22);
                vec3 dim = day > 0.0 ? vec3(0.50, 0.60, 0.84) : vec3(0.55, 0.62, 0.85);
                vec3 side = mix(mix(vec3(1.0), dim, Look.y * 0.75), mix(vec3(1.0), bright, Look.y), lit);
                vec3 light = mix(mix(vec3(1.0), dim, 0.95), side, open);
                color *= mix(vec3(1.0), light, power);
            }
        }
        // Still water ends 8/9 of a block up, and hardly anything else does.
        if (Amounts.x > 0.0) {
            vec3 up = normalize(cross(dFdx(p), dFdy(p)));
            float level = abs(fract(p.y + Camera.y) - 0.8889);
            if (p.y < 0.0 && (far > 24.0 || abs(up.y) > 0.9) && level < min(0.0085, 0.003 + far * 0.00012)) {
                vec2 at = p.xz + Camera.xz; float t = Second.w, calm = 1.0 / (1.0 + far * 0.04);
                float x = noise3(vec3(at * 1.3, t * 0.7)) - 0.5, z = noise3(vec3(at.yx * 1.3 + 31.0, t * 0.7)) - 0.5;
                vec3 d = reflect(p / far, normalize(vec3(x * 0.09 * calm, 1.0, z * 0.09 * calm)));
                d.y = abs(d.y);
                float flat_ = 1.0 - abs(p.y / far);
                float much = Amounts.x * mix(0.28, 0.92, flat_ * flat_); vec4 seen = mirrored(p, d, base);
                color = color * (1.0 - much) + seen.rgb * dye * (1.0 - seen.a) * much;
                share = much * seen.a; toSky = d;
                // The sun's path on the waves.
                if (Sun.w > 0.5) color += sunColor() * pow(max(dot(d, Sun.xyz), 0.0), 220.0) * Look.y * 1.4;
            }
        }
        // Air: the distance takes on the light, warm towards the sun.
        if (Look.w > 0.0 && (First.w < 0.5 || First.w > 3.5 && First.w < 4.5)) {
            float air = (1.0 - exp(-far * 0.0075)) * Look.w * 0.55 * Grade.y * (0.25 + 0.75 * Extra.w);
            vec3 cool = mix(vec3(0.10, 0.13, 0.24), vec3(0.62, 0.76, 0.95), Extra.w);
            color = mix(color, mix(cool, sunColor() * 0.85, Sun.w * pow(max(dot(ray, Sun.xyz), 0.0), 5.0)), air);
        }
        if (First.w > 0.5) {
            float haze = hazy * smoothstep(0.72, 1.0, far / Camera.w);
            color *= 1.0 - haze; share += (1.0 - share) * haze;
        }
    }
    if (share > 0.002) color += painted(toSky) * share;
    // The game's own sun gets a halo.
    if (Look.y > 0.0 && Sun.w > 0.5 && First.w < 0.5 && isSky(depth)) {
        float s = max(dot(ray, Sun.xyz), 0.0);
        color += sunColor() * (0.10 * pow(s, 6.0) + 0.22 * pow(s, 40.0) + 0.45 * pow(s, 400.0)) * Look.y * (1.0 - color * 0.5);
    }
    float grain = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    if (Amounts.y > 0.0) {
        vec2 size = vec2(textureSize(InSampler, 0)); vec3 glow = vec3(0.0);
        int taps = quick ? 8 : 16;
        for (int i = 0; i < taps; i++) {
            float r = sqrt((float(i) + 0.5) / float(taps)) * 0.035, a = 2.39996 * float(i) + grain * 6.2832;
            vec2 uv = texCoord + vec2(cos(a) * size.y / size.x, sin(a)) * r;
            // Under a painted sky the game's own sun is still in the picture: it must not glow through.
            if (First.w > 0.5 && isSky(textureLod(DepthSampler, uv, 0.0).r)) continue;
            vec3 c = textureLod(InSampler, uv, 0.0).rgb;
            c *= smoothstep(0.62, 1.0, luma(c)); glow += c;
        }
        color += glow / float(taps) * Amounts.y * 0.55 * (1.0 - color * 0.6);
    }
    if (Amounts.z > 0.0 && Sun.w > 0.5) {
        vec4 clip = ToScreen * vec4(Sun.xyz * 100.0, 1.0);
        if (clip.w > 0.0) {
            vec2 way = clip.xy / clip.w * 0.5 + 0.5 - texCoord; float light = 0.0, fade = 1.0, sum = 0.0;
            int steps = quick ? 10 : 20;
            for (int i = 0; i < steps; i++) {
                vec2 uv = texCoord + way * (float(i) + grain) / float(steps);
                bool out_ = uv.x < 0.0 || uv.x > 1.0 || uv.y < 0.0 || uv.y > 1.0;
                light += (out_ || isSky(textureLod(DepthSampler, uv, 0.0).r) ? 1.0 : 0.0) * fade; sum += fade; fade *= quick ? 0.9 : 0.95;
            }
            float near = pow(max(dot(ray, Sun.xyz), 0.0), 6.0);
            color += vec3(1.0, 0.85, 0.6) * pow(light / sum, 2.0) * near * Amounts.z * 0.38 * (1.0 - color * 0.7);
        }
    }
    if (Grade.x > 0.0) {
        // Bright parts roll off instead of burning out, then more contrast and colour.
        vec3 c = max(color, 0.0); c = c * (1.0 + c * 0.12) / (0.94 + c * 0.18);
        c = mix(c, c * c * (3.0 - 2.0 * min(c, vec3(1.0))), 0.38);
        float l = luma(c), dull = 1.0 - clamp(max(c.r, max(c.g, c.b)) - min(c.r, min(c.g, c.b)), 0.0, 1.0);
        c = mix(vec3(l), c, 1.10 + 0.30 * dull);
        c *= mix(vec3(0.94, 0.99, 1.08), vec3(1.05, 1.01, 0.95), smoothstep(0.1, 0.7, l));
        color = mix(color, c, Grade.x);
    }
    fragColor = vec4(color, 1.0);
}
