package com.ptr5409.planetary.registry;

import com.ptr5409.planetary.PlanetaryStray;
import java.util.Set;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// 按星球环境、机械、航天分开展示方块和物品。
public final class ModCreativeTabs {
    private static final Set<String> MACHINE_BLOCKS = Set.of(
            "assembly_machine", "machine_frame", "redstone_generator", "energy_bridge", "electrolysis_machine",
            "analyzer", "crushing_separator", "reduction_furnace", "arc_furnace", "gas_compressor",
            "metal_stamper", "fiber_synthesizer", "liquid_separator", "alloy_smelter", "gas_regulator_hub",
            "cooling_module", "heating_module", "catalyst_module", "reaction_vessel");
    private static final Set<String> AEROSPACE_ITEMS = Set.of(
            "control_chip", "rocket_nozzle", "aerospace_alloy_ingot", "light_alloy", "aerospace_steel",
            "ni_p_superconductor");
    private static final Set<String> ENVIRONMENT_ITEMS = Set.of(
            "raw_ilmenite", "crude_titanium", "glass_chips", "pure_quartz", "ice_chips", "kreep", "bauxite",
            "anorthite", "forsterite", "vanadium_spinel", "rock_shard", "salt", "critical_microcrystal",
            "complex_microcrystal", "valiz", "ammonia_silica_casing", "dielectric_membrane",
            "ammonia_ice_gel", "spectral_gel");

    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, PlanetaryStray.MOD_ID);

    public static final RegistryObject<CreativeModeTab> MAIN = TABS.register("main", () ->
            create("itemGroup.planetary_stray.environment", () -> new ItemStack(ModBlocks.MOON_REGOLITH.get()), Tab.ENVIRONMENT));
    public static final RegistryObject<CreativeModeTab> MACHINERY = TABS.register("machinery", () ->
            create("itemGroup.planetary_stray.machinery", () -> new ItemStack(ModBlocks.ANALYZER.get()), Tab.MACHINERY));
    public static final RegistryObject<CreativeModeTab> AEROSPACE = TABS.register("aerospace", () ->
            create("itemGroup.planetary_stray.aerospace", () -> new ItemStack(ModItems.ITEMS.getEntries().stream()
                    .filter(item -> ForgeRegistries.ITEMS.getKey(item.get()).getPath().equals("rocket_nozzle"))
                    .findFirst().map(RegistryObject::get).orElse(ModItems.DATA_CARD.get())), Tab.AEROSPACE));

    private static CreativeModeTab create(String title, java.util.function.Supplier<ItemStack> icon, Tab tab) {
        return CreativeModeTab.builder()
                .title(Component.translatable(title))
                .icon(icon)
                .displayItems((parameters, output) -> {
                    ModBlocks.BLOCKS.getEntries().stream()
                            .filter(block -> tab.matchesBlock(ForgeRegistries.BLOCKS.getKey(block.get()).getPath()))
                            .forEach(block -> output.accept(block.get()));
                    ModItems.ITEMS.getEntries().stream()
                            .filter(item -> !(item.get() instanceof BlockItem))
                            .filter(item -> tab.matchesItem(ForgeRegistries.ITEMS.getKey(item.get()).getPath()))
                            .forEach(item -> output.accept(item.get()));
                })
                .build();
    }

    private enum Tab {
        ENVIRONMENT, MACHINERY, AEROSPACE;

        boolean matchesBlock(String id) {
            return switch (this) {
                // The fluid block has no BlockItem; its bucket is listed as an item instead.
                case ENVIRONMENT -> !MACHINE_BLOCKS.contains(id) && !id.equals("liquid_ammonia");
                case MACHINERY -> MACHINE_BLOCKS.contains(id);
                case AEROSPACE -> false;
            };
        }

        boolean matchesItem(String id) {
            return switch (this) {
                case ENVIRONMENT -> ENVIRONMENT_ITEMS.contains(id) || id.equals("liquid_ammonia_bucket");
                case AEROSPACE -> AEROSPACE_ITEMS.contains(id);
                case MACHINERY -> !ENVIRONMENT_ITEMS.contains(id) && !AEROSPACE_ITEMS.contains(id)
                        && !id.equals("liquid_ammonia_bucket");
            };
        }
    }

    private ModCreativeTabs() { }
}
