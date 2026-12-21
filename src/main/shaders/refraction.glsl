uniform sampler2D DiffuseSampler;
uniform sampler2D SceneDepth;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 resolution = vec2(textureSize(DiffuseSampler, 0));
    vec2 extent = Radius * vec2(resolution.y / resolution.x, 1.0);
    vec2 d = (texCoord - vec2(CenterX, CenterY)) / extent;
    float r2 = dot(d, d);
    if (r2 >= 1.0 || texture(SceneDepth, texCoord).r < NearDepth) {
        fragColor = vec4(texture(DiffuseSampler, texCoord).rgb, 1.0);
        return;
    }

    float field = Pulse * (1.0 - smoothstep(0.19, 1.0, r2));
    float angle = 0.47 * Phase + Spectrum;
    float c = cos(angle);
    float s = sin(angle);
    mat2 basis = mat2(c, s, -s, c);
    vec2 p = d * basis;
    float pinch = field / (1.0 + 4.8 * r2);
    vec2 tide = vec2(p.x, -p.y) * (0.44 * Shear);
    vec2 fold = p * (0.12 + 1.18 * smoothstep(0.01, 0.245, r2)) + tide;
    vec2 offset = basis * fold * pinch * extent;
    vec2 uv = clamp(texCoord - offset, 0.001, 0.999);
    if (texture(SceneDepth, uv).r < NearDepth) {
        fragColor = vec4(texture(DiffuseSampler, texCoord).rgb, 1.0);
        return;
    }

    vec3 scene = texture(DiffuseSampler, uv).rgb;
    vec2 split = offset * (0.019 + 0.022 * Shear);
    scene.r = texture(DiffuseSampler, clamp(uv + split, 0.001, 0.999)).r;
    scene.b = texture(DiffuseSampler, clamp(uv - split, 0.001, 0.999)).b;
    vec3 glare = max(texture(DiffuseSampler, uv + 0.12 * offset).rgb - 0.63, 0.0)
               + max(texture(DiffuseSampler, uv - 0.08 * offset).rgb - 0.63, 0.0);

    float pixel = 1.0 / (Radius * resolution.y);
    float cusp = abs(p.y) - p.x * p.x * (0.14 + 0.24 * Shear);
    float strands = 1.0 - smoothstep(0.0, 0.008 + 1.5 * pixel, abs(cusp));
    float streak = 1.0 / (1.0 + abs(d.y) * 165.0);
    float flash = field * field / (1.0 + 210.0 * r2);
    vec3 tint = mix(vec3(0.21, 0.84, 1.0), vec3(0.85, 0.53, 1.0), Spectrum);
    vec3 spark = tint * (0.27 * strands + 0.35 * streak) * field * field;
    fragColor = vec4(scene + 0.22 * glare * pinch + spark + vec3(0.43, 0.58, 0.78) * flash, 1.0);
}
