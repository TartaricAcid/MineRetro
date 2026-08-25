package com.github.tartaricacid.mineretro.server;

import com.github.tartaricacid.mineretro.common.item.GameCartridgeItem;
import com.github.tartaricacid.mineretro.common.item.CoreProcessorItem;
import com.github.tartaricacid.mineretro.common.item.ScreenEffectItem;
import com.github.tartaricacid.mineretro.common.registry.ModItems;
import com.github.tartaricacid.mineretro.config.GameCatalog;
import com.github.tartaricacid.mineretro.config.ScreenShaderCatalog;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

public final class MineretroCommands {
    private MineretroCommands() {
    }

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("mineretro")
                .then(Commands.literal("reload")
                        .requires(source -> source.hasPermission(2))
                        .executes(context -> {
                            GameCatalog.reload();
                            ScreenShaderCatalog.reload();
                            context.getSource().sendSuccess(() -> Component.literal("MineRetro definitions reloaded"), true);
                            return 1;
                        }))
                .then(Commands.literal("cartridge")
                        .then(Commands.argument("game", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(GameCatalog.gameIds(), builder))
                                .executes(context -> {
                                    String gameId = StringArgumentType.getString(context, "game");
                                    if (GameCatalog.game(gameId) == null) {
                                        context.getSource().sendFailure(Component.literal("Unknown MineRetro game: " + gameId));
                                        return 0;
                                    }
                                    var player = context.getSource().getPlayerOrException();
                                    if (!player.addItem(GameCartridgeItem.create(gameId))) {
                                        player.drop(GameCartridgeItem.create(gameId), false);
                                    }
                                    context.getSource().sendSuccess(() -> Component.literal("Cartridge created: " + gameId), false);
                                    return 1;
                                })))
                .then(Commands.literal("processor")
                        .then(Commands.argument("core", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(GameCatalog.coreIds(), builder))
                                .executes(context -> {
                                    String coreId = StringArgumentType.getString(context, "core");
                                    if (GameCatalog.core(coreId) == null) {
                                        context.getSource().sendFailure(Component.literal("Unknown MineRetro core: " + coreId));
                                        return 0;
                                    }
                                    var player = context.getSource().getPlayerOrException();
                                    ItemStack processor = CoreProcessorItem.create(coreId);
                                    if (!player.addItem(processor)) player.drop(processor, false);
                                    return 1;
                                })))
                .then(Commands.literal("shader")
                        .then(Commands.argument("shader", StringArgumentType.word())
                                .suggests((context, builder) -> SharedSuggestionProvider.suggest(ScreenShaderCatalog.ids(), builder))
                                .executes(context -> {
                                    String shaderId = StringArgumentType.getString(context, "shader");
                                    if (ScreenShaderCatalog.fragment(shaderId) == null) {
                                        context.getSource().sendFailure(Component.literal("Unknown MineRetro shader: " + shaderId));
                                        return 0;
                                    }
                                    var player = context.getSource().getPlayerOrException();
                                    ItemStack component = ScreenEffectItem.create(ModItems.SHADER_SCREEN_COMPONENT.get(), shaderId);
                                    if (!player.addItem(component)) player.drop(component, false);
                                    return 1;
                                }))));
    }
}
