vec4 mineretro_apply(vec4 color, vec2 uv, vec2 textureSize) {
    vec2 cell = fract(uv * textureSize);
    color.rgb *= 1.0 - 0.22 * max(step(0.92, cell.x), step(0.92, cell.y));
    return color;
}
