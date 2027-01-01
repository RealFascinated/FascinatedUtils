#version 330

// Unlocated copy of the located shader in common: 1.21.11, 26.1.2 and 26.2 use the GLSL path without
// layout qualifiers, while 26.3 and 26.4.1 (SPIR-V) require them.

// Averages a 4x4 grid of main-target samples spread across one output texel, so the half-GUI backdrop keeps every
// physical pixel it covers instead of aliasing a single bilinear tap.
uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 outputTexel = 1.0 / OutSize;
    vec3 sum = vec3(0.0);
    for (int row = 0; row < 4; row++) {
        for (int column = 0; column < 4; column++) {
            vec2 offset = (vec2(float(column), float(row)) - 1.5) * 0.5 * outputTexel;
            sum += texture(InSampler, texCoord + offset).rgb;
        }
    }
    fragColor = vec4(sum / 16.0, 1.0);
}
