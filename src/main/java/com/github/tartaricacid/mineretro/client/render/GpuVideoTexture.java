package com.github.tartaricacid.mineretro.client.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.github.tartaricacid.mineretro.Mineretro;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;

import java.util.concurrent.atomic.AtomicInteger;

public final class GpuVideoTexture implements AutoCloseable {
    private static final AtomicInteger NEXT_ID = new AtomicInteger();
    private final ResourceLocation location = new ResourceLocation(Mineretro.MOD_ID, "video_" + NEXT_ID.getAndIncrement());
    private DynamicTexture texture;
    private int width;
    private int height;

    public void upload(int frameWidth, int frameHeight, byte[] rgba) {
        if (texture == null || width != frameWidth || height != frameHeight) {
            close();
            width = frameWidth;
            height = frameHeight;
            texture = new DynamicTexture(width, height, false);
            Minecraft.getInstance().getTextureManager().register(location, texture);
        }

        NativeImage image = texture.getPixels();
        for (int y = 0; y < height; y++) {
            int row = y * width * 4;
            for (int x = 0; x < width; x++) {
                int offset = row + x * 4;
                int pixel = (rgba[offset + 3] & 0xFF) << 24
                        | (rgba[offset + 2] & 0xFF) << 16
                        | (rgba[offset + 1] & 0xFF) << 8
                        | (rgba[offset] & 0xFF);
                image.setPixelRGBA(x, y, pixel);
            }
        }
        texture.upload();
    }

    public boolean isReady() {
        return texture != null && width > 0 && height > 0;
    }

    public int textureId() {
        return texture == null ? 0 : texture.getId();
    }

    public ResourceLocation location() {
        return location;
    }

    @Override
    public void close() {
        if (texture != null) {
            texture.close();
            texture = null;
        }
        width = 0;
        height = 0;
    }
}
