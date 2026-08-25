package com.github.tartaricacid.mineretro.network;

import net.minecraft.network.FriendlyByteBuf;

public record ScreenShaderPacket(String id, String fragment) {
    private static final int MAX_SOURCE_LENGTH = 65_536;

    public static void encode(ScreenShaderPacket shader, FriendlyByteBuf buffer) {
        buffer.writeUtf(shader.id, 128);
        buffer.writeUtf(shader.fragment, MAX_SOURCE_LENGTH);
    }

    public static ScreenShaderPacket decode(FriendlyByteBuf buffer) {
        return new ScreenShaderPacket(buffer.readUtf(128), buffer.readUtf(MAX_SOURCE_LENGTH));
    }
}
