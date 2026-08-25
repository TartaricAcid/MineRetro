package com.github.tartaricacid.mineretro.server;

import com.github.tartaricacid.mineretro.config.GameCatalog;
import com.github.tartaricacid.mineretro.config.GameDefinition;
import com.github.tartaricacid.mineretro.common.item.HandheldGameMachineItem;
import com.github.tartaricacid.mineretro.common.item.CoreProcessorItem;
import com.github.tartaricacid.mineretro.config.GameConfig;
import com.github.tartaricacid.mineretro.config.CoreDefinition;
import com.github.tartaricacid.mineretro.common.world.ArcadeMachineBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

public final class ServerEmulatorManager {
    public static final ServerEmulatorManager INSTANCE = new ServerEmulatorManager();

    private final AtomicLong nextSessionId = new AtomicLong(1);
    private final Map<MachineKey, ServerEmulatorSession> sessions = new ConcurrentHashMap<>();
    private final Map<UUID, ServerEmulatorSession> handheldSessions = new ConcurrentHashMap<>();
    private final Map<Long, ServerEmulatorSession> sessionsById = new ConcurrentHashMap<>();
    private final Map<UUID, ServerEmulatorSession> sessionsByCartridge = new ConcurrentHashMap<>();
    private volatile MinecraftServer server;

    private ServerEmulatorManager() {
    }

    public void attach(MinecraftServer minecraftServer) {
        server = minecraftServer;
    }

    public synchronized void join(ServerPlayer player, ServerLevel level, BlockPos pos, ArcadeMachineBlockEntity machine) {
        join(player, level, pos, machine, true);
    }

    public synchronized void join(ServerPlayer player, ServerLevel level, BlockPos pos, ArcadeMachineBlockEntity machine, boolean openScreen) {
        String gameId = machine.gameId().orElse("");
        GameDefinition game = GameCatalog.game(gameId);
        if (game == null) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.mineretro.unknown_game", gameId), true);
            return;
        }
        String coreId = machine.coreId().orElse("");
        CoreDefinition core = GameCatalog.core(coreId);
        if (core == null || !game.supportsCore(coreId)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("The installed processor cannot run this cartridge"));
            return;
        }

        MachineKey key = new MachineKey(level.dimension(), pos);
        ServerEmulatorSession session = sessions.get(key);
        if (session == null) {
            UUID cartridgeId = machine.ensureCartridgeId();
            if (sessionsByCartridge.containsKey(cartridgeId)) {
                cartridgeId = UUID.randomUUID();
                machine.setCartridgeId(cartridgeId);
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Duplicate cartridge detected; a new cartridge UUID was assigned"));
            }
            try {
                session = new ServerEmulatorSession(this, nextSessionId.getAndIncrement(), player.server, level, pos, game, core,
                        java.util.List.of(), false, GameConfig.saveDirectory(cartridgeId), cartridgeId, machine.simulationSpeed());
                if (!session.start()) {
                    player.sendSystemMessage(net.minecraft.network.chat.Component.literal(session.failureKey()));
                    session.stop();
                    return;
                }
                sessions.put(key, session);
                sessionsById.put(session.sessionId(), session);
                sessionsByCartridge.put(cartridgeId, session);
                deliverPendingCoins(level, pos, machine);
            } catch (RuntimeException error) {
                player.sendSystemMessage(net.minecraft.network.chat.Component.literal("MineRetro startup error: " + error.getMessage()));
                com.github.tartaricacid.mineretro.Mineretro.LOGGER.error("Unable to create MineRetro session for {}", pos, error);
                return;
            }
        }

        session.join(player, openScreen);
    }

    public synchronized void joinHandheld(ServerPlayer player, ServerLevel level, net.minecraft.world.item.ItemStack handheld) {
        String gameId = HandheldGameMachineItem.gameId(handheld).orElse("");
        GameDefinition game = GameCatalog.game(gameId);
        if (game == null) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.mineretro.unknown_game", gameId), true);
            return;
        }
        String coreId = HandheldGameMachineItem.coreId(handheld).orElse("");
        CoreDefinition core = GameCatalog.core(coreId);
        if (core == null || !game.supportsCore(coreId)) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("The installed processor cannot run this cartridge"));
            return;
        }
        if (handheldSessions.containsKey(player.getUUID())) {
            player.displayClientMessage(net.minecraft.network.chat.Component.translatable("message.mineretro.handheld_already_running"), true);
            return;
        }
        leavePlayer(player.getUUID());

        UUID cartridgeId = HandheldGameMachineItem.ensureCartridgeId(handheld);
        if (sessionsByCartridge.containsKey(cartridgeId)) {
            cartridgeId = UUID.randomUUID();
            HandheldGameMachineItem.setCartridgeId(handheld, cartridgeId);
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal("Duplicate cartridge detected; a new cartridge UUID was assigned"));
        }

        ServerEmulatorSession session = new ServerEmulatorSession(this, nextSessionId.getAndIncrement(), player.server,
                level, player.blockPosition(), game, core, HandheldGameMachineItem.screenShaderIds(handheld), true,
                GameConfig.saveDirectory(cartridgeId), cartridgeId, 1.0F);
        if (!session.start()) {
            player.sendSystemMessage(net.minecraft.network.chat.Component.literal(session.failureKey()));
            session.stop();
            return;
        }
        handheldSessions.put(player.getUUID(), session);
        sessionsById.put(session.sessionId(), session);
        sessionsByCartridge.put(cartridgeId, session);
        if (!session.join(player, true)) {
            handheldSessions.remove(player.getUUID(), session);
            sessionsById.remove(session.sessionId(), session);
            sessionsByCartridge.remove(cartridgeId, session);
            session.stop();
        }
    }

    public void updateInput(ServerPlayer player, long sessionId, int buttons, short mouseDeltaX, short mouseDeltaY, short mouseWheel, int mouseButtons) {
        ServerEmulatorSession session = sessionsById.get(sessionId);
        if (session != null) {
            session.updateInput(player, sessionId, buttons, mouseDeltaX, mouseDeltaY, mouseWheel, mouseButtons);
        }
    }

    public void leave(ServerPlayer player, long sessionId) {
        ServerEmulatorSession session = sessionsById.get(sessionId);
        if (session != null && session.leave(player) && session.shouldStopWhenEmpty()) {
            remove(session);
        }
    }

    public void leavePlayer(UUID playerId) {
        for (ServerEmulatorSession session : sessionsById.values()) {
            if (session.leave(playerId) && session.shouldStopWhenEmpty()) {
                remove(session);
            }
        }
    }

    public void stop(ServerLevel level, BlockPos pos) {
        ServerEmulatorSession session = sessions.remove(new MachineKey(level.dimension(), pos));
        if (session != null) {
            sessionsById.remove(session.sessionId());
            if (session.saveId() != null) sessionsByCartridge.remove(session.saveId(), session);
            session.stop();
        }
    }

    public void deliverPendingCoins(ServerLevel level, BlockPos pos, ArcadeMachineBlockEntity machine) {
        ServerEmulatorSession session = sessions.get(new MachineKey(level.dimension(), pos));
        if (session != null && session.supportsCoinInput()) {
            session.insertCoins(machine.takePendingCoins());
        }
    }

    public void stopAll() {
        for (ServerEmulatorSession session : sessionsById.values()) {
            session.stop();
        }
        sessions.clear();
        handheldSessions.clear();
        sessionsById.clear();
        sessionsByCartridge.clear();
    }

    public MinecraftServer server() {
        return server;
    }

    void remove(ServerEmulatorSession session) {
        sessions.values().removeIf(value -> value == session);
        handheldSessions.values().removeIf(value -> value == session);
        sessionsById.remove(session.sessionId(), session);
        if (session.saveId() != null) sessionsByCartridge.remove(session.saveId(), session);
        session.stop();
    }

    private record MachineKey(ResourceKey<Level> dimension, BlockPos pos) {
    }
}
