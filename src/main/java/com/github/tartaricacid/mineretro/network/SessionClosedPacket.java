package com.github.tartaricacid.mineretro.network;

import com.github.tartaricacid.mineretro.client.network.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SessionClosedPacket(long sessionId, String reason) {
    public static void encode(SessionClosedPacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.sessionId);
        buffer.writeUtf(packet.reason, 512);
    }

    public static SessionClosedPacket decode(FriendlyByteBuf buffer) {
        return new SessionClosedPacket(buffer.readLong(), buffer.readUtf(512));
    }

    public static void handle(SessionClosedPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandlers.closed(packet)));
        context.setPacketHandled(true);
    }
}
