package com.github.tartaricacid.mineretro.common.registry;

import com.github.tartaricacid.mineretro.Mineretro;
import com.github.tartaricacid.mineretro.common.world.ArcadeMachineBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES = DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, Mineretro.MOD_ID);
    public static final RegistryObject<BlockEntityType<ArcadeMachineBlockEntity>> ARCADE_MACHINE = BLOCK_ENTITIES.register("arcade_machine",
            () -> BlockEntityType.Builder.of(ArcadeMachineBlockEntity::new, ModBlocks.ARCADE_MACHINE.get()).build(null));

    private ModBlockEntities() {
    }
}
