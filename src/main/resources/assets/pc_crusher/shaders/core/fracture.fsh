#version 150

uniform sampler2D Sampler0;
in vec2 uv;
in vec3 albedo;
in vec3 light;
in vec3 emission;
out vec4 fragColor;

void main() {
    vec4 texel = texture(Sampler0, uv);
    if (texel.a < .1) discard;
    fragColor = vec4(texel.rgb * albedo * light + emission, 1.0);
}
