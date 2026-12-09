package com.ptr5409.planetary.worldgen;

import java.util.function.Function;
import com.ptr5409.planetary.registry.ModBiomes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Aquifer;
import net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext;
import net.minecraft.world.level.levelgen.carver.CarvingContext;
import net.minecraft.world.level.levelgen.carver.CaveCarverConfiguration;
import net.minecraft.world.level.levelgen.carver.CaveWorldCarver;
import org.apache.commons.lang3.mutable.MutableBoolean;

// 在统一液面生成后雕刻干洞；按原始密度保留隔水壳，不读取邻区块或依赖雕刻顺序。
public final class PlanetDryCaveCarver extends CaveWorldCarver {
    public PlanetDryCaveCarver() {
        super(CaveCarverConfiguration.CODEC);
    }

    @Override
    public boolean carve(CarvingContext context, CaveCarverConfiguration config, ChunkAccess chunk,
                         Function<BlockPos, Holder<Biome>> biomes, RandomSource random, Aquifer aquifer,
                         ChunkPos source, CarvingMask mask) {
        boolean carved = super.carve(context, config, chunk, biomes, random, aquifer, source, mask);
        int x = source.getMiddleBlockX();
        int z = source.getMiddleBlockZ();
        if (!biomes.apply(new BlockPos(x, 70, z)).is(ModBiomes.ICE_MATRIX_RIFT) || random.nextFloat() > 0.55F) {
            return carved;
        }
        double heading = random.nextDouble() * Math.PI * 2.0;
        // 一串窄而深的椭圆断面沿缓弯轴线接合，形成连续峡谷而非散落天井。
        for (int step = 0; step < 9; step++) {
            double radius = 5.5 + random.nextDouble() * 3.0;
            double cx = x + Math.cos(heading) * (step - 4.0) * 7.0;
            double cz = z + Math.sin(heading) * (step - 4.0) * 7.0;
            double cy = 79.0 + random.nextDouble() * 8.0;
            carved |= carveEllipsoid(context, config, chunk, biomes, aquifer, cx, cy, cz,
                    radius, 25.0 + random.nextDouble() * 10.0, mask,
                    (ctx, nx, ny, nz, y) -> nx * nx + ny * ny + nz * nz >= 1.0);
            heading += (random.nextDouble() - 0.5) * 0.14;
        }
        return carved;
    }

    @Override
    protected boolean carveBlock(CarvingContext context, CaveCarverConfiguration config, ChunkAccess chunk,
                                 Function<BlockPos, Holder<Biome>> biomes, CarvingMask mask,
                                 BlockPos.MutableBlockPos pos, BlockPos.MutableBlockPos below,
                                 Aquifer aquifer, MutableBoolean reachedSurface) {
        if (pos.getY() < 6 || !canReplaceBlock(config, chunk.getBlockState(pos))) return false;
        if (!isSeparatedFromSea(context.randomState().router().initialDensityWithoutJaggedness(), pos)) return false;
        chunk.setBlockState(pos, CAVE_AIR, false);
        return true;
    }

    public static boolean isSeparatedFromSea(net.minecraft.world.level.levelgen.DensityFunction terrain, BlockPos pos) {
        if (pos.getY() > 64) return true;
        // 每个可雕刻位置距原始海水至少两格实心岩层；跨区块同样使用这条规则。
        int top = Math.min(63, pos.getY() + 2);
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                if (terrain.compute(new SinglePointContext(pos.getX() + dx, top, pos.getZ() + dz)) <= 0.0) return false;
            }
        }
        return true;
    }
}
