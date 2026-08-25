package com.github.tartaricacid.mineretro.common.item;

import com.github.tartaricacid.mineretro.config.GameCatalog;
import com.github.tartaricacid.mineretro.server.ServerEmulatorManager;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class HandheldGameMachineItem extends Item {
    public static final String CARTRIDGE_TAG = "Cartridge";
    public static final String PROCESSOR_TAG = "Processor";
    public static final String SCREEN_COMPONENTS_TAG = "ScreenComponents";

    public HandheldGameMachineItem(Properties properties) {
        super(properties);
    }

    public static Optional<String> gameId(ItemStack stack) {
        if (!(stack.getItem() instanceof HandheldGameMachineItem) || !stack.hasTag()
                || !stack.getTag().contains(CARTRIDGE_TAG, CompoundTag.TAG_COMPOUND)) {
            return Optional.empty();
        }
        return GameCartridgeItem.gameId(ItemStack.of(stack.getTag().getCompound(CARTRIDGE_TAG)));
    }

    public static UUID ensureCartridgeId(ItemStack stack) {
        ItemStack cartridge = ItemStack.of(stack.getOrCreateTag().getCompound(CARTRIDGE_TAG));
        UUID id = GameCartridgeItem.ensureCartridgeId(cartridge);
        stack.getOrCreateTag().put(CARTRIDGE_TAG, cartridge.save(new CompoundTag()));
        return id;
    }

    public static void setCartridgeId(ItemStack stack, UUID id) {
        ItemStack cartridge = ItemStack.of(stack.getOrCreateTag().getCompound(CARTRIDGE_TAG));
        cartridge.getOrCreateTag().putUUID(GameCartridgeItem.CARTRIDGE_ID_TAG, id);
        stack.getOrCreateTag().put(CARTRIDGE_TAG, cartridge.save(new CompoundTag()));
    }

    public static List<String> screenShaderIds(ItemStack stack) {
        if (!(stack.getItem() instanceof HandheldGameMachineItem) || !stack.hasTag()) {
            return List.of();
        }
        java.util.ArrayList<String> ids = new java.util.ArrayList<>();
        ListTag components = stack.getTag().getList(SCREEN_COMPONENTS_TAG, CompoundTag.TAG_COMPOUND);
        for (int index = 0; index < components.size(); index++) {
            ItemStack component = ItemStack.of(components.getCompound(index));
            if (!(component.getItem() instanceof ScreenEffectItem effectItem)) {
                continue;
            }
            ids.add(ScreenEffectItem.shaderId(component));
        }
        return ids;
    }

    public static Optional<String> coreId(ItemStack stack) {
        if (!(stack.getItem() instanceof HandheldGameMachineItem) || !stack.hasTag()
                || !stack.getTag().contains(PROCESSOR_TAG, CompoundTag.TAG_COMPOUND)) return Optional.empty();
        return CoreProcessorItem.coreId(ItemStack.of(stack.getTag().getCompound(PROCESSOR_TAG)));
    }

    public static boolean canAssemble(ItemStack base, ItemStack attachment) {
        if (!(base.getItem() instanceof HandheldGameMachineItem)) {
            return false;
        }
        if (attachment.getItem() instanceof GameCartridgeItem) {
            return gameId(base).isEmpty() && GameCartridgeItem.gameId(attachment).isPresent();
        }
        if (attachment.getItem() instanceof CoreProcessorItem) {
            return coreId(base).isEmpty() && CoreProcessorItem.coreId(attachment).isPresent();
        }
        if (!(attachment.getItem() instanceof ScreenEffectItem effectItem)) {
            return false;
        }
        return !screenShaderIds(base).contains(ScreenEffectItem.shaderId(attachment));
    }

    public static ItemStack assemble(ItemStack base, ItemStack attachment) {
        if (!canAssemble(base, attachment)) {
            return ItemStack.EMPTY;
        }
        ItemStack result = base.copyWithCount(1);
        CompoundTag tag = result.getOrCreateTag();
        if (attachment.getItem() instanceof GameCartridgeItem) {
            tag.put(CARTRIDGE_TAG, attachment.save(new CompoundTag()));
        } else if (attachment.getItem() instanceof CoreProcessorItem) {
            tag.put(PROCESSOR_TAG, attachment.save(new CompoundTag()));
        } else {
            ListTag components = tag.getList(SCREEN_COMPONENTS_TAG, CompoundTag.TAG_COMPOUND);
            components.add(attachment.copyWithCount(1).save(new CompoundTag()));
            tag.put(SCREEN_COMPONENTS_TAG, components);
        }
        return result;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, net.minecraft.world.entity.player.Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        Optional<String> gameId = gameId(stack);
        if (gameId.isEmpty()) {
            player.displayClientMessage(Component.translatable("message.mineretro.handheld_missing_cartridge"), true);
            return InteractionResultHolder.fail(stack);
        }
        if (coreId(stack).isEmpty()) {
            player.sendSystemMessage(Component.literal("The handheld has no installed processor"));
            return InteractionResultHolder.fail(stack);
        }
        if (GameCatalog.game(gameId.get()) == null) {
            player.displayClientMessage(Component.translatable("message.mineretro.unknown_game", gameId.get()), true);
            return InteractionResultHolder.fail(stack);
        }
        if (player instanceof ServerPlayer serverPlayer && level instanceof ServerLevel serverLevel) {
            ServerEmulatorManager.INSTANCE.joinHandheld(serverPlayer, serverLevel, stack);
        }
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        gameId(stack).ifPresent(id -> {
            var definition = GameCatalog.game(id);
            tooltip.add(Component.translatable("item.mineretro.game_cartridge.game", definition == null ? id : definition.title));
        });
        coreId(stack).ifPresent(id -> tooltip.add(Component.literal("Processor: " + id)));
        for (String shaderId : screenShaderIds(stack)) {
            tooltip.add(Component.literal("Shader: " + shaderId));
        }
    }
}
