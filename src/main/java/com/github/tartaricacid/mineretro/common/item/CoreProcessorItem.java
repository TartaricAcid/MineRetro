package com.github.tartaricacid.mineretro.common.item;

import com.github.tartaricacid.mineretro.common.registry.ModItems;
import com.github.tartaricacid.mineretro.config.GameCatalog;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

public class CoreProcessorItem extends Item {
    public static final String CORE_ID_TAG = "CoreId";

    public CoreProcessorItem(Properties properties) {
        super(properties);
    }

    public static Optional<String> coreId(ItemStack stack) {
        if (!(stack.getItem() instanceof CoreProcessorItem) || !stack.hasTag()) {
            return Optional.empty();
        }
        String id = stack.getTag().getString(CORE_ID_TAG);
        return id.isBlank() ? Optional.empty() : Optional.of(id);
    }

    public static ItemStack create(String coreId) {
        ItemStack stack = new ItemStack(ModItems.CORE_PROCESSOR.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(CORE_ID_TAG, coreId);
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        coreId(stack).ifPresent(id -> tooltip.add(Component.translatable("item.mineretro.core_processor.core", id)));
    }
}
