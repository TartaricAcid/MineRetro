package com.github.tartaricacid.mineretro.common.item;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public class ScreenEffectItem extends Item {
    private final String shaderId;
    public static final String SHADER_ID_TAG = "ShaderId";

    public ScreenEffectItem(String shaderId, Properties properties) {
        super(properties);
        this.shaderId = shaderId;
    }

    public String shaderId() {
        return shaderId;
    }

    public static String shaderId(ItemStack stack) {
        if (!(stack.getItem() instanceof ScreenEffectItem item)) return "";
        return stack.hasTag() && stack.getTag().contains(SHADER_ID_TAG) ? stack.getTag().getString(SHADER_ID_TAG) : item.shaderId;
    }

    public static ItemStack create(ScreenEffectItem item, String shaderId) {
        ItemStack stack = new ItemStack(item);
        stack.getOrCreateTag().putString(SHADER_ID_TAG, shaderId);
        return stack;
    }
}
