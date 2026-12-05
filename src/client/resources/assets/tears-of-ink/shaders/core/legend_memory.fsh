#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;
uniform vec4 FogColor;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

// Every surface of the projection uses the same screen-space mask.
// A hole in the front is a hole in the rear too, so no internal gold overdraw.
const int BAYER[16] = int[16](0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5);

void main() {
    vec4 color = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    ivec2 pixel = ivec2(mod(floor(gl_FragCoord.xy), 4.0));
    float threshold = (float(BAYER[pixel.y * 4 + pixel.x]) + 0.5) / 16.0;
    if (color.a < threshold) discard;
    fragColor = linear_fog(vec4(color.rgb, 1.0), vertexDistance, FogStart, FogEnd, FogColor);
}
