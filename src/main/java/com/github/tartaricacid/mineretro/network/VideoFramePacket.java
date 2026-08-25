package com.github.tartaricacid.mineretro.network;

import com.github.tartaricacid.mineretro.client.network.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record VideoFramePacket(long sessionId, BlockPos machinePos, int sequence, int width, int height, byte[] rgba) {
    public static void encode(VideoFramePacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.sessionId);
        buffer.writeBlockPos(packet.machinePos);
        buffer.writeInt(packet.sequence);
        buffer.writeInt(packet.width);
        buffer.writeInt(packet.height);
        buffer.writeByteArray(packet.rgba);
    }

    public static VideoFramePacket decode(FriendlyByteBuf buffer) {
        return new VideoFramePacket(buffer.readLong(), buffer.readBlockPos(), buffer.readInt(), buffer.readInt(), buffer.readInt(), buffer.readByteArray(16 * 1024 * 1024));
    }

    public static void handle(VideoFramePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandlers.frame(packet)));
        context.setPacketHandled(true);
    }
}
