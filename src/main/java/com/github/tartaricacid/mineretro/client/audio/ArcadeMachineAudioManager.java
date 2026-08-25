package com.github.tartaricacid.mineretro.client.audio;

import com.github.tartaricacid.mineretro.network.AudioPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.LinkedBlockingQueue;

public final class ArcadeMachineAudioManager {
    private static final Map<Long, SessionAudioPlayer> PLAYERS = new ConcurrentHashMap<>();

    private ArcadeMachineAudioManager() {
    }

    public static void open(long sessionId, double sampleRate, BlockPos sourcePosition) {
        PLAYERS.compute(sessionId, (ignored, player) -> player == null ? new SessionAudioPlayer(sampleRate, sourcePosition) : player.setSource(sourcePosition));
    }

    public static void accept(AudioPacket packet) {
        SessionAudioPlayer player = PLAYERS.get(packet.sessionId());
        if (player != null) {
            player.accept(packet.pcm());
        }
    }

    public static void close(long sessionId) {
        SessionAudioPlayer player = PLAYERS.remove(sessionId);
        if (player != null) {
            player.close();
        }
    }

    private static final class SessionAudioPlayer {
        private final LinkedBlockingQueue<byte[]> queue = new LinkedBlockingQueue<>(8);
        private final SourceDataLine line;
        private final Thread worker;
        private volatile BlockPos sourcePosition;
        private volatile boolean running = true;

        private SessionAudioPlayer(double sampleRate, BlockPos sourcePosition) {
            this.sourcePosition = sourcePosition;
            SourceDataLine openedLine = null;
            try {
                float rate = (float) Math.max(1, sampleRate);
                AudioFormat format = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, rate, 16, 2, 4, rate, false);
                openedLine = AudioSystem.getSourceDataLine(format);
                openedLine.open(format);
                openedLine.start();
            } catch (Exception ignored) {
            }
            line = openedLine;
            worker = new Thread(this::run, "MineRetro-Arcade-Audio");
            worker.setDaemon(true);
            if (line != null) {
                worker.start();
            }
        }

        private void accept(byte[] pcm) {
            if (line == null || !running || pcm.length == 0) {
                return;
            }
            byte[] adjusted = applyDistanceAttenuation(pcm);
            if (adjusted.length == 0) return;
            while (!queue.offer(adjusted)) {
                queue.poll();
            }
        }

        private SessionAudioPlayer setSource(BlockPos sourcePosition) {
            this.sourcePosition = sourcePosition;
            return this;
        }

        private byte[] applyDistanceAttenuation(byte[] pcm) {
            if (Minecraft.getInstance().player == null || sourcePosition == null) return pcm;
            double distance = Minecraft.getInstance().player.distanceToSqr(sourcePosition.getX() + 0.5D, sourcePosition.getY() + 0.5D, sourcePosition.getZ() + 0.5D);
            float gain = Math.max(0.0F, 1.0F - (float) Math.sqrt(distance) / 32.0F);
            if (gain <= 0.0F) return new byte[0];
            if (gain >= 0.999F) return pcm;
            byte[] adjusted = pcm.clone();
            for (int index = 0; index + 1 < adjusted.length; index += 2) {
                short sample = (short) ((adjusted[index] & 0xFF) | (adjusted[index + 1] << 8));
                short scaled = (short) (sample * gain);
                adjusted[index] = (byte) scaled;
                adjusted[index + 1] = (byte) (scaled >>> 8);
            }
            return adjusted;
        }

        private void close() {
            running = false;
            queue.clear();
            worker.interrupt();
            if (line != null) {
                line.stop();
                line.close();
            }
        }

        private void run() {
            while (running) {
                try {
                    byte[] pcm = queue.take();
                    line.write(pcm, 0, pcm.length);
                } catch (InterruptedException ignored) {
                    Thread.currentThread().interrupt();
                    return;
                }
            }
        }
    }
}
