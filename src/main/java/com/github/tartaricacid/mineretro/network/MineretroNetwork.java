package com.github.tartaricacid.mineretro.network;

import com.github.tartaricacid.mineretro.Mineretro;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public final class MineretroNetwork {
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Mineretro.MOD_ID, "main"),
            () -> "8",
            "8"::equals,
            "8"::equals);

    private static int messageId;
    private static boolean registered;

    private MineretroNetwork() {
    }

    public static synchronized void register() {
        if (registered) {
            return;
        }
        CHANNEL.registerMessage(messageId++, OpenGamePacket.class, OpenGamePacket::encode, OpenGamePacket::decode, OpenGamePacket::handle);
        CHANNEL.registerMessage(messageId++, VideoFramePacket.class, VideoFramePacket::encode, VideoFramePacket::decode, VideoFramePacket::handle);
        CHANNEL.registerMessage(messageId++, MachineScreenPacket.class, MachineScreenPacket::encode, MachineScreenPacket::decode, MachineScreenPacket::handle);
        CHANNEL.registerMessage(messageId++, AudioPacket.class, AudioPacket::encode, AudioPacket::decode, AudioPacket::handle);
        CHANNEL.registerMessage(messageId++, InputPacket.class, InputPacket::encode, InputPacket::decode, InputPacket::handle);
        CHANNEL.registerMessage(messageId++, LeaveGamePacket.class, LeaveGamePacket::encode, LeaveGamePacket::decode, LeaveGamePacket::handle);
        CHANNEL.registerMessage(messageId++, SessionClosedPacket.class, SessionClosedPacket::encode, SessionClosedPacket::decode, SessionClosedPacket::handle);
        registered = true;
    }
}
