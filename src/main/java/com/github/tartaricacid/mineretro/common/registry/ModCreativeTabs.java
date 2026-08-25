package com.github.tartaricacid.mineretro.common.registry;

import com.github.tartaricacid.mineretro.Mineretro;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

public final class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Mineretro.MOD_ID);
    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.mineretro.main"))
            .icon(() -> new ItemStack(ModItems.ARCADE_MACHINE.get()))
            .displayItems((parameters, output) -> {
                output.accept(ModItems.ARCADE_MACHINE.get());
                output.accept(ModItems.HANDHELD_GAME_MACHINE.get());
                output.accept(ModItems.GAME_CARTRIDGE.get());
                output.accept(ModItems.CORE_PROCESSOR.get());
                output.accept(ModItems.MACHINE_INSPECTOR.get());
                output.accept(ModItems.ARCADE_REMOTE.get());
                output.accept(ModItems.SPEED_CONTROLLER.get());
                output.accept(ModItems.ARCADE_COIN.get());
                output.accept(ModItems.COIN_BOX.get());
                output.accept(ModItems.SCANLINE_SCREEN_COMPONENT.get());
                output.accept(ModItems.CURVED_SCREEN_COMPONENT.get());
                output.accept(ModItems.DOT_MATRIX_SCREEN_COMPONENT.get());
            })
            .build());

    private ModCreativeTabs() {
    }
}
