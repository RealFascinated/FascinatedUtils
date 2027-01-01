#version 330
#extension GL_ARB_separate_shader_objects : require

// Averages a 4x4 grid of main-target samples spread across one output texel, so the half-GUI backdrop keeps every
// physical pixel it covers instead of aliasing a single bilinear tap.
uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(location = 0) in vec2 texCoord;
layout(location = 0) out vec4 fragColor;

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
