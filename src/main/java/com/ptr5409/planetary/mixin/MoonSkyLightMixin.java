package com.ptr5409.planetary.mixin;

import com.ptr5409.planetary.worldgen.MoonRegions;
import com.ptr5409.planetary.worldgen.PlanetIx;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LightChunkGetter;
import net.minecraft.world.level.lighting.LightEngine;
import net.minecraft.world.level.lighting.SkyLightEngine;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

// 在客户端渲染和服务端亮度查询的共用入口应用空间天空光，不改变方块光源。
@Mixin(LightEngine.class)
public abstract class MoonSkyLightMixin {
    @Shadow @Final protected LightChunkGetter chunkSource;

    @Inject(method = "getLightValue", at = @At("RETURN"), cancellable = true)
    private void planetary$spatialSkylight(BlockPos pos, CallbackInfoReturnable<Integer> callback) {
        if ((Object) this instanceof SkyLightEngine) {
            if (PlanetIx.isDimension(chunkSource.getLevel())) {
                callback.setReturnValue(8);
            } else if (MoonRegions.isMoon(chunkSource.getLevel())) {
                callback.setReturnValue(MoonRegions.skyLight(callback.getReturnValueI(), pos.getX()));
            }
        }
    }
}
