package com.github.tartaricacid.mineretro.common.registry;

import com.github.tartaricacid.mineretro.Mineretro;
import com.github.tartaricacid.mineretro.common.recipe.HandheldAssemblyRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, Mineretro.MOD_ID);
    public static final RegistryObject<RecipeSerializer<HandheldAssemblyRecipe>> HANDHELD_ASSEMBLY =
            RECIPE_SERIALIZERS.register("handheld_assembly",
                    () -> new net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer<>(HandheldAssemblyRecipe::new));

    private ModRecipeSerializers() {
    }
}
