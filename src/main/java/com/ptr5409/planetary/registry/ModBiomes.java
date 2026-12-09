package com.ptr5409.planetary.registry;

import com.ptr5409.planetary.PlanetaryStray;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.biome.Biome;

// 行星 IX 数据包定义群系的资源键。
public final class ModBiomes {
    public static final ResourceKey<Biome> ICE_MATRIX_WASTELAND = key("ice_matrix_wasteland");
    public static final ResourceKey<Biome> ICE_MATRIX_RIFT = key("ice_matrix_rift");
    public static final ResourceKey<Biome> AMMONIA_SEA = key("ammonia_sea");
    public static final ResourceKey<Biome> STORM_WASTELAND = key("storm_wasteland");

    private static ResourceKey<Biome> key(String path) {
        return ResourceKey.create(Registries.BIOME, new ResourceLocation(PlanetaryStray.MOD_ID, path));
    }

    private ModBiomes() { }
}
