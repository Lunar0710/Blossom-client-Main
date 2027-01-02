#version 330

// Blossom's MotionBlur module. The values are written every frame by
// MixinPostEffectPass, see MotionBlur.values(). Three kinds:
// 0 trail:  the new frame over the last blurred one, a tail behind everything that moves
// 1 camera: the picture is smeared along the way it moved while you turn, nothing stays behind
// 2 speed:  smeared away from the middle the faster you go, the middle stays sharp

uniform sampler2D InSampler;
uniform sampler2D PrevSampler;

in vec2 texCoord;

layout(std140) uniform CrystalMotionBlur {
    float Strength;
    float Kind;
    float MoveX;
    float MoveY;
};

out vec4 fragColor;

const int STEPS = 16;

void main() {
    vec3 current = texture(InSampler, texCoord).rgb;
    if (Kind < 0.5) {
        vec3 rest = texture(PrevSampler, texCoord).rgb - current;
        // At least one of the 255 steps closer: with many frames a second the rest would round to a shadow that never goes.
        vec3 left = max(min(abs(rest) * clamp(Strength, 0.0, 0.99), abs(rest) - 1.0 / 255.0), 0.0);
        fragColor = vec4(current + sign(rest) * left, 1.0);
        return;
    }
    vec2 way = vec2(MoveX, MoveY);
    if (Kind > 1.5) {
        vec2 out_ = texCoord - 0.5;
        way = out_ * Strength * smoothstep(0.12, 0.7, length(out_));
    }
    if (dot(way, way) < 1e-7) {
        fragColor = vec4(current, 1.0);
        return;
    }
    // Every pixel starts a little elsewhere, so the steps don't show as copies of edges.
    float start = fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715))));
    vec3 sum = vec3(0.0);
    for (int i = 0; i < STEPS; i++) {
        vec2 at = texCoord + way * ((float(i) + start) / float(STEPS) - 0.5);
        sum += texture(InSampler, clamp(at, 0.001, 0.999)).rgb;
    }
    fragColor = vec4(sum / float(STEPS), 1.0);
}
