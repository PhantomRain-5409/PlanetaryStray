package com.ptr5409.planetary.worldgen;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.registry.ModBlocks;
import com.ptr5409.planetary.registry.ModFluids;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.synth.NormalNoise;

// 七号冰作为连续海床表皮斑块，只替换浸没的床面，不挖掘地层或改变液体。
public final class PlanetSeaIceFeature extends Feature<NoneFeatureConfiguration> {
    public static final ResourceKey<NormalNoise.NoiseParameters> PATCH_NOISE = ResourceKey.create(
            Registries.NOISE, new ResourceLocation(PlanetaryStray.MOD_ID, "planet_ix/sea_ice"));

    public PlanetSeaIceFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        var noise = level.getLevel().getChunkSource().randomState().getOrCreateNoise(PATCH_NOISE);
        var chunk = new ChunkPos(context.origin());
        boolean placed = false;
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                if (noise.getValue(x, 0, z) < 0.08) continue;
                BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 63, z);
                if (!level.getFluidState(pos).is(ModFluids.SOURCE.get())) continue;
                while (pos.getY() > 5 && level.getFluidState(pos).is(ModFluids.SOURCE.get())) pos.move(0, -1, 0);
                if (!level.getBlockState(pos).is(ModBlocks.ALKANE_ICE_MATRIX.get())) continue;
                level.setBlock(pos, ModBlocks.ICE_VII.get().defaultBlockState(), 2);
                if (noise.getValue(x, 0, z) > 0.35 && level.getBlockState(pos.below()).is(ModBlocks.ALKANE_ICE_MATRIX.get())) {
                    level.setBlock(pos.below(), ModBlocks.ICE_VII.get().defaultBlockState(), 2);
                }
                placed = true;
            }
        }
        return placed;
    }
}
