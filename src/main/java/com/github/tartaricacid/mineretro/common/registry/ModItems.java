package com.github.tartaricacid.mineretro.common.registry;

import com.github.tartaricacid.mineretro.Mineretro;
import com.github.tartaricacid.mineretro.common.item.GameCartridgeItem;
import com.github.tartaricacid.mineretro.common.item.HandheldGameMachineItem;
import com.github.tartaricacid.mineretro.common.item.CoreProcessorItem;
import com.github.tartaricacid.mineretro.common.item.MachineInspectorItem;
import com.github.tartaricacid.mineretro.common.item.ArcadeRemoteItem;
import com.github.tartaricacid.mineretro.common.item.ScreenEffectItem;
import com.github.tartaricacid.mineretro.common.item.SpeedControllerItem;
import com.github.tartaricacid.mineretro.common.item.ArcadeCoinItem;
import com.github.tartaricacid.mineretro.common.item.CoinBoxItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, Mineretro.MOD_ID);
    public static final RegistryObject<Item> ARCADE_MACHINE = ITEMS.register("arcade_machine",
            () -> new BlockItem(ModBlocks.ARCADE_MACHINE.get(), new Item.Properties()));
    public static final RegistryObject<GameCartridgeItem> GAME_CARTRIDGE = ITEMS.register("game_cartridge",
            () -> new GameCartridgeItem(new Item.Properties().stacksTo(16)));
    public static final RegistryObject<HandheldGameMachineItem> HANDHELD_GAME_MACHINE = ITEMS.register("handheld_game_machine",
            () -> new HandheldGameMachineItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<CoreProcessorItem> CORE_PROCESSOR = ITEMS.register("core_processor",
            () -> new CoreProcessorItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<MachineInspectorItem> MACHINE_INSPECTOR = ITEMS.register("machine_inspector",
            () -> new MachineInspectorItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ArcadeRemoteItem> ARCADE_REMOTE = ITEMS.register("arcade_remote",
            () -> new ArcadeRemoteItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<SpeedControllerItem> SPEED_CONTROLLER = ITEMS.register("speed_controller",
            () -> new SpeedControllerItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ArcadeCoinItem> ARCADE_COIN = ITEMS.register("arcade_coin",
            () -> new ArcadeCoinItem(new Item.Properties()));
    public static final RegistryObject<CoinBoxItem> COIN_BOX = ITEMS.register("coin_box",
            () -> new CoinBoxItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<ScreenEffectItem> SCANLINE_SCREEN_COMPONENT = ITEMS.register("scanline_screen_component",
            () -> new ScreenEffectItem("scanlines", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<ScreenEffectItem> CURVED_SCREEN_COMPONENT = ITEMS.register("curved_screen_component",
            () -> new ScreenEffectItem("curved_corners", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<ScreenEffectItem> DOT_MATRIX_SCREEN_COMPONENT = ITEMS.register("dot_matrix_screen_component",
            () -> new ScreenEffectItem("dot_matrix", new Item.Properties().stacksTo(16)));
    public static final RegistryObject<ScreenEffectItem> SHADER_SCREEN_COMPONENT = ITEMS.register("shader_screen_component",
            () -> new ScreenEffectItem("", new Item.Properties().stacksTo(16)));

    private ModItems() {
    }
}
