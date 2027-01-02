#version 330

// The sky as a picture, seen from below: the whole half sphere folded onto a square. World.fsh only
// has to look its colours up, so what a sky costs no longer depends on the screen or the frame rate.
// Three squares lie side by side: two are shown, one fading into the other, while the third is
// painted a few rows per frame. See dev.crystal.client.render.WorldEffect.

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

in vec2 place;
out vec4 fragColor;

// Blossom skies: every function takes a view direction (y up) and the time in seconds.
const int octaves = 5, curtain = 18;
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
float fbm(vec3 p) { float v = 0.0, a = 0.5; for (int i = 0; i < octaves; i++) { v += a * noise3(p); p = p * 2.03 + 7.1; a *= 0.5; } return v; }
float luma(vec3 c) { return dot(c, vec3(0.299, 0.587, 0.114)); }
vec3 stars(vec3 d, float t) {
    vec3 sum = vec3(0.0);
    for (int l = 0; l < 2; l++) {
        vec3 p = d * (l == 0 ? 90.0 : 170.0), c = floor(p);
        if (hash1(c + 5.5) < 0.9) continue; // nine out of ten places have no star
        vec3 r = hash3(c); float near = length(p - c - 0.25 - 0.5 * r), bright = l == 0 ? 1.0 : 0.6;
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
    vec3 glass = mix(day, vec3(0.05, 0.28, 0.85), near * (0.25 + 0.45 * r)) + vec3(0.55, 0.85, 1.0) * rim * near * 0.9;
    if (away > hole) return glass;
    vec3 space = vec3(0.01, 0.0, 0.03) + nebula(d, t, a, b) * 1.1 + stars(d, t);
    float drift = 0.5 + 0.5 * sin(t * 0.4 + r * 20.0), bit = step(0.72, hash1(id + 8.0)) * smoothstep(0.30 + 0.12 * drift, 0.32 + 0.12 * drift, edge);
    return mix(space, vec3(0.1, 0.42, 0.95) + vec3(0.5, 0.8, 1.0) * smoothstep(0.42 + 0.12 * drift, 0.32 + 0.12 * drift, edge), bit);
}
float heavy = 1.0;
vec3 skyStorm(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec2 p = d.xz / (h + 0.22);
    float w = fbm(vec3(p * 0.9 + t * 0.02, t * 0.015)), n = fbm(vec3(p * 1.9 + w * 2.2 - t * 0.03, t * 0.03));
    vec3 c = mix(a, b, smoothstep(0.25, 0.8, n) * 0.9) * (0.55 + 0.6 * n); c = mix(b * 0.85, c, smoothstep(0.0, 0.25, h));
    heavy = n; // the lightning in world.fsh shines through the clouds by this
    return c;
}
// The skies of the old PvP packs: one big thing low above the horizon, strong colours, towering clouds.
const vec3 STAGE = vec3(0.5698, 0.3420, -0.7472); // where that thing hangs, about 20 degrees up
/** Heaped clouds all around: how much of one is here, and how much light it gets from that side. */
vec2 heaps(vec3 d, float t, vec3 to, float tall) {
    vec3 side = vec3(normalize(d.xz + 1e-5) * 3.1, 0.0).xzy, p = side + vec3(t * 0.005, d.y * 4.4, 0.0);
    // Where the towers stand and how high they reach, then round heads on top of that.
    float grown = noise3(side * 0.62 + 5.0), edge = 0.20 + d.y / (tall * (0.35 + grown)) * 0.42;
    if (edge > 0.95) return vec2(0.0);
    float thick = fbm(p) + 0.09 * (1.0 - abs(noise3(p * 3.1) * 2.0 - 1.0)) - 0.03, here = smoothstep(edge, edge + 0.04, thick);
    if (here <= 0.0) return vec2(0.0);
    float behind = fbm(p + to * 0.10 + vec3(0.0, 0.17, 0.0));
    return vec2(here, clamp(0.40 + (thick - behind) * 3.0 + smoothstep(0.22, 0.0, thick - edge) * 0.22, 0.0, 1.0));
}
/** Thin clouds overhead. */
float veil(vec3 d, float t) {
    if (d.y < 0.03) return 0.0;
    vec2 p = d.xz / (d.y + 0.2) * 1.1 + t * 0.008; return smoothstep(0.5, 0.82, fbm(vec3(p.x, p.y * 1.7, 3.0))) * smoothstep(0.1, 0.5, d.y);
}
vec3 skyHeaps(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec3 pale = mix(b, vec3(1.0), 0.62);
    vec3 c = mix(mix(b, pale, 0.25), a, smoothstep(0.0, 0.55, h)); c = mix(c, a * 0.45, smoothstep(0.45, 1.0, h));
    float warm = max(dot(d, STAGE), 0.0); c += b * pow(warm, 5.0) * 0.25;
    if (luma(a) < 0.45) c += stars(d, t) * smoothstep(0.25, 0.7, h);
    c = mix(c, pale, veil(d, t) * 0.55);
    vec2 cloud = heaps(d, t, STAGE, 0.62);
    vec3 dark = mix(a * 0.75, b, 0.32), lit = mix(dark, pale, smoothstep(0.15, 0.85, cloud.y)); lit += (vec3(1.0) - lit) * smoothstep(0.8, 1.0, cloud.y) * 0.5;
    return mix(c, mix(lit, mix(b, pale, 0.3), 0.55 * smoothstep(0.16, 0.0, h)), cloud.x);
}
/** A sphere in the sky at that place: where on it, and how far towards the eye (below 0: past its rim). */
vec4 ball(vec3 d, vec3 at, float size) {
    vec3 right = normalize(cross(at, vec3(0.0, 1.0, 0.0))), up = cross(right, at);
    vec2 p = vec2(dot(d, right), dot(d, up)) / size; float r = dot(p, p);
    return dot(d, at) < 0.0 ? vec4(9.0, 9.0, 0.0, -9.0) : vec4(p, sqrt(max(1.0 - r, 0.0)), 1.0 - sqrt(r));
}
vec3 skyMoon(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec3 c = mix(a * 0.75, a * 0.10, smoothstep(0.0, 0.7, h));
    vec4 m = ball(d, STAGE, 0.17); float glow = exp(min(m.w, 0.0) * 2.6);
    if (m.w > 0.0) {
        vec3 n = m.xyz; float seas = fbm(n * 2.1 + 4.0), pits = 0.0;
        for (int i = 0; i < 2; i++) {
            float k = i == 0 ? 4.0 : 9.0; vec3 q = n * k + 2.0, cell = floor(q), at = cell + 0.3 + 0.4 * hash3(cell); float r = length(q - at), size = 0.18 + 0.12 * hash1(cell + 3.0);
            pits += (smoothstep(size, size * 0.7, r) * -0.16 + smoothstep(0.09, 0.0, abs(r - size)) * 0.10) * (i == 0 ? 1.0 : 0.6);
        }
        vec3 face = mix(b, vec3(1.0), 0.45) * (0.60 + 0.55 * smoothstep(0.3, 0.62, seas) + pits) * (0.55 + 0.45 * n.z);
        c = mix(c, face, smoothstep(0.0, 0.02, m.w));
    } else c += stars(d, t) * smoothstep(0.0, 0.25, h) * (1.0 - glow * 0.7);
    c += b * glow * (m.w > 0.0 ? 0.12 : 0.42);
    float v = veil(d, t); c = mix(c, mix(a * 0.35, b, 0.25 + 0.6 * glow), v * 0.5);
    vec2 cloud = heaps(d, t, STAGE, 0.34); float close = pow(max(dot(d, STAGE), 0.0), 7.0);
    vec3 heap = mix(a * 0.16, mix(a, b, 0.55), cloud.y * cloud.y * (0.25 + 0.95 * close));
    return mix(c, heap, cloud.x);
}
vec3 skyPlanet(vec3 d, float t, vec3 a, vec3 b) {
    vec3 c = night(d, t) * 0.9 + a * 0.10 + mix(a, b, 0.5) * pow(1.0 - clamp(d.y, 0.0, 1.0), 6.0) * 0.55;
    c += nebula(d.zyx, t, a, b) * 0.55;
    const vec3 light = vec3(-0.62, 0.48, 0.62); // seen from the front: right, up, towards the eye
    vec4 m = ball(d, STAGE, 0.19);
    // The ring is a flat disc, tilted: its far half goes behind the planet.
    vec2 q = mat2(0.94, 0.34, -0.34, 0.94) * m.xy; q.y *= 4.2; float r = length(q), band = 0.0; vec3 ring = vec3(0.0);
    if (m.w > -8.0 && r > 1.25 && r < 2.35) {
        float lines = noise3(vec3(r * 14.0, 1.0, 1.0)) * 0.6 + noise3(vec3(r * 45.0, 4.0, 1.0)) * 0.4;
        band = smoothstep(1.25, 1.36, r) * smoothstep(2.35, 2.2, r) * (0.35 + 0.65 * lines) * (1.0 - 0.85 * smoothstep(0.045, 0.0, abs(r - 1.86)));
        float shade = q.y > 0.0 && abs(q.x + 0.25) < 0.95 ? 0.35 : 1.0; ring = mix(b, vec3(1.0), 0.45) * (0.6 + 0.6 * lines) * shade;
    }
    if (q.y > 0.0) c = mix(c, ring, band * 0.9);
    if (m.w > 0.0) {
        vec3 n = m.xyz; vec2 lie = mat2(0.94, 0.34, -0.34, 0.94) * n.xy;
        float stripes = fbm(vec3(lie.x * 1.2 + t * 0.01, lie.y * 6.5, n.z * 1.2)), day = smoothstep(-0.15, 0.85, dot(n, light));
        vec3 skin = mix(a, mix(b, vec3(1.0), 0.35), smoothstep(0.28, 0.68, stripes)) * (0.05 + 1.15 * day) + b * pow(1.0 - n.z, 3.0) * 0.8 * (0.2 + day);
        c = mix(c, skin, smoothstep(0.0, 0.015, m.w));
    } else c += b * exp(m.w * 7.0) * 0.35;
    if (q.y <= 0.0) c = mix(c, ring, band * 0.9);
    vec4 moon = ball(d, normalize(vec3(0.92, 0.52, -0.35)), 0.038);
    if (moon.w > 0.0) c = mix(c, mix(b, vec3(0.9), 0.6) * (0.06 + smoothstep(-0.1, 0.8, dot(moon.xyz, light))) * (0.7 + 0.5 * noise3(moon.xyz * 5.0)), smoothstep(0.0, 0.06, moon.w));
    return c;
}
vec3 skyPeaks(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec3 low = mix(b, vec3(1.0, 0.92, 0.85), 0.35);
    vec3 c = mix(low, b, smoothstep(0.02, 0.16, h)); c = mix(c, a, smoothstep(0.10, 0.42, h)); c = mix(c, a * 0.16, smoothstep(0.35, 0.9, h));
    float belt = exp(-pow(dot(d, normalize(vec3(0.62, 0.35, 0.70))) * 3.2, 2.0));
    c += (stars(d, t) + stars(d.yzx, t) * belt) * smoothstep(0.15, 0.45, h) + mix(a, vec3(1.0), 0.45) * belt * fbm(d * 5.0) * smoothstep(0.2, 0.6, h) * 0.5;
    // Four ranges, the nearest last and darkest, mist in the valleys between them.
    if (d.y < 0.36) {
        vec2 round_ = normalize(d.xz + 1e-5);
        for (int i = 0; i < 4; i++) {
            float k = float(i), rough = 2.2 + k * 1.1; vec3 at = vec3(round_ * rough, k * 9.0); float top = 0.0, much = 0.5;
            for (int o = 0; o < octaves + 1; o++) { top += much * (1.0 - abs(noise3(at) * 2.0 - 1.0)); at = at * 2.1 + 3.7; much *= 0.48; }
            top = (top - 0.42) * (0.52 - k * 0.075) - k * 0.004 + 0.02;
            float in_ = smoothstep(0.0, 0.0022, top - d.y);
            if (in_ > 0.0) {
                vec3 rock = mix(mix(b, a, 0.55), a * 0.13, 0.30 + k * 0.23);
                float snow = smoothstep(0.10, 0.22, d.y + 0.07 * noise3(vec3(round_ * 60.0, d.y * 90.0))) * (1.0 - k * 0.28);
                rock = mix(rock, mix(b, vec3(1.0), 0.55), max(snow, 0.0) * 0.55);
                c = mix(c, mix(rock, low, 0.45 * smoothstep(0.11, 0.0, d.y) * (1.0 - k * 0.22)), in_);
            }
        }
    }
    return c;
}
vec3 skyMeteors(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec3 c = mix(mix(a, b, 0.55) * 0.9, a * 0.14, smoothstep(0.0, 0.62, h));
    float belt = exp(-pow(dot(d, normalize(vec3(0.55, 0.25, 0.80))) * 2.6, 2.0));
    c += stars(d, t) + stars(d.zxy, t) * (0.25 + belt); float dust = fbm(d * 4.0 + 2.0);
    c += mix(b, vec3(1.0), 0.35) * belt * smoothstep(0.3, 0.75, dust) * 0.55;
    return c;
}
vec3 skyHole(vec3 d, float t, vec3 a, vec3 b) {
    const float R = 0.13; vec4 m = ball(d, STAGE, R); float r = length(m.xy);
    // Light from behind bends around it.
    vec3 seen = m.w > -8.0 ? normalize(d - normalize(d - STAGE * dot(d, STAGE) + 1e-5) * R * 1.3 / max(r, 0.6)) : d;
    vec3 c = night(seen, t) * 0.8 + stars(seen.zxy, t) * 0.6 + nebula(seen, t, a * 0.7, a) * 0.5 + a * 0.06;
    if (m.w < -8.0) return c;
    c *= smoothstep(0.98, 1.06, r);
    vec3 hot = mix(b, vec3(1.0, 0.96, 0.88), 0.6);
    vec2 q = mat2(0.97, -0.24, 0.24, 0.97) * m.xy; float side = 1.0 - 0.45 * clamp(q.x * 0.5, -1.0, 1.0);
    // The far side of the disc, lifted over and under the hole.
    float arc = smoothstep(1.02, 1.12, r) * exp(-max(r - 1.12, 0.0) * 5.5), turn = atan(q.y, q.x);
    float swirl = 0.55 + 0.75 * noise3(vec3(vec2(cos(turn - t * 0.10), sin(turn - t * 0.10)) * 2.5, r * 9.0));
    c += mix(b, hot, exp(-(r - 1.0) * 6.0)) * arc * swirl * side * 1.15 + hot * exp(-abs(r - 1.05) * 38.0) * 0.9;
    // The near side, right across.
    vec2 e = vec2(q.x, q.y * 9.0); float l = length(e);
    if (l > 1.25 && l < 3.6 && (q.y < 0.0 || r > 1.0)) {
        float w = atan(e.y, e.x) - t * 0.5 / l, fine = 0.4 + 0.5 * noise3(vec3(vec2(cos(w), sin(w)) * 3.0, l * 7.0)) + 0.4 * noise3(vec3(cos(w) * 2.0, sin(w) * 2.0, l * 22.0));
        float much = smoothstep(1.25, 1.5, l) * smoothstep(3.6, 1.7, l); c = mix(c, mix(b, hot, smoothstep(2.8, 1.4, l)) * fine * side * 1.7, much * 0.92);
    }
    return c + b * 0.10 / (0.25 + (r - 0.9) * (r - 0.9)) * smoothstep(0.95, 1.3, r);
}
/** The sun behind a black moon: a thin burning rim, and its corona in long rays. */
vec3 skyEclipse(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec3 c = mix(mix(a, b, 0.35) * 0.55, a * 0.07, smoothstep(0.0, 0.5, h)) + stars(d, t) * smoothstep(0.05, 0.3, h);
    vec4 m = ball(d, STAGE, 0.13); vec3 hot = mix(b, vec3(1.0, 0.97, 0.9), 0.7);
    if (m.w > -8.0) {
        float r = length(m.xy); vec2 way = m.xy / max(r, 1e-4);
        float rays = 0.35 + 0.9 * noise3(vec3(way * 3.2, t * 0.05)) * noise3(vec3(way * 9.0, t * 0.08 + 4.0)) * 1.9;
        float out_ = max(r - 1.0, 0.0);
        c += (hot * exp(-out_ * 5.5) * 1.1 + b * exp(-out_ * 1.5) * 0.55) * rays * smoothstep(0.97, 1.03, r);
        c = mix(c, vec3(0.004, 0.003, 0.01), smoothstep(1.02, 0.985, r));
        c += hot * exp(-abs(r - 1.0) * 46.0) * 1.3;
        // The last bit of sun still shines past one side.
        float bead = length(m.xy - vec2(-0.72, 0.70)); c += hot * (0.030 / (bead * bead + 0.014) + 0.5 * exp(-abs(m.x + 0.72 + m.y - 0.70) * 40.0) * exp(-bead * 2.2));
    }
    vec2 cloud = heaps(d, t, STAGE, 0.26); float close = pow(max(dot(d, STAGE), 0.0), 6.0);
    return mix(c, mix(a * 0.05, mix(a, b, 0.7), cloud.y * cloud.y * (0.10 + 0.9 * close)), cloud.x);
}
/** A striped sun over sharp black mountains. */
vec3 skyRetro(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec3 c = mix(b, a, smoothstep(0.0, 0.34, h)); c = mix(c, a * 0.10, smoothstep(0.22, 0.75, h));
    c += stars(d, t) * smoothstep(0.18, 0.45, h);
    vec4 m = ball(d, normalize(vec3(STAGE.x, 0.30, STAGE.z)), 0.25);
    if (m.w > -8.0) {
        float cut = m.y < 0.28 ? smoothstep(-0.02, 0.02, abs(fract((m.y - 0.28) * 5.0) - 0.5) - (0.05 - (m.y - 0.28) * 0.17)) : 1.0;
        vec3 sun = mix(mix(b, vec3(1.0, 0.25, 0.55), 0.45), vec3(1.0, 0.88, 0.35), smoothstep(-0.7, 0.8, m.y));
        c += b * exp(min(m.w, 0.0) * 3.0) * 0.40; c = mix(c, sun * 1.25, smoothstep(0.0, 0.012, m.w) * cut);
    }
    // Triangles side by side, with a bright edge.
    float turn = atan(d.z, d.x) * 1.9099;
    for (int i = 0; i < 2; i++) {
        float x = turn * (i == 0 ? 2.0 : 3.0) + float(i) * 0.37, k = floor(x), f = x - k, many = i == 0 ? 12.0 : 18.0;
        float left = hash1(vec3(mod(k, many), float(i), 3.0)), right = hash1(vec3(mod(k + 1.0, many), float(i), 3.0)), mid = 0.35 + 0.3 * left;
        float low = 0.02, peak = (i == 0 ? 0.10 : 0.06) + 0.11 * hash1(vec3(mod(k, many), 7.0, float(i))), top = f < mid ? mix(low + 0.05 * left, peak, f / mid) : mix(peak, low + 0.05 * right, (f - mid) / (1.0 - mid));
        float in_ = smoothstep(0.0, 0.002, top - d.y); vec3 rock = mix(a * 0.10, mix(a, b, 0.5) * 0.45, f < mid ? 0.0 : 0.55);
        c = mix(c, rock + b * smoothstep(0.006, 0.0, top - d.y) * 1.1, in_);
    }
    return c;
}
/** A galaxy seen from outside, tilted, its arms wound around a bright heart. */
vec3 skySpiral(vec3 d, float t, vec3 a, vec3 b) {
    vec3 c = night(d, t) + stars(d.zxy, t) * 0.5 + nebula(d.yzx, t, a * 0.5, a) * 0.20 + a * 0.05;
    vec4 m = ball(d, normalize(vec3(STAGE.x, 0.52, STAGE.z)), 0.46);
    if (m.w < -8.0) return c;
    vec2 q = mat2(0.88, 0.47, -0.47, 0.88) * m.xy; q.y *= 2.3; float r = length(q); if (r > 2.0) return c;
    float turn = atan(q.y, q.x) + log(r + 0.05) * 3.1 - t * 0.012, arms = pow(0.5 + 0.5 * cos(turn * 2.0), 2.2), small = pow(0.5 + 0.5 * cos(turn * 2.0 + 2.3), 5.0) * 0.45;
    float dust = fbm(vec3(q * 4.2, 2.0)), fade = exp(-r * 2.3) * smoothstep(1.9, 0.9, r), lit = (arms + small) * (0.25 + 1.5 * dust * dust * 1.6) + 0.10;
    c += mix(mix(vec3(1.0, 0.9, 0.75), b, smoothstep(0.1, 0.5, r)), a * 1.25, smoothstep(0.45, 1.1, r)) * lit * fade * 2.6;
    vec3 grain = vec3(q * 46.0, 1.0), cell = floor(grain); if (hash1(cell) > 0.86) c += vec3(1.0, 0.92, 0.95) * smoothstep(0.30, 0.0, length(fract(grain.xy) - 0.5)) * lit * fade * 2.6;
    c *= 1.0 - 0.55 * smoothstep(0.52, 0.72, dust) * arms * smoothstep(0.12, 0.3, r) * smoothstep(1.3, 0.6, r);
    return c + vec3(1.0, 0.93, 0.82) * (exp(-r * 8.0) * 1.5 + exp(-r * 3.4) * 0.25);
}
/** From the moon: a blue planet with land, clouds and a thin shell of air. */
vec3 skyEarth(vec3 d, float t, vec3 a, vec3 b) {
    vec3 c = vec3(0.004, 0.005, 0.012) + stars(d, t) * 1.1 + stars(d.zxy, t) * 0.7;
    c += vec3(0.5, 0.55, 0.75) * exp(-pow(dot(d, normalize(vec3(0.62, 0.35, 0.70))) * 3.4, 2.0)) * fbm(d * 5.0) * 0.16;
    vec4 m = ball(d, normalize(vec3(STAGE.x, 0.40, STAGE.z)), 0.24); const vec3 light = vec3(-0.66, 0.42, 0.62);
    if (m.w > 0.0) {
        vec3 n = m.xyz; float s = t * 0.006; vec3 g = vec3(n.x * cos(s) + n.z * sin(s), n.y, n.z * cos(s) - n.x * sin(s));
        float land = fbm(g * 2.1 + 11.0) + 0.25 * (noise3(g * 9.0) - 0.5), dry = noise3(g * 3.0 + 5.0), ice = smoothstep(0.80, 0.90, abs(g.y) + 0.10 * noise3(g * 7.0));
        float ground = smoothstep(0.50, 0.525, land), day = smoothstep(-0.10, 0.55, dot(n, light));
        vec3 sea = mix(a * 0.55, mix(a, b, 0.35), smoothstep(0.35, 0.5, land)), skin = mix(sea, mix(vec3(0.13, 0.36, 0.12), vec3(0.62, 0.50, 0.28), smoothstep(0.40, 0.68, dry)), ground);
        skin = mix(skin, vec3(0.93, 0.97, 1.0), ice); skin += vec3(1.0, 0.95, 0.85) * pow(max(dot(reflect(-light, n), vec3(0.0, 0.0, 1.0)), 0.0), 26.0) * (1.0 - ground) * 0.55;
        vec3 wind = g * vec3(2.3, 4.2, 2.3) + vec3(t * 0.01, 0.0, 0.0); float cloud = smoothstep(0.46, 0.72, fbm(wind + fbm(wind * 1.3) * 1.7));
        skin = mix(skin, vec3(1.0), cloud * 0.9) * (0.015 + 1.1 * day);
        // Cities on the night side.
        skin += vec3(1.0, 0.72, 0.35) * ground * (1.0 - cloud) * (1.0 - smoothstep(0.0, 0.12, day)) * smoothstep(0.66, 0.84, noise3(g * 34.0)) * 0.9;
        skin += b * pow(1.0 - n.z, 2.6) * (0.06 + 1.1 * day);
        c = mix(c, skin, smoothstep(0.0, 0.010, m.w));
    } else if (m.w > -8.0) c += b * exp(m.w * 16.0) * (0.10 + 0.9 * smoothstep(-0.4, 0.8, dot(normalize(vec3(m.xy, 0.15)), light)));
    return c;
}
/** A whirl right above, with light at its end. */
vec3 skyVortex(vec3 d, float t, vec3 a, vec3 b) {
    float far = acos(clamp(dot(d, normalize(vec3(STAGE.x, 1.15, STAGE.z))), -1.0, 1.0)); // how far from its middle
    vec3 up = normalize(vec3(STAGE.x, 1.15, STAGE.z)), right = normalize(cross(up, vec3(0.0, 1.0, 0.0))), over = cross(right, up); vec2 p = vec2(dot(d, right), dot(d, over)); p /= max(length(p), 1e-4);
    float turn = 2.3 * log(far + 0.06) + t * 0.05; p = mat2(cos(turn), sin(turn), -sin(turn), cos(turn)) * p;
    float deep = log(far + 0.03) * 2.2 + t * 0.06, n = fbm(vec3(p * 1.7, deep)), fine = fbm(vec3(p * 4.5 + n, deep * 2.0 + 7.0));
    float band = smoothstep(0.34, 0.80, n * 0.65 + fine * 0.5);
    vec3 c = mix(a * 0.10, mix(a, b, smoothstep(0.3, 0.75, fine)), band) * (0.42 + 0.9 * exp(-far * 1.5));
    c += vec3(1.0, 0.95, 1.0) * pow(band, 3.0) * exp(-far * 1.8) * 0.65 + (b * 0.055 / (far * far + 0.035) + vec3(1.0) * 0.004 / (far * far + 0.003)) * (0.55 + 0.6 * fine);
    return c + stars(d, t) * (1.0 - band) * smoothstep(0.3, 0.9, far) * 0.8;
}
/** After the rain: two bows in front of bright towers of cloud. */
vec3 skyRainbow(vec3 d, float t, vec3 a, vec3 b) {
    vec3 c = skyHeaps(d, t, a, b); float far = acos(clamp(dot(d, normalize(vec3(STAGE.x, -0.16, STAGE.z))), -1.0, 1.0));
    for (int i = 0; i < 2; i++) {
        float x = (far - (i == 0 ? 0.66 : 0.84)) / (i == 0 ? 0.075 : 0.10); if (i == 1) x = 1.0 - x;
        vec3 bow = clamp(vec3(1.5) - abs(vec3(x) * 4.0 - vec3(3.3, 2.0, 0.9)), 0.0, 1.0); bow.r += 0.45 * clamp(1.0 - abs(x * 4.0 - 0.3) * 1.6, 0.0, 1.0);
        float much = (i == 0 ? 0.75 : 0.26) * smoothstep(-0.05, 0.12, x) * smoothstep(1.05, 0.88, x) * smoothstep(0.0, 0.10, d.y); c += bow * much * (1.15 - c * 0.75);
    }
    return c + vec3(1.0) * smoothstep(0.66, 0.40, far) * 0.07;
}
/** Spring: a pale giant moon behind boughs full of blossom. */
vec3 skyCherry(vec3 d, float t, vec3 a, vec3 b) {
    float h = clamp(d.y, 0.0, 1.0); vec3 pale = mix(b, vec3(1.0), 0.6), c = mix(mix(pale, b, 0.45), mix(a, b, 0.35), smoothstep(0.0, 0.42, h)); c = mix(c, a * 0.55, smoothstep(0.32, 0.95, h));
    c += stars(d, t) * smoothstep(0.3, 0.7, h) * 0.8;
    vec4 m = ball(d, STAGE, 0.20); if (m.w > 0.0) c = mix(c, mix(pale, vec3(1.0, 0.98, 0.96), 0.7) * (0.90 + 0.16 * smoothstep(0.35, 0.6, fbm(m.xyz * 2.3 + 4.0))), smoothstep(0.0, 0.02, m.w) * 0.96);
    else c += pale * exp(max(m.w, -8.0) * 2.4) * 0.30;
    vec2 cloud = heaps(d, t, STAGE, 0.30); c = mix(c, mix(mix(a, b, 0.55), mix(pale, vec3(1.0), 0.35), cloud.y), cloud.x * 0.92);
    // Four boughs around, each reaching in from above.
    float turn = atan(d.z, d.x) - atan(STAGE.z, STAGE.x), one = mod(turn + 0.15, 1.5708) - 0.15, id = mod(floor((turn + 0.15) / 1.5708), 4.0), up = asin(h);
    vec2 p = vec2(one * cos(up * 0.8), up); float wood = 9.0, near = 9.0;
    for (int i = 0; i < 4; i++) {
        float k = float(i), x = p.x - (i == 0 ? 0.0 : 0.16 + 0.19 * k), len = i == 0 ? 1.15 : 0.34 - 0.04 * k, s = clamp(x / len, 0.0, 1.0);
        float y = i == 0 ? 0.50 + 0.26 * s + 0.05 * sin(s * 7.0 + id) : 0.50 + 0.26 * (0.16 + 0.19 * k) / 1.15 - (mod(k, 2.0) < 0.5 ? -0.16 : 0.20) * s + 0.03 * sin(s * 9.0 + k + id);
        y += (noise3(vec3(p * 14.0, k + id * 5.0)) - 0.5) * 0.022; float off = length(vec2(x - s * len, p.y - y));
        wood = min(wood, off - (i == 0 ? 0.004 + 0.013 * s : 0.006 * (1.0 - s) + 0.0015)); near = min(near, off - 0.012 * (i == 0 ? 0.4 + s : 1.0));
    }
    c = mix(c, mix(a * 0.16, vec3(0.16, 0.06, 0.09), 0.6), smoothstep(0.0025, 0.0, wood));
    // Blossoms in clumps along the wood, five petals each.
    for (int l = 0; l < 3; l++) {
        vec2 g = p * (l == 0 ? 20.0 : l == 1 ? 26.0 : 33.0) + float(l) * 3.7, cell = floor(g);
        for (int x = -1; x <= 1; x++) for (int y = -1; y <= 1; y++) {
            vec2 at = cell + vec2(x, y); vec3 r = hash3(vec3(at, id * 7.0 + float(l))); vec2 v = g - at - 0.25 - 0.5 * r.xy;
            float clump = noise3(vec3(at * 0.33, id + 2.0)), reach = 0.016 + 0.075 * smoothstep(0.35, 0.75, clump); if (near > reach + 0.05 || r.z > 0.30 + clump || near > reach * (0.6 + r.x)) continue;
            float q = atan(v.y, v.x) + r.x * 6.0, petal = (0.30 + 0.14 * r.y) * (0.72 + 0.28 * abs(cos(q * 2.5))), o = length(v), in_ = smoothstep(petal, petal - 0.06, o);
            vec3 pink = mix(mix(b, vec3(1.0, 0.55, 0.75), 0.4), vec3(1.0, 0.93, 0.96), 0.25 + 0.65 * smoothstep(0.02, petal, o) * (0.5 + 0.5 * r.z)); pink = mix(pink, vec3(0.85, 0.22, 0.42), smoothstep(0.10, 0.04, o) * 0.8);
            c = mix(c, pink * (0.72 + 0.14 * float(l)), in_);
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
    if (style == 7) return skyStorm(d, t, a, b);
    if (style == 8) return skyHeaps(d, t, a, b);
    if (style == 9) return skyMoon(d, t, a, b);
    if (style == 10) return skyPlanet(d, t, a, b);
    if (style == 11) return skyPeaks(d, t, a, b);
    if (style == 12) return skyMeteors(d, t, a, b);
    if (style == 13) return skyHole(d, t, a, b);
    if (style == 14) return skyEclipse(d, t, a, b);
    if (style == 15) return skyRetro(d, t, a, b);
    if (style == 16) return skySpiral(d, t, a, b);
    if (style == 17) return skyEarth(d, t, a, b);
    if (style == 18) return skyVortex(d, t, a, b);
    if (style == 19) return skyRainbow(d, t, a, b);
    return skyCherry(d, t, a, b);
}


vec3 seen(vec2 at) {
    vec2 q = at * 2.0 - 1.0, p = vec2(q.x + q.y, q.x - q.y) * 0.5;
    return blossomSky(int(First.w + 0.5), normalize(vec3(p.x, max(1.0 - abs(p.x) - abs(p.y), 0.0), p.y)), Dome.w, First.rgb, Second.rgb);
}
void main() {
    if (place.x < Tile.x || place.x > Tile.z || place.y > Tile.w) discard;
    vec2 at = vec2(fract(place.x * 3.0), place.y); vec3 c;
    // Moons, planets, shards and mountains have sharp rims: two looks for each place keep them smooth.
    if (First.w > 8.5 && First.w < 11.5 || First.w > 12.5 || First.w > 4.5 && First.w < 5.5) c = (seen(at + 0.25 / 2560.0) + seen(at - 0.25 / 2560.0)) * 0.5;
    else c = seen(at);
    // The root keeps fine steps in the dark, and room for what is brighter than white.
    fragColor = vec4(sqrt(clamp(c * 0.5, 0.0, 1.0)), clamp(heavy, 0.0, 1.0));
}
