package com.github.tartaricacid.mineretro.common.item;

import com.github.tartaricacid.mineretro.common.world.ArcadeMachineBlockEntity;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public class MachineInspectorItem extends Item {
    public MachineInspectorItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide) return InteractionResult.SUCCESS;
        if (!(context.getLevel().getBlockEntity(context.getClickedPos()) instanceof ArcadeMachineBlockEntity machine)
                || context.getPlayer() == null) return InteractionResult.PASS;
        context.getPlayer().sendSystemMessage(Component.literal("MineRetro components:"));
        context.getPlayer().sendSystemMessage(Component.literal("Cartridge: " + machine.gameId().orElse("-")));
        context.getPlayer().sendSystemMessage(Component.literal("Processor: " + machine.coreId().orElse("-")));
        context.getPlayer().sendSystemMessage(Component.literal("Simulation speed: " + machine.simulationSpeed() + "x"));
        context.getPlayer().sendSystemMessage(Component.literal("Coin box: " + machine.coinCount() + " coin(s)"));
        context.getPlayer().sendSystemMessage(Component.literal("Screen: " + machine.screenComponentSummary()));
        return InteractionResult.CONSUME;
    }
}
