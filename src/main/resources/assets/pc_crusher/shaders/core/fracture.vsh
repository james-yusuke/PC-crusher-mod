#version 150

in vec3 Position;
in vec4 Color;
in vec2 UV0;
in ivec2 UV2;
in vec3 Normal;

uniform mat4 ModelViewMat;
uniform mat4 ProjMat;
uniform float Time;

out vec2 uv;
out vec3 albedo;
out vec3 light;
out vec3 emission;

mat2 spin(float t) {
    return mat2(cos(t), sin(t), -sin(t), cos(t));
}

void main() {
    uv = UV0;
    albedo = Color.rgb;
    bool chip = UV2.x >= 512;
    vec2 cell = vec2(UV2) - vec2(chip ? 640.0 : 128.0, 128.0);
    vec3 pivot = vec3(cell.x, -1.5, cell.y);
    vec3 local = Position - pivot;
    vec3 normal = Normal;
    vec3 seed = fract(vec3(cell.xyx) * vec3(.1031,.11369,.13787));
    seed += dot(seed, seed.yzx + 31.32);
    seed = fract((seed.xxy + seed.yzz) * seed.zyx);
    // Break the horizon first. The last intact plate is directly under the player's feet.
    float dist = length(cell * vec2(1.0, .88));
    float birth = 2.25 + 5.6 * (1.0 - smoothstep(0., 84., dist)) + seed.x * .85;
    float age = Time - birth;
    if (chip) age += .48;
    float t = clamp(age / (3.5 + .8 * seed.y), 0., 1.);
    float fall = t * t;
    float lift = smoothstep(0., .32, t);
    float angle = (seed.x - .5) * lift + (seed.z - .5) * t * 8.;
    mat2 a = spin(angle), b = spin(angle * (seed.y + .3));
    local.xy = a * local.xy;
    local.yz = b * local.yz;
    normal.xy = a * normal.xy;
    normal.yz = b * normal.yz;

    vec3 center = vec3(0., 14., -35.);
    vec3 delta = pivot - center;
    // A short kick, a ballistic arc, then accelerating tidal motion into the broken clock.
    delta.xz += (seed.xy - .5) * 8. * lift;
    delta.y += (seed.z - .32) * 18. * lift + (40. + 96. * seed.y) * t - 105. * t * t;
    if (chip) {
        delta.y += 130. * t - 165. * t * t;
        delta.xz += (seed.xz - .5) * 34. * lift;
    }
    delta.xy = spin(fall * 5.7) * delta.xy;
    float scale = (1. - smoothstep(.14, .96, t)) * (1. - .24 * lift);
    // Pull low, near-camera slabs below the flight path. Keep the vortex clear at its core.
    float nearSide = smoothstep(39., 71., pivot.z - center.z);
    delta.y -= nearSide * lift * 25.;
    delta.z -= nearSide * lift * 26.;
    delta.xy *= 1. + .27 * lift;
    vec3 world = center + delta * (1. - fall) + local * scale;
    vec4 eye = ModelViewMat * vec4(world, 1.);
    gl_Position = ProjMat * eye;
    if (t >= .998) gl_Position = vec4(3., 3., 3., 1.);

    vec3 sun = normalize(center + vec3(0., 32., 0.) - world);
    float diffuse = max(dot(sun, normal), 0.);
    float rim = pow(1. - abs((ModelViewMat * vec4(normal, 0.)).z), 4.);
    vec3 hot = mix(vec3(1., .35, .088), vec3(.21, .69, 1.), step(.78,seed.x));
    float ignition = smoothstep(-.64, .06, age) * (1. - smoothstep(.06, .52, age));
    float fault = (1. - abs(Normal.y)) * ignition;
    float dusk = smoothstep(1.7, 5., Time);
    light = mix(vec3(.75,.79,.85), vec3(.25,.23,.39), dusk) + diffuse * vec3(1., .7, .45);
    light += hot * (.27 * lift + .32 * ignition);
    emission = hot * (fault * .62 + rim * (.05 + .25 * lift) + fall * .4);
    float warning = smoothstep(-1.48, -.33, age) * (1. - smoothstep(0.,.48,age));
    emission += Color.a * hot * warning * 1.8;
    emission += (chip ? .78 : .0) * hot * lift;
    emission += vec3(.17,.055,.12) * smoothstep(35.,120.,-eye.z);
}
