vec4 mineretro_apply(vec4 color, vec2 uv, vec2 textureSize) {
    float line = fract(uv.y * textureSize.y);
    color.rgb *= mix(0.72, 1.0, smoothstep(0.0, 0.55, line));
    return color;
}
