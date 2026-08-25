package com.github.tartaricacid.mineretro.common.registry;

import com.github.tartaricacid.mineretro.Mineretro;
import com.github.tartaricacid.mineretro.common.menu.ArcadeMachineMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModMenus {
    public static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(ForgeRegistries.MENU_TYPES, Mineretro.MOD_ID);
    public static final RegistryObject<MenuType<ArcadeMachineMenu>> ARCADE_MACHINE = MENUS.register("arcade_machine",
            () -> IForgeMenuType.create(ArcadeMachineMenu::fromNetwork));

    private ModMenus() {
    }
}
