package com.ptr5409.planetary.worldgen;

import com.mojang.logging.LogUtils;
import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.block.CavityFormBlock;
import com.ptr5409.planetary.block.CorrosionColumnBlock;
import com.ptr5409.planetary.block.FourWayModelBlock;
import com.ptr5409.planetary.registry.ModBlocks;
import com.ptr5409.planetary.registry.ModFluids;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HugeMushroomBlock;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

// 检查真实新区块的器官关系、跨区块完整性与切开胞团后的内表面保留。
@GameTestHolder(PlanetaryStray.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ThermalVentCheck {
    @GameTest(template = "worldgen_check", timeoutTicks = 1200)
    public static void thermalReefGeneratesCompleteOrganisms(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
                new ResourceLocation(PlanetaryStray.MOD_ID, "planet_ix")));
        var generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var state = level.getChunkSource().randomState();
        Map<ThermalVentPlan.Kind, ThermalVentPlan.Layout> selected = new EnumMap<>(ThermalVentPlan.Kind.class);
        for (int gx = 600; gx < 660 && selected.size() < 3; gx++) {
            for (int gz = -660; gz < -600 && selected.size() < 3; gz++) {
                for (boolean spires : new boolean[]{false, true}) {
                    var chunk = new ChunkPos((gx * PlanetColumnFeature.CELL + (spires ? 1 : 12)) >> 4,
                            (gz * PlanetColumnFeature.CELL + (spires ? 1 : 12)) >> 4);
                    for (var layout : PlanetColumnFeature.layouts(generator, state, level.getSeed(), chunk, level, spires)) {
                        if (layout.kind() == ThermalVentPlan.Kind.MATURE) {
                            if (layout.blocks().keySet().stream().map(ChunkPos::new).distinct().count() < 2) continue;
                            if (java.util.stream.Stream.of(ModBlocks.BONE_FORM.get(), ModBlocks.SIEVE_FORM.get(), ModBlocks.CORROSION_COLUMN.get())
                                    .anyMatch(block -> layout.blocks().values().stream().noneMatch(value -> value.is(block)))) continue;
                        }
                        selected.putIfAbsent(layout.kind(), layout);
                    }
                }
            }
        }
        helper.assertTrue(selected.size() == 3, "Need natural mature, juvenile and stalagmite examples: " + selected.keySet());
        for (var layout : selected.values()) {
            var chunks = new HashSet<ChunkPos>();
            layout.blocks().keySet().forEach(pos -> chunks.add(new ChunkPos(pos)));
            for (var chunk : chunks) level.getChunk(chunk.x, chunk.z);
            for (var entry : layout.blocks().entrySet()) {
                var pos = entry.getKey();
                var block = level.getBlockState(pos);
                helper.assertTrue(block.equals(entry.getValue()), "Cross-chunk layout differs at " + pos + ": " + block + " expected " + entry.getValue());
                if (block.is(ModBlocks.VALVE_FORM.get())) {
                    helper.assertTrue(pos.getY() >= 65 && level.getBlockState(pos.below()).is(ModBlocks.CONVECTION_COLUMN.get()),
                            "Gill must rise above the sea on a trachea: " + pos);
                }
                if (block.is(ModBlocks.SIEVE_FORM.get())) helper.assertTrue(level.getBlockState(pos.below()).is(ModBlocks.CAVITY_FORM.get()),
                        "Mouth must sit on a cavity: " + pos);
                if (block.is(ModBlocks.BONE_FORM.get())) {
                    Direction towardsPipe = block.getValue(FourWayModelBlock.FACING).getOpposite();
                    helper.assertTrue(level.getBlockState(pos.relative(towardsPipe)).is(ModBlocks.CONVECTION_COLUMN.get()), "Bone must attach to a trachea: " + pos);
                }
                if ((block.is(ModBlocks.BONE_FORM.get()) || block.is(ModBlocks.SIEVE_FORM.get())) && pos.getY() < 64) {
                    helper.assertTrue(block.getFluidState().is(ModFluids.SOURCE.get()), "Submerged organ must retain liquid ammonia");
                }
                if (layout.kind() == ThermalVentPlan.Kind.JUVENILE) helper.assertTrue(pos.getY() < 63 && block.is(ModBlocks.IMMATURE_COLUMN.get()),
                        "Juveniles are short naked submerged tubes");
            }
            var recomputed = PlanetColumnFeature.layouts(generator, state, level.getSeed(), chunks.iterator().next(), level,
                    layout.kind() == ThermalVentPlan.Kind.STALAGMITE).stream().filter(plan -> plan.root().equals(layout.root())).findFirst();
            helper.assertTrue(recomputed.isPresent() && recomputed.get().blocks().equals(layout.blocks()), "Layout must be independent of writing chunk");
            LogUtils.getLogger().info("THERMAL_VENT kind={} root={} blocks={} chunks={}", layout.kind(), layout.root(), layout.blocks().size(), chunks.size());
        }
        helper.succeed();
    }

    @GameTest(template = "worldgen_check", timeoutTicks = 1200)
    public static void lakeHabitatsAndCoasts(GameTestHelper helper) {
        var level = helper.getLevel().getServer().getLevel(ResourceKey.create(Registries.DIMENSION,
                new ResourceLocation(PlanetaryStray.MOD_ID, "planet_ix")));
        var generator = (NoiseBasedChunkGenerator) level.getChunkSource().getGenerator();
        var state = level.getChunkSource().randomState();
        boolean inlandHabitat = false;
        int shoreSamples = 0;
        for (int x = -1024; x <= 1024; x += 32) {
            for (int z = -1024; z <= 1024; z += 32) {
                int y = generator.getBaseHeight(x, z, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, level, state) - 1;
                if (y >= 59 && y <= 64) {
                    int nextY = generator.getBaseHeight(x + 1, z, net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR_WG, level, state) - 1;
                    helper.assertTrue(Math.abs(nextY - y) <= 5,
                            "Near-shore height should blend instead of forming threshold pillars: " + x + "," + z + " " + y + " -> " + nextY);
                    shoreSamples++;
                }
                if (inlandHabitat) continue;
                var biome = generator.getBiomeSource().getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(x), 15,
                        net.minecraft.core.QuartPos.fromBlock(z), state.sampler());
                if (biome.is(com.ptr5409.planetary.registry.ModBiomes.AMMONIA_SEA)) continue;
                var chunk = new ChunkPos(x >> 4, z >> 4);
                var plans = PlanetColumnFeature.layouts(generator, state, level.getSeed(), chunk, level, false);
                for (var plan : plans) {
                    var rootBiome = generator.getBiomeSource().getNoiseBiome(net.minecraft.core.QuartPos.fromBlock(plan.root().getX()),
                            15, net.minecraft.core.QuartPos.fromBlock(plan.root().getZ()), state.sampler());
                    if (!rootBiome.is(com.ptr5409.planetary.registry.ModBiomes.AMMONIA_SEA)) {
                        var bed = PlanetColumnFeature.liquidBed(generator, state, level, plan.root().getX(), plan.root().getZ());
                        helper.assertTrue(bed != null && bed.depth() >= 6, "Every inland organism needs six continuous liquid cells");
                        inlandHabitat = true;
                        LogUtils.getLogger().info("THERMAL_LAKE root={} biome={} depth={}", plan.root(), rootBiome.unwrapKey(), bed.depth());
                        break;
                    }
                }
            }
        }
        helper.assertTrue(shoreSamples > 50 && inlandHabitat, "Need sampled smooth coasts and an organism outside the sea biome");
        int mature = 0, juvenile = 0, spires = 0;
        for (int i = 0; i < 128; i++) {
            var organism = ThermalVentPlan.organism(0, 0, i * 71413L, (x, z) -> 50, 64);
            if (organism != null) {
                if (organism.kind() == ThermalVentPlan.Kind.MATURE) mature++; else juvenile++;
            }
            if (ThermalVentPlan.stalagmite(0, 0, i * 71413L, (x, z) -> 50, 64) != null) spires++;
        }
        helper.assertTrue(mature > 65 && juvenile > 12 && spires > 40, "Suitable lake beds must have common mature, juvenile and spire populations");
        helper.assertTrue(ThermalVentPlan.organism(0, 0, 1, (x, z) -> 58, 64) == null,
                "Five-deep pools should not spawn organisms");
        LogUtils.getLogger().info("THERMAL_DENSITY mature={} juvenile={} spires={} coastalSamples={}", mature, juvenile, spires, shoreSamples);
        helper.succeed();
    }

    @GameTest(template = "worldgen_check", timeoutTicks = 80)
    public static void cavityKeepsCutFaceAndModelsDoNotOcclude(GameTestHelper helper) {
        var level = helper.getLevel();
        var left = helper.absolutePos(new BlockPos(1, 2, 1));
        var right = left.east();
        var cells = java.util.Set.of(left, right);
        for (var pos : cells) level.setBlock(pos, CavityFormBlock.clusterState(ModBlocks.CAVITY_FORM.get().defaultBlockState(), pos, cells), 3);
        level.setBlock(right, Blocks.AIR.defaultBlockState(), 3);
        helper.assertFalse(level.getBlockState(left).getValue(HugeMushroomBlock.EAST), "Cut face must retain inner tissue after breaking outer cell");
        for (var model : new net.minecraft.world.level.block.Block[]{ModBlocks.BONE_FORM.get(), ModBlocks.SIEVE_FORM.get(), ModBlocks.VALVE_FORM.get()}) {
            helper.assertTrue(model.defaultBlockState().getOcclusionShape(level, left).isEmpty(), "Independent organ model must not cull adjacent terrain");
        }
        for (var column : new net.minecraft.world.level.block.Block[]{ModBlocks.CORROSION_COLUMN.get(), ModBlocks.DISSOLUTION_STALAGMITE.get()}) {
            var body = column.defaultBlockState().setValue(CorrosionColumnBlock.TIP, false)
                    .setValue(CorrosionColumnBlock.AMMONIA_LOGGED, true);
            helper.assertTrue(body.canOcclude() && net.minecraft.world.level.block.Block.isShapeFullBlock(body.getOcclusionShape(level, left)),
                    "Solid column bodies must occlude adjacent ammonia faces");
            helper.assertTrue(body.getFluidState().isEmpty(), "Legacy liquid flags must not create fluid inside solid bodies");
            var tip = body.setValue(CorrosionColumnBlock.TIP, true);
            helper.assertTrue(tip.getOcclusionShape(level, left).isEmpty() && tip.getFluidState().is(ModFluids.SOURCE.get()),
                    "The same block type must still retain ammonia around a pointed tip");
        }
        helper.succeed();
    }
}
