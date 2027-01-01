#version 150

uniform sampler2D Sampler0;

uniform vec4 ColorModulator;

in vec2 texCoord0;
in vec4 vertexColor;

out vec4 fragColor;

const vec3 GREEN = vec3(0.2, 1.0, 0.25);

void main() {
    //in block pixels
    float dist = length(texCoord0 - 0.5) * 16.0;
    vec4 color = texture(Sampler0, texCoord0) * vertexColor;
    if (dist > 8.0 || color.a == 0.0) {
        discard;
    }

    if (dist > 7.0) {
        color.rgb = GREEN;
    }
    fragColor = color * ColorModulator;
}
