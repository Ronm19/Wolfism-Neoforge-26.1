#version 330

// Wolfism native quad material. Uses Minecraft's fog and lightmap vertex interface.
#moj_import <minecraft:fog.glsl>
#moj_import <minecraft:dynamictransforms.glsl>
uniform sampler2D Sampler0;
in vec2 texCoord0;
in vec4 vertexColor;
in float sphericalVertexDistance;
in float cylindricalVertexDistance;
out vec4 fragColor;

void main() {
    vec4 tint = vertexColor * ColorModulator;
    vec4 sampleColor = texture(Sampler0, texCoord0);
    vec4 shaded = tint * sampleColor;
    // Preserve the soft tails of authored fades and mist, including low settings.
    if (shaded.a <= 0.01) discard;
    fragColor = apply_fog(shaded, sphericalVertexDistance, cylindricalVertexDistance,
        FogEnvironmentalStart, FogEnvironmentalEnd, FogRenderDistanceStart,
        FogRenderDistanceEnd, FogColor);
}
