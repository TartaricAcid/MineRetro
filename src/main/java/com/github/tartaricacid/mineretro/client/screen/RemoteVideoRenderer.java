package com.github.tartaricacid.mineretro.client.screen;

import com.github.tartaricacid.mineretro.client.render.GpuVideoTexture;
import com.github.tartaricacid.mineretro.client.render.ScreenEffectProcessor;
import com.github.tartaricacid.mineretro.network.ScreenShaderPacket;
import com.github.tartaricacid.mineretro.network.VideoFramePacket;
import net.minecraft.client.gui.GuiGraphics;

import java.util.concurrent.atomic.AtomicReference;

final class RemoteVideoRenderer {
    private final float aspectRatio;
    private final int rotation;
    private final java.util.Set<String> effectIds;
    private final GpuVideoTexture texture = new GpuVideoTexture();
    private final AtomicReference<VideoFramePacketData> pending = new AtomicReference<>();
    private int textureWidth;
    private int textureHeight;

    RemoteVideoRenderer(int rotation, float aspectRatio, java.util.List<ScreenShaderPacket> shaders) {
        this.aspectRatio = aspectRatio > 0 ? aspectRatio : 4F / 3F;
        this.rotation = rotation;
        this.effectIds = shaders.stream().map(ScreenShaderPacket::id).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }

    void accept(VideoFramePacket packet) {
        pending.set(new VideoFramePacketData(packet.width(), packet.height(), packet.rgba()));
    }

    void render(GuiGraphics graphics, int screenWidth, int screenHeight) {
        VideoFramePacketData frame = pending.getAndSet(null);
        if (frame != null) {
            upload(frame);
        }
        if (textureWidth == 0 || textureHeight == 0 || !texture.isReady()) {
            return;
        }

        float sourceAspectRatio = textureWidth / (float) textureHeight;
        float displayAspectRatio = aspectRatio;
        if (Math.abs(displayAspectRatio - sourceAspectRatio) / sourceAspectRatio > 0.35F) {
            displayAspectRatio = sourceAspectRatio;
        }
        if ((rotation & 1) != 0) {
            displayAspectRatio = 1.0F / displayAspectRatio;
        }
        float width = screenWidth;
        float height = width / displayAspectRatio;
        if (height > screenHeight) {
            height = screenHeight;
            width = height * displayAspectRatio;
        }
        int left = Math.round((screenWidth - width) / 2F);
        int top = Math.round((screenHeight - height) / 2F);
        graphics.blit(texture.location(), left, top, Math.round(width), Math.round(height), 0.0F, 0.0F,
                textureWidth, textureHeight, textureWidth, textureHeight);
    }

    void close() {
        texture.close();
    }

    private void upload(VideoFramePacketData frame) {
        if (frame.width <= 0 || frame.height <= 0 || frame.width > 4096 || frame.height > 4096
                || frame.rgba.length != Math.multiplyExact(Math.multiplyExact(frame.width, frame.height), 4)) {
            return;
        }
        textureWidth = frame.width;
        textureHeight = frame.height;
        texture.upload(frame.width, frame.height, ScreenEffectProcessor.apply(frame.rgba, frame.width, frame.height, effectIds));
    }

    private record VideoFramePacketData(int width, int height, byte[] rgba) {
    }
}
