package com.ptr5409.planetary.machine;

import com.ptr5409.planetary.registry.ModBlocks;
import com.ptr5409.planetary.registry.ModItems;
import com.ptr5409.planetary.registry.ModMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.items.SlotItemHandler;

public class AnalyzerMenu extends AbstractContainerMenu {
    private final ContainerLevelAccess access;
    private final AnalyzerBlockEntity machine;
    private static final int BACKPACK_START = 3;
    private static final int HOTBAR_START = BACKPACK_START + 27;
    private static final int INVENTORY_END = HOTBAR_START + 9;

    public AnalyzerMenu(int id, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(id, playerInventory, (AnalyzerBlockEntity) playerInventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public AnalyzerMenu(int id, Inventory playerInventory, AnalyzerBlockEntity machine) {
        super(ModMenus.ANALYZER.get(), id);
        this.machine = machine;
        this.access = ContainerLevelAccess.create(playerInventory.player.level(), machine.getBlockPos());
        addSlot(new SlotItemHandler(machine.items(), AnalyzerBlockEntity.SAMPLE, 41, 16) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return machine.acceptsSample(stack);
            }
        });
        addSlot(new SlotItemHandler(machine.items(), AnalyzerBlockEntity.BLANK_CARD, 143, 36) {
            @Override
            public boolean isActive() {
                return machine.items().getStackInSlot(AnalyzerBlockEntity.WRITTEN_CARD).isEmpty();
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return isActive() && stack.is(ModItems.DATA_CARD.get());
            }

            @Override
            public boolean mayPickup(Player player) {
                return isActive() && super.mayPickup(player);
            }
        });
        addSlot(new SlotItemHandler(machine.items(), AnalyzerBlockEntity.WRITTEN_CARD, 143, 36) {
            @Override
            public boolean isActive() {
                return hasItem();
            }

            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }
        });
        MachineMenu.addPlayerInventorySlots(playerInventory, this::addSlot, 84);
    }

    public AnalyzerBlockEntity machine() {
        return machine;
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != 0 || !stillValid(player) || player.level().isClientSide) {
            return false;
        }
        machine.toggleEnabled();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(access, player, ModBlocks.ANALYZER.get());
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = getSlot(index);
        if (!slot.hasItem() || !slot.isActive() || !slot.mayPickup(player)) {
            return ItemStack.EMPTY;
        }
        var stack = slot.getItem();
        var original = stack.copy();
        boolean moved;
        if (index < BACKPACK_START) {
            moved = moveItemStackTo(stack, BACKPACK_START, INVENTORY_END, index == AnalyzerBlockEntity.WRITTEN_CARD);
        } else if (stack.is(ModItems.DATA_CARD.get())) {
            moved = getSlot(AnalyzerBlockEntity.BLANK_CARD).mayPlace(stack)
                    && moveItemStackTo(stack, AnalyzerBlockEntity.BLANK_CARD, AnalyzerBlockEntity.BLANK_CARD + 1, false);
        } else if (machine.acceptsSample(stack)) {
            moved = moveItemStackTo(stack, AnalyzerBlockEntity.SAMPLE, AnalyzerBlockEntity.SAMPLE + 1, false);
        } else if (index < HOTBAR_START) {
            moved = moveItemStackTo(stack, HOTBAR_START, INVENTORY_END, false);
        } else {
            moved = moveItemStackTo(stack, BACKPACK_START, HOTBAR_START, false);
        }
        if (!moved || stack.getCount() == original.getCount()) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        slot.onTake(player, stack);
        return original;
    }
}
