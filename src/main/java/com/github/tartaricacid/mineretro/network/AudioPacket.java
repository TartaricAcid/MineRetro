package com.github.tartaricacid.mineretro.network;

import com.github.tartaricacid.mineretro.client.network.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record AudioPacket(long sessionId, byte[] pcm) {
    public static void encode(AudioPacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.sessionId);
        buffer.writeByteArray(packet.pcm);
    }

    public static AudioPacket decode(FriendlyByteBuf buffer) {
        return new AudioPacket(buffer.readLong(), buffer.readByteArray(1024 * 1024));
    }

    public static void handle(AudioPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandlers.audio(packet)));
        context.setPacketHandled(true);
    }
}
