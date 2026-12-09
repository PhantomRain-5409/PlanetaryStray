package com.ptr5409.planetary.registry;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.item.WrenchItem;
import java.util.List;
import java.util.function.Supplier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// 注册工业材料占位物品，并为方块提供同名物品；本阶段不附加配方或工作逻辑。
public final class ModItems {
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, PlanetaryStray.MOD_ID);
    public static final RegistryObject<Item> DATA_CARD = register("data_card", 64);
    public static final RegistryObject<Item> LIQUID_AMMONIA_BUCKET = ITEMS.register("liquid_ammonia_bucket",
            () -> new net.minecraft.world.item.BucketItem(ModFluids.SOURCE,
                    new Item.Properties().craftRemainder(net.minecraft.world.item.Items.BUCKET).stacksTo(1)));

    static {
        List.of(
                new ItemSpec("raw_ilmenite", 64),
                new ItemSpec("crude_titanium", 64),
                new ItemSpec("glass_chips", 64),
                new ItemSpec("pure_quartz", 64),
                new ItemSpec("ice_chips", 64),
                new ItemSpec("kreep", 64),
                new ItemSpec("bauxite", 64),
                new ItemSpec("redstone_fuel_rod", 64),
                new ItemSpec("gas_canister", 16),
                new ItemSpec("compressed_air_canister", 16),
                new ItemSpec("compressed_nitrogen_canister", 16),
                new ItemSpec("compressed_co2_canister", 16),
                new ItemSpec("compressed_ammonia_canister", 16),
                new ItemSpec("compressed_he3_canister", 16),
                new ItemSpec("compressed_hydrogen_canister", 16),
                new ItemSpec("compressed_oxygen_canister", 16),
                new ItemSpec("compressed_olefin_canister", 16),
                new ItemSpec("nitrogen_data_card", 1),
                new ItemSpec("oxygen_data_card", 1),
                new ItemSpec("quartz_data_card", 1),
                new ItemSpec("lepidolite_data_card", 1),
                new ItemSpec("chromite_data_card", 1),
                new ItemSpec("millerite_data_card", 1),
                new ItemSpec("anorthite_data_card", 1),
                new ItemSpec("forsterite_data_card", 1),
                new ItemSpec("vanadium_spinel_data_card", 1),
                new ItemSpec("anorthite", 64),
                new ItemSpec("forsterite", 64),
                new ItemSpec("vanadium_spinel", 64),
                new ItemSpec("polysilicon", 64),
                new ItemSpec("carbon_powder", 64),
                new ItemSpec("liquid_canister", 16),
                new ItemSpec("acrylonitrile_canister", 16),
                new ItemSpec("ethylene_glycol_canister", 16),
                new ItemSpec("coal_tar_canister", 16),
                new ItemSpec("carbolic_oil_canister", 16),
                new ItemSpec("methanol_canister", 16),
                new ItemSpec("light_oil_canister", 16),
                new ItemSpec("organic_acid_canister", 16),
                new ItemSpec("terephthalic_acid_canister", 16),
                new ItemSpec("water_canister", 16),
                new ItemSpec("epichlorohydrin_canister", 16),
                new ItemSpec("aromatic_diamine_powder", 16),
                new ItemSpec("reaction_catalyst", 64),
                new ItemSpec("crude_fiber", 64),
                new ItemSpec("carbon_fiber", 64),
                new ItemSpec("basalt_fiber", 64),
                new ItemSpec("polyester_fiber", 64),
                new ItemSpec("kevlar_fiber", 64),
                new ItemSpec("phenolic_resin", 64),
                new ItemSpec("polyimide_plastic", 64),
                new ItemSpec("ptfe_plastic", 64),
                new ItemSpec("aero_epoxy_resin", 64),
                new ItemSpec("lepidolite", 64),
                new ItemSpec("millerite", 64),
                new ItemSpec("chromite", 64),
                new ItemSpec("ferroplatinum", 64),
                new ItemSpec("dolostone_shard", 64),
                new ItemSpec("titanium_ingot", 64),
                new ItemSpec("aluminum_ingot", 64),
                new ItemSpec("magnesium_ingot", 64),
                new ItemSpec("vanadium_ingot", 64),
                new ItemSpec("nickel_ingot", 64),
                new ItemSpec("lithium_ingot", 64),
                new ItemSpec("chromium_ingot", 64),
                new ItemSpec("platinum_ingot", 64),
                new ItemSpec("aerospace_alloy_ingot", 64),
                new ItemSpec("light_alloy", 64),
                new ItemSpec("base_alloy", 64),
                new ItemSpec("refractory_alloy_ingot", 64),
                new ItemSpec("aerospace_steel", 64),
                new ItemSpec("rock_shard", 64),
                new ItemSpec("electric_motor", 64),
                new ItemSpec("circuit_board", 16),
                new ItemSpec("salt", 64),
                new ItemSpec("control_chip", 16),
                new ItemSpec("rocket_nozzle", 16),
                new ItemSpec("critical_microcrystal", 64),
                new ItemSpec("complex_microcrystal", 64),
                new ItemSpec("valiz", 64),
                new ItemSpec("ammonia_silica_casing", 64),
                new ItemSpec("dielectric_membrane", 64),
                new ItemSpec("ammonia_ice_gel", 64),
                new ItemSpec("spectral_gel", 64),
                new ItemSpec("ni_p_superconductor", 64),
                // 保留已发布名称；新表中对应的通用数据卡 ID 为 data_card。
                new ItemSpec("mineral_data_card", 64)
        ).forEach(spec -> register(spec.id(), spec.maxStackSize()));
        ITEMS.register("wrench", () -> new WrenchItem(new Item.Properties().durability(600)));
    }

    private ModItems() {
    }

    private static RegistryObject<Item> register(String name, int maxStackSize) {
        return ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(maxStackSize)));
    }

    static void registerBlockItem(String name, Supplier<Block> block) {
        ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private record ItemSpec(String id, int maxStackSize) {
    }
}
