package com.github.tartaricacid.mineretro.client.render;

import com.github.tartaricacid.mineretro.network.OpenGamePacket;
import com.github.tartaricacid.mineretro.network.VideoFramePacket;
import net.minecraft.core.BlockPos;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

public final class ArcadeMachineFrameCache {
    private static final Map<Long, FrameTexture> FRAMES = new ConcurrentHashMap<>();
    private static final Map<BlockPos, Long> SESSIONS_BY_MACHINE = new ConcurrentHashMap<>();

    private ArcadeMachineFrameCache() {
    }

    public static void open(OpenGamePacket packet) {
        bind(packet.machinePos(), packet.sessionId());
    }

    public static void bind(BlockPos machinePos, long sessionId) {
        if (!machinePos.equals(BlockPos.ZERO)) {
            SESSIONS_BY_MACHINE.put(machinePos.immutable(), sessionId);
        }
    }

    public static void accept(VideoFramePacket packet) {
        if (packet.width() <= 0 || packet.height() <= 0 || packet.width() > 4096 || packet.height() > 4096
                || packet.rgba().length != Math.multiplyExact(Math.multiplyExact(packet.width(), packet.height()), 4)) {
            return;
        }
        FrameTexture frame = FRAMES.computeIfAbsent(packet.sessionId(), ignored -> new FrameTexture());
        frame.accept(packet.width(), packet.height(), packet.rgba());
    }

    public static void close(long sessionId) {
        FrameTexture frame = FRAMES.remove(sessionId);
        if (frame != null) {
            frame.close();
        }
        SESSIONS_BY_MACHINE.entrySet().removeIf(entry -> entry.getValue() == sessionId);
    }

    public static FrameTexture frameAt(BlockPos position) {
        Long sessionId = SESSIONS_BY_MACHINE.get(position);
        return sessionId == null ? null : FRAMES.get(sessionId);
    }

    public static final class FrameTexture {
        private final AtomicReference<VideoFrame> pending = new AtomicReference<>();
        private final GpuVideoTexture texture = new GpuVideoTexture();

        private void accept(int frameWidth, int frameHeight, byte[] rgba) {
            pending.set(new VideoFrame(frameWidth, frameHeight, rgba));
        }

        public void uploadPending(java.util.Collection<String> effectIds) {
            VideoFrame frame = pending.getAndSet(null);
            if (frame != null) {
                texture.upload(frame.width(), frame.height(), ScreenEffectProcessor.apply(frame.rgba(), frame.width(), frame.height(), effectIds));
            }
        }

        public boolean isReady() {
            return texture.isReady();
        }

        public int textureId() {
            return texture.textureId();
        }

        public net.minecraft.resources.ResourceLocation location() {
            return texture.location();
        }

        private void close() {
            texture.close();
        }

        private record VideoFrame(int width, int height, byte[] rgba) {
        }
    }
}
