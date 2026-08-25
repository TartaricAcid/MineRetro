package com.github.tartaricacid.mineretro.client;

import com.github.tartaricacid.mineretro.Mineretro;
import com.github.tartaricacid.mineretro.client.render.ArcadeMachineBlockEntityRenderer;
import com.github.tartaricacid.mineretro.client.screen.ArcadeMachineStorageScreen;
import com.github.tartaricacid.mineretro.common.registry.ModBlockEntities;
import com.github.tartaricacid.mineretro.common.registry.ModMenus;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.EntityRenderersEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;

@Mod.EventBusSubscriber(modid = Mineretro.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientRenderEvents {
    private ClientRenderEvents() {
    }

    @SubscribeEvent
    public static void registerBlockEntityRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModBlockEntities.ARCADE_MACHINE.get(), ArcadeMachineBlockEntityRenderer::new);
    }

    @SubscribeEvent
    public static void registerMenuScreens(FMLClientSetupEvent event) {
        event.enqueueWork(() -> MenuScreens.register(ModMenus.ARCADE_MACHINE.get(), ArcadeMachineStorageScreen::new));
    }
}
