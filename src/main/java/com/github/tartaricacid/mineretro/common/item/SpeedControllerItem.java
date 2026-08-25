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
import java.util.Locale;

public class SpeedControllerItem extends Item {
    public static final String SPEED_TAG = "SimulationSpeed";
    private static final float MIN_SPEED = 0.25F;
    private static final float MAX_SPEED = 4.0F;
    private static final float SPEED_STEP = 0.25F;

    public SpeedControllerItem(Properties properties) {
        super(properties);
    }

    public static ItemStack create() {
        return new ItemStack(ModItems.SPEED_CONTROLLER.get());
    }

    public static float simulationSpeed(ItemStack stack) {
        if (!(stack.getItem() instanceof SpeedControllerItem) || !stack.hasTag()) {
            return 1.0F;
        }
        return clamp(stack.getTag().getFloat(SPEED_TAG));
    }

    private static float clamp(float speed) {
        if (speed <= 0.0F) {
            return 1.0F;
        }
        return Math.max(MIN_SPEED, Math.min(MAX_SPEED, Math.round(speed / SPEED_STEP) * SPEED_STEP));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        float speed = simulationSpeed(stack) + (player.isShiftKeyDown() ? -SPEED_STEP : SPEED_STEP);
        speed = speed > MAX_SPEED ? MIN_SPEED : speed < MIN_SPEED ? MAX_SPEED : speed;
        stack.getOrCreateTag().putFloat(SPEED_TAG, speed);
        player.displayClientMessage(Component.translatable("message.mineretro.speed_controller.adjusted", format(speed)), true);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.mineretro.speed_controller.speed", format(simulationSpeed(stack))));
    }

    private static String format(float speed) {
        return String.format(Locale.ROOT, "%.2fx", speed);
    }
}
