package com.github.tartaricacid.mineretro.server;

import com.github.tartaricacid.mineretro.Mineretro;
import com.github.tartaricacid.mineretro.config.GameCatalog;
import com.github.tartaricacid.mineretro.config.ScreenShaderCatalog;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartingEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Mineretro.MOD_ID)
public final class ServerEvents {
    private ServerEvents() {
    }

    @SubscribeEvent
    public static void onServerStarting(ServerStartingEvent event) {
        GameCatalog.reload();
        ScreenShaderCatalog.reload();
        ServerEmulatorManager.INSTANCE.attach(event.getServer());
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ServerEmulatorManager.INSTANCE.stopAll();
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            ServerEmulatorManager.INSTANCE.leavePlayer(player.getUUID());
        }
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        MineretroCommands.register(event.getDispatcher());
    }
}
