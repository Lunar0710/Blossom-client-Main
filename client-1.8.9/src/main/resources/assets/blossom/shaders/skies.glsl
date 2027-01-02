// Blossom skies: every function takes a view direction (y up) and the time in seconds.
// Less of everything in the quick mode.
int octaves = 5, curtain = 18;
float missing = 0.0; // stands in for octaves left out where nobody sees them
float hash1(vec3 p) { p = fract(p * vec3(0.1031, 0.1030, 0.0973)); p += dot(p, p.yxz + 33.33); return fract((p.x + p.y) * p.z); }
vec3 hash3(vec3 p) { return vec3(hash1(p), hash1(p + 17.3), hash1(p + 41.7)); }
// The eight corners share most of hash1: the same numbers for half the work.
float noise3(vec3 p) {
    vec3 i = floor(p), f = p - i; f = f * f * (3.0 - 2.0 * f);
    vec3 a = fract(i * vec3(0.1031, 0.1030, 0.0973)), b = fract((i + 1.0) * vec3(0.1031, 0.1030, 0.0973));
    vec4 x = vec4(a.x, b.x, a.x, b.x), y = vec4(a.y, a.y, b.y, b.y), flat_ = x * (y + 33.33) + y * (x + 33.33), sum = x + y;
    vec2 z = vec2(a.z, b.z), up = z * (z + 33.33);
    vec4 low = flat_ + up.x, high = flat_ + up.y;
    vec4 v = mix(fract((sum + low * 2.0) * (z.x + low)), fract((sum + high * 2.0) * (z.y + high)), f.z);
    vec2 w = mix(v.xy, v.zw, f.y); return mix(w.x, w.y, f.x);
}
float fbm(vec3 p) { float v = 0.0, a = 0.5; for (int i = 0; i < octaves; i++) { v += a * noise3(p); p = p * 2.03 + 7.1; a *= 0.5; } return v + missing; }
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
// The loaded world upside down: the ray goes on from a second camera high above, looking down.
vec3 skyMirror(vec3 d, float t) {
    vec3 haze = mix(vec3(0.05, 0.07, 0.16), vec3(0.62, 0.8, 1.0), Extra.w), top = mix(vec3(0.02, 0.03, 0.1), vec3(0.3, 0.56, 0.98), Extra.w);
    vec3 sky = mix(haze, top, clamp(d.y * 1.6, 0.0, 1.0));
    if (d.y < 0.06 || length(d.xz) / d.y * (Extra.y - 60.0) > 250.0) return sky;
    vec3 r = vec3(d.x, -d.y, d.z), o = vec3(Camera.x, Extra.z + Extra.y, Camera.z);
    float roof = min(Mirror.x + 1.5, o.y - 4.0), T = max(0.0, (roof - o.y) / r.y), reach = min(250.0, Camera.w) , side = 0.0;
    vec3 p = o + r * T; vec2 c = floor(p.xz), s = sign(r.xz), dd = 1.0 / max(abs(r.xz), vec2(1e-5)), n = ((s * (c - o.xz)) + s * 0.5 + 0.5) * dd;
    for (int i = 0; i < (octaves < 5 && missing == 0.0 ? 110 : 220); i++) {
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
    // Everyone has a lane of its own, all fall the same way.
    for (int i = 0; i < 20; i++) {
        float k = float(i), beat = 2.6 + 2.2 * hash1(vec3(k, 1.0, 2.0)), run = t / beat + hash1(vec3(k, 5.0, 3.0)), turn = floor(run), at = (run - turn) * 2.4;
        if (at > 1.0) continue;
        float yaw = 6.2832 * hash1(vec3(k, turn, 4.0)), up = 0.35 + 0.75 * hash1(vec3(turn, k, 8.0));
        vec3 from = vec3(cos(yaw) * cos(up), sin(up), sin(yaw) * cos(up)), side = vec3(-sin(yaw), 0.0, cos(yaw)), fall = normalize(side - 0.62 * cross(side, from) * sign(cross(side, from).y));
        vec3 head = from + fall * (at * 0.75 - 0.2), v = d / max(dot(d, from), 0.05) - head;
        if (dot(d, from) < 0.3) continue;
        float along = -dot(v, fall), off = length(v + fall * along), tail = 0.46;
        float shine = smoothstep(0.0, 0.15, at) * smoothstep(1.0, 0.6, at);
        if (along > 0.0 && along < tail) { float left = 1.0 - along / tail; c += mix(b, vec3(1.0), left * left) * left * left * smoothstep(0.0065 * left + 0.0010, 0.0, off) * 1.6 * shine; }
        c += (vec3(1.0) * smoothstep(0.006, 0.0, length(v)) + b * 0.0006 / (dot(v, v) + 0.0012) * 0.5) * shine;
    }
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
vec3 blossomSky(int style, vec3 d, float t, vec3 a, vec3 b) {
    if (style == 1) return skyAurora(d, t, a, b);
    if (style == 2) return skyGalaxy(d, t, a, b);
    if (style == 3) return skyDusk(d, t, a, b);
    if (style == 4) return skyCinema(d, t, a, b);
    if (style == 5) return skyBroken(d, t, a, b);
    if (style == 6) return skyMirror(d, t);
    if (style == 7) return skyStorm(d, t, a, b);
    if (style == 8) return skyHeaps(d, t, a, b);
    if (style == 9) return skyMoon(d, t, a, b);
    if (style == 10) return skyPlanet(d, t, a, b);
    if (style == 11) return skyPeaks(d, t, a, b);
    if (style == 12) return skyMeteors(d, t, a, b);
    return skyHole(d, t, a, b);
}

