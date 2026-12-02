package com.ptr5409.planetary.worldgen.density;

import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.ptr5409.planetary.worldgen.MoonRegions;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.levelgen.DensityFunction;

// 群系边界、平滑过渡和冰壳高度共享同一极区配置。
public record PolarDensity(Mode mode) implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<PolarDensity> CODEC = KeyDispatchDataCodec.of(
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    StringRepresentable.fromEnum(Mode::values).fieldOf("mode").forGetter(PolarDensity::mode)
            ).apply(instance, PolarDensity::new)));

    public enum Mode implements StringRepresentable {
        CLIMATE, WEIGHT, DOME;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    @Override
    public double compute(FunctionContext context) {
        return switch (mode) {
            case CLIMATE -> MoonRegions.isPole(context.blockX(), context.blockZ()) ? -1.0 : 1.0;
            case WEIGHT -> MoonRegions.poleWeight(context.blockX(), context.blockZ());
            case DOME -> MoonRegions.poleDome(context.blockX(), context.blockZ());
        };
    }

    @Override
    public double minValue() {
        return mode == Mode.CLIMATE ? -1.0 : 0.0;
    }

    @Override
    public double maxValue() {
        return mode == Mode.DOME ? 10.0 : 1.0;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }
}
