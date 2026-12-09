package com.ptr5409.planetary.mixin.client;

import com.ptr5409.planetary.worldgen.MoonRegions;
import com.ptr5409.planetary.worldgen.PlanetIx;
import com.ptr5409.planetary.PlanetaryStray;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

// 月球各处共用原版午夜星空，以地球贴图替换月亮；地面明暗独立计算。
@Mixin(LevelRenderer.class)
public abstract class MoonSkyMixin {
    @Shadow private ClientLevel level;
    @Shadow @Final private static ResourceLocation MOON_LOCATION;
    @Unique private static final ResourceLocation planetary$earth = new ResourceLocation(
            PlanetaryStray.MOD_ID, "textures/environment/earth_phases.png");
    @Unique private static final ResourceLocation planetary$emptyMoon = new ResourceLocation(
            PlanetaryStray.MOD_ID, "textures/environment/empty_moon.png");

    @Redirect(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getTimeOfDay(F)F"))
    private float planetary$skyAngle(ClientLevel level, float partialTick) {
        return MoonRegions.isMoon(level) || PlanetIx.isDimension(level) ? 0.5F : level.getTimeOfDay(partialTick);
    }

    @Redirect(method = "renderSky", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientLevel;getStarBrightness(F)F"))
    private float planetary$stars(ClientLevel level, float partialTick) {
        return MoonRegions.isMoon(level) || PlanetIx.isDimension(level) ? 0.5F : level.getStarBrightness(partialTick);
    }

    @Redirect(method = "renderSky", at = @At(value = "FIELD",
            target = "Lnet/minecraft/client/renderer/LevelRenderer;MOON_LOCATION:Lnet/minecraft/resources/ResourceLocation;"))
    private ResourceLocation planetary$earthTexture() {
        if (PlanetIx.isDimension(level)) return planetary$emptyMoon;
        return MoonRegions.isMoon(level) ? planetary$earth : MOON_LOCATION;
    }
}
