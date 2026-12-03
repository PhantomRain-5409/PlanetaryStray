package com.ptr5409.planetary.machine;

import com.ptr5409.planetary.registry.ModMenus;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraftforge.items.SlotItemHandler;

// 以机器布局添加物品、条件、产物与玩家背包槽位。
public class MachineMenu extends AbstractContainerMenu {
    private final MachineBlockEntity machine;
    private final MachineLayout layout;
    private int syncedEnergy;
    private int syncedProgress;
    private int syncedStatus;

    public MachineMenu(int id, Inventory playerInventory, MachineBlockEntity machine) {
        super(ModMenus.MACHINE.get(), id);
        this.machine = machine;
        this.layout = MachineLayout.forBlock(machine.getBlockState().getBlock());

        int slot = 0;
        int left = 10;
        for (int i = 0; i < layout.inputs(); i++) {
            addSlot(new SlotItemHandler(machine.items(), slot++, left + i % 3 * 18, 36 + i / 3 * 18));
        }
        for (int i = 0; i < layout.conditions(); i++) {
            addSlot(new SlotItemHandler(machine.items(), slot++, 76 + i % 2 * 18, 36 + i / 2 * 18));
        }
        for (int i = 0; i < layout.outputs(); i++) {
            int outputSlot = slot++;
            addSlot(new SlotItemHandler(machine.items(), outputSlot, 132 + i % 2 * 18, 36 + i / 2 * 18) {
                @Override public boolean mayPlace(ItemStack stack) { return false; }
            });
        }

        addPlayerInventorySlots(playerInventory, this::addSlot, 104);
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override public int get() { return MachineMenu.this.machine.redstoneEnergy(); }
            @Override public void set(int value) { MachineMenu.this.syncedEnergy = value; }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override public int get() { return MachineMenu.this.machine.progress(); }
            @Override public void set(int value) { MachineMenu.this.syncedProgress = value; }
        });
        addDataSlot(new net.minecraft.world.inventory.DataSlot() {
            @Override public int get() { return MachineMenu.this.machine.statusMask(); }
            @Override public void set(int value) { MachineMenu.this.syncedStatus = value; }
        });
    }

    public MachineMenu(int id, Inventory playerInventory, FriendlyByteBuf buffer) {
        this(id, playerInventory, (MachineBlockEntity) playerInventory.player.level().getBlockEntity(buffer.readBlockPos()));
    }

    public static void addPlayerInventorySlots(Inventory playerInventory, Consumer<Slot> addSlot, int firstRowY) {
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot.accept(new Slot(playerInventory, 9 + row * 9 + column,
                        8 + column * 18, firstRowY + row * 18));
            }
        }

        for (int column = 0; column < 9; column++) {
            addSlot.accept(new Slot(playerInventory, column, 8 + column * 18, firstRowY + 58));
        }
    }

    public MachineLayout layout() {
        return layout;
    }

    public int redstoneEnergy() {
        return machine.getLevel() != null && machine.getLevel().isClientSide ? syncedEnergy : machine.redstoneEnergy();
    }

    public int progress() {
        return machine.getLevel() != null && machine.getLevel().isClientSide ? syncedProgress : machine.progress();
    }

    public int statusMask() {
        return machine.getLevel() != null && machine.getLevel().isClientSide ? syncedStatus : machine.statusMask();
    }

    @Override
    public boolean stillValid(Player player) {
        return machine != null && player.distanceToSqr(
                machine.getBlockPos().getX() + 0.5, machine.getBlockPos().getY() + 0.5,
                machine.getBlockPos().getZ() + 0.5) <= 64.0;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
