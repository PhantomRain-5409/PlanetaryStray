package com.ptr5409.planetary.worldgen;

import com.ptr5409.planetary.block.CavityFormBlock;
import com.ptr5409.planetary.block.CorrosionColumnBlock;
import com.ptr5409.planetary.block.FourWayModelBlock;
import com.ptr5409.planetary.registry.ModBlocks;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntBiFunction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

// 完整规划单个热柱生物或石锥；坐标与随机序列不依赖写入区块或区块生成顺序。
final class ThermalVentPlan {
    static final int SEA_LEVEL = 64;
    enum Kind { MATURE, JUVENILE, STALAGMITE }
    record Layout(Kind kind, BlockPos root, Map<BlockPos, BlockState> blocks) { }
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};

    static Layout organism(int x, int z, long seed, ToIntBiFunction<Integer, Integer> terrain, int seaLevel) {
        var floors = cached(terrain);
        int floor = floors.applyAsInt(x, z);
        int depth = seaLevel - 1 - floor;
        if (floor < 5 || depth < PlanetColumnFeature.MIN_LIQUID_DEPTH) return null;
        var random = RandomSource.create(seed);
        if (random.nextFloat() > (depth < 18 ? 0.96F : 0.82F)) return null;
        if (random.nextFloat() < 0.22F) return juvenile(x, z, floor, depth, random);
        int radius = depth >= 20 ? 6 : 4;
        int layers = 1 + random.nextInt(3);
        Direction cavitySide = SIDES[random.nextInt(4)];
        int centerX = x + cavitySide.getStepX() * 2;
        int centerZ = z + cavitySide.getStepZ() * 2;
        var blocks = new LinkedHashMap<BlockPos, BlockState>();
        var cells = new HashSet<BlockPos>();
        var tops = new ArrayList<BlockPos>();
        for (int dx = -radius; dx <= radius; dx++) for (int dz = -radius; dz <= radius; dz++) {
            double edge = dx * dx / (double) (radius * radius) + dz * dz / (double) ((radius - 1) * (radius - 1));
            if (edge > 1.0 + 0.10 * Math.sin(dx * 1.3 + dz)) continue;
            int px = centerX + dx, pz = centerZ + dz;
            int bed = floors.applyAsInt(px, pz);
            // 完整胞团仅选海床起伏温和的地点，避免切掉不适合的一半或生成悬空器官。
            if (bed < 5 || bed > seaLevel - 4 || Math.abs(bed - floor) > 6) return null;
            int count = Math.max(1, layers - (edge > 0.78 ? 1 : 0));
            for (int dy = 1; dy <= count; dy++) cells.add(new BlockPos(px, bed + dy, pz));
            tops.add(new BlockPos(px, bed + count, pz));
        }
        for (BlockPos cell : cells) blocks.put(cell, CavityFormBlock.clusterState(ModBlocks.CAVITY_FORM.get().defaultBlockState(), cell, cells));

        int count = depth >= 20 ? 3 + random.nextInt(3) : 1 + random.nextInt(3);
        Set<Long> usedTubes = new HashSet<>();
        for (int tube = 0; tube < count; tube++) {
            int px = tube == 0 ? x : centerX + random.nextInt(radius - 1) - (radius - 1) / 2;
            int pz = tube == 0 ? z : centerZ + random.nextInt(radius - 1) - (radius - 1) / 2;
            if (!usedTubes.add(BlockPos.asLong(px, 0, pz))) continue;
            int bed = floors.applyAsInt(px, pz);
            int top = seaLevel + (depth >= 20 ? 3 + random.nextInt(10) : 1 + random.nextInt(4));
            for (int y = bed + 1; y <= top; y++) blocks.put(new BlockPos(px, y, pz), ModBlocks.CONVECTION_COLUMN.get().defaultBlockState());
            blocks.put(new BlockPos(px, top + 1, pz), form(ModBlocks.VALVE_FORM.get().defaultBlockState(), SIDES[random.nextInt(4)], top + 1, seaLevel));
            for (int y = bed + layers + 2; y < top - 1; y += 2 + random.nextInt(3)) {
                if (random.nextFloat() > 0.67F) continue;
                Direction side = SIDES[random.nextInt(4)];
                BlockPos rib = new BlockPos(px, y, pz).relative(side);
                blocks.putIfAbsent(rib, form(ModBlocks.BONE_FORM.get().defaultBlockState(), side, y, seaLevel));
            }
        }
        int mouths = 1 + random.nextInt(depth >= 20 ? 4 : 2);
        for (int i = 0; i < mouths; i++) {
            BlockPos support = tops.get(random.nextInt(tops.size()));
            if (!blocks.getOrDefault(support, ModBlocks.CONVECTION_COLUMN.get().defaultBlockState()).is(ModBlocks.CAVITY_FORM.get())) continue;
            BlockPos mouth = support.above();
            blocks.putIfAbsent(mouth, form(ModBlocks.SIEVE_FORM.get().defaultBlockState(), SIDES[random.nextInt(4)], mouth.getY(), seaLevel));
        }
        int rods = 2 + random.nextInt(4);
        for (int i = 0; i < rods; i++) {
            double angle = random.nextDouble() * Math.PI * 2.0;
            int px = centerX + (int) Math.round(Math.cos(angle) * (radius + 1));
            int pz = centerZ + (int) Math.round(Math.sin(angle) * radius);
            int bed = floors.applyAsInt(px, pz);
            if (bed < 5 || bed > seaLevel - 3 || Math.abs(bed - floor) > 6) continue;
            int height = Math.max(2, Math.min(seaLevel - bed - 2, 3 + random.nextInt(Math.max(3, depth / 2))));
            for (int dy = 1; dy <= height; dy++) blocks.putIfAbsent(new BlockPos(px, bed + dy, pz),
                    ModBlocks.CORROSION_COLUMN.get().defaultBlockState());
        }
        // 气管覆盖胞团处视为连接器官；剩余腔胞的六面状态只取决于最终胞团集合。
        cells.removeIf(pos -> !blocks.get(pos).is(ModBlocks.CAVITY_FORM.get()));
        for (BlockPos cell : cells) blocks.put(cell, CavityFormBlock.clusterState(ModBlocks.CAVITY_FORM.get().defaultBlockState(), cell, cells));
        return new Layout(Kind.MATURE, new BlockPos(x, floor, z), Map.copyOf(blocks));
    }

    private static Layout juvenile(int x, int z, int floor, int depth, RandomSource random) {
        var blocks = new LinkedHashMap<BlockPos, BlockState>();
        int height = Math.min(depth - 1, 2 + random.nextInt(5));
        for (int dy = 1; dy <= height; dy++) blocks.put(new BlockPos(x, floor + dy, z), ModBlocks.IMMATURE_COLUMN.get().defaultBlockState());
        if (height >= 4 && random.nextBoolean()) {
            Direction side = SIDES[random.nextInt(4)];
            BlockPos branch = new BlockPos(x, floor + 2, z).relative(side);
            blocks.put(branch, ModBlocks.IMMATURE_COLUMN.get().defaultBlockState());
            blocks.put(branch.above(), ModBlocks.IMMATURE_COLUMN.get().defaultBlockState());
        }
        return new Layout(Kind.JUVENILE, new BlockPos(x, floor, z), Map.copyOf(blocks));
    }

    static Layout stalagmite(int x, int z, long seed, ToIntBiFunction<Integer, Integer> terrain, int seaLevel) {
        int floor = terrain.applyAsInt(x, z);
        int depth = seaLevel - 1 - floor;
        if (floor < 5 || depth < PlanetColumnFeature.MIN_LIQUID_DEPTH) return null;
        var random = RandomSource.create(seed ^ 0x47A59D23L);
        if (random.nextFloat() > 0.55F) return null;
        int height = Math.min(depth - 1, 6 + random.nextInt(13));
        int baseRadius = depth >= 18 ? 3 : 2;
        double phase = random.nextDouble() * Math.PI * 2.0;
        double stretch = 0.85 + random.nextDouble() * 0.3;
        double leanX = (random.nextDouble() - 0.5) * 1.5;
        double leanZ = (random.nextDouble() - 0.5) * 1.5;
        var blocks = new LinkedHashMap<BlockPos, BlockState>();
        for (int dx = -baseRadius; dx <= baseRadius; dx++) for (int dz = -baseRadius; dz <= baseRadius; dz++) {
            double angle = Math.atan2(dz, dx);
            double edge = baseRadius + 0.35 + 0.35 * Math.sin(angle * 3.0 + phase)
                    + 0.20 * Math.cos(angle * 5.0 - phase);
            double radial = Math.hypot((dx - leanX) / stretch, (dz - leanZ) * stretch) / edge;
            double ridge = 1.0 + 0.14 * Math.sin(angle * 2.0 + phase)
                    + 0.10 * Math.sin(dx * 2.3 + dz * 1.7 + phase);
            int columnHeight = (int) Math.round(height * Math.pow(Math.max(0, 1.0 - radial), 1.1) * ridge);
            if (columnHeight < 1) continue;
            int bed = terrain.applyAsInt(x + dx, z + dz);
            if (Math.abs(bed - floor) > 4 || bed > seaLevel - 3) return null;
            int top = Math.min(seaLevel - 2, floor + columnHeight);
            for (int y = bed + 1; y <= top; y++) blocks.put(new BlockPos(x + dx, y, z + dz),
                    ModBlocks.DISSOLUTION_STALAGMITE.get().defaultBlockState().setValue(CorrosionColumnBlock.TIP, y == top)
                            .setValue(CorrosionColumnBlock.AMMONIA_LOGGED, y == top));
        }
        return new Layout(Kind.STALAGMITE, new BlockPos(x, floor, z), Map.copyOf(blocks));
    }

    private static BlockState form(BlockState state, Direction direction, int y, int seaLevel) {
        return state.setValue(FourWayModelBlock.FACING, direction).setValue(FourWayModelBlock.AMMONIA_LOGGED, y < seaLevel);
    }
    private static ToIntBiFunction<Integer, Integer> cached(ToIntBiFunction<Integer, Integer> terrain) {
        Map<Long, Integer> values = new HashMap<>();
        return (x, z) -> values.computeIfAbsent(BlockPos.asLong(x, 0, z), key -> terrain.applyAsInt(x, z));
    }
}
