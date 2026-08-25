package com.github.tartaricacid.mineretro.client.render;

import java.util.Collection;

public final class ScreenEffectProcessor {
    private ScreenEffectProcessor() {
    }

    public static byte[] apply(byte[] source, int width, int height, Collection<String> effectIds) {
        if (effectIds.isEmpty()) {
            return source;
        }
        boolean scanlines = effectIds.contains("scanlines") || effectIds.contains("crt_phosphor");
        boolean dotMatrix = effectIds.contains("dot_matrix") || effectIds.contains("lcd_grid");
        boolean curvedCorners = effectIds.contains("curved_corners");
        if (!scanlines && !dotMatrix && !curvedCorners) {
            return source;
        }

        byte[] result = source.clone();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int offset = (y * width + x) * 4;
                float brightness = 1.0F;
                if (scanlines && (y & 1) == 1) {
                    brightness *= 0.62F;
                }
                if (dotMatrix && (x % 3 == 2 || y % 3 == 2)) {
                    brightness *= 0.72F;
                }
                if (curvedCorners && outsideRoundedScreen(x, y, width, height)) {
                    brightness = 0.04F;
                }
                result[offset] = scale(result[offset], brightness);
                result[offset + 1] = scale(result[offset + 1], brightness);
                result[offset + 2] = scale(result[offset + 2], brightness);
            }
        }
        return result;
    }

    private static boolean outsideRoundedScreen(int x, int y, int width, int height) {
        float normalizedX = Math.min(x, width - 1 - x) / (float) Math.max(1, width);
        float normalizedY = Math.min(y, height - 1 - y) / (float) Math.max(1, height);
        if (normalizedX > 0.12F || normalizedY > 0.12F) {
            return false;
        }
        float cornerX = (0.12F - normalizedX) / 0.12F;
        float cornerY = (0.12F - normalizedY) / 0.12F;
        return cornerX * cornerX + cornerY * cornerY > 1.0F;
    }

    private static byte scale(byte value, float brightness) {
        return (byte) Math.round((value & 0xFF) * brightness);
    }
}
