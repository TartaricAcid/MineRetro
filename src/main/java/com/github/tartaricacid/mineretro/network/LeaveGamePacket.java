package com.github.tartaricacid.mineretro.network;

import com.github.tartaricacid.mineretro.server.ServerEmulatorManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record LeaveGamePacket(long sessionId) {
    public static void encode(LeaveGamePacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.sessionId);
    }

    public static LeaveGamePacket decode(FriendlyByteBuf buffer) {
        return new LeaveGamePacket(buffer.readLong());
    }

    public static void handle(LeaveGamePacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            context.enqueueWork(() -> ServerEmulatorManager.INSTANCE.leave(player, packet.sessionId));
        }
        context.setPacketHandled(true);
    }
}
