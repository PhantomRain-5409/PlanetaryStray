package com.ptr5409.planetary.registry;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.machine.MachineBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// 注册共享工业机器方块实体；具体库存布局由机器 ID 决定。
public final class ModBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, PlanetaryStray.MOD_ID);
    public static final RegistryObject<BlockEntityType<MachineBlockEntity>> MACHINE = BLOCK_ENTITIES.register(
            "machine", () -> BlockEntityType.Builder.of(MachineBlockEntity::create,
                    ModBlocks.ASSEMBLY_MACHINE.get(), ModBlocks.REDSTONE_GENERATOR.get(),
                    ModBlocks.ELECTROLYSIS_MACHINE.get(), ModBlocks.ANALYZER.get(),
                    ModBlocks.CRUSHING_SEPARATOR.get(), ModBlocks.REDUCTION_FURNACE.get(),
                    ModBlocks.ARC_FURNACE.get(), ModBlocks.GAS_COMPRESSOR.get(),
                    ModBlocks.METAL_STAMPER.get(), ModBlocks.FIBER_SYNTHESIZER.get(),
                    ModBlocks.LIQUID_SEPARATOR.get(), ModBlocks.ALLOY_SMELTER.get(),
                    ModBlocks.GAS_REGULATOR_HUB.get(), ModBlocks.REACTION_VESSEL.get()).build(null));

    private ModBlockEntities() {
    }
}
