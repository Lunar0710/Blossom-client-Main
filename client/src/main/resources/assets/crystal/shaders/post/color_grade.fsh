#version 330

// Blossom's ColorSaturation module: colour grading of the rendered world (the
// HUD is drawn afterwards, unaffected). The values come from
// MixinPostEffectPass; ColorSaturation.grade() is the same maths in Java for
// the menu's preview, so a change here belongs there too.

uniform sampler2D InSampler;

in vec2 texCoord;

layout(std140) uniform CrystalColorGrade {
    float Saturation;
    float Hue;
    float Brightness;
    float Contrast;
    float Vibrance;
    float Warmth;
    float Tint;
    float Shadows;
    float Highlights;
    float Split;
    float Fade;
    float Vignette;
    float Strength;
    float Pad0;
    float Pad1;
    float Pad2;
};

out vec4 fragColor;

const vec3 LUMA = vec3(0.299, 0.587, 0.114);
const vec3 GRAY_AXIS = vec3(0.57735026);

void main() {
    vec3 original = texture(InSampler, texCoord).rgb;

    // Hue: rotate the colour around the gray axis (Rodrigues' rotation).
    float angle = radians(Hue);
    float c = cos(angle);
    float s = sin(angle);
    vec3 color = original * c + cross(GRAY_AXIS, original) * s + GRAY_AXIS * dot(GRAY_AXIS, original) * (1.0 - c);

    // White balance: blue to orange, green to pink.
    color *= 1.0 + Warmth * vec3(0.20, 0.03, -0.20) + Tint * vec3(0.12, -0.12, 0.12);

    // Vibrance lifts pale colours and leaves strong ones alone.
    float luma = dot(color, LUMA);
    float colourful = clamp(max(color.r, max(color.g, color.b)) - min(color.r, min(color.g, color.b)), 0.0, 1.0);
    color = mix(vec3(luma), color, Saturation * (1.0 + Vibrance * (1.0 - colourful)));
    color = (color - 0.5) * Contrast + 0.5;
    color *= Brightness;

    // Dark and bright parts on their own, then teal into the dark and orange into the bright.
    float l = clamp(dot(color, LUMA), 0.0, 1.0);
    float d = 1.0 - l;
    color *= (1.0 + 0.9 * Shadows * d * d * d) * (1.0 + 0.4 * Highlights * l * l);
    color += Split * mix(vec3(-0.06, 0.02, 0.07), vec3(0.10, 0.02, -0.08), smoothstep(0.0, 1.0, l));

    // Matt blacks and darker corners.
    color = mix(color, color * 0.8 + 0.12, Fade);
    color *= 1.0 - Vignette * smoothstep(0.45, 1.0, length(texCoord - 0.5) * 1.4142);

    fragColor = vec4(mix(original, clamp(color, 0.0, 1.0), Strength), 1.0);
}
