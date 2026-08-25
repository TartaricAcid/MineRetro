package com.github.tartaricacid.mineretro.common.registry;

import com.github.tartaricacid.mineretro.Mineretro;
import com.github.tartaricacid.mineretro.common.world.ArcadeMachineBlock;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, Mineretro.MOD_ID);
    public static final RegistryObject<Block> ARCADE_MACHINE = BLOCKS.register("arcade_machine", ArcadeMachineBlock::new);

    private ModBlocks() {
    }
}
