package com.ptr5409.planetary.worldgen;

import com.ptr5409.planetary.registry.ModFluids;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

// 热柱群落先按格点统一规划，再仅写入当前区块；允许跨群系边缘重建同一完整布局。
public class PlanetColumnFeature extends Feature<NoneFeatureConfiguration> {
    static final int CELL = 26;
    static final int MIN_LIQUID_DEPTH = 6;
    private static final int MAX_CACHED_LAYOUTS = 512;
    private record PlanKey(NoiseBasedChunkGenerator generator, RandomState randomState, long seed,
                           int x, int z, int minY, int maxY, boolean spires) { }
    private static final Map<PlanKey, Optional<ThermalVentPlan.Layout>> PLANS = new LinkedHashMap<>(64, 0.75F, true);
    private final boolean spires;

    public PlanetColumnFeature() { this(false); }
    protected PlanetColumnFeature(boolean spires) { super(NoneFeatureConfiguration.CODEC); this.spires = spires; }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        if (!(context.chunkGenerator() instanceof NoiseBasedChunkGenerator generator)) return false;
        var level = context.level();
        var chunk = new ChunkPos(context.origin());
        var state = level.getLevel().getChunkSource().randomState();
        boolean placed = false;
        for (var layout : layouts(generator, state, level.getSeed(), chunk, level, spires)) {
            // 同一区块内先验证再整体写入，避免把器官盖到已有地物或浮在不匹配地层上。
            boolean clear = layout.blocks().entrySet().stream().filter(entry -> new ChunkPos(entry.getKey()).equals(chunk))
                    .allMatch(entry -> {
                        var existing = level.getBlockState(entry.getKey());
                        return existing.isAir() || existing.getBlock() instanceof net.minecraft.world.level.block.LiquidBlock
                                && existing.getFluidState().getType().isSame(ModFluids.SOURCE.get());
                    });
            if (!clear) continue;
            for (var entry : layout.blocks().entrySet()) {
                if (new ChunkPos(entry.getKey()).equals(chunk)) {
                    level.setBlock(entry.getKey(), entry.getValue(), 2);
                    placed = true;
                }
            }
        }
        return placed;
    }

    static List<ThermalVentPlan.Layout> layouts(NoiseBasedChunkGenerator generator, RandomState state, long seed,
                                               ChunkPos chunk, net.minecraft.world.level.LevelHeightAccessor height, boolean spires) {
        var candidates = candidates(generator, state, seed, chunk, height, spires);
        var organisms = spires ? candidates(generator, state, seed, chunk, height, false) : List.<ThermalVentPlan.Layout>of();
        var result = new ArrayList<ThermalVentPlan.Layout>();
        for (var layout : candidates) {
            if (layout.blocks().keySet().stream().noneMatch(pos -> new ChunkPos(pos).equals(chunk))) continue;
            // 重叠候选按固定坐标顺序取舍，不能由哪个区块先生成决定；石锥避开生命体。
            boolean overlaps = candidates.stream().anyMatch(other -> before(other, layout) && intersects(other, layout))
                    || organisms.stream().anyMatch(other -> intersects(other, layout));
            if (!overlaps) result.add(layout);
        }
        return result;
    }

    private static List<ThermalVentPlan.Layout> candidates(NoiseBasedChunkGenerator generator, RandomState state, long seed,
            ChunkPos chunk, net.minecraft.world.level.LevelHeightAccessor height, boolean spires) {
        var result = new ArrayList<ThermalVentPlan.Layout>();
        int cellX = Math.floorDiv(chunk.getMinBlockX(), CELL), cellZ = Math.floorDiv(chunk.getMinBlockZ(), CELL);
        for (int gx = cellX - 2; gx <= cellX + 2; gx++) for (int gz = cellZ - 2; gz <= cellZ + 2; gz++) {
            long localSeed = seed ^ (long) gx * 341873128712L ^ (long) gz * 132897987541L ^ (spires ? 0x79AC3E51L : 0L);
            var random = RandomSource.create(localSeed);
            int x = gx * CELL + 1 + random.nextInt(CELL - 2);
            int z = gz * CELL + 1 + random.nextInt(CELL - 2);
            // 布局半径最多十一格，额外查看相邻布局，确保冲突判定跨区块一致。
            if (x + 33 < chunk.getMinBlockX() || x - 33 > chunk.getMaxBlockX()
                    || z + 33 < chunk.getMinBlockZ() || z - 33 > chunk.getMaxBlockZ()) continue;
            var key = new PlanKey(generator, state, localSeed, x, z, height.getMinBuildHeight(), height.getMaxBuildHeight(), spires);
            Optional<ThermalVentPlan.Layout> cached;
            synchronized (PLANS) { cached = PLANS.get(key); }
            if (cached == null) {
                cached = Optional.ofNullable(plan(generator, state, height, x, z, localSeed, spires));
                synchronized (PLANS) {
                    PLANS.put(key, cached);
                    while (PLANS.size() > MAX_CACHED_LAYOUTS) PLANS.remove(PLANS.keySet().iterator().next());
                }
            }
            cached.ifPresent(result::add);
        }
        return result;
    }

    private static ThermalVentPlan.Layout plan(NoiseBasedChunkGenerator generator, RandomState state,
            net.minecraft.world.level.LevelHeightAccessor height, int x, int z, long localSeed, boolean spires) {
        // 只查原始液柱；不可变布局在锁外计算，安全发布并有界缓存，不保存区块或世界引用。
        var beds = new java.util.HashMap<Long, LiquidBed>();
        java.util.function.BiFunction<Integer, Integer, LiquidBed> bedAt = (px, pz) -> beds.computeIfAbsent(
                BlockPos.asLong(px, 0, pz), key -> liquidBed(generator, state, height, px, pz));
        var bed = bedAt.apply(x, z);
        if (bed == null || bed.depth() < MIN_LIQUID_DEPTH) return null;
        java.util.function.ToIntBiFunction<Integer, Integer> floor = (px, pz) -> {
            var neighbor = bedAt.apply(px, pz);
            return neighbor != null && neighbor.surface() == bed.surface() ? neighbor.floor() : -320;
        };
        return spires ? ThermalVentPlan.stalagmite(x, z, localSeed, floor, bed.surface() + 1)
                : ThermalVentPlan.organism(x, z, localSeed, floor, bed.surface() + 1);
    }

    private static boolean before(ThermalVentPlan.Layout a, ThermalVentPlan.Layout b) {
        return a.root().getX() < b.root().getX() || a.root().getX() == b.root().getX() && a.root().getZ() < b.root().getZ();
    }

    private static boolean intersects(ThermalVentPlan.Layout a, ThermalVentPlan.Layout b) {
        if (Math.abs(a.root().getX() - b.root().getX()) > 22 || Math.abs(a.root().getZ() - b.root().getZ()) > 22) return false;
        return a.blocks().keySet().stream().anyMatch(b.blocks()::containsKey);
    }

    record LiquidBed(int floor, int surface) {
        int depth() { return surface - floor; }
    }

    static LiquidBed liquidBed(NoiseBasedChunkGenerator generator, RandomState state,
                              net.minecraft.world.level.LevelHeightAccessor height, int x, int z) {
        int floor = generator.getBaseHeight(x, z, Heightmap.Types.OCEAN_FLOOR_WG, height, state) - 1;
        if (floor < height.getMinBuildHeight() || floor + MIN_LIQUID_DEPTH >= height.getMaxBuildHeight()) return null;
        var column = generator.getBaseColumn(x, z, height, state);
        int surface = floor;
        while (surface + 1 < height.getMaxBuildHeight()
                && column.getBlock(surface + 1).getFluidState().getType().isSame(ModFluids.SOURCE.get())) surface++;
        return surface > floor ? new LiquidBed(floor, surface) : null;
    }
}
