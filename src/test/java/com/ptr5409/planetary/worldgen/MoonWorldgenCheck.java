package com.ptr5409.planetary.worldgen;

import com.mojang.logging.LogUtils;
import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.registry.ModBlocks;
import com.ptr5409.planetary.registry.ModFluids;
import com.ptr5409.planetary.config.MoonConfig;
import com.ptr5409.planetary.machine.MachineBlockEntity;
import com.ptr5409.planetary.item.WrenchItem;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.DensityFunction.SinglePointContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraftforge.gametest.GameTestHolder;
import net.minecraftforge.gametest.PrefixGameTestTemplate;

// 防止维度资源无法加载、群系缺失及高度查询与真实地形分离。
@GameTestHolder(PlanetaryStray.MOD_ID)
@PrefixGameTestTemplate(false)
public final class MoonWorldgenCheck {
    @GameTest(template = "worldgen_check", timeoutTicks = 1200)
    public static void terrain(GameTestHelper helper) {
        helper.assertTrue(helper.getLevel().getServer().getRecipeManager()
                        .getAllRecipesFor(com.ptr5409.planetary.registry.ModMachineRecipes.TYPE).size() == 69,
                "All industrial machine recipes must load from JSON");
        ServerLevel moon = helper.getLevel().getServer().getLevel(ResourceKey.create(
                Registries.DIMENSION, new ResourceLocation(PlanetaryStray.MOD_ID, "moon")));
        helper.assertTrue(moon != null, "Lunar dimension was not loaded");
        NoiseBasedChunkGenerator generator = (NoiseBasedChunkGenerator) moon.getChunkSource().getGenerator();
        checkRegions(helper, moon, generator);
        for (long seed : new long[]{moon.getSeed(), 5409L, -1729L}) {
            RandomState state = RandomState.create(generator.generatorSettings().value(),
                    moon.registryAccess().registryOrThrow(Registries.NOISE).asLookup(), seed);
            checkSeed(helper, moon, generator, state, seed, seed == moon.getSeed());
        }
    }

    @GameTest(template = "worldgen_check", timeoutTicks = 400)
    public static void planetIxDimensionAndTerrainLoad(GameTestHelper helper) {
        ServerLevel planet = helper.getLevel().getServer().getLevel(ResourceKey.create(
                Registries.DIMENSION, new ResourceLocation(PlanetaryStray.MOD_ID, "planet_ix")));
        helper.assertTrue(planet != null, "Planet IX dimension was not loaded");
        var generator = (NoiseBasedChunkGenerator) planet.getChunkSource().getGenerator();
        RandomState state = RandomState.create(generator.generatorSettings().value(),
                planet.registryAccess().registryOrThrow(Registries.NOISE).asLookup(), planet.getSeed());
        int surface = generator.getBaseHeight(8, 8, Heightmap.Types.WORLD_SURFACE_WG, planet, state);
        helper.assertTrue(surface >= 20 && surface <= 170,
                "Planet IX surface should remain near the configured ammonia sea level, actual=" + surface);
        helper.assertTrue(planet.getMinBuildHeight() == 0 && planet.getMaxBuildHeight() == 320,
                "Planet IX build range should be Y=0..319");
        Map<String, Integer> biomes = new LinkedHashMap<>();
        BlockPos ammoniaSample = null;
        BlockPos stormSample = null;
        for (int x = 8192; x <= 12288; x += 128) {
            for (int z = 8192; z <= 12288; z += 128) {
                var biome = generator.getBiomeSource().getNoiseBiome(
                        QuartPos.fromBlock(x), 0, QuartPos.fromBlock(z), state.sampler());
                String name = biome.unwrapKey().orElseThrow().location().getPath();
                biomes.merge(name, 1, Integer::sum);
                if (name.equals("ammonia_sea") && ammoniaSample == null) ammoniaSample = new BlockPos(x, 0, z);
                if (name.equals("storm_wasteland") && stormSample == null) stormSample = new BlockPos(x, 0, z);
            }
        }
        for (String name : new String[]{"ice_matrix_wasteland", "ice_matrix_rift", "ammonia_sea", "storm_wasteland"}) {
            helper.assertTrue(biomes.getOrDefault(name, 0) > 0,
                    "Planet IX biome should occur in deterministic climate samples: " + name + " " + biomes);
        }
        helper.assertTrue(ammoniaSample != null, "Noise samples should include ammonia seas");
        var seaChunk = planet.getChunk(ammoniaSample.getX() >> 4, ammoniaSample.getZ() >> 4);
        boolean foundAmmonia = false;
        for (int x = 0; x < 16 && !foundAmmonia; x++) {
            for (int z = 0; z < 16 && !foundAmmonia; z++) {
                for (int y = 40; y <= 64; y++) {
                    if (seaChunk.getFluidState(new BlockPos((ammoniaSample.getX() & ~15) + x, y,
                            (ammoniaSample.getZ() & ~15) + z)).is(ModFluids.SOURCE.get())) {
                        foundAmmonia = true;
                        break;
                    }
                }
            }
        }
        helper.assertTrue(foundAmmonia, "Generated ammonia sea chunks should contain liquid ammonia");

        int localX = ammoniaSample.getX() & 15;
        int localZ = ammoniaSample.getZ() & 15;
        int floorY = seaChunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ) - 1;
        var floor = seaChunk.getBlockState(new BlockPos(ammoniaSample.getX(), floorY, ammoniaSample.getZ()));
        helper.assertTrue(floorY >= 22 && (floor.is(ModBlocks.ALKANE_ICE_MATRIX.get()) || floor.is(ModBlocks.ICE_VII.get())),
                "Ammonia sea floors should have an alkane cap with ice VII surface patches");

        helper.assertTrue(stormSample != null, "Noise samples should include storm wastelands");
        boolean foundCloudBlock = false;
        for (int dx = -2; dx <= 2 && !foundCloudBlock; dx++) {
            var stormChunk = planet.getChunk((stormSample.getX() >> 4) + dx, stormSample.getZ() >> 4);
            for (int x = 0; x < 16 && !foundCloudBlock; x++) {
                for (int z = 0; z < 16 && !foundCloudBlock; z++) {
                    for (int y : new int[]{142, 181, 222}) {
                        var block = stormChunk.getBlockState(new BlockPos(stormChunk.getPos().getMinBlockX() + x, y,
                                stormChunk.getPos().getMinBlockZ() + z)).getBlock();
                        if (block == ModBlocks.AMMONIA_ICE_CLOUD.get() || block == ModBlocks.METHANE_ICE_CLOUD.get()
                                || block == ModBlocks.HELIUM_ICE_CLOUD.get() || block == ModBlocks.HYDROGEN_ICE_CLOUD.get()) {
                            foundCloudBlock = true;
                            break;
                        }
                    }
                }
            }
        }
        helper.assertTrue(foundCloudBlock, "Storm wasteland regions should contain physical cloud ribbons separated by gaps");
        helper.succeed();
    }

    @GameTest(template = "worldgen_check", timeoutTicks = 400)
    public static void generatorPowersRecipeMachine(GameTestHelper helper) {
        BlockPos generatorPos = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos analyzerPos = generatorPos.east();
        helper.getLevel().setBlockAndUpdate(generatorPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState());
        helper.getLevel().setBlockAndUpdate(analyzerPos, ModBlocks.ANALYZER.get().defaultBlockState());
        helper.getLevel().setBlockAndUpdate(analyzerPos.above(), ModBlocks.CATALYST_MODULE.get().defaultBlockState());
        var generatorEntity = helper.getLevel().getBlockEntity(generatorPos);
        var analyzerEntity = helper.getLevel().getBlockEntity(analyzerPos);
        helper.assertTrue(generatorEntity instanceof MachineBlockEntity && analyzerEntity instanceof MachineBlockEntity,
                "Industrial blocks must create machine block entities");
        var generator = (MachineBlockEntity) generatorEntity;
        var analyzer = (MachineBlockEntity) analyzerEntity;
        generator.items().insertItem(0, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(PlanetaryStray.MOD_ID, "redstone_fuel_rod"))), false);
        analyzer.items().insertItem(0, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(PlanetaryStray.MOD_ID, "compressed_oxygen_canister"))), false);
        analyzer.items().insertItem(1, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(PlanetaryStray.MOD_ID, "data_card"))), false);
        helper.runAfterDelay(120, () -> {
            helper.assertTrue(generator.items().getStackInSlot(0).isEmpty(), "Generator should consume one fuel rod");
            helper.assertTrue(generator.redstoneEnergy() >= 850 && generator.redstoneEnergy() <= 900,
                    "Generator should spend one redstone energy per analyzer tick, actual=" + generator.redstoneEnergy());
            helper.assertTrue(analyzer.items().getStackInSlot(2).is(
                            net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                                    new ResourceLocation(PlanetaryStray.MOD_ID, "oxygen_data_card"))),
                    "Analyzer should complete its five-second recipe");
            helper.assertTrue((analyzer.statusMask() & MachineBlockEntity.STATUS_POWERED) != 0
                            && (analyzer.statusMask() & MachineBlockEntity.STATUS_CATALYST) != 0,
                    "Machine should expose power and adjacent module status for its GUI icons");
            helper.succeed();
        });
    }

    @GameTest(template = "worldgen_check", timeoutTicks = 80)
    public static void multipleGeneratorsStopSharedNetwork(GameTestHelper helper) {
        BlockPos firstPos = helper.absolutePos(new BlockPos(1, 2, 1));
        BlockPos analyzerPos = firstPos.east();
        BlockPos secondPos = analyzerPos.east();
        helper.getLevel().setBlockAndUpdate(firstPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState());
        helper.getLevel().setBlockAndUpdate(analyzerPos, ModBlocks.ANALYZER.get().defaultBlockState());
        helper.getLevel().setBlockAndUpdate(secondPos, ModBlocks.REDSTONE_GENERATOR.get().defaultBlockState());
        var first = (MachineBlockEntity) helper.getLevel().getBlockEntity(firstPos);
        var analyzer = (MachineBlockEntity) helper.getLevel().getBlockEntity(analyzerPos);
        var second = (MachineBlockEntity) helper.getLevel().getBlockEntity(secondPos);
        var fuel = new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(PlanetaryStray.MOD_ID, "redstone_fuel_rod")));
        first.items().insertItem(0, fuel.copy(), false);
        second.items().insertItem(0, fuel.copy(), false);
        analyzer.items().insertItem(0, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(PlanetaryStray.MOD_ID, "compressed_oxygen_canister"))), false);
        analyzer.items().insertItem(1, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(PlanetaryStray.MOD_ID, "data_card"))), false);
        helper.runAfterDelay(40, () -> {
            helper.assertTrue(first.redstoneEnergy() == 0 && second.redstoneEnergy() == 0,
                    "Conflicting generators must not provide energy");
            helper.assertTrue(!first.items().getStackInSlot(0).isEmpty()
                            && !second.items().getStackInSlot(0).isEmpty(),
                    "Conflicting generators must not consume fuel");
            helper.assertTrue(analyzer.progress() == 0 && analyzer.items().getStackInSlot(1).getCount() == 1,
                    "Shared machine must remain stopped with its inputs intact");
            helper.succeed();
        });
    }

    @GameTest(template = "worldgen_check", timeoutTicks = 80)
    public static void wrenchRecoversMachineAndInventory(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.ANALYZER.get().defaultBlockState());
        var machine = (MachineBlockEntity) helper.getLevel().getBlockEntity(pos);
        machine.items().insertItem(0, new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(PlanetaryStray.MOD_ID, "compressed_oxygen_canister"))), false);
        machine.setRedstoneEnergy(321);
        machine.setProgress(53);
        helper.assertTrue(ModBlocks.ANALYZER.get().getOcclusionShape(helper.getBlockState(pos), helper.getLevel(), pos).isEmpty(),
                "Independent machine geometry should not occlude neighboring block faces");

        var player = helper.makeMockPlayer();
        player.setShiftKeyDown(true);
        player.moveTo(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
        WrenchItem wrench = (WrenchItem) net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(PlanetaryStray.MOD_ID, "wrench"));
        ItemStack wrenchStack = new ItemStack(wrench);
        player.getInventory().setItem(0, wrenchStack);
        BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(pos), net.minecraft.core.Direction.UP, pos, false);
        var result = wrench.useOn(new net.minecraft.world.item.context.UseOnContext(player, InteractionHand.MAIN_HAND, hit));
        helper.assertTrue(result.consumesAction(), "Sneak-right-click with the wrench should remove the machine");
        helper.assertTrue(helper.getBlockState(pos).isAir(), "Wrenched machine should be removed without mining");
        ItemStack recovered = player.getInventory().items.stream()
                .filter(stack -> stack.is(ModBlocks.ANALYZER.get().asItem())).findFirst().orElse(ItemStack.EMPTY);
        helper.assertFalse(recovered.isEmpty(), "Machine block should be returned to inventory");
        var blockData = recovered.getTagElement("BlockEntityTag");
        helper.assertTrue(blockData != null && blockData.contains("Items"), "Machine inventory should be stored on the returned block");
        helper.assertFalse(blockData.contains("RedstoneEnergy") || blockData.contains("Progress"),
                "Runtime energy and processing progress should be cleared on dismantle");
        helper.assertTrue(wrenchStack.getDamageValue() == 1, "Wrench should lose one durability per dismantle");
        helper.succeed();
    }

    @GameTest(template = "worldgen_check", timeoutTicks = 80)
    public static void breakingMachineDropsInventory(GameTestHelper helper) {
        BlockPos pos = helper.absolutePos(new BlockPos(1, 2, 1));
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.ANALYZER.get().defaultBlockState());
        var machine = (MachineBlockEntity) helper.getLevel().getBlockEntity(pos);
        var stored = new ItemStack(net.minecraftforge.registries.ForgeRegistries.ITEMS.getValue(
                new ResourceLocation(PlanetaryStray.MOD_ID, "compressed_oxygen_canister")), 3);
        machine.items().setStackInSlot(0, stored.copy());
        helper.getLevel().destroyBlock(pos, true);
        var drops = helper.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(pos).inflate(2.0));
        helper.assertTrue(drops.stream().anyMatch(drop -> ItemStack.isSameItem(drop.getItem(), stored)
                        && drop.getItem().getCount() == stored.getCount()),
                "Breaking a machine should drop the contents of its inventory slots");
        helper.succeed();
    }

    private static void checkSeed(GameTestHelper helper, ServerLevel moon, NoiseBasedChunkGenerator generator,
                                  RandomState state, long seed, boolean generate) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        Map<String, Double> heights = new HashMap<>();
        Map<String, BlockPos> representatives = new HashMap<>();
        for (int x = -4096; x <= 4096; x += 256) {
            for (int z = -4096; z <= 4096; z += 256) {
                int px = x + 8;
                int pz = z + 8;
                String name = generator.getBiomeSource().getNoiseBiome(px >> 2, 20, pz >> 2, state.sampler())
                        .unwrapKey().orElseThrow().location().getPath();
                double height = state.router().finalDensity().compute(new SinglePointContext(px, 0, pz)) * 4.0;
                helper.assertTrue(Double.isFinite(height) && height >= 24 && height <= 224,
                        "Invalid lunar terrain height");
                counts.merge(name, 1, Integer::sum);
                heights.merge(name, height, Double::sum);
                double region = state.router().continents().compute(new SinglePointContext(px, 0, pz));
                double distance = MoonRegions.poleDistance(px, pz);
                boolean interior = name.equals("moon_pole") ? distance < MoonConfig.poleRadius() - 32
                        : distance > MoonConfig.poleRadius() + 64;
                interior &= switch (name) {
                    case "moon_mare" -> region < -0.6;
                    case "moon_highland" -> region > 0.6;
                    case "moon_wasteland" -> Math.abs(region) < 0.15;
                    default -> true;
                };
                if (interior) {
                    representatives.putIfAbsent(name, new BlockPos(px, 0, pz));
                }
            }
        }
        for (String biome : new String[]{"moon_mare", "moon_wasteland", "moon_highland"}) {
            helper.assertTrue(counts.getOrDefault(biome, 0) > 0 && representatives.containsKey(biome),
                    "Missing biome distribution: " + biome + " seed=" + seed);
            double mean = heights.get(biome) / counts.get(biome);
            LogUtils.getLogger().info("LUNAR_CHECK seed={} biome={} samples={} meanHeight={} sample={}",
                    seed, biome, counts.get(biome), mean, representatives.get(biome));
        }
        helper.assertTrue(heights.get("moon_highland") / counts.get("moon_highland")
                        > heights.get("moon_mare") / counts.get("moon_mare") + 45.0,
                "Highland relief does not match the biome layout");
        if (generate) {
            representatives.forEach((biome, pos) -> checkChunk(helper, moon, generator, state, biome, pos));
        }
    }

    private static void checkChunk(GameTestHelper helper, ServerLevel moon, NoiseBasedChunkGenerator generator,
                                   RandomState state, String biome, BlockPos pos) {
        var chunk = moon.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
        for (int offset : new int[]{0, 7, 8}) {
            int x = pos.getX() + offset;
            int z = pos.getZ();
            var actualChunk = moon.getChunk(x >> 4, z >> 4);
            int actual = actualChunk.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
            int queried = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, moon, state);
            helper.assertTrue(Math.abs(queried - actual - 1) <= 1, "Chunk and height query disagree");
            helper.assertTrue(actualChunk.getBlockState(new BlockPos(x, 0, z)).is(Blocks.BEDROCK), "Missing lunar bedrock");
            helper.assertTrue(actualChunk.getBlockState(new BlockPos(x, 5, z)).is(ModBlocks.NORITE.get()), "Missing norite foundation");
            for (int y = 1; y <= actual; y++) {
                var block = actualChunk.getBlockState(new BlockPos(x, y, z));
                helper.assertTrue(!block.isAir() && block.getFluidState().isEmpty(), "Unexpected hole or fluid in lunar column");
            }
        }
        int y = chunk.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX() & 15, pos.getZ() & 15);
        var top = chunk.getBlockState(pos.atY(y));
        String actualBiome = moon.getBiome(pos.atY(y)).unwrapKey().orElseThrow().location().getPath();
        helper.assertTrue(actualBiome.equals(biome), "Actual chunk biome does not match the sampled interior");
        if (biome.equals("moon_pole")) {
            helper.assertTrue(top.is(ModBlocks.ICE_RICH_MOON_REGOLITH.get()) || top.is(Blocks.PACKED_ICE),
                    "Ice biome lacks icy surface");
            helper.assertTrue(chunk.getBlockState(pos.atY(y - 4)).is(Blocks.PACKED_ICE), "Missing polar ice shell");
        } else if (biome.equals("moon_mare")) {
            helper.assertTrue(top.is(ModBlocks.MOON_MARIA_BASALT.get()) || top.is(ModBlocks.ILMENITE_ORE_GRAVEL.get()),
                    "Mare lacks basalt surface");
        } else if (biome.equals("moon_highland")) {
            helper.assertTrue(chunk.getBlockState(pos.atY(y - 4)).is(ModBlocks.MOON_HIGHLAND_ANORTHOSITE.get()),
                    "Highland lacks anorthosite layer");
        } else {
            helper.assertTrue(chunk.getBlockState(pos.atY(y - 4)).is(ModBlocks.IMPACT_BRECCIA.get()),
                    "Wasteland lacks breccia layer");
        }
        LogUtils.getLogger().info("LUNAR_CHUNK biome={} pos={} topY={} surface={}", biome, pos, y, top);
    }

    private static void checkRegions(GameTestHelper helper, ServerLevel moon, NoiseBasedChunkGenerator generator) {
        int width = MoonConfig.stripeLength();
        int transition = MoonConfig.transitionWidth();
        // 覆盖负坐标、跨周期边界与完整明暗区域，比较有效光照而非原始光照数组。
        for (int x : new int[]{-2 * width, -width, -width / 2 - 1, -1, 0, width / 2,
                width - 1, width, width + width / 2, 2 * width}) {
            var pos = new BlockPos(x, 220, 0);
            moon.getChunk(x >> 4, 0);
            boolean day = Math.floorMod(Math.floorDiv(x, width), 2) == 0;
            int expected = MoonRegions.skyLight(15, x);
            helper.assertTrue(moon.getBrightness(LightLayer.SKY, pos) == expected, "Wrong spatial skylight at " + x);
            helper.assertTrue(moon.getRawBrightness(pos, 0) == expected, "Wrong raw spatial light at " + x);
            LogUtils.getLogger().info("LUNAR_STRIPE x={} day={} sky={}", x, day, moon.getBrightness(LightLayer.SKY, pos));
        }
        helper.assertTrue(MoonRegions.skyLight(15, width / 2) == 8, "Bright stripe interior lost its skylight");
        helper.assertTrue(MoonRegions.skyLight(15, width + width / 2) == 0, "Dark stripe interior is not dark");
        int half = Math.min((transition + 1) / 2, width / 2);
        for (int boundary : new int[]{-width, 0, width}) {
            boolean rising = MoonRegions.isDay(boundary);
            for (int offset = -half; offset < half; offset++) {
                int x = boundary + offset;
                int light = MoonRegions.skyLight(15, x);
                int next = MoonRegions.skyLight(15, x + 1);
                helper.assertTrue(rising ? next >= light : next <= light, "Non-monotonic lighting transition");
                if (transition > 0) {
                    helper.assertTrue(Math.abs(next - light) <= Math.ceil(12.0 / transition), "Abrupt lighting transition");
                }
                helper.assertTrue(MoonRegions.skyLight(15, x + 2 * width) == light, "Lighting lost stripe periodicity");
                helper.assertTrue(MoonRegions.skyLight(0, x) == 0, "Transition brightens underground skylight");
            }
            if (transition >= 6) {
                int atBoundary = MoonRegions.skyLight(15, boundary);
                helper.assertTrue(atBoundary >= 3 && atBoundary <= 5, "Boundary is missing intermediate light");
            }
        }
        var torch = new BlockPos(width + width / 2, 220, 8);
        boolean alreadyForced = moon.getForcedChunks().contains(new ChunkPos(torch).toLong());
        moon.setChunkForced(torch.getX() >> 4, torch.getZ() >> 4, true);
        helper.startSequence().thenIdle(5)
                .thenExecute(() -> moon.setBlockAndUpdate(torch, Blocks.GLOWSTONE.defaultBlockState()))
                .thenWaitUntil(() -> {
                    helper.assertTrue(moon.getBrightness(LightLayer.BLOCK, torch) == 15,
                            "Artificial light suppressed on dark side");
                    helper.assertTrue(moon.getRawBrightness(torch.east(), 0) == 14,
                            "Artificial light did not propagate on dark side");
                })
                .thenExecute(() -> {
                    moon.setBlockAndUpdate(torch, Blocks.AIR.defaultBlockState());
                    if (!alreadyForced) {
                        moon.setChunkForced(torch.getX() >> 4, torch.getZ() >> 4, false);
                    }
                }).thenSucceed();
        RandomState state = moon.getChunkSource().randomState();
        int cx = MoonConfig.poleX();
        int cz = MoonConfig.poleZ();
        int radius = MoonConfig.poleRadius();
        for (int[] offset : new int[][]{{0, 0}, {radius - 16, 0}, {-radius + 16, 0}, {0, radius - 16},
                {0, -radius + 16}, {radius + 16, 0}, {-radius - 16, 0}, {0, radius + 16}, {0, -radius - 16}}) {
            int x = cx + offset[0];
            int z = cz + offset[1];
            boolean polar = MoonRegions.isPole(x, z);
            String biome = generator.getBiomeSource().getNoiseBiome(x >> 2, 20, z >> 2, state.sampler())
                    .unwrapKey().orElseThrow().location().getPath();
            helper.assertTrue(biome.equals("moon_pole") == polar, "Fixed polar boundary mismatch");
        }
        checkChunk(helper, moon, generator, state, "moon_pole", new BlockPos(cx, 0, cz));
        helper.assertTrue(MoonRegions.poleWeight(cx + radius + 32, cz) == 0.0, "Unbounded polar blending");
    }
}
