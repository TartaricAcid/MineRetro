package com.github.tartaricacid.mineretro.server;

import com.github.tartaricacid.mineretro.Mineretro;
import com.github.tartaricacid.mineretro.common.nativebridge.MineretroNative;
import com.github.tartaricacid.mineretro.common.item.ArcadeRemoteItem;
import com.github.tartaricacid.mineretro.common.world.ArcadeMachineBlockEntity;
import com.github.tartaricacid.mineretro.config.CoreDefinition;
import com.github.tartaricacid.mineretro.config.GameCatalog;
import com.github.tartaricacid.mineretro.config.GameConfig;
import com.github.tartaricacid.mineretro.config.GameDefinition;
import com.github.tartaricacid.mineretro.config.ScreenShaderCatalog;
import com.github.tartaricacid.mineretro.network.AudioPacket;
import com.github.tartaricacid.mineretro.network.MineretroNetwork;
import com.github.tartaricacid.mineretro.network.MachineScreenPacket;
import com.github.tartaricacid.mineretro.network.OpenGamePacket;
import com.github.tartaricacid.mineretro.network.ScreenShaderPacket;
import com.github.tartaricacid.mineretro.network.SessionClosedPacket;
import com.github.tartaricacid.mineretro.network.VideoFramePacket;
import com.sun.jna.Pointer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.PacketDistributor;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

final class ServerEmulatorSession {
    private static final double SCREEN_VIEW_DISTANCE_SQUARED = 64.0D * 64.0D;
    private final ServerEmulatorManager manager;
    private final long sessionId;
    private final MinecraftServer server;
    private final ServerLevel level;
    private final BlockPos machinePos;
    private final GameDefinition game;
    private final CoreDefinition core;
    private final java.util.List<String> fixedScreenShaderIds;
    private final boolean singlePlayer;
    private final Path saveDirectory;
    private final UUID saveId;
    private final float simulationSpeed;
    private final int coinKey;
    private final int coinButton;
    private final Map<UUID, Controller> controllers = new ConcurrentHashMap<>();
    private final Map<Integer, Integer> inputMasks = new ConcurrentHashMap<>();
    private final Map<Integer, MouseInput> mouseInputs = new ConcurrentHashMap<>();
    private final Map<Integer, MouseSnapshot> polledMouseInputs = new ConcurrentHashMap<>();
    private final Set<UUID> screenViewers = ConcurrentHashMap.newKeySet();
    private final Object audioLock = new Object();
    private final ByteArrayOutputStream audioBuffer = new ByteArrayOutputStream();

    private MineretroNative nativeApi;
    private final ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(runnable -> {
        Thread thread = new Thread(runnable, "MineRetro-Emulator");
        thread.setDaemon(true);
        return thread;
    });
    private final MineretroNative.VideoRefresh videoCallback = this::onVideo;
    private final MineretroNative.AudioSample audioCallback = this::onAudioSample;
    private final MineretroNative.AudioSampleBatch audioBatchCallback = this::onAudioBatch;
    private final MineretroNative.InputPoll inputPollCallback = this::pollInputs;
    private final MineretroNative.InputState inputStateCallback = this::onInputState;

    private Pointer nativeInstance;
    private MineretroNative.SystemAvInfo avInfo;
    private int playerCount;
    private int frameSequence;
    private long lastSaveNanos;
    private volatile long coinPulseUntilNanos;
    private volatile Thread emulatorThread;
    private volatile boolean running;
    private String failureKey = "MineRetro emulator startup failed";

    ServerEmulatorSession(ServerEmulatorManager manager, long sessionId, MinecraftServer server, ServerLevel level,
                          BlockPos machinePos, GameDefinition game, CoreDefinition core, java.util.List<String> fixedScreenShaderIds,
                          boolean singlePlayer, Path saveDirectory, UUID saveId, float simulationSpeed) {
        this.manager = manager;
        this.sessionId = sessionId;
        this.server = server;
        this.level = level;
        this.machinePos = machinePos;
        this.game = game;
        this.core = core;
        this.fixedScreenShaderIds = fixedScreenShaderIds;
        this.singlePlayer = singlePlayer;
        this.saveDirectory = saveDirectory;
        this.saveId = saveId;
        this.simulationSpeed = Math.max(0.25F, Math.min(4.0F, simulationSpeed));
        this.coinKey = game.supportsCoinInput() ? game.coinKey : 0;
        this.coinButton = game.supportsCoinInput() ? game.coinButton : -1;
    }

    boolean start() {
        if (core == null || !Files.isRegularFile(core.resolvedPath())) {
            failureKey = "MineRetro core file is unavailable: " + (core == null ? "unknown processor" : core.resolvedPath());
            return false;
        }
        if (game.hasRom() && !Files.isRegularFile(game.resolvedRomPath())) {
            failureKey = "MineRetro game file is unavailable: " + game.resolvedRomPath();
            return false;
        }

        try {
        nativeApi = MineretroNative.load();
        nativeInstance = nativeApi.mineretro_create();
        if (nativeInstance == null || Pointer.nativeValue(nativeInstance) == 0) {
            return false;
        }
        nativeApi.mineretro_set_video(nativeInstance, videoCallback);
        nativeApi.mineretro_set_audio(nativeInstance, audioCallback);
        nativeApi.mineretro_set_audio_batch(nativeInstance, audioBatchCallback);
        nativeApi.mineretro_set_input_poll(nativeInstance, inputPollCallback);
        nativeApi.mineretro_set_input_state(nativeInstance, inputStateCallback);
        nativeApi.mineretro_set_system_and_save_dir(nativeInstance,
                GameConfig.SYSTEM_DIR_PATH.toAbsolutePath().toString(),
                saveDirectory.toAbsolutePath().toString());

        if (nativeApi.mineretro_load_core(nativeInstance, core.resolvedPath().toAbsolutePath().toString()) == 0) {
            return false;
        }
        for (Map.Entry<String, String> option : core.options.entrySet()) {
            nativeApi.mineretro_set_core_option(nativeInstance, option.getKey(), option.getValue());
        }

        String romPath = game.hasRom() ? game.resolvedRomPath().toAbsolutePath().toString() : null;
        if (nativeApi.mineretro_load_game(nativeInstance, romPath) == 0) {
            return false;
        }

        avInfo = nativeApi.mineretro_get_system_av_info(nativeInstance);
        playerCount = singlePlayer ? 1 : Math.max(1, game.playerCount());
        running = true;
        double fps = avInfo.timing.fps > 1.0 ? avInfo.timing.fps : 60.0;
        long periodNanos = Math.max(1L, (long) (1_000_000_000D / (fps * simulationSpeed)));
        lastSaveNanos = System.nanoTime();
        executor.scheduleAtFixedRate(this::runFrame, 0L, periodNanos, TimeUnit.NANOSECONDS);
        return true;
        } catch (Throwable error) {
            failureKey = "MineRetro startup error: " + error.getMessage();
            Mineretro.LOGGER.error("MineRetro emulator startup failed", error);
            return false;
        }
    }

    String failureKey() {
        return failureKey;
    }

    long sessionId() {
        return sessionId;
    }

    UUID saveId() {
        return saveId;
    }

    boolean shouldStopWhenEmpty() {
        return singlePlayer;
    }

    boolean supportsCoinInput() {
        return coinKey != 0;
    }

    void insertCoins(int coins) {
        if (coins <= 0 || !supportsCoinInput()) {
            return;
        }
        for (int index = 0; index < coins; index++) {
            executor.schedule(this::sendCoinPulse, index * 250L, TimeUnit.MILLISECONDS);
        }
    }

    private void sendCoinPulse() {
        if (!running || nativeInstance == null) {
            return;
        }
        coinPulseUntilNanos = System.nanoTime() + TimeUnit.MILLISECONDS.toNanos(100L);
        nativeApi.mineretro_keyboard_event(nativeInstance, coinKey, 1);
        executor.schedule(() -> {
            if (nativeInstance != null) {
                nativeApi.mineretro_keyboard_event(nativeInstance, coinKey, 0);
            }
        }, 100L, TimeUnit.MILLISECONDS);
    }

    boolean join(ServerPlayer player, boolean openScreen) {
        Controller controller = controllers.get(player.getUUID());
        if (controller == null) {
            synchronized (controllers) {
                controller = controllers.get(player.getUUID());
                if (controller == null) {
                    int port = nextPort();
                    controller = new Controller(player, port, !openScreen);
                    controllers.put(player.getUUID(), controller);
                    if (port >= 0) {
                        inputMasks.put(port, 0);
                        setControllerDevice(port, MineretroNative.RETRO_DEVICE_JOYPAD);
                    }
                }
            }
        }
        controller.setRemoteControl(!openScreen);

        MineretroNative.GameGeometry geometry = avInfo.geometry;
        float aspectRatio = geometry.aspect_ratio > 0.0F ? geometry.aspect_ratio : (float) geometry.base_width / Math.max(1, geometry.base_height);
        String title = game.title == null || game.title.isBlank() ? game.id : game.title;
        if (controller.port() < 0) player.sendSystemMessage(net.minecraft.network.chat.Component.literal("This game is full. You are watching as a spectator."));
        java.util.List<String> shaderIds = !singlePlayer && level.getBlockEntity(machinePos) instanceof ArcadeMachineBlockEntity machine
                ? machine.screenShaderIds() : fixedScreenShaderIds;
        java.util.List<ScreenShaderPacket> screenShaders = shaderIds.stream()
                .map(id -> new ScreenShaderPacket(id, ScreenShaderCatalog.fragment(id)))
                .filter(shader -> shader.fragment() != null)
                .toList();
        MineretroNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new OpenGamePacket(
                sessionId, machinePos, controller.port(), activeControllerCount(), geometry.base_width, geometry.base_height,
                aspectRatio, avInfo.timing.fps, avInfo.timing.sample_rate, nativeApi.mineretro_get_pixel_format(nativeInstance),
                nativeApi.mineretro_get_rotation(nativeInstance), screenShaders, title, openScreen));
        return true;
    }

    void updateInput(ServerPlayer player, long packetSessionId, int buttons, short mouseDeltaX, short mouseDeltaY, short mouseWheel, int mouseButtons) {
        if (packetSessionId != sessionId) {
            return;
        }
        Controller controller = controllers.get(player.getUUID());
        if (controller != null && controller.port() >= 0
                && (!controller.requiresRemoteController() || holdsRemoteController(player))) {
            inputMasks.put(controller.port(), buttons);
            mouseInputs.computeIfAbsent(controller.port(), ignored -> new MouseInput())
                    .update(mouseDeltaX, mouseDeltaY, mouseWheel, mouseButtons);
        }
    }

    boolean leave(ServerPlayer player) {
        return leave(player.getUUID());
    }

    boolean leave(UUID playerId) {
        Controller controller = controllers.remove(playerId);
        if (controller == null) {
            return false;
        }
        if (controller.port() >= 0) {
            inputMasks.remove(controller.port());
            mouseInputs.remove(controller.port());
            polledMouseInputs.remove(controller.port());
            setControllerDevice(controller.port(), MineretroNative.RETRO_DEVICE_NONE);
        }
        return controllers.isEmpty();
    }

    void stop() {
        if (!running && nativeInstance == null) {
            executor.shutdownNow();
            return;
        }
        running = false;
        if (Thread.currentThread() == emulatorThread) {
            closeNative();
            executor.shutdownNow();
        } else {
            Future<?> closeTask;
            try {
                closeTask = executor.submit(this::closeNative);
            } catch (RuntimeException ignored) {
                closeTask = null;
            }
            executor.shutdown();
            try {
                if (closeTask != null) closeTask.get(5, TimeUnit.SECONDS);
                if (!executor.awaitTermination(5, TimeUnit.SECONDS)) executor.shutdownNow();
            } catch (InterruptedException interrupted) {
                Thread.currentThread().interrupt();
                executor.shutdownNow();
            } catch (Exception error) {
                Mineretro.LOGGER.error("Unable to close MineRetro session {}", sessionId, error);
                executor.shutdownNow();
            }
        }
        broadcastSessionClosed();
        controllers.clear();
        inputMasks.clear();
        mouseInputs.clear();
        polledMouseInputs.clear();
    }

    private void closeNative() {
        if (nativeInstance == null) return;
        try {
            nativeApi.mineretro_save(nativeInstance);
            nativeApi.mineretro_unload_game(nativeInstance);
            nativeApi.mineretro_unload_core(nativeInstance);
            nativeApi.mineretro_destroy(nativeInstance);
        } catch (Throwable error) {
            Mineretro.LOGGER.error("Unable to close MineRetro native session {}", sessionId, error);
        } finally {
            nativeInstance = null;
        }
    }

    private static boolean holdsRemoteController(ServerPlayer player) {
        return player.getMainHandItem().getItem() instanceof ArcadeRemoteItem
                || player.getOffhandItem().getItem() instanceof ArcadeRemoteItem;
    }

    private void runFrame() {
        emulatorThread = Thread.currentThread();
        if (!running || nativeInstance == null) {
            return;
        }
        try {
            nativeApi.mineretro_run(nativeInstance);
            if (nativeApi.mineretro_should_shutdown(nativeInstance) != 0) {
                manager.remove(this);
                return;
            }
            byte[] audio;
            synchronized (audioLock) {
                audio = audioBuffer.toByteArray();
                audioBuffer.reset();
            }
            if (audio.length > 0) {
                broadcastAudio(new AudioPacket(sessionId, audio));
            }
            long now = System.nanoTime();
            if (now - lastSaveNanos >= 5_000_000_000L) {
                nativeApi.mineretro_save(nativeInstance);
                lastSaveNanos = now;
            }
        } catch (RuntimeException error) {
            Mineretro.LOGGER.error("MineRetro session {} stopped during emulation", sessionId, error);
            running = false;
            broadcast(new SessionClosedPacket(sessionId, "MineRetro runtime error: " + error.getMessage()));
            manager.remove(this);
        }
    }

    private void onVideo(Pointer data, int width, int height, long pitch) {
        if (!running || data == null) {
            return;
        }
        byte[] rgba = VideoFrameConverter.toRgba(data, width, height, Math.toIntExact(pitch), nativeApi.mineretro_get_pixel_format(nativeInstance));
        broadcastVideo(new VideoFramePacket(sessionId, machinePos, frameSequence++, width, height, rgba));
    }

    private void onAudioSample(short left, short right) {
        synchronized (audioLock) {
            audioBuffer.write(left & 0xFF);
            audioBuffer.write((left >>> 8) & 0xFF);
            audioBuffer.write(right & 0xFF);
            audioBuffer.write((right >>> 8) & 0xFF);
        }
    }

    private long onAudioBatch(Pointer data, long frames) {
        if (data == null || frames <= 0) {
            return 0;
        }
        int byteCount = Math.toIntExact(Math.multiplyExact(frames, 4L));
        byte[] bytes = data.getByteArray(0, byteCount);
        synchronized (audioLock) {
            audioBuffer.writeBytes(bytes);
        }
        return frames;
    }

    private short onInputState(int port, int device, int index, int id) {
        if (index != 0) return 0;
        if (device == MineretroNative.RETRO_DEVICE_KEYBOARD) {
            return (short) (id == coinKey && System.nanoTime() < coinPulseUntilNanos ? 1 : 0);
        }
        if (device == MineretroNative.RETRO_DEVICE_JOYPAD) {
            if (id == coinButton && System.nanoTime() < coinPulseUntilNanos) {
                return 1;
            }
            if (id == MineretroNative.RETRO_DEVICE_ID_JOYPAD_MASK) {
                return (short) inputMasks.getOrDefault(port, 0).intValue();
            }
            if (id < 0 || id > 30) return 0;
            return (short) ((inputMasks.getOrDefault(port, 0) & (1 << id)) != 0 ? 1 : 0);
        }
        if (device != MineretroNative.RETRO_DEVICE_MOUSE) return 0;
        MouseSnapshot mouse = polledMouseInputs.getOrDefault(port, MouseSnapshot.EMPTY);
        return switch (id) {
            case MineretroNative.RETRO_DEVICE_ID_MOUSE_X -> mouse.deltaX();
            case MineretroNative.RETRO_DEVICE_ID_MOUSE_Y -> mouse.deltaY();
            case MineretroNative.RETRO_DEVICE_ID_MOUSE_LEFT -> mouse.button(0);
            case MineretroNative.RETRO_DEVICE_ID_MOUSE_RIGHT -> mouse.button(1);
            case MineretroNative.RETRO_DEVICE_ID_MOUSE_MIDDLE -> mouse.button(2);
            case MineretroNative.RETRO_DEVICE_ID_MOUSE_BUTTON_4 -> mouse.button(3);
            case MineretroNative.RETRO_DEVICE_ID_MOUSE_BUTTON_5 -> mouse.button(4);
            case MineretroNative.RETRO_DEVICE_ID_MOUSE_WHEELUP -> (short) (mouse.wheel() > 0 ? 1 : 0);
            case MineretroNative.RETRO_DEVICE_ID_MOUSE_WHEELDOWN -> (short) (mouse.wheel() < 0 ? 1 : 0);
            default -> 0;
        };
    }

    private void pollInputs() {
        for (Map.Entry<Integer, MouseInput> entry : mouseInputs.entrySet()) {
            polledMouseInputs.put(entry.getKey(), entry.getValue().consume());
        }
    }

    private void setControllerDevice(int port, int device) {
        executor.execute(() -> {
            if (nativeInstance != null && running) {
                nativeApi.mineretro_set_controller_device(nativeInstance, port, device);
            }
        });
    }

    private int nextPort() {
        for (int port = 0; port < playerCount; port++) {
            boolean used = false;
            for (Controller controller : controllers.values()) {
                if (controller.port() == port) {
                    used = true;
                    break;
                }
            }
            if (!used) {
                return port;
            }
        }
        return -1;
    }

    private int activeControllerCount() {
        int count = 0;
        for (Controller controller : controllers.values()) if (controller.port() >= 0) count++;
        return count;
    }

    private void broadcast(Object packet) {
        for (Controller controller : controllers.values()) {
            if (packet instanceof VideoFramePacket video) {
                MineretroNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(controller::player), video);
            } else if (packet instanceof AudioPacket audio) {
                MineretroNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(controller::player), audio);
            } else if (packet instanceof SessionClosedPacket closed) {
                MineretroNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(controller::player), closed);
            }
        }
    }

    private void broadcastVideo(VideoFramePacket packet) {
        server.execute(() -> {
            Set<UUID> recipients = new HashSet<>();
            for (Controller controller : controllers.values()) {
                recipients.add(controller.player().getUUID());
                MineretroNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(controller::player), packet);
            }
            Set<UUID> nearbyPlayers = new HashSet<>();
            double x = machinePos.getX() + 0.5D;
            double y = machinePos.getY() + 0.5D;
            double z = machinePos.getZ() + 0.5D;
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(x, y, z) > SCREEN_VIEW_DISTANCE_SQUARED || !recipients.add(player.getUUID())) {
                    continue;
                }
                nearbyPlayers.add(player.getUUID());
                if (screenViewers.add(player.getUUID())) {
                    MineretroNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), new MachineScreenPacket(sessionId, machinePos, avInfo.timing.sample_rate));
                }
                MineretroNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
            }
            screenViewers.retainAll(nearbyPlayers);
        });
    }

    private void broadcastSessionClosed() {
        Set<UUID> recipients = new HashSet<>(screenViewers);
        for (Controller controller : controllers.values()) {
            recipients.add(controller.player().getUUID());
        }
        server.execute(() -> {
            double x = machinePos.getX() + 0.5D;
            double y = machinePos.getY() + 0.5D;
            double z = machinePos.getZ() + 0.5D;
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(x, y, z) <= SCREEN_VIEW_DISTANCE_SQUARED) {
                    recipients.add(player.getUUID());
                }
            }
            for (UUID recipient : recipients) {
                ServerPlayer player = server.getPlayerList().getPlayer(recipient);
                if (player != null) {
                    MineretroNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                            new SessionClosedPacket(sessionId, "The game session ended"));
                }
            }
            screenViewers.clear();
        });
    }

    private void broadcastAudio(AudioPacket packet) {
        server.execute(() -> {
            Set<UUID> recipients = new HashSet<>();
            for (Controller controller : controllers.values()) {
                recipients.add(controller.player().getUUID());
                MineretroNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(controller::player), packet);
            }
            double x = machinePos.getX() + 0.5D;
            double y = machinePos.getY() + 0.5D;
            double z = machinePos.getZ() + 0.5D;
            for (ServerPlayer player : level.players()) {
                if (player.distanceToSqr(x, y, z) <= SCREEN_VIEW_DISTANCE_SQUARED && recipients.add(player.getUUID())) {
                    MineretroNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player), packet);
                }
            }
        });
    }

    private static final class Controller {
        private final ServerPlayer player;
        private final int port;
        private volatile boolean requiresRemoteController;

        private Controller(ServerPlayer player, int port, boolean requiresRemoteController) {
            this.player = player;
            this.port = port;
            this.requiresRemoteController = requiresRemoteController;
        }

        private ServerPlayer player() { return player; }

        private int port() { return port; }

        private boolean requiresRemoteController() { return requiresRemoteController; }

        private void setRemoteControl(boolean requiresRemoteController) { this.requiresRemoteController = requiresRemoteController; }
    }

    private record MouseSnapshot(short deltaX, short deltaY, short wheel, int buttons) {
        private static final MouseSnapshot EMPTY = new MouseSnapshot((short) 0, (short) 0, (short) 0, 0);

        private short button(int index) { return (short) ((buttons & (1 << index)) != 0 ? 1 : 0); }
    }

    private static final class MouseInput {
        private int deltaX;
        private int deltaY;
        private int wheel;
        private int buttons;

        synchronized void update(short mouseDeltaX, short mouseDeltaY, short mouseWheel, int mouseButtons) {
            deltaX = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, deltaX + mouseDeltaX));
            deltaY = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, deltaY + mouseDeltaY));
            wheel = Math.max(Short.MIN_VALUE, Math.min(Short.MAX_VALUE, wheel + mouseWheel));
            buttons = mouseButtons;
        }

        synchronized MouseSnapshot consume() {
            MouseSnapshot snapshot = new MouseSnapshot((short) deltaX, (short) deltaY, (short) wheel, buttons);
            deltaX = 0;
            deltaY = 0;
            wheel = 0;
            return snapshot;
        }
    }
}
