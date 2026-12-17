#version 150

uniform sampler2D DiffuseSampler;
in vec2 texCoord0;

out vec4 fragColor;

void main() {
    vec3 color = texture(DiffuseSampler, texCoord0).rgb;
    //luminance thing
    float heat = clamp(color.r * 0.3 + color.g * 0.6 + color.b * 0.1, 0.0, 1.0);

    //simple color ramp
    vec3 cold = vec3(0.1, 0.0, 0.3);
    vec3 warm = vec3(1.0, 0.3, 0.0);
    vec3 hot = vec3(1.0, 1.0, 0.6);
    vec3 c = heat < 0.5 ? mix(cold, warm, heat * 2.0) : mix(warm, hot, heat * 2.0 - 1.0);

    fragColor = vec4(c, 1.0);
}
