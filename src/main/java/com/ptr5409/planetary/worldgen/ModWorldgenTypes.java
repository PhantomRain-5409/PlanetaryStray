package com.ptr5409.planetary.worldgen;

import com.mojang.serialization.Codec;
import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.worldgen.density.CraterDensity;
import com.ptr5409.planetary.worldgen.density.PolarDensity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

// 注册月球地形扩展，维度和参数由数据包定义。
public final class ModWorldgenTypes {
    public static final DeferredRegister<Codec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, PlanetaryStray.MOD_ID);
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(ForgeRegistries.FEATURES, PlanetaryStray.MOD_ID);
    public static final DeferredRegister<net.minecraft.world.level.levelgen.carver.WorldCarver<?>> CARVERS =
            DeferredRegister.create(Registries.CARVER, PlanetaryStray.MOD_ID);
    public static final RegistryObject<PlanetDryCaveCarver> PLANET_DRY_CAVES =
            CARVERS.register("planet_dry_caves", PlanetDryCaveCarver::new);
    public static final RegistryObject<Codec<? extends DensityFunction>> CRATERS =
            DENSITY_FUNCTIONS.register("craters", () -> CraterDensity.CODEC.codec());
    public static final RegistryObject<Codec<? extends DensityFunction>> POLAR =
            DENSITY_FUNCTIONS.register("polar", () -> PolarDensity.CODEC.codec());
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> PLANET_CLOUDS =
            FEATURES.register("planet_clouds", PlanetCloudFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> AMMONIA_COLUMNS =
            FEATURES.register("ammonia_columns", PlanetColumnFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> SEA_ICE =
            FEATURES.register("sea_ice_patches", PlanetSeaIceFeature::new);
    public static final RegistryObject<Feature<NoneFeatureConfiguration>> DISSOLUTION_STALAGMITES =
            FEATURES.register("dissolution_stalagmites", DissolutionStalagmiteFeature::new);

    private ModWorldgenTypes() {
    }
}
