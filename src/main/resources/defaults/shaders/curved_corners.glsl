vec4 mineretro_apply(vec4 color, vec2 uv, vec2 textureSize) {
    vec2 centered = abs(uv - vec2(0.5));
    vec2 edge = max(centered - vec2(0.42), vec2(0.0));
    if (dot(edge, edge) > 0.0064) color.a = 0.0;
    return color;
}
