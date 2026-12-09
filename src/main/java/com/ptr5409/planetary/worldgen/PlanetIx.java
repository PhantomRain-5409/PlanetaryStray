package com.ptr5409.planetary.worldgen;

import com.ptr5409.planetary.PlanetaryStray;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

// 行星 IX 的维度标识与客户端/世界生成共用判定。
public final class PlanetIx {
    public static final ResourceLocation DIMENSION = new ResourceLocation(PlanetaryStray.MOD_ID, "planet_ix");

    private PlanetIx() { }

    public static boolean isDimension(Object level) {
        return level instanceof Level world && world.dimension().location().equals(DIMENSION);
    }
}
