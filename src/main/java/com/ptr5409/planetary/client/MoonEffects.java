package com.ptr5409.planetary.client;

import com.ptr5409.planetary.PlanetaryStray;
import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterDimensionSpecialEffectsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

// 月面天空使用原版天体渲染入口，去除云层、晨昏染色和大气底色。
@Mod.EventBusSubscriber(modid = PlanetaryStray.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class MoonEffects extends DimensionSpecialEffects {
    public MoonEffects() {
        super(Float.NaN, false, SkyType.NORMAL, false, false);
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float brightness) {
        return Vec3.ZERO;
    }

    @Override
    public boolean isFoggyAt(int x, int y) {
        return false;
    }

    @Override
    public float[] getSunriseColor(float time, float partialTicks) {
        return null;
    }

    @SubscribeEvent
    public static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(new ResourceLocation(PlanetaryStray.MOD_ID, "moon"), new MoonEffects());
    }
}
