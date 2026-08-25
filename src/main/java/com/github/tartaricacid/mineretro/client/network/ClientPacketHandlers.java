package com.github.tartaricacid.mineretro.client.network;

import com.github.tartaricacid.mineretro.client.screen.RemoteGameScreen;
import com.github.tartaricacid.mineretro.client.render.ArcadeMachineFrameCache;
import com.github.tartaricacid.mineretro.client.audio.ArcadeMachineAudioManager;
import com.github.tartaricacid.mineretro.client.RemoteController;
import com.github.tartaricacid.mineretro.network.AudioPacket;
import com.github.tartaricacid.mineretro.network.OpenGamePacket;
import com.github.tartaricacid.mineretro.network.MachineScreenPacket;
import com.github.tartaricacid.mineretro.network.SessionClosedPacket;
import com.github.tartaricacid.mineretro.network.VideoFramePacket;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;

public final class ClientPacketHandlers {
    private static RemoteGameScreen currentScreen;

    private ClientPacketHandlers() {
    }

    public static void open(OpenGamePacket packet) {
        Minecraft minecraft = Minecraft.getInstance();
        ArcadeMachineFrameCache.open(packet);
        ArcadeMachineAudioManager.open(packet.sessionId(), packet.sampleRate(), packet.machinePos());
        if (!packet.openScreen()) {
            RemoteController.activate(packet.sessionId());
            return;
        }
        if (currentScreen != null) {
            currentScreen.closeWithoutNetworkMessage();
        }
        currentScreen = new RemoteGameScreen(packet);
        minecraft.setScreen(currentScreen);
    }

    public static void frame(VideoFramePacket packet) {
        ArcadeMachineFrameCache.bind(packet.machinePos(), packet.sessionId());
        ArcadeMachineFrameCache.accept(packet);
        if (currentScreen != null) {
            currentScreen.acceptFrame(packet);
        }
    }

    public static void machineScreen(MachineScreenPacket packet) {
        ArcadeMachineFrameCache.bind(packet.machinePos(), packet.sessionId());
        ArcadeMachineAudioManager.open(packet.sessionId(), packet.sampleRate(), packet.machinePos());
    }

    public static void audio(AudioPacket packet) {
        ArcadeMachineAudioManager.accept(packet);
    }

    public static void closed(SessionClosedPacket packet) {
        ArcadeMachineAudioManager.close(packet.sessionId());
        ArcadeMachineFrameCache.close(packet.sessionId());
        RemoteController.clear(packet.sessionId());
        if (currentScreen != null && currentScreen.sessionId() == packet.sessionId()) {
            currentScreen.closeWithoutNetworkMessage();
            Minecraft.getInstance().setScreen(null);
            currentScreen = null;
        }
        if (Minecraft.getInstance().player != null) {
            Minecraft.getInstance().player.sendSystemMessage(Component.literal(packet.reason()));
        }
    }

    public static void clear(RemoteGameScreen screen) {
        if (currentScreen == screen) {
            currentScreen = null;
        }
    }
}
