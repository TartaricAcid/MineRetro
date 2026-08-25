package com.github.tartaricacid.mineretro.server;

import com.github.tartaricacid.mineretro.common.nativebridge.MineretroNative;
import com.sun.jna.Pointer;

final class VideoFrameConverter {
    private VideoFrameConverter() {
    }

    static byte[] toRgba(Pointer data, int width, int height, int pitch, int pixelFormat) {
        byte[] source = data.getByteArray(0, Math.multiplyExact(pitch, height));
        byte[] rgba = new byte[Math.multiplyExact(Math.multiplyExact(width, height), 4)];
        for (int y = 0; y < height; y++) {
            int sourceRow = y * pitch;
            int destinationRow = y * width * 4;
            for (int x = 0; x < width; x++) {
                int destination = destinationRow + x * 4;
                if (pixelFormat == MineretroNative.RETRO_PIXEL_FORMAT_XRGB8888) {
                    int sourceIndex = sourceRow + x * 4;
                    rgba[destination] = source[sourceIndex + 2];
                    rgba[destination + 1] = source[sourceIndex + 1];
                    rgba[destination + 2] = source[sourceIndex];
                    rgba[destination + 3] = (byte) 255;
                } else {
                    int sourceIndex = sourceRow + x * 2;
                    int value = (source[sourceIndex] & 0xFF) | ((source[sourceIndex + 1] & 0xFF) << 8);
                    if (pixelFormat == MineretroNative.RETRO_PIXEL_FORMAT_0RGB1555) {
                        rgba[destination] = expand((value >>> 10) & 0x1F, 31);
                        rgba[destination + 1] = expand((value >>> 5) & 0x1F, 31);
                        rgba[destination + 2] = expand(value & 0x1F, 31);
                    } else {
                        rgba[destination] = expand((value >>> 11) & 0x1F, 31);
                        rgba[destination + 1] = expand((value >>> 5) & 0x3F, 63);
                        rgba[destination + 2] = expand(value & 0x1F, 31);
                    }
                    rgba[destination + 3] = (byte) 255;
                }
            }
        }
        return rgba;
    }

    private static byte expand(int value, int max) {
        return (byte) ((value * 255 + max / 2) / max);
    }
}
