package com.ptr5409.planetary.worldgen.density;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.KeyDispatchDataCodec;
import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.DensityFunction;

// 按存档种子噪声规划陨坑，在密度阶段形成跨区块连续的碗底和坑缘。
public record CraterDensity(NoiseHolder noise, int spacing, double depth) implements DensityFunction.SimpleFunction {
    public static final KeyDispatchDataCodec<CraterDensity> CODEC = KeyDispatchDataCodec.of(
            RecordCodecBuilder.mapCodec(instance -> instance.group(
                    NoiseHolder.CODEC.fieldOf("noise").forGetter(CraterDensity::noise),
                    Codec.intRange(64, 512).fieldOf("spacing").forGetter(CraterDensity::spacing),
                    Codec.doubleRange(0.0, 32.0).fieldOf("depth").forGetter(CraterDensity::depth)
            ).apply(instance, CraterDensity::new)));

    @Override
    public double compute(FunctionContext context) {
        int cellX = Math.floorDiv(context.blockX(), spacing);
        int cellZ = Math.floorDiv(context.blockZ(), spacing);
        double height = 0.0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                int gx = cellX + dx;
                int gz = cellZ + dz;
                long seed = Double.doubleToLongBits(noise.getValue(gx * 19.0, 0.0, gz * 19.0));
                seed = mix(seed ^ (long) gx * 0x9E3779B97F4A7C15L ^ (long) gz * 0xC2B2AE3D27D4EB4FL);
                if (unit(seed) > 0.68) {
                    continue;
                }
                double cx = (gx + 0.2 + unit(mix(seed + 1)) * 0.6) * spacing;
                double cz = (gz + 0.2 + unit(mix(seed + 2)) * 0.6) * spacing;
                double radius = spacing * (0.14 + unit(mix(seed + 3)) * 0.14);
                double distance = Math.hypot(context.blockX() - cx, context.blockZ() - cz) / radius;
                double localDepth = depth * (0.6 + unit(mix(seed + 4)) * 0.4);
                height += profile(distance) * localDepth;
            }
        }
        return Mth.clamp(height, minValue(), maxValue());
    }

    public static double profile(double distance) {
        if (distance < 0.85) {
            double t = distance / 0.85;
            return -(1.0 - t * t) * (1.0 - t * t);
        }
        if (distance < 1.2) {
            double t = (distance - 0.85) / 0.35;
            double rim = Math.sin(Math.PI * t);
            return 0.24 * rim * rim;
        }
        return 0.0;
    }

    @Override
    public DensityFunction mapAll(Visitor visitor) {
        return visitor.apply(new CraterDensity(visitor.visitNoise(noise), spacing, depth));
    }

    @Override
    public double minValue() {
        return -depth;
    }

    @Override
    public double maxValue() {
        return depth * 0.5;
    }

    @Override
    public KeyDispatchDataCodec<? extends DensityFunction> codec() {
        return CODEC;
    }

    private static double unit(long value) {
        return (value >>> 11) * 0x1.0p-53;
    }

    private static long mix(long value) {
        value = (value ^ (value >>> 30)) * 0xBF58476D1CE4E5B9L;
        value = (value ^ (value >>> 27)) * 0x94D049BB133111EBL;
        return value ^ (value >>> 31);
    }
}
