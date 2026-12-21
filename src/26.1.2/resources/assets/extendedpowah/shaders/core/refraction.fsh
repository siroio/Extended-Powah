#version 330
layout(std140) uniform Field {
    float CenterX;
    float CenterY;
    float Radius;
    float Pulse;
    float NearDepth;
    float Phase;
    float Shear;
    float Spectrum;
};
${refraction}
