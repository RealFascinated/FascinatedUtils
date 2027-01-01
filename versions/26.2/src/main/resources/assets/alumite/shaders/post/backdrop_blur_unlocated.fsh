#version 330

// Unlocated copy of the located shader in common: 1.21.11, 26.1.2 and 26.2 use the GLSL path without
// layout qualifiers, while 26.3 and 26.4.1 (SPIR-V) require them.

// Separable Gaussian with sigma 6 texels over 37 taps. The backdrop target is half GUI size, so sigma 6 texels is
// 12 GUI units at every GUI scale. BlurDir selects the axis; Saturation 1 keeps colour, the final pass uses 0.4.
uniform sampler2D InSampler;

layout(std140) uniform SamplerInfo {
    vec2 OutSize;
    vec2 InSize;
};

layout(std140) uniform BlurConfig {
    vec2 BlurDir;
    float Saturation;
};

in vec2 texCoord;
out vec4 fragColor;

const int KERNEL_RADIUS = 18;
const float SIGMA = 6.0;
const vec3 LUMA_WEIGHTS = vec3(0.299, 0.587, 0.114);

void main() {
    vec2 step = BlurDir / InSize;
    vec3 sum = vec3(0.0);
    float totalWeight = 0.0;
    for (int tap = -KERNEL_RADIUS; tap <= KERNEL_RADIUS; tap++) {
        float weight = exp(-float(tap * tap) / (2.0 * SIGMA * SIGMA));
        sum += texture(InSampler, texCoord + step * float(tap)).rgb * weight;
        totalWeight += weight;
    }
    vec3 blurred = sum / totalWeight;
    float luma = dot(blurred, LUMA_WEIGHTS);
    fragColor = vec4(mix(vec3(luma), blurred, Saturation), 1.0);
}
