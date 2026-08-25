package com.github.tartaricacid.mineretro.network;

import com.github.tartaricacid.mineretro.client.network.ClientPacketHandlers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;
import java.util.ArrayList;
import java.util.List;

public record OpenGamePacket(long sessionId, BlockPos machinePos, int playerPort, int playerCount,
                             int width, int height, float aspectRatio, double fps, double sampleRate,
                             int pixelFormat, int rotation, List<ScreenShaderPacket> screenShaders, String title, boolean openScreen) {
    public static void encode(OpenGamePacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.sessionId);
        buffer.writeBlockPos(packet.machinePos);
        buffer.writeInt(packet.playerPort);
        buffer.writeInt(packet.playerCount);
        buffer.writeInt(packet.width);
        buffer.writeInt(packet.height);
        buffer.writeFloat(packet.aspectRatio);
        buffer.writeDouble(packet.fps);
        buffer.writeDouble(packet.sampleRate);
        buffer.writeInt(packet.pixelFormat);
        buffer.writeInt(packet.rotation);
        buffer.writeVarInt(packet.screenShaders.size());
        for (ScreenShaderPacket shader : packet.screenShaders) ScreenShaderPacket.encode(shader, buffer);
        buffer.writeUtf(packet.title, 512);
        buffer.writeBoolean(packet.openScreen);
    }

    public static OpenGamePacket decode(FriendlyByteBuf buffer) {
        long sessionId = buffer.readLong();
        BlockPos machinePos = buffer.readBlockPos();
        int playerPort = buffer.readInt();
        int playerCount = buffer.readInt();
        int width = buffer.readInt();
        int height = buffer.readInt();
        float aspectRatio = buffer.readFloat();
        double fps = buffer.readDouble();
        double sampleRate = buffer.readDouble();
        int pixelFormat = buffer.readInt();
        int rotation = buffer.readInt();
        int shaderCount = Math.min(buffer.readVarInt(), 8);
        List<ScreenShaderPacket> shaders = new ArrayList<>(shaderCount);
        for (int index = 0; index < shaderCount; index++) shaders.add(ScreenShaderPacket.decode(buffer));
        String title = buffer.readUtf(512);
        boolean openScreen = buffer.readBoolean();
        return new OpenGamePacket(sessionId, machinePos, playerPort, playerCount, width, height, aspectRatio, fps, sampleRate,
                pixelFormat, rotation, shaders, title, openScreen);
    }

    public static void handle(OpenGamePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandlers.open(packet)));
        context.setPacketHandled(true);
    }
}
