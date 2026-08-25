package com.github.tartaricacid.mineretro.network;

import com.github.tartaricacid.mineretro.server.ServerEmulatorManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record InputPacket(long sessionId, int buttons, short mouseDeltaX, short mouseDeltaY, short mouseWheel, int mouseButtons) {
    public static void encode(InputPacket packet, FriendlyByteBuf buffer) {
        buffer.writeLong(packet.sessionId);
        buffer.writeInt(packet.buttons);
        buffer.writeShort(packet.mouseDeltaX);
        buffer.writeShort(packet.mouseDeltaY);
        buffer.writeShort(packet.mouseWheel);
        buffer.writeInt(packet.mouseButtons);
    }

    public static InputPacket decode(FriendlyByteBuf buffer) {
        return new InputPacket(buffer.readLong(), buffer.readInt(), buffer.readShort(), buffer.readShort(), buffer.readShort(), buffer.readInt());
    }

    public static void handle(InputPacket packet, Supplier<NetworkEvent.Context> supplier) {
        NetworkEvent.Context context = supplier.get();
        ServerPlayer player = context.getSender();
        if (player != null) {
            context.enqueueWork(() -> ServerEmulatorManager.INSTANCE.updateInput(player, packet.sessionId(), packet.buttons(),
                    packet.mouseDeltaX(), packet.mouseDeltaY(), packet.mouseWheel(), packet.mouseButtons()));
        }
        context.setPacketHandled(true);
    }
}
