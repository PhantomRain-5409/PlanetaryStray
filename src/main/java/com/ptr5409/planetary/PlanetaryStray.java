package com.ptr5409.planetary;

import com.ptr5409.planetary.registry.ModBlocks;
import com.ptr5409.planetary.registry.ModBlockEntities;
import com.ptr5409.planetary.registry.ModCreativeTabs;
import com.ptr5409.planetary.registry.ModItems;
import com.ptr5409.planetary.registry.ModFluids;
import com.ptr5409.planetary.registry.ModMenus;
import com.ptr5409.planetary.registry.ModMachineRecipes;
import com.ptr5409.planetary.worldgen.ModWorldgenTypes;
import com.ptr5409.planetary.config.MoonConfig;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

// 模组入口，装配各职责模块的注册表。
@Mod(PlanetaryStray.MOD_ID)
public final class PlanetaryStray {
    public static final String MOD_ID = "planetary_stray";

    public PlanetaryStray() {
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, MoonConfig.SPEC);
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        ModBlocks.BLOCKS.register(modBus);
        ModFluids.FLUID_TYPES.register(modBus);
        ModFluids.FLUIDS.register(modBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modBus);
        ModItems.ITEMS.register(modBus);
        ModMenus.MENUS.register(modBus);
        ModMachineRecipes.SERIALIZERS.register(modBus);
        ModCreativeTabs.TABS.register(modBus);
        ModWorldgenTypes.DENSITY_FUNCTIONS.register(modBus);
        ModWorldgenTypes.FEATURES.register(modBus);
        ModWorldgenTypes.CARVERS.register(modBus);
    }
}
