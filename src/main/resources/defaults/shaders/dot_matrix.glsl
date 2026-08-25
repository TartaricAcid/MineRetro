vec4 mineretro_apply(vec4 color, vec2 uv, vec2 textureSize) {
    vec2 cell = fract(uv * textureSize);
    float dot = smoothstep(0.82, 0.25, length(cell - vec2(0.5)) * 1.414);
    color.rgb *= mix(0.62, 1.0, dot);
    return color;
}
