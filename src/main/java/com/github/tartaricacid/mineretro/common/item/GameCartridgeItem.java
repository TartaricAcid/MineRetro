package com.github.tartaricacid.mineretro.common.item;

import com.github.tartaricacid.mineretro.common.registry.ModItems;
import com.github.tartaricacid.mineretro.config.GameCatalog;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public class GameCartridgeItem extends Item {
    public static final String GAME_ID_TAG = "GameId";
    public static final String CARTRIDGE_ID_TAG = "CartridgeId";

    public GameCartridgeItem(Properties properties) {
        super(properties);
    }

    public static Optional<String> gameId(ItemStack stack) {
        if (!(stack.getItem() instanceof GameCartridgeItem) || !stack.hasTag()) {
            return Optional.empty();
        }
        String id = stack.getTag().getString(GAME_ID_TAG);
        return id.isBlank() ? Optional.empty() : Optional.of(id);
    }

    public static Optional<UUID> cartridgeId(ItemStack stack) {
        if (!(stack.getItem() instanceof GameCartridgeItem) || !stack.hasTag()
                || !stack.getTag().hasUUID(CARTRIDGE_ID_TAG)) return Optional.empty();
        return Optional.of(stack.getTag().getUUID(CARTRIDGE_ID_TAG));
    }

    public static UUID ensureCartridgeId(ItemStack stack) {
        UUID id = cartridgeId(stack).orElseGet(UUID::randomUUID);
        stack.getOrCreateTag().putUUID(CARTRIDGE_ID_TAG, id);
        return id;
    }

    public static ItemStack create(String gameId) {
        ItemStack stack = new ItemStack(ModItems.GAME_CARTRIDGE.get());
        CompoundTag tag = stack.getOrCreateTag();
        tag.putString(GAME_ID_TAG, gameId);
        tag.putUUID(CARTRIDGE_ID_TAG, UUID.randomUUID());
        return stack;
    }

    @Override
    public void appendHoverText(ItemStack stack, Level level, List<Component> tooltip, TooltipFlag flag) {
        gameId(stack).ifPresent(id -> {
            var definition = GameCatalog.game(id);
            tooltip.add(Component.translatable("item.mineretro.game_cartridge.game", definition == null ? id : definition.title));
        });
    }
}
