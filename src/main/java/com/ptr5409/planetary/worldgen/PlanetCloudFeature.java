package com.ptr5409.planetary.worldgen;

import com.ptr5409.planetary.registry.ModBiomes;
import com.ptr5409.planetary.registry.ModBlocks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

// 长云带沿 Z 横向延展，朝 X 方向的地平线收束；风暴云涡先统一规划，再分区块写入。
public final class PlanetCloudFeature extends Feature<NoneFeatureConfiguration> {
    private static final double TAU = Math.PI * 2.0;
    private static final int STORM_CELL = 320;
    private static final int STORM_RADIUS = 112;
    private static final int[] HEIGHTS = {142, 181, 222};
    private record Vortex(int x, int z, double phase, int palette) { }

    public PlanetCloudFeature() { super(NoneFeatureConfiguration.CODEC); }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        var level = context.level();
        ChunkPos chunk = new ChunkPos(context.origin());
        List<Vortex> storms = planStorms(context, chunk);
        double seedPhase = RandomSource.create(level.getSeed() ^ 0x6D2B79F5L).nextDouble() * TAU;
        boolean placed = false;
        for (int x = chunk.getMinBlockX(); x <= chunk.getMaxBlockX(); x++) {
            for (int z = chunk.getMinBlockZ(); z <= chunk.getMaxBlockZ(); z++) {
                Vortex nearest = null;
                double nearestRadius = STORM_RADIUS;
                for (Vortex storm : storms) {
                    double distance = Math.hypot(x - storm.x, z - storm.z);
                    if (distance < nearestRadius) { nearest = storm; nearestRadius = distance; }
                }
                for (int layer = 0; layer < HEIGHTS.length; layer++) {
                    double phase = seedPhase + layer * 1.83;
                    double wave = 17.0 * Math.sin(z * 0.008 + phase)
                            + 6.0 * Math.sin(z * 0.024 - phase) + 2.0 * Math.sin(z * 0.063 + phase);
                    double coordinate = (x - wave - layer * 31.0 - seedPhase * 23.0) / 104.0;
                    int ribbon = (int) Math.floor(coordinate + 0.5);
                    double distance = Math.abs(coordinate - ribbon) * 104.0;
                    double halfWidth = 19.5 + 4.5 * Math.sin(z * 0.013 + ribbon * 1.7 + phase)
                            + 1.5 * Math.sin(x * 0.10 + z * 0.08);
                    double gapTaper = ribbonEndScale(z * 0.007 + ribbon * 2.1 + phase);
                    halfWidth *= gapTaper;
                    if (layer == 1 && nearest != null) {
                        double vortexTaper = flattenedCap((nearestRadius - 82.0) / 8.0);
                        halfWidth *= vortexTaper;
                    }
                    // 中断和风暴涡周边都通过收窄带宽渐隐，避免整列方块齐刷刷断开。
                    if (halfWidth < 0.75 || distance > halfWidth) continue;
                    int thickness = distance < halfWidth * 0.72 ? 3 : 2;
                    int type = Math.floorMod(ribbon + layer, 4);
                    placed |= fillColumn(level, x, HEIGHTS[layer], z, thickness, cloudState(type));
                }
                if (nearest != null && nearestRadius > 7.0) {
                    double angle = Math.atan2(z - nearest.z, x - nearest.x);
                    double swirl = angle - nearest.phase - nearestRadius * 0.049;
                    int arm = (int) Math.floor((swirl + Math.PI / 4.0) / (Math.PI / 2.0));
                    double delta = Math.atan2(Math.sin(swirl - arm * Math.PI / 2.0),
                            Math.cos(swirl - arm * Math.PI / 2.0));
                    double armDistance = Math.abs(delta) * nearestRadius;
                    double width = (10.0 + nearestRadius * 0.16)
                            * Math.min(1.0, (STORM_RADIUS - nearestRadius) / 13.0);
                    if (armDistance < width) {
                        // 四条独立旋臂使用四种冰云，宽厚中心和薄边缘共同构成叶状轮廓。
                        int type = Math.floorMod(arm + nearest.palette, 4);
                        int thickness = armDistance < width * 0.82 ? 3 : 2;
                        placed |= fillColumn(level, x, HEIGHTS[1], z, thickness, cloudState(type));
                    }
                }
            }
        }
        return placed;
    }

    private static List<Vortex> planStorms(FeaturePlaceContext<NoneFeatureConfiguration> context, ChunkPos chunk) {
        var result = new ArrayList<Vortex>();
        var level = context.level();
        var sampler = level.getLevel().getChunkSource().randomState().sampler();
        var biomes = context.chunkGenerator().getBiomeSource();
        int cellX = Math.floorDiv(chunk.getMinBlockX(), STORM_CELL);
        int cellZ = Math.floorDiv(chunk.getMinBlockZ(), STORM_CELL);
        for (int gx = cellX - 1; gx <= cellX + 1; gx++) {
            for (int gz = cellZ - 1; gz <= cellZ + 1; gz++) {
                var random = RandomSource.create(level.getSeed() ^ gx * 341873128712L ^ gz * 132897987541L);
                int x = gx * STORM_CELL + STORM_CELL / 2 + random.nextInt(65) - 32;
                int z = gz * STORM_CELL + STORM_CELL / 2 + random.nextInt(65) - 32;
                if (!biomes.getNoiseBiome(QuartPos.fromBlock(x), 16, QuartPos.fromBlock(z), sampler)
                        .is(ModBiomes.STORM_WASTELAND)) continue;
                result.add(new Vortex(x, z, random.nextDouble() * TAU, random.nextInt(4)));
            }
        }
        return result;
    }

    private static boolean fillColumn(WorldGenLevel level, int x, int y, int z, int thickness, BlockState cloud) {
        boolean placed = false;
        for (int dy = 0; dy < thickness; dy++) {
            BlockPos pos = new BlockPos(x, y + dy, z);
            if (level.getBlockState(pos).isAir()) {
                level.setBlock(pos, cloud, 2);
                placed = true;
            }
        }
        return placed;
    }

    private static BlockState cloudState(int type) {
        return switch (type) {
            case 0 -> ModBlocks.AMMONIA_ICE_CLOUD.get().defaultBlockState();
            case 1 -> ModBlocks.METHANE_ICE_CLOUD.get().defaultBlockState();
            case 2 -> ModBlocks.HELIUM_ICE_CLOUD.get().defaultBlockState();
            default -> ModBlocks.HYDROGEN_ICE_CLOUD.get().defaultBlockState();
        };
    }

    private static double clamp(double value, double min, double max) {
        return Math.max(min, Math.min(max, value));
    }

    static double ribbonEndScale(double phase) {
        // 在波谷留出缺口；端盖沿延伸方向只占约八格，横向保持宽弧，避免长尖尾。
        double fromGapCenter = Math.abs(Math.atan2(Math.sin(phase + Math.PI / 2.0), Math.cos(phase + Math.PI / 2.0)));
        return flattenedCap((fromGapCenter - 0.18) / 0.056);
    }

    private static double flattenedCap(double progress) {
        double t = clamp(progress, 0.0, 1.0);
        return Math.sqrt(Math.max(0.0, 1.0 - (1.0 - t) * (1.0 - t)));
    }
}
