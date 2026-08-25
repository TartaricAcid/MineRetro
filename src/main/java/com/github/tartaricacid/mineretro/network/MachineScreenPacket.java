package com.github.tartaricacid.mineretro.network;

import com.github.tartaricacid.mineretro.client.network.ClientPacketHandlers;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record MachineScreenPacket(long sessionId, BlockPos machinePos, double sampleRate) {
    public static void encode(MachineScreenPacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.sessionId);
        buffer.writeBlockPos(packet.machinePos);
        buffer.writeDouble(packet.sampleRate);
    }

    public static MachineScreenPacket decode(FriendlyByteBuf buffer) {
        return new MachineScreenPacket(buffer.readLong(), buffer.readBlockPos(), buffer.readDouble());
    }

    public static void handle(MachineScreenPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandlers.machineScreen(packet)));
        context.setPacketHandled(true);
    }
}
