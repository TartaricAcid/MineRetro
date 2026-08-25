vec4 mineretro_apply(vec4 color, vec2 uv, vec2 textureSize) {
    float stripe = mod(floor(uv.x * textureSize.x), 3.0);
    color.rgb *= stripe < 1.0 ? vec3(1.0, 0.82, 0.82) : stripe < 2.0 ? vec3(0.82, 1.0, 0.82) : vec3(0.82, 0.82, 1.0);
    return color;
}
