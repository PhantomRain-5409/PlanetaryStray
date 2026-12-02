package com.ptr5409.planetary.worldgen;

import com.ptr5409.planetary.PlanetaryStray;
import com.ptr5409.planetary.config.MoonConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.util.Mth;

// 阴阳条带与固定极区共用的坐标规则，不读取或修改区块。
public final class MoonRegions {
    public static final ResourceLocation MOON = new ResourceLocation(PlanetaryStray.MOD_ID, "moon");

    private MoonRegions() {
    }

    public static boolean isMoon(Object level) {
        return level instanceof Level world && world.dimension().location().equals(MOON);
    }

    public static boolean isDay(int x) {
        return Math.floorMod(Math.floorDiv(x, MoonConfig.stripeLength()), 2) == 0;
    }

    public static int skyLight(int vanillaLight, int x) {
        int transition = MoonConfig.transitionWidth();
        double weight = isDay(x) ? 1.0 : 0.0;
        if (transition > 0) {
            double offset = Math.floorMod(x, MoonConfig.stripeLength()) + 0.5;
            double distance = Math.min(offset, MoonConfig.stripeLength() - offset);
            // 在边界两侧取同一条平滑曲线；按方块中心采样，窄条带也不会退化成全边界。
            double t = Mth.clamp(0.5 + (isDay(x) ? distance : -distance) / transition, 0.0, 1.0);
            weight = t * t * (3.0 - 2.0 * t);
        }
        int surfaceLight = (int) Math.round(8.0 * weight);
        return Math.max(0, vanillaLight - (15 - surfaceLight));
    }

    public static double poleDistance(int x, int z) {
        return Math.hypot((double) x - MoonConfig.poleX(), (double) z - MoonConfig.poleZ());
    }

    public static boolean isPole(int x, int z) {
        return poleDistance(x, z) <= MoonConfig.poleRadius();
    }

    public static double poleWeight(int x, int z) {
        double radius = MoonConfig.poleRadius();
        double blend = Math.min(32.0, radius * 0.25);
        double t = Mth.clamp((poleDistance(x, z) - radius) / blend, 0.0, 1.0);
        return 1.0 - t * t * (3.0 - 2.0 * t);
    }

    public static double poleDome(int x, int z) {
        double t = Math.max(0.0, 1.0 - poleDistance(x, z) / MoonConfig.poleRadius());
        return 10.0 * t * t;
    }
}
