#version 150

#moj_import <fog.glsl>

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float FogStart;
uniform float FogEnd;

in float vertexDistance;
in vec4 vertexColor;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec4 eye = texture(Sampler0, texCoord0) * vertexColor * ColorModulator;
    if (eye.a < 0.01) discard;
    float end = max(FogEnd, 1.0);
    float fade = linear_fog_fade(vertexDistance, FogStart, end);
    float distant = 1.0 - smoothstep(max(end, 26.0), max(end + 18.0, 44.0), vertexDistance);
    fragColor = vec4(eye.rgb, eye.a) * max(fade, 0.66 * distant);
}
