package com.ptr5409.planetary.machine;

import java.util.Map;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.ForgeRegistries;

// 配方表驱动的简易机器槽位布局；模块不设物品槽。
public record MachineLayout(int inputs, int conditions, int outputs, boolean generator) {
    private static final Map<String, MachineLayout> LAYOUTS = Map.ofEntries(
            Map.entry("redstone_generator", new MachineLayout(1, 0, 0, true)),
            Map.entry("assembly_machine", new MachineLayout(5, 0, 1, false)),
            Map.entry("analyzer", new MachineLayout(2, 0, 1, false)),
            Map.entry("crushing_separator", new MachineLayout(1, 1, 2, false)),
            Map.entry("reduction_furnace", new MachineLayout(2, 1, 2, false)),
            Map.entry("arc_furnace", new MachineLayout(3, 0, 1, false)),
            Map.entry("electrolysis_machine", new MachineLayout(1, 0, 3, false)),
            Map.entry("gas_compressor", new MachineLayout(1, 0, 1, false)),
            Map.entry("metal_stamper", new MachineLayout(2, 0, 1, false)),
            Map.entry("fiber_synthesizer", new MachineLayout(2, 1, 1, false)),
            Map.entry("liquid_separator", new MachineLayout(1, 1, 2, false)),
            Map.entry("alloy_smelter", new MachineLayout(3, 0, 1, false)),
            Map.entry("gas_regulator_hub", new MachineLayout(1, 0, 1, false)),
            Map.entry("reaction_vessel", new MachineLayout(2, 1, 2, false))
    );

    public int machineSlots() {
        return inputs + conditions + outputs;
    }

    public int inventorySlots() {
        return machineSlots();
    }

    public static MachineLayout forBlock(Block block) {
        return LAYOUTS.getOrDefault(ForgeRegistries.BLOCKS.getKey(block).getPath(),
                new MachineLayout(0, 0, 0, false));
    }
}
