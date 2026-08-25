package com.github.tartaricacid.mineretro.client.screen;

import com.github.tartaricacid.mineretro.common.menu.ArcadeMachineMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

public final class ArcadeMachineStorageScreen extends AbstractContainerScreen<ArcadeMachineMenu> {
    private static final ResourceLocation BACKGROUND = new ResourceLocation("minecraft", "textures/gui/container/generic_54.png");

    public ArcadeMachineStorageScreen(ArcadeMachineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = 176;
        imageHeight = 150;
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        int machineInventoryHeight = imageHeight - 96;
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, machineInventoryHeight, 256, 256);
        graphics.blit(BACKGROUND, leftPos, topPos + machineInventoryHeight, 0, 126, imageWidth, 96, 256, 256);
    }
}
