package com.ptr5409.planetary.worldgen;

import com.mojang.logging.LogUtils;
import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.registry.ModBiomes;
import com.ptr5409.planetary.registry.ModBlocks;
import com.ptr5409.planetary.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

// 在海岸与裂谷真实新区块中验证源液面、干洞和隔水边界，测试不进入发布 JAR。
@GameTestHolder(PlanetaryStray.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PlanetIxWaterCheck {
    @GameTest(template = "worldgen_check", timeoutTicks = 1200)
    public static void stableSeaAndDryCaves(GameTestHelper helper) {
        ServerLevel planet = helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
                new ResourceLocation(PlanetaryStray.MOD_ID, "planet_ix")));
        var state = planet.getChunkSource().randomState();
        var biomes = planet.getChunkSource().getGenerator().getBiomeSource();
        var patch = state.getOrCreateNoise(PlanetSeaIceFeature.PATCH_NOISE);
        BlockPos sea = null;
        BlockPos land = null;
        for (int x = -16384; x <= -8192 && (sea == null || land == null); x += 64) {
            for (int z = 8192; z <= 16384 && (sea == null || land == null); z += 64) {
                var biome = biomes.getNoiseBiome(QuartPos.fromBlock(x), 16, QuartPos.fromBlock(z), state.sampler());
                if (sea == null && biome.is(ModBiomes.AMMONIA_SEA) && patch.getValue(x, 0, z) > 0.25) {
                    sea = new BlockPos(x, 63, z);
                }
                if (land == null && biome.is(ModBiomes.ICE_MATRIX_RIFT) && state.router().continents()
                        .compute(new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, 64, z)) > 0.1) {
                    land = new BlockPos(x, 63, z);
                }
            }
        }
        helper.assertTrue(sea != null && land != null, "Samples must include sea patches and an inland rift");
        int riftSurfaceSamples = 0;
        int landChunkX = land.getX() >> 4;
        int landChunkZ = land.getZ() >> 4;
        for (int x = (landChunkX - 1) * 16; x < (landChunkX + 2) * 16; x++) {
            for (int z = (landChunkZ - 1) * 16; z < (landChunkZ + 2) * 16; z++) {
                BlockPos biomePos = new BlockPos(x, 80, z);
                if (!planet.getBiome(biomePos).is(ModBiomes.ICE_MATRIX_RIFT)) continue;
                double continentalness = state.router().continents().compute(
                        new net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext(x, 64, z));
                if (continentalness <= -0.65) continue;
                var chunk = planet.getChunk(x >> 4, z >> 4);
                int surfaceY = chunk.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE,
                        x & 15, z & 15);
                for (int y = 65; y < surfaceY; y++) {
                    helper.assertFalse(planet.getFluidState(new BlockPos(x, y, z)).is(ModFluids.SOURCE.get()),
                            "Inland rift basins must not contain ammonia pools: " + x + "," + y + "," + z);
                }
                riftSurfaceSamples++;
            }
        }
        helper.assertTrue(riftSurfaceSamples > 0, "The inland sample must cover rift terrain");
        int source = 0;
        int caves = 0;
        int ice = 0;
        for (BlockPos center : new BlockPos[]{sea, land}) {
            int cx = center.getX() >> 4;
            int cz = center.getZ() >> 4;
            for (int dx = -1; dx <= 1; dx++) for (int dz = -1; dz <= 1; dz++) planet.getChunk(cx + dx, cz + dz);
            for (int x = (cx - 1) * 16 + 1; x < (cx + 2) * 16 - 1; x++) {
                for (int z = (cz - 1) * 16 + 1; z < (cz + 2) * 16 - 1; z++) {
                    for (int y = 6; y <= 63; y++) {
                        var pos = new BlockPos(x, y, z);
                        var block = planet.getBlockState(pos);
                        if (block.is(Blocks.CAVE_AIR)) caves++;
                        if (block.is(ModBlocks.ICE_VII.get())) {
                            ice++;
                            var above = planet.getBlockState(pos.above());
                            helper.assertTrue(planet.getFluidState(pos.above()).is(ModFluids.SOURCE.get())
                                            || above.is(ModBlocks.ICE_VII.get()) || above.is(ModBlocks.CAVITY_FORM.get())
                                            || above.is(ModBlocks.CONVECTION_COLUMN.get()) || above.is(ModBlocks.CORROSION_COLUMN.get())
                                            || above.is(ModBlocks.IMMATURE_COLUMN.get()) || above.is(ModBlocks.DISSOLUTION_STALAGMITE.get()),
                                    "Ice VII must occur as a sea floor skin, not a buried ore vein: " + pos);
                        }
                        var fluid = block.getFluidState();
                        if (fluid.isEmpty()) continue;
                        source++;
                        helper.assertTrue(fluid.isSource(), "Naturally generated seas must consist of source fluid: " + pos);
                        for (Direction direction : Direction.values()) {
                            if (direction == Direction.UP && y == 63) continue;
                            helper.assertFalse(planet.getBlockState(pos.relative(direction)).isAir(),
                                    "Ammonia must not border a dry hole below sea level: " + pos + " " + direction);
                        }
                    }
                }
            }
        }
        helper.assertTrue(source > 1000, "The sea sample must contain a substantial body of source fluid");
        helper.assertTrue(caves > 100, "The generated samples must contain substantial dry underground voids");
        helper.assertTrue(ice > 50, "The sea floor must contain a broad ice VII patch");
        LogUtils.getLogger().info("PLANET_IX_WATER sea={} rift={} source={} caveAir={} surfaceIce={}", sea, land, source, caves, ice);
        helper.succeed();
    }
}
