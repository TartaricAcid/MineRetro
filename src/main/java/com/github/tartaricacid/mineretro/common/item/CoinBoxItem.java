package com.github.tartaricacid.mineretro.common.item;

import com.github.tartaricacid.mineretro.common.registry.ModItems;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

public class CoinBoxItem extends Item {
    public static final String COIN_COUNT_TAG = "CoinCount";
    public static final String PENDING_COIN_COUNT_TAG = "PendingCoinCount";
    private static final int MAX_COIN_COUNT = 4_096;

    public CoinBoxItem(Properties properties) {
        super(properties);
    }

    public static int coinCount(ItemStack stack) {
        return stack.getItem() instanceof CoinBoxItem && stack.hasTag()
                ? Math.max(0, stack.getTag().getInt(COIN_COUNT_TAG)) : 0;
    }

    public static boolean deposit(ItemStack stack) {
        if (!(stack.getItem() instanceof CoinBoxItem) || coinCount(stack) >= MAX_COIN_COUNT) {
            return false;
        }
        stack.getOrCreateTag().putInt(COIN_COUNT_TAG, coinCount(stack) + 1);
        stack.getOrCreateTag().putInt(PENDING_COIN_COUNT_TAG, pendingCoinCount(stack) + 1);
        return true;
    }

    public static int takePendingCoins(ItemStack stack) {
        if (!(stack.getItem() instanceof CoinBoxItem)) {
            return 0;
        }
        int count = pendingCoinCount(stack);
        stack.getOrCreateTag().putInt(PENDING_COIN_COUNT_TAG, 0);
        return count;
    }

    private static int pendingCoinCount(ItemStack stack) {
        return stack.hasTag() ? Math.max(0, stack.getTag().getInt(PENDING_COIN_COUNT_TAG)) : 0;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!player.isShiftKeyDown()) {
            player.displayClientMessage(Component.translatable("message.mineretro.coin_box.balance", coinCount(stack)), true);
            return InteractionResultHolder.consume(stack);
        }
        int coins = coinCount(stack);
        stack.getOrCreateTag().putInt(COIN_COUNT_TAG, 0);
        stack.getOrCreateTag().putInt(PENDING_COIN_COUNT_TAG, 0);
        while (coins > 0) {
            int amount = Math.min(coins, ModItems.ARCADE_COIN.get().getMaxStackSize());
            ItemStack returned = new ItemStack(ModItems.ARCADE_COIN.get(), amount);
            if (!player.addItem(returned)) {
                player.drop(returned, false);
            }
            coins -= amount;
        }
        player.displayClientMessage(Component.translatable("message.mineretro.coin_box.emptied"), true);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.mineretro.coin_box.balance", coinCount(stack)));
    }
}
