#version 330
#extension GL_ARB_separate_shader_objects : require

// Can't moj_import in things used during startup, when resource packs don't exist.
// This is a copy of dynamictransforms.glsl
// Must match the vertex shader's block layout for the version in use (see FUI_DYNAMIC_TRANSFORMS_LEGACY_ORDER).
#ifdef FUI_DYNAMIC_TRANSFORMS_LEGACY_ORDER
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
    mat4 TextureMat;
};
#else
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};
#endif

#ifdef TEXTURED
// Taps per axis when a texture is shrunk. Each bilinear tap covers two texels, so four stay even down to an eighth.
#define SHRINK_TAPS 4

uniform sampler2D Sampler0;
#endif

layout(location = 0) in vec2 localPos;
layout(location = 1) in vec4 vertexColor;
layout(location = 2) flat in vec2 halfSize;
layout(location = 3) flat in vec4 cornerRadii;
layout(location = 4) flat in float ringStroke;
layout(location = 5) in vec2 texCoord;

layout(location = 0) out vec4 fragColor;

// Signed distance to a rectangle with independent corner radii (top left, top right, bottom right, bottom left);
// GUI y is down, so the top is negative y from the centre.
float sdRoundedBox(vec2 point, vec2 halfExtent, vec4 radii) {
    vec2 side = (point.x > 0.0) ? vec2(radii.y, radii.z) : vec2(radii.x, radii.w);
    float radius = (point.y < 0.0) ? side.x : side.y;
    radius = min(radius, min(halfExtent.x, halfExtent.y));
    vec2 corner = abs(point) - halfExtent + vec2(radius);
    return min(max(corner.x, corner.y), 0.0) + length(max(corner, 0.0)) - radius;
}

#ifdef TEXTURED
// Averages every texel the pixel covers. A single bilinear tap skips texels once the texture is drawn smaller than it is,
// which leaves thin icon strokes uneven. Colour is weighted by alpha so transparent texels do not darken the edges.
vec4 sampleTexture() {
    vec2 stepX = dFdx(texCoord);
    vec2 stepY = dFdy(texCoord);
    vec2 size = vec2(textureSize(Sampler0, 0));
    if (max(length(stepX * size), length(stepY * size)) <= 1.0) {
        return texture(Sampler0, texCoord);
    }
    vec4 sum = vec4(0.0);
    for (int row = 0; row < SHRINK_TAPS; row++) {
        for (int column = 0; column < SHRINK_TAPS; column++) {
            vec2 offset = (vec2(column, row) + 0.5) / float(SHRINK_TAPS) - 0.5;
            vec4 texel = textureLod(Sampler0, texCoord + offset.x * stepX + offset.y * stepY, 0.0);
            sum += vec4(texel.rgb * texel.a, texel.a);
        }
    }
    return vec4(sum.rgb / max(sum.a, 1e-5), sum.a / float(SHRINK_TAPS * SHRINK_TAPS));
}
#endif

void main() {
    float distance = sdRoundedBox(localPos, halfSize, cornerRadii);
    // Distance is in local units, so the gradient length is local units per framebuffer pixel.
    float edge = max(length(vec2(dFdx(distance), dFdy(distance))), 1e-5);
    float coverage = clamp(0.5 - distance / edge, 0.0, 1.0);
    if (ringStroke > 0.0) {
        float insideInner = clamp(0.5 - (distance + ringStroke) / edge, 0.0, 1.0);
        coverage *= 1.0 - insideInner;
    }
    if (coverage <= 0.001) {
        discard;
    }
    vec4 color = vertexColor;
#ifdef TEXTURED
    color *= sampleTexture();
#endif
    fragColor = vec4(color.rgb * ColorModulator.rgb, color.a * coverage * ColorModulator.a);
}
