#version 150

uniform vec4 Phase;  // elapsed seconds, viewport aspect, elevation in screen heights
in vec2 screen;
out vec4 fragColor;
const float TAU = 6.2831853;

float hash(vec2 p) {
    vec3 k = fract(p.xyx * vec3(.1031, .11369, .13787));
    k += dot(k, k.yzx + 31.32);
    return fract((k.x + k.y) * k.z);
}
float noise(vec2 p) {
    vec2 i = floor(p), u = fract(p);
    u = u*u*(3.-2.*u);
    return mix(mix(hash(i), hash(i+vec2(1,0)), u.x),
               mix(hash(i+vec2(0,1)), hash(i+1.), u.x), u.y);
}
float cloud(vec2 p) {
    float f = 0.;
    float w = .56;
    for (int i=0; i<5; ++i) {
        f += noise(p) * w;
        p = mat2(1.63,1.24,-1.24,1.63) * p + 11.42;
        w *= .49;
    }
    return f;
}
mat2 spin(float a) {
    return mat2(cos(a),sin(a),-sin(a),cos(a));
}
float glow(float d, float width) {
    return width / (abs(d) + width);
}
float stars(vec2 p, float t) {
    vec2 i = floor(p);
    float rnd = hash(i);
    vec2 q = fract(p)-.15-.7*vec2(hash(i+2.),hash(i-3.));
    float mote = max(0.,1.-length(q)*8.);
    return step(.80,rnd)*mote*mote*(1. + .7*sin(t*2.+rnd*300.));
}
float hand(vec2 p, float a, float len) {
    vec2 h = spin(a)*p;
    return glow(h.x,.009)*smoothstep(-.18,-.12,h.y)*(1.-smoothstep(len-.06,len,h.y));
}

void main() {
    float t = Phase.x;
    vec2 p = vec2(screen.x*Phase.y, screen.y-Phase.z);
    float r = max(length(p),.0001);
    float a = atan(p.y,p.x);
    float surge = smoothstep(2.,10.,t);
    float collapse = smoothstep(11.8,13.42,t);
    float wake = smoothstep(1.68,3.4,t);
    float radius = max(.0005, (.052 + .112*surge)*wake*(1.-collapse));
    float d = r/radius;
    float drag = .15*t + 5.*surge/(1.+d*d);
    vec2 st = spin(drag)*p;
    vec2 lens = st*(1. + .64/(.22+d*d));
    float mist = cloud(4.*lens + vec2(.035*t,0));
    float dust = cloud(13.*lens + mist*2. + t*.023);
    vec3 gold = vec3(1.,.43,.085);
    vec3 ice = vec3(.24,.72,1.);
    vec3 sky = mix(vec3(.018,.009,.063),vec3(.13,.06,.26), mist);
    float band = exp(-abs(p.y+.13+.035*sin(p.x*4.))*4.);
    sky += mix(vec3(.97,.19,.08),vec3(.35,.07,.46),surge) * band * (.25+1.2*dust);
    sky += mix(vec3(.22,.055,.35),vec3(.035,.32,.55),smoothstep(-.5,.5,p.x)) * smoothstep(.38,.86,mist)*dust*2.;
    sky += (stars(lens*66.,t)*.65 + stars(lens*139.,-t)*.48)*vec3(.86,.89,1.);
    sky = mix(vec3(.26,.46,.83)+vec3(.72,.35,.15)*band, sky, smoothstep(1.6,4.1,t));

    // Branching fractures start at the rim; let darkness show through their hot edges.
    float split = a*2.07 + (dust-.5)*.55 + sin(r*29.+a*7.)*.028;
    float vein = abs(fract(split)-.5);
    float crack = (1.-smoothstep(.0,.28, r-.09*(t-2.)+.14*noise(p*10.))) *
                  smoothstep(1.,1.7,d)*(1.-smoothstep(7.,11.,t));
    sky *= 1.-.8*crack*(1.-smoothstep(.005,.012,vein));
    sky += crack * glow(vein-.011,.003) * mix(gold,ice,step(0.,sin(a*4.))) * 1.7;

    // Lensed accretion disk, sweeping plasma filaments and the unlit interior.
    vec2 q = spin(-.21+.045*sin(t*.7))*p/radius;
    float curve = .77/(.52+q.x*q.x);
    float h = abs(q.y) - curve;
    float gas = cloud(vec2(log(1.+abs(q.x))*7.-t*.83, h*15.+sin(q.x*2.)));
    float halo = glow(d-1.,.071);
    sky += gold*halo*(.88+2.3*mist) + vec3(.68,.11,.055)*exp(-abs(d-1.)*1.08);
    sky += mix(gold,ice,.5+.5*cos(3.*a+t))*glow(h,.08)*gas*2.9*exp(-abs(q.x)*.33);
    sky *= smoothstep(.945,1.005,d);
    sky += vec3(1.,.82,.5)*glow(d-1.,.014)*1.9;
    sky += vec3(1.,.67,.31)*glow(q.y+.07*sin(3.*q.x+t),.022)*2.2*exp(-abs(q.x)*.64)*smoothstep(.45,1.,d);

    // A broken escapement: sixty moving minute marks, twelve long teeth, two arresting hands.
    float turn = t*.11 + t*t*.013;
    float angle = (a+turn)/TAU;
    float marks = abs(fract(angle*60.+.5)-.5);
    float major = abs(fract(angle*12.+.5)-.5);
    float teeth = (1.-smoothstep(.055,.095,marks))*(1.-smoothstep(.032,.05,abs(d-1.21)));
    teeth += (1.-smoothstep(.013,.023,major))*(1.-smoothstep(.093,.111,abs(d-1.21)));
    float arcs = (glow(d-1.36,.005)+glow(d-1.39,.002))*smoothstep(.035,.055,major);
    float hands = hand(p/radius,-t*1.37,.88)+hand(p/radius,-t*.31,.58);
    sky += (vec3(1.,.91,.6)*(teeth*1.7 + arcs*1.2) + ice*hands*1.8) * wake * (1.-smoothstep(9.6,11.4,t));
    sky += vec3(1.,.64,.24)*glow(p.y,.001)*glow(p.x,.38)*collapse*4.;
    sky *= 1. - .46*smoothstep(.36,1.,length(screen*vec2(1.4,1.)));
    sky *= 1.-collapse*.68;
    fragColor = vec4(sky,1.);
}
