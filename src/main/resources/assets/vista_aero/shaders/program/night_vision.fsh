#version 150

uniform sampler2D DiffuseSampler;

in vec2 texCoord;
in vec2 oneTexel;

out vec4 fragColor;

float luminance(vec2 uv) {
    // luminance hack, responses to red channel most
    return dot(texture(DiffuseSampler, uv).rgb, vec3(0.85, 0.30, 0.10));
}

void main() {
    float lum = luminance(texCoord);

    //bloom
    vec2 r = oneTexel * 2.0;
    float halo = luminance(texCoord + vec2(r.x, r.y)) + luminance(texCoord + vec2(-r.x, r.y))
            + luminance(texCoord + vec2(r.x, -r.y)) + luminance(texCoord - r);
    lum += max(halo * 0.25 - 0.6, 0.0) * 0.6;

    lum = 1.0 - exp(-lum * 1.8);

    vec3 color = lum * vec3(0.25, 1.0, 0.3);
    color = mix(color, vec3(0.85, 1.0, 0.85), smoothstep(0.75, 1.0, lum));

    float vignette = smoothstep(0.1, 1.0, 1.0 - length(texCoord - 0.5));
    color *= vignette;

    fragColor = vec4(color, 1.0);
}
