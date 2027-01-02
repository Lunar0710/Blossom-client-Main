#version 330

// Multiplied onto the picture: the sky's colour on the world. See sky.fsh.

in vec3 dye;
out vec4 fragColor;

void main() {
    fragColor = vec4(dye, 1.0);
}
