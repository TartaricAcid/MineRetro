package com.github.tartaricacid.mineretro.common.menu;

import com.github.tartaricacid.mineretro.common.item.CoreProcessorItem;
import com.github.tartaricacid.mineretro.common.item.GameCartridgeItem;
import com.github.tartaricacid.mineretro.common.item.ScreenEffectItem;
import com.github.tartaricacid.mineretro.common.item.SpeedControllerItem;
import com.github.tartaricacid.mineretro.common.item.CoinBoxItem;
import com.github.tartaricacid.mineretro.common.registry.ModMenus;
import com.github.tartaricacid.mineretro.common.world.ArcadeMachineBlockEntity;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ArcadeMachineMenu extends AbstractContainerMenu {
    private final ArcadeMachineBlockEntity machine;

    public ArcadeMachineMenu(int containerId, Inventory inventory, ArcadeMachineBlockEntity machine) {
        super(ModMenus.ARCADE_MACHINE.get(), containerId);
        this.machine = machine;
        addSlot(new MachineSlot(machine, ArcadeMachineBlockEntity.PROCESSOR_SLOT, 8, 18, CoreProcessorItem.class));
        addSlot(new MachineSlot(machine, ArcadeMachineBlockEntity.CARTRIDGE_SLOT, 26, 18, GameCartridgeItem.class));
        for (int index = 0; index < ArcadeMachineBlockEntity.SCREEN_SLOT_COUNT; index++) {
            addSlot(new MachineSlot(machine, ArcadeMachineBlockEntity.FIRST_SCREEN_SLOT + index, 44 + index * 18, 18, ScreenEffectItem.class));
        }
        addSlot(new MachineSlot(machine, ArcadeMachineBlockEntity.SPEED_CONTROLLER_SLOT, 8, 36, SpeedControllerItem.class));
        addSlot(new MachineSlot(machine, ArcadeMachineBlockEntity.COIN_BOX_SLOT, 26, 36, CoinBoxItem.class));
        addPlayerInventory(inventory);
    }

    public static ArcadeMachineMenu fromNetwork(int containerId, Inventory inventory, FriendlyByteBuf buffer) {
        if (inventory.player.level().getBlockEntity(buffer.readBlockPos()) instanceof ArcadeMachineBlockEntity machine) {
            return new ArcadeMachineMenu(containerId, inventory, machine);
        }
        throw new IllegalStateException("MineRetro machine is unavailable");
    }

    @Override
    public boolean stillValid(Player player) {
        return machine.stillValid(player);
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) return ItemStack.EMPTY;
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index < 10) {
            if (!moveItemStackTo(stack, 10, slots.size(), true)) return ItemStack.EMPTY;
        } else if (!moveItemStackTo(stack, 0, 10, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) slot.set(ItemStack.EMPTY);
        else slot.setChanged();
        return copy;
    }

    private void addPlayerInventory(Inventory inventory) {
        for (int row = 0; row < 3; row++) for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 68 + row * 18));
        }
        for (int column = 0; column < 9; column++) addSlot(new Slot(inventory, column, 8 + column * 18, 126));
    }

    private static final class MachineSlot extends Slot {
        private final Class<?> allowedType;

        private MachineSlot(ArcadeMachineBlockEntity machine, int index, int x, int y, Class<?> allowedType) {
            super(machine, index, x, y);
            this.allowedType = allowedType;
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return allowedType.isInstance(stack.getItem())
                    && (!(stack.getItem() instanceof ScreenEffectItem) || ((ArcadeMachineBlockEntity) container).canInstallScreenComponent(stack))
                    && super.mayPlace(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }
    }

}
