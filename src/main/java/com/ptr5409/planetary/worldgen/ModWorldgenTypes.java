package com.ptr5409.planetary.worldgen;

import com.mojang.serialization.Codec;
import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.worldgen.density.CraterDensity;
import com.ptr5409.planetary.worldgen.density.PolarDensity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

// 注册月球地形扩展，维度和参数由数据包定义。
public final class ModWorldgenTypes {
    public static final DeferredRegister<Codec<? extends DensityFunction>> DENSITY_FUNCTIONS =
            DeferredRegister.create(Registries.DENSITY_FUNCTION_TYPE, PlanetaryStray.MOD_ID);
    public static final RegistryObject<Codec<? extends DensityFunction>> CRATERS =
            DENSITY_FUNCTIONS.register("craters", () -> CraterDensity.CODEC.codec());
    public static final RegistryObject<Codec<? extends DensityFunction>> POLAR =
            DENSITY_FUNCTIONS.register("polar", () -> PolarDensity.CODEC.codec());

    private ModWorldgenTypes() {
    }
}
