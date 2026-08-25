package com.github.tartaricacid.mineretro.client.screen;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;
import java.util.concurrent.LinkedBlockingQueue;

final class RemoteAudioPlayer {
    private final LinkedBlockingQueue<byte[]> queue = new LinkedBlockingQueue<>(8);
    private final SourceDataLine line;
    private final Thread worker;
    private volatile boolean running = true;

    RemoteAudioPlayer(double sampleRate) {
        SourceDataLine openedLine = null;
        try {
            AudioFormat format = new AudioFormat(AudioFormat.Encoding.PCM_SIGNED, (float) Math.max(1, sampleRate), 16, 2, 4,
                    (float) Math.max(1, sampleRate), false);
            openedLine = AudioSystem.getSourceDataLine(format);
            openedLine.open(format);
            openedLine.start();
        } catch (Exception ignored) {
        }
        line = openedLine;
        worker = new Thread(this::run, "MineRetro-Audio");
        worker.setDaemon(true);
        if (line != null) {
            worker.start();
        }
    }

    void accept(byte[] pcm) {
        if (line == null || !running || pcm.length == 0) {
            return;
        }
        while (!queue.offer(pcm)) {
            queue.poll();
        }
    }

    void close() {
        running = false;
        queue.clear();
        if (worker != null) {
            worker.interrupt();
        }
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
