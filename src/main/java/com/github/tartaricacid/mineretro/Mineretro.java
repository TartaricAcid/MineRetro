package com.github.tartaricacid.mineretro;

import com.github.tartaricacid.mineretro.config.GameConfig;
import com.github.tartaricacid.mineretro.config.GameCatalog;
import com.github.tartaricacid.mineretro.config.ScreenShaderCatalog;
import com.github.tartaricacid.mineretro.common.registry.ModBlockEntities;
import com.github.tartaricacid.mineretro.common.registry.ModBlocks;
import com.github.tartaricacid.mineretro.common.registry.ModCreativeTabs;
import com.github.tartaricacid.mineretro.common.registry.ModItems;
import com.github.tartaricacid.mineretro.common.registry.ModRecipeSerializers;
import com.github.tartaricacid.mineretro.common.registry.ModMenus;
import com.github.tartaricacid.mineretro.network.MineretroNetwork;
import com.mojang.logging.LogUtils;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.slf4j.Logger;

@Mod(Mineretro.MOD_ID)
public class Mineretro {
    public static final String MOD_ID = "mineretro";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Mineretro() {
        var modEventBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ModRecipeSerializers.RECIPE_SERIALIZERS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenus.MENUS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);
        MineretroNetwork.register();
        GameConfig.init();
        GameCatalog.reload();
        ScreenShaderCatalog.reload();
    }
}
