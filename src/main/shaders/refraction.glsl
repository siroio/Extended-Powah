uniform sampler2D DiffuseSampler;
uniform sampler2D SceneDepth;
in vec2 texCoord;
out vec4 fragColor;

void main() {
    vec2 resolution = vec2(textureSize(DiffuseSampler, 0));
    vec2 aspect = vec2(resolution.x / resolution.y, 1.0);
    vec2 center = vec2(CenterX, CenterY);
    vec2 d = (texCoord - center) * aspect / Radius;
    float r2 = dot(d, d);
    float depth = texture(SceneDepth, texCoord).r * 2.0 - 1.0;
    if (r2 >= 1.0 || depth < NearDepth) {
        fragColor = vec4(texture(DiffuseSampler, texCoord).rgb, 1.0);
        return;
    }

    float edge = 1.0 - smoothstep(0.42, 1.0, r2);
    float density = Pulse * edge * exp(-1.8 * r2);
    float compression = (0.49 + 0.82 * smoothstep(0.0, 0.19, r2)) * density;
    float axis = Phase * 2.2;
    vec2 astigmatism = mat2(cos(axis), sin(axis), sin(axis), -cos(axis)) * d * 0.26;
    vec2 offset = (d + astigmatism) * (compression * Radius) / aspect;
    vec2 uv = clamp(texCoord - offset, 0.001, 0.999);
    vec3 bent = texture(DiffuseSampler, uv).rgb;
    bent.r = texture(DiffuseSampler, clamp(uv + offset * 0.018, 0.001, 0.999)).r;
    bent.b = texture(DiffuseSampler, clamp(uv - offset * 0.018, 0.001, 0.999)).b;
    vec3 halo = vec3(0.0);
    for (int i = 1; i <= 5; i++) {
        vec2 sampleUv = mix(uv, center, 0.056 * float(i));
        vec3 light = texture(DiffuseSampler, sampleUv).rgb;
        halo += max(light - vec3(0.62), vec3(0.0));
    }
    fragColor = vec4(bent + halo * (density * 0.14), 1.0);
}
