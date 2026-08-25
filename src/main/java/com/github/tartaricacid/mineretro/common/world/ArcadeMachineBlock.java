package com.github.tartaricacid.mineretro.common.world;

import com.github.tartaricacid.mineretro.common.item.GameCartridgeItem;
import com.github.tartaricacid.mineretro.common.item.CoreProcessorItem;
import com.github.tartaricacid.mineretro.common.item.SpeedControllerItem;
import com.github.tartaricacid.mineretro.common.item.ArcadeCoinItem;
import com.github.tartaricacid.mineretro.common.item.CoinBoxItem;
import com.github.tartaricacid.mineretro.common.menu.ArcadeMachineMenu;
import com.github.tartaricacid.mineretro.config.GameCatalog;
import com.github.tartaricacid.mineretro.server.ServerEmulatorManager;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.network.NetworkHooks;

public class ArcadeMachineBlock extends BaseEntityBlock {
    public static final net.minecraft.world.level.block.state.properties.DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;

    public ArcadeMachineBlock() {
        super(BlockBehaviour.Properties.of().strength(3.5F).sound(SoundType.METAL).noOcclusion());
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ArcadeMachineBlockEntity(pos, state);
    }

    @Override
    public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        BlockEntity blockEntity = level.getBlockEntity(pos);
        if (!(blockEntity instanceof ArcadeMachineBlockEntity machine) || !(level instanceof net.minecraft.server.level.ServerLevel serverLevel)) {
            return InteractionResult.PASS;
        }

        ItemStack held = player.getItemInHand(hand);
        if (player.isShiftKeyDown() && held.isEmpty() && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            NetworkHooks.openScreen(serverPlayer, new net.minecraft.world.SimpleMenuProvider(
                    (containerId, inventory, ignored) -> new ArcadeMachineMenu(containerId, inventory, machine),
                    Component.translatable("screen.mineretro.arcade_machine_storage")), buffer -> buffer.writeBlockPos(pos));
            return InteractionResult.CONSUME;
        }
        if (held.getItem() instanceof CoreProcessorItem) {
            if (CoreProcessorItem.coreId(held).isEmpty() || GameCatalog.core(CoreProcessorItem.coreId(held).get()) == null) {
                player.sendSystemMessage(Component.literal("Unknown MineRetro core"));
                return InteractionResult.FAIL;
            }
            if (!machine.setProcessor(held)) {
                player.sendSystemMessage(Component.literal("A processor is already installed"));
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) held.shrink(1);
            player.sendSystemMessage(Component.literal("Processor installed"));
            return InteractionResult.CONSUME;
        }
        if (held.getItem() instanceof com.github.tartaricacid.mineretro.common.item.ScreenEffectItem) {
            if (!machine.installScreenComponent(held)) {
                player.displayClientMessage(Component.translatable("message.mineretro.screen_component_limit"), true);
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            player.displayClientMessage(Component.translatable("message.mineretro.screen_component_installed"), true);
            return InteractionResult.CONSUME;
        }
        if (held.getItem() instanceof SpeedControllerItem) {
            if (!machine.installSpeedController(held)) {
                player.sendSystemMessage(Component.literal("A speed controller is already installed"));
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            player.displayClientMessage(Component.literal("Simulation speed set to " + machine.simulationSpeed() + "x"), true);
            return InteractionResult.CONSUME;
        }
        if (held.getItem() instanceof CoinBoxItem) {
            if (!machine.installCoinBox(held)) {
                player.sendSystemMessage(Component.literal("A coin box is already installed"));
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            player.displayClientMessage(Component.translatable("message.mineretro.coin_box.installed"), true);
            return InteractionResult.CONSUME;
        }
        if (held.getItem() instanceof ArcadeCoinItem) {
            var game = GameCatalog.game(machine.gameId().orElse(""));
            if (game == null || !game.supportsCoinInput()) {
                player.displayClientMessage(Component.translatable("message.mineretro.coin.unsupported"), true);
                return InteractionResult.FAIL;
            }
            if (!machine.depositCoin()) {
                player.displayClientMessage(Component.translatable("message.mineretro.coin_box.unavailable"), true);
                return InteractionResult.FAIL;
            }
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            ServerEmulatorManager.INSTANCE.deliverPendingCoins(serverLevel, pos, machine);
            player.displayClientMessage(Component.translatable("message.mineretro.coin.inserted"), true);
            return InteractionResult.CONSUME;
        }

        if (!machine.hasCartridge()) {
            var gameId = GameCartridgeItem.gameId(held);
            if (gameId.isEmpty()) {
                if (held.getItem() instanceof GameCartridgeItem) {
                    player.sendSystemMessage(Component.literal("This cartridge has no game definition"));
                    return InteractionResult.FAIL;
                }
                return InteractionResult.PASS;
            }
            if (GameCatalog.game(gameId.get()) == null) {
                player.displayClientMessage(Component.translatable("message.mineretro.unknown_game", gameId.get()), true);
                return InteractionResult.FAIL;
            }
            machine.setCartridge(held.copyWithCount(1));
            if (!player.getAbilities().instabuild) {
                held.shrink(1);
            }
            player.displayClientMessage(Component.translatable("message.mineretro.cartridge_inserted"), true);
            return InteractionResult.CONSUME;
        }

        if (held.isEmpty() && player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            ServerEmulatorManager.INSTANCE.join(serverPlayer, serverLevel, pos, machine);
            return InteractionResult.CONSUME;
        }
        return InteractionResult.PASS;
    }

    @Override
    public void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean isMoving) {
        if (!state.is(newState.getBlock())) {
            BlockEntity blockEntity = level.getBlockEntity(pos);
            if (blockEntity instanceof ArcadeMachineBlockEntity machine && machine.hasCartridge()) {
                Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), machine.removeCartridge());
            }
            if (blockEntity instanceof ArcadeMachineBlockEntity machine) {
                if (machine.hasProcessor()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), machine.removeProcessor());
                }
                for (ItemStack component : machine.removeAllScreenComponents()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), component);
                }
                ItemStack speedController = machine.removeItemNoUpdate(ArcadeMachineBlockEntity.SPEED_CONTROLLER_SLOT);
                if (!speedController.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), speedController);
                }
                ItemStack coinBox = machine.removeItemNoUpdate(ArcadeMachineBlockEntity.COIN_BOX_SLOT);
                if (!coinBox.isEmpty()) {
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), coinBox);
                }
            }
            if (level instanceof net.minecraft.server.level.ServerLevel serverLevel) {
                ServerEmulatorManager.INSTANCE.stop(serverLevel, pos);
            }
        }
        super.onRemove(state, level, pos, newState, isMoving);
    }
}
