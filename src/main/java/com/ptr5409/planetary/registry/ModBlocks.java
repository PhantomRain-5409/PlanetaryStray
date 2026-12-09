package com.ptr5409.planetary.registry;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.machine.MachineBlock;
import com.ptr5409.planetary.machine.MachineModuleBlock;
import com.ptr5409.planetary.block.AtmosphereCloudBlock;
import com.ptr5409.planetary.block.PlanetaryIceBlock;
import com.ptr5409.planetary.block.FourWayModelBlock;
import com.ptr5409.planetary.block.CavityFormBlock;
import com.ptr5409.planetary.block.CorrosionColumnBlock;
import java.util.function.Supplier;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.GravelBlock;
import net.minecraft.world.level.block.SandBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// 注册月球材料方块及基础物理属性。
public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, PlanetaryStray.MOD_ID);

    public static final RegistryObject<Block> MOON_REGOLITH = register("moon_regolith", () ->
            new SandBlock(0x8C8C8C, regolith(1.0F)));
    public static final RegistryObject<Block> FINE_MOON_REGOLITH = register("fine_moon_regolith", () ->
            new SandBlock(0x999999, regolith(0.5F)));
    public static final RegistryObject<Block> GLASSY_MOON_REGOLITH = register("glassy_moon_regolith", () ->
            new SandBlock(0x8C8C8C, regolith(1.0F)));
    public static final RegistryObject<Block> ICE_RICH_MOON_REGOLITH = register("ice_rich_moon_regolith", () ->
            new SandBlock(0xB0B8C0, regolith(0.5F)));
    public static final RegistryObject<Block> SINTERED_MOON_REGOLITH = register("sintered_moon_regolith", () ->
            new Block(rock(2.0F, 10.0F, SoundType.STONE)));
    public static final RegistryObject<Block> POLISHED_SINTERED_MOON_REGOLITH = register("polished_sintered_moon_regolith", () ->
            new Block(rock(2.0F, 10.0F, SoundType.STONE)));
    public static final RegistryObject<Block> POLISHED_SINTERED_MOON_REGOLITH_BRICKS = register("polished_sintered_moon_regolith_bricks", () ->
            new Block(rock(2.0F, 10.0F, SoundType.STONE)));
    public static final RegistryObject<Block> MOON_MARIA_BASALT = register("moon_maria_basalt", () ->
            new Block(rock(2.0F, 8.0F, SoundType.BASALT)));
    public static final RegistryObject<Block> MOON_MARIA_BASALT_ILMENITE_ORE = register("moon_maria_basalt_ilmenite_ore", () ->
            new Block(rock(2.0F, 8.0F, SoundType.BASALT)));
    public static final RegistryObject<Block> MOON_MARIA_BASALT_KREEP_ORE = register("moon_maria_basalt_kreep_ore", () ->
            new Block(rock(2.0F, 8.0F, SoundType.BASALT)));
    public static final RegistryObject<Block> IMPACT_BRECCIA = register("impact_breccia", () ->
            new Block(rock(3.0F, 50.0F, SoundType.CALCITE)));
    public static final RegistryObject<Block> MOON_HIGHLAND_ANORTHOSITE = register("moon_highland_anorthosite", () ->
            new Block(rock(3.0F, 50.0F, SoundType.TUFF)));
    public static final RegistryObject<Block> NORITE = register("norite", () ->
            new Block(rock(3.0F, 50.0F, SoundType.STONE)));
    public static final RegistryObject<Block> ILMENITE_ORE_GRAVEL = register("ilmenite_ore_gravel", () ->
            new GravelBlock(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(1.0F, 1.0F).sound(SoundType.GRAVEL)));
    public static final RegistryObject<Block> BAUXITE_GRAVEL = register("bauxite_gravel", () ->
            new GravelBlock(BlockBehaviour.Properties.of().mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(2.0F, 2.0F).sound(SoundType.GRAVEL)));

    public static final RegistryObject<Block> DOLOSTONE = register("dolostone", () ->
            new Block(rock(2.0F, 2.0F, SoundType.STONE)));
    public static final RegistryObject<Block> SALT_ORE = register("salt_ore", () ->
            new Block(rock(2.0F, 2.0F, SoundType.STONE)));

    public static final RegistryObject<Block> ALKANE_ICE_MATRIX = register("alkane_ice_matrix", () ->
            new PlanetaryIceBlock(rock(1.0F, 3.0F, SoundType.CALCITE)));
    public static final RegistryObject<Block> FRACTURED_ICE_MATRIX = register("fractured_ice_matrix", () ->
            new Block(rock(0.5F, 1.0F, SoundType.CALCITE)));
    public static final RegistryObject<Block> PYROXENE_ICE_MATRIX = register("pyroxene_ice_matrix", () ->
            new PlanetaryIceBlock(rock(1.0F, 3.0F, SoundType.TUFF)));
    public static final RegistryObject<Block> PORPHYRITIC_ICE_MATRIX = register("porphyritic_ice_matrix", () ->
            new PlanetaryIceBlock(rock(2.0F, 5.0F, SoundType.TUFF)));
    public static final RegistryObject<Block> AMMONIA_ICE_CLOUD = register("ammonia_ice_cloud", () ->
            new AtmosphereCloudBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_PINK).sound(SoundType.WOOL)));
    public static final RegistryObject<Block> METHANE_ICE_CLOUD = register("methane_ice_cloud", () ->
            new AtmosphereCloudBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.WOOL)));
    public static final RegistryObject<Block> HELIUM_ICE_CLOUD = register("helium_ice_cloud", () ->
            new AtmosphereCloudBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.WOOL)));
    public static final RegistryObject<Block> HYDROGEN_ICE_CLOUD = register("hydrogen_ice_cloud", () ->
            new AtmosphereCloudBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE).sound(SoundType.WOOL)));
    public static final RegistryObject<Block> ICE_VII = register("ice_vii", () ->
            new Block(rock(4.0F, 2.0F, SoundType.AMETHYST)));
    public static final RegistryObject<Block> VALIZ_ICE_MATRIX_ORE = register("valiz_ice_matrix_ore", () ->
            new PlanetaryIceBlock(rock(2.0F, 5.0F, SoundType.TUFF)));
    public static final RegistryObject<Block> CONVECTION_COLUMN = register("convection_column", () ->
            new Block(rock(2.0F, 5.0F, SoundType.BONE_BLOCK)));
    public static final RegistryObject<Block> CORROSION_COLUMN = register("corrosion_column", () ->
            new CorrosionColumnBlock(rock(2.0F, 5.0F, SoundType.BONE_BLOCK)));
    public static final RegistryObject<Block> SIEVE_FORM = register("sieve_form", () ->
            new FourWayModelBlock(rock(1.0F, 2.0F, SoundType.BONE_BLOCK), FourWayModelBlock.Form.SIEVE));
    public static final RegistryObject<Block> VALVE_FORM = register("valve_form", () ->
            new FourWayModelBlock(rock(1.0F, 2.0F, SoundType.BONE_BLOCK), FourWayModelBlock.Form.VALVE));
    public static final RegistryObject<Block> BONE_FORM = register("bone_form", () ->
            new FourWayModelBlock(rock(1.0F, 2.0F, SoundType.BONE_BLOCK), FourWayModelBlock.Form.BONE));
    public static final RegistryObject<Block> CAVITY_FORM = register("cavity_form", () ->
            new CavityFormBlock(rock(1.0F, 2.0F, SoundType.BONE_BLOCK)));
    public static final RegistryObject<Block> IMMATURE_COLUMN = register("immature_column", () ->
            new Block(rock(1.0F, 2.0F, SoundType.BONE_BLOCK)));
    public static final RegistryObject<Block> DISSOLUTION_STALAGMITE = register("dissolution_stalagmite", () ->
            new CorrosionColumnBlock(rock(2.0F, 5.0F, SoundType.BONE_BLOCK), true));

    public static final RegistryObject<Block> LIQUID_AMMONIA = BLOCKS.register("liquid_ammonia", () ->
            new net.minecraft.world.level.block.LiquidBlock(
                    () -> (net.minecraft.world.level.material.FlowingFluid) ModFluids.SOURCE.get(),
                    BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_LIGHT_BLUE)
                            .replaceable().noCollission().strength(100.0F).noLootTable()));

    public static final RegistryObject<Block> ASSEMBLY_MACHINE = machine("assembly_machine", 10.0F);
    public static final RegistryObject<Block> MACHINE_FRAME = machineShell("machine_frame", 10.0F);
    public static final RegistryObject<Block> REDSTONE_GENERATOR = machine("redstone_generator", 10.0F);
    public static final RegistryObject<Block> ENERGY_BRIDGE = machineShell("energy_bridge", 1.0F);
    public static final RegistryObject<Block> ELECTROLYSIS_MACHINE = machine("electrolysis_machine", 10.0F);
    public static final RegistryObject<Block> ANALYZER = machine("analyzer", 10.0F);
    public static final RegistryObject<Block> CRUSHING_SEPARATOR = machine("crushing_separator", 10.0F);
    public static final RegistryObject<Block> REDUCTION_FURNACE = machine("reduction_furnace", 10.0F);
    public static final RegistryObject<Block> ARC_FURNACE = machine("arc_furnace", 10.0F);
    public static final RegistryObject<Block> GAS_COMPRESSOR = machine("gas_compressor", 10.0F);
    public static final RegistryObject<Block> METAL_STAMPER = machine("metal_stamper", 10.0F);
    public static final RegistryObject<Block> FIBER_SYNTHESIZER = machine("fiber_synthesizer", 10.0F);
    public static final RegistryObject<Block> LIQUID_SEPARATOR = machine("liquid_separator", 10.0F);
    public static final RegistryObject<Block> ALLOY_SMELTER = machine("alloy_smelter", 10.0F);
    public static final RegistryObject<Block> GAS_REGULATOR_HUB = machine("gas_regulator_hub", 10.0F);
    public static final RegistryObject<Block> COOLING_MODULE = module("cooling_module");
    public static final RegistryObject<Block> HEATING_MODULE = module("heating_module");
    public static final RegistryObject<Block> CATALYST_MODULE = module("catalyst_module");
    public static final RegistryObject<Block> REACTION_VESSEL = machine("reaction_vessel", 10.0F);

    public static final RegistryObject<Block> CONSTRUCTION_FRAME = building("construction_frame", 3.0F);
    public static final RegistryObject<Block> INSULATED_CONSTRUCTION_FRAME = register("insulated_construction_frame", () ->
            new Block(BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                    .strength(3.0F, 30.0F).sound(SoundType.WOOL).requiresCorrectToolForDrops()));
    public static final RegistryObject<Block> ALLOY_CONSTRUCTION_BLOCK = building("alloy_construction_block", 3.0F);
    public static final RegistryObject<Block> CONCRETE_FRAME = building("concrete_frame", 5.0F);
    public static final RegistryObject<Block> LUNAR_CONCRETE = building("lunar_concrete", 3.0F);
    public static final RegistryObject<Block> GLASS_FRAME = building("glass_frame", 4.0F);
    public static final RegistryObject<Block> AIRTIGHT_DOOR = building("airtight_door", 4.0F);
    public static final RegistryObject<Block> AIRTIGHT_TRAPDOOR = building("airtight_trapdoor", 4.0F);

    private ModBlocks() {
    }

    private static RegistryObject<Block> register(String name, Supplier<Block> factory) {
        RegistryObject<Block> block = BLOCKS.register(name, factory);
        ModItems.registerBlockItem(name, block);
        return block;
    }

    private static RegistryObject<Block> machine(String name, float resistance) {
        return register(name, () -> new MachineBlock(rock(3.0F, resistance, SoundType.METAL).noOcclusion()));
    }

    private static RegistryObject<Block> machineShell(String name, float resistance) {
        return register(name, () -> new Block(rock(3.0F, resistance, SoundType.METAL)));
    }

    private static RegistryObject<Block> module(String name) {
        return register(name, () -> new MachineModuleBlock(rock(3.0F, 10.0F, SoundType.METAL)));
    }

    private static RegistryObject<Block> building(String name, float hardness) {
        return register(name, () -> new Block(rock(hardness, 30.0F, SoundType.STONE)));
    }

    private static BlockBehaviour.Properties regolith(float resistance) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(0.5F, resistance).sound(SoundType.SAND);
    }

    private static BlockBehaviour.Properties rock(float hardness, float resistance, SoundType sound) {
        return BlockBehaviour.Properties.of().mapColor(MapColor.STONE)
                .strength(hardness, resistance).sound(sound).requiresCorrectToolForDrops();
    }
}
