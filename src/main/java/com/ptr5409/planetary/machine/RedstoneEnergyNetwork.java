package com.ptr5409.planetary.machine;

import com.ptr5409.planetary.registry.ModBlocks;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

// 从唯一发电机计算最多两层的机器树；桥接器不计深度，先检测歧义再结算。
public final class RedstoneEnergyNetwork {
    private RedstoneEnergyNetwork() {
    }

    public static void tick(MachineBlockEntity generator) {
        Level level = generator.getLevel();
        if (level == null || level.isClientSide || level.getGameTime() % 1 != 0) return;
        Network network = discover(generator);
        if (network.conflict || network.generators.size() != 1) {
            generator.setStatusMask(0);
            network.machines.values().forEach(machine -> {
                machine.setProgressZero();
                machine.setNetworkStatus(0);
            });
            return;
        }
        Map<BlockPos, MachineRecipe> active = new HashMap<>();
        int demand = 0;
        for (var entry : network.machines.entrySet()) {
            MachineBlockEntity machine = entry.getValue();
            MachineRecipe recipe = machine.findRecipe();
            if (recipe != null) {
                active.put(entry.getKey(), recipe);
                demand += machine.energyRate();
            }
        }
        if (demand >= 1000) {
            generator.setStatusMask(0);
            network.machines.values().forEach(machine -> {
                machine.setProgressZero();
                machine.setNetworkStatus(0);
            });
            return;
        }
        if (generator.redstoneEnergy() == 0) {
            ItemStack fuel = generator.items().getStackInSlot(0);
            if (fuel.is(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                    new net.minecraft.resources.ResourceLocation("planetary_stray", "redstone_fuel_rod")))) {
                generator.items().extractItem(0, 1, false);
                generator.setRedstoneEnergy(1000);
            }
        }
        boolean hasPower = generator.redstoneEnergy() > 0;
        generator.setStatusMask(hasPower ? MachineBlockEntity.STATUS_POWERED : 0);
        int total = demand;
        if (generator.redstoneEnergy() < total) {
            // 剩余不足以完整驱动一个 tick 时停机并耗尽尾数，下一 tick 才转换下一根燃料。
            generator.setRedstoneEnergy(0);
            generator.setStatusMask(0);
            network.machines.values().forEach(machine -> {
                machine.setProgressZero();
                machine.setNetworkStatus(0);
            });
            return;
        }
        int energyBeforeUse = generator.redstoneEnergy();
        generator.setRedstoneEnergy(energyBeforeUse - total);
        network.machines.forEach((pos, machine) -> {
            int status = energyBeforeUse > 0 ? MachineBlockEntity.STATUS_POWERED : 0;
            if (active.containsKey(pos)) status |= MachineBlockEntity.STATUS_WORKING;
            machine.setNetworkStatus(status);
        });
        active.forEach((pos, recipe) -> network.machines.get(pos).workOneTick(recipe));
        network.machines.forEach((pos, machine) -> {
            if (!active.containsKey(pos)) machine.setProgressZero();
        });
    }

    private static Network discover(MachineBlockEntity source) {
        Level level = source.getLevel();
        Map<BlockPos, MachineBlockEntity> machines = new HashMap<>();
        Set<BlockPos> generators = new HashSet<>();
        Set<State> seen = new HashSet<>();
        ArrayDeque<State> queue = new ArrayDeque<>();
        queue.add(new State(source.getBlockPos(), 0));
        boolean conflict = false;
        while (!queue.isEmpty()) {
            State current = queue.removeFirst();
            if (!seen.add(current)) continue;
            Block block = level.getBlockState(current.pos).getBlock();
            boolean bridge = block == ModBlocks.ENERGY_BRIDGE.get();
            boolean generator = block == ModBlocks.REDSTONE_GENERATOR.get();
            if (generator) {
                generators.add(current.pos);
                if (!current.pos.equals(source.getBlockPos())) conflict = true;
            } else if (level.getBlockEntity(current.pos) instanceof MachineBlockEntity machine) {
                machines.put(current.pos, machine);
            }
            if (!bridge && !generator && current.depth >= 2) continue;
            for (Direction direction : Direction.values()) {
                BlockPos next = current.pos.relative(direction);
                Block nextBlock = level.getBlockState(next).getBlock();
                if (nextBlock == ModBlocks.ENERGY_BRIDGE.get() || nextBlock == ModBlocks.REDSTONE_GENERATOR.get()
                        || level.getBlockEntity(next) instanceof MachineBlockEntity) {
                    int depth = current.depth + (nextBlock == ModBlocks.ENERGY_BRIDGE.get() ? 0 : 1);
                    if (depth <= 2) queue.addLast(new State(next.immutable(), depth));
                }
            }
        }
        for (BlockPos consumer : machines.keySet()) {
            if (findNearbyGenerators(level, consumer).stream().anyMatch(pos -> !pos.equals(source.getBlockPos()))) {
                conflict = true;
            }
        }
        return new Network(machines, generators, conflict);
    }

    private static Set<BlockPos> findNearbyGenerators(Level level, BlockPos start) {
        Set<BlockPos> found = new HashSet<>();
        Set<State> seen = new HashSet<>();
        ArrayDeque<State> queue = new ArrayDeque<>();
        queue.add(new State(start, 0));
        while (!queue.isEmpty()) {
            State current = queue.removeFirst();
            if (!seen.add(current)) continue;
            Block block = level.getBlockState(current.pos).getBlock();
            if (block == ModBlocks.REDSTONE_GENERATOR.get()) {
                found.add(current.pos);
                continue;
            }
            boolean bridge = block == ModBlocks.ENERGY_BRIDGE.get();
            if (!bridge && current.depth >= 2) continue;
            for (Direction direction : Direction.values()) {
                BlockPos next = current.pos.relative(direction);
                Block nextBlock = level.getBlockState(next).getBlock();
                if (nextBlock == ModBlocks.ENERGY_BRIDGE.get() || nextBlock == ModBlocks.REDSTONE_GENERATOR.get()
                        || level.getBlockEntity(next) instanceof MachineBlockEntity) {
                    int depth = current.depth + (nextBlock == ModBlocks.ENERGY_BRIDGE.get() ? 0 : 1);
                    if (depth <= 2) queue.addLast(new State(next.immutable(), depth));
                }
            }
        }
        return found;
    }

    private record State(BlockPos pos, int depth) { }
    private record Network(Map<BlockPos, MachineBlockEntity> machines, Set<BlockPos> generators, boolean conflict) { }
}
