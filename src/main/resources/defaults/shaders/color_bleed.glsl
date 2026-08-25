vec4 mineretro_apply(vec4 color, vec2 uv, vec2 textureSize) {
    float phase = sin(uv.x * textureSize.x * 1.5708) * 0.035;
    color.rg *= vec2(1.0 + phase, 1.0 - phase);
    return color;
}
