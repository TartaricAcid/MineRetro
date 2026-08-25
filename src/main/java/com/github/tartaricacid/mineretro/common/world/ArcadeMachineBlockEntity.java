package com.github.tartaricacid.mineretro.common.world;

import com.github.tartaricacid.mineretro.common.item.GameCartridgeItem;
import com.github.tartaricacid.mineretro.common.item.CoreProcessorItem;
import com.github.tartaricacid.mineretro.common.item.ScreenEffectItem;
import com.github.tartaricacid.mineretro.common.item.SpeedControllerItem;
import com.github.tartaricacid.mineretro.common.item.CoinBoxItem;
import com.github.tartaricacid.mineretro.common.registry.ModBlockEntities;
import com.github.tartaricacid.mineretro.server.ServerEmulatorManager;
import net.minecraft.core.NonNullList;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;

import java.util.Optional;
import java.util.UUID;

public class ArcadeMachineBlockEntity extends BlockEntity implements Container {
    public static final int PROCESSOR_SLOT = 0;
    public static final int CARTRIDGE_SLOT = 1;
    public static final int FIRST_SCREEN_SLOT = 2;
    public static final int SCREEN_SLOT_COUNT = 6;
    public static final int SAVE_SLOT = FIRST_SCREEN_SLOT + SCREEN_SLOT_COUNT;
    public static final int SPEED_CONTROLLER_SLOT = SAVE_SLOT + 1;
    public static final int COIN_BOX_SLOT = SPEED_CONTROLLER_SLOT + 1;
    private final NonNullList<ItemStack> inventory = NonNullList.withSize(COIN_BOX_SLOT + 1, ItemStack.EMPTY);

    public ArcadeMachineBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.ARCADE_MACHINE.get(), pos, state);
    }

    public boolean hasCartridge() {
        return !getItem(CARTRIDGE_SLOT).isEmpty();
    }

    public ItemStack cartridge() {
        return getItem(CARTRIDGE_SLOT);
    }

    public Optional<String> gameId() {
        return GameCartridgeItem.gameId(getItem(CARTRIDGE_SLOT));
    }

    public boolean hasProcessor() { return !getItem(PROCESSOR_SLOT).isEmpty(); }

    public Optional<String> coreId() { return CoreProcessorItem.coreId(getItem(PROCESSOR_SLOT)); }

    public boolean setProcessor(ItemStack stack) {
        if (hasProcessor() || CoreProcessorItem.coreId(stack).isEmpty()) return false;
        setItem(PROCESSOR_SLOT, stack.copyWithCount(1));
        notifyChanged();
        return true;
    }

    public ItemStack removeProcessor() {
        return removeItemNoUpdate(PROCESSOR_SLOT);
    }

    public void setCartridge(ItemStack stack) {
        ItemStack cartridge = stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
        if (!cartridge.isEmpty()) GameCartridgeItem.ensureCartridgeId(cartridge);
        setItem(CARTRIDGE_SLOT, cartridge);
        notifyChanged();
    }

    public ItemStack removeCartridge() {
        return removeItemNoUpdate(CARTRIDGE_SLOT);
    }

    public boolean installSpeedController(ItemStack stack) {
        if (!getItem(SPEED_CONTROLLER_SLOT).isEmpty() || !(stack.getItem() instanceof SpeedControllerItem)) {
            return false;
        }
        setItem(SPEED_CONTROLLER_SLOT, stack.copyWithCount(1));
        return true;
    }

    public float simulationSpeed() {
        return SpeedControllerItem.simulationSpeed(getItem(SPEED_CONTROLLER_SLOT));
    }

    public boolean installCoinBox(ItemStack stack) {
        if (!getItem(COIN_BOX_SLOT).isEmpty() || !(stack.getItem() instanceof CoinBoxItem)) {
            return false;
        }
        setItem(COIN_BOX_SLOT, stack.copyWithCount(1));
        return true;
    }

    public boolean depositCoin() {
        ItemStack coinBox = getItem(COIN_BOX_SLOT);
        if (!CoinBoxItem.deposit(coinBox)) {
            return false;
        }
        notifyChanged();
        return true;
    }

    public int takePendingCoins() {
        int coins = CoinBoxItem.takePendingCoins(getItem(COIN_BOX_SLOT));
        if (coins > 0) {
            notifyChanged();
        }
        return coins;
    }

    public int coinCount() {
        return CoinBoxItem.coinCount(getItem(COIN_BOX_SLOT));
    }

    public boolean installScreenComponent(ItemStack stack) {
        if (!canInstallScreenComponent(stack)) {
            return false;
        }
        for (int index = FIRST_SCREEN_SLOT; index < SAVE_SLOT; index++) {
            if (getItem(index).isEmpty()) {
                setItem(index, stack.copyWithCount(1));
                return true;
            }
        }
        return false;
    }

    public boolean canInstallScreenComponent(ItemStack stack) {
        return stack.getItem() instanceof ScreenEffectItem && screenComponentCount(ScreenEffectItem.shaderId(stack)) < 1;
    }

    public UUID ensureCartridgeId() {
        ItemStack cartridge = getItem(CARTRIDGE_SLOT);
        UUID id = GameCartridgeItem.ensureCartridgeId(cartridge);
        notifyChanged();
        return id;
    }

    public void setCartridgeId(UUID id) {
        ItemStack cartridge = getItem(CARTRIDGE_SLOT);
        cartridge.getOrCreateTag().putUUID(GameCartridgeItem.CARTRIDGE_ID_TAG, id);
        notifyChanged();
    }

    public Optional<UUID> cartridgeId() {
        return GameCartridgeItem.cartridgeId(getItem(CARTRIDGE_SLOT));
    }

    public ItemStack removeLastScreenComponent() {
        for (int index = SAVE_SLOT - 1; index >= FIRST_SCREEN_SLOT; index--) if (!getItem(index).isEmpty()) return removeItemNoUpdate(index);
        return ItemStack.EMPTY;
    }

    public Iterable<ItemStack> removeAllScreenComponents() {
        NonNullList<ItemStack> result = NonNullList.create();
        for (int index = FIRST_SCREEN_SLOT; index < SAVE_SLOT; index++) {
            ItemStack component = removeItemNoUpdate(index);
            if (!component.isEmpty()) result.add(component);
        }
        return result;
    }

    public String screenComponentSummary() {
        StringBuilder result = new StringBuilder();
        for (int index = FIRST_SCREEN_SLOT; index < SAVE_SLOT; index++) {
            ItemStack component = getItem(index);
            if (component.getItem() instanceof ScreenEffectItem effect) {
                if (!result.isEmpty()) result.append(", ");
                result.append(ScreenEffectItem.shaderId(component));
            }
        }
        return result.isEmpty() ? "-" : result.toString();
    }

    public java.util.List<String> screenShaderIds() {
        java.util.List<String> ids = new java.util.ArrayList<>();
        for (int index = FIRST_SCREEN_SLOT; index < SAVE_SLOT; index++) {
            ItemStack component = getItem(index);
            if (component.getItem() instanceof ScreenEffectItem) ids.add(ScreenEffectItem.shaderId(component));
        }
        return ids;
    }

    private int screenComponentCount(String shaderId) {
        int count = 0;
        for (int index = FIRST_SCREEN_SLOT; index < SAVE_SLOT; index++) {
            ItemStack component = getItem(index);
            if (component.getItem() instanceof ScreenEffectItem && ScreenEffectItem.shaderId(component).equals(shaderId)) {
                count++;
            }
        }
        return count;
    }

    private void notifyChanged() {
        setChanged();
        if (level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), 3);
        }
    }


    @Override
    public int getContainerSize() { return inventory.size(); }

    @Override
    public boolean isEmpty() { return inventory.stream().allMatch(ItemStack::isEmpty); }

    @Override
    public ItemStack getItem(int index) { return index >= 0 && index < inventory.size() ? inventory.get(index) : ItemStack.EMPTY; }

    @Override
    public ItemStack removeItem(int index, int count) {
        ItemStack result = net.minecraft.world.ContainerHelper.removeItem(inventory, index, count);
        if (!result.isEmpty()) {
            notifyChanged();
            stopSessionForRuntimeChange(index);
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int index) {
        ItemStack result = net.minecraft.world.ContainerHelper.takeItem(inventory, index);
        if (!result.isEmpty()) {
            notifyChanged();
            stopSessionForRuntimeChange(index);
        }
        return result;
    }

    @Override
    public void setItem(int index, ItemStack stack) {
        if (index < 0 || index >= inventory.size()) return;
        inventory.set(index, stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(Math.min(1, stack.getCount())));
        notifyChanged();
        stopSessionForRuntimeChange(index);
    }

    private void stopSessionForRuntimeChange(int index) {
        if ((index == CARTRIDGE_SLOT || index == SPEED_CONTROLLER_SLOT) && level instanceof ServerLevel serverLevel) {
            ServerEmulatorManager.INSTANCE.stop(serverLevel, worldPosition);
        }
    }

    @Override
    public boolean stillValid(Player player) { return level != null && player.distanceToSqr(worldPosition.getX() + 0.5D, worldPosition.getY() + 0.5D, worldPosition.getZ() + 0.5D) <= 64.0D; }

    @Override
    public void clearContent() { inventory.clear(); notifyChanged(); }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        ListTag items = new ListTag();
        for (int index = 0; index < inventory.size(); index++) if (!inventory.get(index).isEmpty()) {
            CompoundTag item = inventory.get(index).save(new CompoundTag());
            item.putByte("Slot", (byte) index);
            items.add(item);
        }
        tag.put("Items", items);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        inventory.clear();
        if (tag.contains("Items")) {
            ListTag items = tag.getList("Items", CompoundTag.TAG_COMPOUND);
            for (int index = 0; index < items.size(); index++) {
                CompoundTag item = items.getCompound(index);
                int slot = item.getByte("Slot") & 255;
                if (slot < inventory.size()) inventory.set(slot, ItemStack.of(item));
            }
            inventory.set(SAVE_SLOT, ItemStack.EMPTY);
        } else {
            if (tag.contains("Cartridge")) inventory.set(CARTRIDGE_SLOT, ItemStack.of(tag.getCompound("Cartridge")));
            if (tag.contains("Processor")) inventory.set(PROCESSOR_SLOT, ItemStack.of(tag.getCompound("Processor")));
            ListTag components = tag.getList("ScreenComponents", CompoundTag.TAG_COMPOUND);
            for (int index = 0; index < Math.min(SCREEN_SLOT_COUNT, components.size()); index++) inventory.set(FIRST_SCREEN_SLOT + index, ItemStack.of(components.getCompound(index)));
        }
    }

    @Override
    public CompoundTag getUpdateTag() {
        CompoundTag tag = new CompoundTag();
        saveAdditional(tag);
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
