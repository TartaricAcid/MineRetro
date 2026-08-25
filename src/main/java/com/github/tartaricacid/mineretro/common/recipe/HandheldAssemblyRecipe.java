package com.github.tartaricacid.mineretro.common.recipe;

import com.github.tartaricacid.mineretro.common.item.GameCartridgeItem;
import com.github.tartaricacid.mineretro.common.item.HandheldGameMachineItem;
import com.github.tartaricacid.mineretro.common.item.CoreProcessorItem;
import com.github.tartaricacid.mineretro.common.item.ScreenEffectItem;
import com.github.tartaricacid.mineretro.common.registry.ModItems;
import com.github.tartaricacid.mineretro.common.registry.ModRecipeSerializers;
import net.minecraft.core.RegistryAccess;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

public class HandheldAssemblyRecipe extends CustomRecipe {
    public HandheldAssemblyRecipe(ResourceLocation id, CraftingBookCategory category) {
        super(id, category);
    }

    @Override
    public boolean matches(CraftingContainer container, Level level) {
        ItemStack base = ItemStack.EMPTY;
        ItemStack attachment = ItemStack.EMPTY;
        for (int index = 0; index < container.getContainerSize(); index++) {
            ItemStack stack = container.getItem(index);
            if (stack.isEmpty()) {
                continue;
            }
            if (stack.getItem() instanceof HandheldGameMachineItem && base.isEmpty()) {
                base = stack;
            } else if ((stack.getItem() instanceof GameCartridgeItem || stack.getItem() instanceof CoreProcessorItem || stack.getItem() instanceof ScreenEffectItem)
                    && attachment.isEmpty()) {
                attachment = stack;
            } else {
                return false;
            }
        }
        return !base.isEmpty() && !attachment.isEmpty() && HandheldGameMachineItem.canAssemble(base, attachment);
    }

    @Override
    public ItemStack assemble(CraftingContainer container, RegistryAccess registryAccess) {
        ItemStack base = ItemStack.EMPTY;
        ItemStack attachment = ItemStack.EMPTY;
        for (int index = 0; index < container.getContainerSize(); index++) {
            ItemStack stack = container.getItem(index);
            if (stack.getItem() instanceof HandheldGameMachineItem) {
                base = stack;
            } else if (stack.getItem() instanceof GameCartridgeItem || stack.getItem() instanceof CoreProcessorItem || stack.getItem() instanceof ScreenEffectItem) {
                attachment = stack;
            }
        }
        return HandheldGameMachineItem.assemble(base, attachment);
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width * height >= 2;
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registryAccess) {
        return new ItemStack(ModItems.HANDHELD_GAME_MACHINE.get());
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.HANDHELD_ASSEMBLY.get();
    }
}
