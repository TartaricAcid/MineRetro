package com.github.tartaricacid.mineretro.common.item;

import com.github.tartaricacid.mineretro.common.world.ArcadeMachineBlockEntity;
import com.github.tartaricacid.mineretro.server.ServerEmulatorManager;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

public final class ArcadeRemoteItem extends Item {
    public ArcadeRemoteItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (context.getLevel().isClientSide) {
            return InteractionResult.SUCCESS;
        }
        if (context.getPlayer() instanceof ServerPlayer player
                && context.getLevel() instanceof ServerLevel level
                && level.getBlockEntity(context.getClickedPos()) instanceof ArcadeMachineBlockEntity machine) {
            ServerEmulatorManager.INSTANCE.join(player, level, context.getClickedPos(), machine, false);
            player.getCooldowns().addCooldown(this, 4);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }
}
