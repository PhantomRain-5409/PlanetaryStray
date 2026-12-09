package com.ptr5409.planetary.registry;

import com.ptr5409.planetary.PlanetaryStray;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.pathfinder.BlockPathTypes;
import net.minecraft.world.level.material.Fluid;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fluids.ForgeFlowingFluid;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

// 行星 IX 液态氨流体注册。
public final class ModFluids {
    public static final DeferredRegister<FluidType> FLUID_TYPES =
            DeferredRegister.create(ForgeRegistries.Keys.FLUID_TYPES, PlanetaryStray.MOD_ID);
    public static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(ForgeRegistries.FLUIDS, PlanetaryStray.MOD_ID);

    public static final RegistryObject<FluidType> AMMONIA_TYPE = FLUID_TYPES.register("liquid_ammonia",
            () -> new FluidType(FluidType.Properties.create()
                    .descriptionId("block.planetary_stray.liquid_ammonia")
                    .density(682).viscosity(1100).temperature(190).lightLevel(4)
                    .canDrown(false).canSwim(true).canExtinguish(false)
                    .pathType(BlockPathTypes.WATER).adjacentPathType(BlockPathTypes.WATER)) {
                @Override
                public void initializeClient(Consumer<IClientFluidTypeExtensions> consumer) {
                    consumer.accept(new IClientFluidTypeExtensions() {
                        private static final ResourceLocation STILL = new ResourceLocation("minecraft", "block/water_still");
                        private static final ResourceLocation FLOW = new ResourceLocation("minecraft", "block/water_flow");
                        @Override public ResourceLocation getStillTexture() { return STILL; }
                        @Override public ResourceLocation getFlowingTexture() { return FLOW; }
                        @Override public int getTintColor() { return 0xDCCDF5F1; }
                        @Override public ResourceLocation getOverlayTexture() {
                            return new ResourceLocation("minecraft", "block/water_overlay");
                        }
                        @Override public ResourceLocation getRenderOverlayTexture(net.minecraft.client.Minecraft client) {
                            return new ResourceLocation("minecraft", "textures/misc/underwater.png");
                        }
                        @Override
                        public org.joml.Vector3f modifyFogColor(net.minecraft.client.Camera camera, float partial,
                                net.minecraft.client.multiplayer.ClientLevel level, int distance, float darken,
                                org.joml.Vector3f color) {
                            return new org.joml.Vector3f(0.22F, 0.40F, 0.43F);
                        }
                        @Override
                        public void modifyFogRender(net.minecraft.client.Camera camera,
                                net.minecraft.client.renderer.FogRenderer.FogMode mode, float distance, float partial,
                                float near, float far, com.mojang.blaze3d.shaders.FogShape shape) {
                            com.mojang.blaze3d.systems.RenderSystem.setShaderFogStart(0.0F);
                            com.mojang.blaze3d.systems.RenderSystem.setShaderFogEnd(Math.min(distance, 28.0F));
                            com.mojang.blaze3d.systems.RenderSystem.setShaderFogShape(com.mojang.blaze3d.shaders.FogShape.SPHERE);
                        }
                    });
                }
            });

    public static final RegistryObject<Fluid> FLOWING = FLUIDS.register("flowing_liquid_ammonia",
            () -> new ForgeFlowingFluid.Flowing(properties()));
    public static final RegistryObject<Fluid> SOURCE = FLUIDS.register("liquid_ammonia",
            () -> new ForgeFlowingFluid.Source(properties()));

    private static ForgeFlowingFluid.Properties properties() {
        return new ForgeFlowingFluid.Properties(AMMONIA_TYPE, SOURCE, FLOWING)
                .bucket(ModItems.LIQUID_AMMONIA_BUCKET)
                .block(() -> (net.minecraft.world.level.block.LiquidBlock) ModBlocks.LIQUID_AMMONIA.get())
                .slopeFindDistance(4).levelDecreasePerBlock(1).tickRate(10).explosionResistance(100.0F);
    }

    private ModFluids() { }
}
